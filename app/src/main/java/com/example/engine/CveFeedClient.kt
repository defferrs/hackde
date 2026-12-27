package com.example.engine

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

enum class CveFeedStatus {
    DISABLED,
    TESTING,
    CONNECTED,
    ERROR;

    companion object {
        fun fromName(raw: String?): CveFeedStatus =
            entries.firstOrNull { it.name == raw } ?: DISABLED
    }
}

data class CveFeedConfig(
    val osvEnabled: Boolean = false,
    val nvdEnabled: Boolean = false,
    val nvdApiKey: String = "",
    val lastStatus: CveFeedStatus = CveFeedStatus.DISABLED,
    val lastCheckedMs: Long? = null,
    val lastMessage: String = "",
    val lastLatencyMs: Long? = null
) {
    val hasAnyEnabled: Boolean get() = osvEnabled || nvdEnabled
    val isConnected: Boolean get() = hasAnyEnabled && lastStatus == CveFeedStatus.CONNECTED

    fun activeProviderLabel(): String = buildList {
        if (osvEnabled) add("OSV.dev")
        if (nvdEnabled) add("NVD NIST")
    }.joinToString(" + ")
}

data class ParsedDependency(
    val ecosystem: String,
    val name: String,
    val version: String,
    val sourceLine: Int
)

data class CveAdvisoryMatch(
    val source: String,
    val advisoryId: String,
    val cveAlias: String,
    val packageLabel: String,
    val severity: String,
    val summary: String,
    val referenceUrl: String
)

data class CveConnectionTestResult(
    val ok: Boolean,
    val osvOk: Boolean?,
    val nvdOk: Boolean?,
    val latencyMs: Long,
    val messageId: String,
    val messageEn: String
)

data class CveLookupResult(
    val parsedCount: Int,
    val queriedCount: Int,
    val matches: List<CveAdvisoryMatch>,
    val warnings: List<String>
)

object CveFeedClient {
    const val OSV_QUERY_URL = "https://api.osv.dev/v1/query"
    const val NVD_API_URL = "https://services.nvd.nist.gov/rest/json/cves/2.0"
    const val NVD_API_KEY_REQUEST_URL = "https://nvd.nist.gov/developers/request-an-api-key"
    const val OSV_DOCS_URL = "https://osv.dev/"
    const val MAX_QUERIED_DEPENDENCIES = 8

    private val ALLOWED_HOSTS = setOf("api.osv.dev", "services.nvd.nist.gov")
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .followRedirects(false)
            .build()
    }

    internal fun isAllowedFeedUrl(url: String): Boolean {
        val parsed = url.toHttpUrlOrNull() ?: return false
        return parsed.isHttps && parsed.host.lowercase() in ALLOWED_HOSTS
    }

    fun isSafeHttpsReference(url: String): Boolean {
        val parsed = url.toHttpUrlOrNull() ?: return false
        return parsed.isHttps
    }

    /**
     * Extracts explicitly pinned dependencies from build.gradle(.kts), package.json,
     * or requirements.txt without sending arbitrary source code to external services.
     */
    fun parseManifestDependencies(code: String, filePath: String): List<ParsedDependency> {
        if (code.isBlank()) return emptyList()
        val lowerPath = filePath.lowercase()
        val results = when {
            lowerPath.endsWith("package.json") || looksLikePackageJson(code) ->
                parsePackageJson(code)
            lowerPath.endsWith("requirements.txt") || looksLikeRequirementsTxt(code) ->
                parseRequirementsTxt(code)
            else ->
                parseGradleDependencies(code)
        }
        return results.distinctBy { "${it.ecosystem}:${it.name}:${it.version}" }
    }

    private fun looksLikePackageJson(code: String): Boolean {
        val trimmed = code.trimStart()
        return trimmed.startsWith("{") &&
            (code.contains("\"dependencies\"") || code.contains("\"devDependencies\""))
    }

    private fun looksLikeRequirementsTxt(code: String): Boolean {
        return code.lines().any { line ->
            val t = line.trim()
            t.isNotEmpty() && !t.startsWith("#") && Regex("""^[A-Za-z0-9_.\-]+\s*==\s*[A-Za-z0-9_.\-]+""").containsMatchIn(t)
        }
    }

    private fun parseGradleDependencies(code: String): List<ParsedDependency> {
        val gradleRegex = Regex("""["']([a-zA-Z0-9_.\-]+):([a-zA-Z0-9_.\-]+):([0-9][A-Za-z0-9_.\-]*)["']""")
        val out = mutableListOf<ParsedDependency>()
        code.lines().forEachIndexed { idx, line ->
            val trimmed = line.trim()
            if (trimmed.startsWith("//") || trimmed.startsWith("*")) return@forEachIndexed
            gradleRegex.findAll(trimmed).forEach { match ->
                val group = match.groupValues[1]
                val artifact = match.groupValues[2]
                val version = match.groupValues[3]
                if (!version.contains("+") && !version.contains("*")) {
                    out += ParsedDependency(
                        ecosystem = "Maven",
                        name = "$group:$artifact",
                        version = version,
                        sourceLine = idx + 1
                    )
                }
            }
        }
        return out
    }

    private fun parsePackageJson(code: String): List<ParsedDependency> {
        val out = mutableListOf<ParsedDependency>()
        val cleanVersionRegex = Regex("""^[\^~>=<]*\s*([0-9]+\.[0-9]+(?:\.[0-9]+)?(?:[A-Za-z0-9.\-+]*)?)$""")
        try {
            val root = JSONObject(code)
            listOf("dependencies", "devDependencies", "peerDependencies").forEach { section ->
                val obj = root.optJSONObject(section) ?: return@forEach
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val pkg = keys.next().trim()
                    val rawVer = obj.optString(pkg, "").trim()
                    val verMatch = cleanVersionRegex.matchEntire(rawVer)
                    if (pkg.isNotEmpty() && verMatch != null) {
                        out += ParsedDependency(
                            ecosystem = "npm",
                            name = pkg,
                            version = verMatch.groupValues[1],
                            sourceLine = 0
                        )
                    }
                }
            }
        } catch (_: Exception) {
            // Fallback for partial pasted JSON snippets
            val pairRegex = Regex("""["'](@?[A-Za-z0-9_.\-/]+)["']\s*:\s*["'][\^~]?([0-9]+\.[0-9]+\.[0-9]+(?:[A-Za-z0-9.\-]*)?)["']""")
            val skipKeys = setOf("version", "node", "npm", "yarn", "pnpm")
            code.lines().forEachIndexed { idx, line ->
                val m = pairRegex.find(line) ?: return@forEachIndexed
                val name = m.groupValues[1]
                val ver = m.groupValues[2]
                if (name.lowercase() !in skipKeys) {
                    out += ParsedDependency("npm", name, ver, idx + 1)
                }
            }
        }
        return out
    }

    private fun parseRequirementsTxt(code: String): List<ParsedDependency> {
        val reqRegex = Regex("""^([A-Za-z0-9_.\-]+)(?:\[[^\]]+\])?\s*==\s*([0-9][A-Za-z0-9_.\-]*)""")
        val out = mutableListOf<ParsedDependency>()
        code.lines().forEachIndexed { idx, line ->
            val trimmed = line.trim().substringBefore("#").trim()
            if (trimmed.isEmpty() || trimmed.startsWith("-")) return@forEachIndexed
            val match = reqRegex.find(trimmed) ?: return@forEachIndexed
            out += ParsedDependency(
                ecosystem = "PyPI",
                name = match.groupValues[1],
                version = match.groupValues[2],
                sourceLine = idx + 1
            )
        }
        return out
    }

    internal fun parseOsvResponse(jsonBody: String, pkg: ParsedDependency): List<CveAdvisoryMatch> {
        val root = JSONObject(jsonBody)
        val vulns = root.optJSONArray("vulns") ?: return emptyList()
        val out = mutableListOf<CveAdvisoryMatch>()
        for (i in 0 until vulns.length()) {
            val v = vulns.optJSONObject(i) ?: continue
            val id = v.optString("id").trim()
            if (id.isEmpty()) continue
            val aliases = v.optJSONArray("aliases")
            val cveAlias = findCveAlias(aliases, fallback = id)
            val summary = v.optString("summary").ifBlank { v.optString("details") }.trim().take(280)
            val severity = extractOsvSeverity(v)
            val refUrl = extractOsvRefUrl(v.optJSONArray("references"), id)
            out += CveAdvisoryMatch(
                source = "OSV.dev",
                advisoryId = id,
                cveAlias = cveAlias,
                packageLabel = "${pkg.ecosystem}: ${pkg.name}@${pkg.version}",
                severity = severity,
                summary = summary,
                referenceUrl = refUrl
            )
        }
        return out
    }

    internal fun parseNvdResponse(jsonBody: String, queryLabel: String): List<CveAdvisoryMatch> {
        val root = JSONObject(jsonBody)
        val items = root.optJSONArray("vulnerabilities") ?: return emptyList()
        val out = mutableListOf<CveAdvisoryMatch>()
        for (i in 0 until items.length()) {
            val wrapper = items.optJSONObject(i) ?: continue
            val cve = wrapper.optJSONObject("cve") ?: continue
            val id = cve.optString("id").trim()
            if (id.isEmpty()) continue
            val summary = extractNvdDescription(cve.optJSONArray("descriptions")).take(280)
            val severity = extractNvdSeverity(cve.optJSONObject("metrics"))
            val refUrl = extractNvdRefUrl(cve.optJSONArray("references"), id)
            out += CveAdvisoryMatch(
                source = "NVD NIST",
                advisoryId = id,
                cveAlias = id,
                packageLabel = queryLabel,
                severity = severity,
                summary = summary,
                referenceUrl = refUrl
            )
        }
        return out
    }

    private fun findCveAlias(aliases: JSONArray?, fallback: String): String {
        if (aliases != null) {
            for (i in 0 until aliases.length()) {
                val a = aliases.optString(i).trim()
                if (a.startsWith("CVE-", ignoreCase = true)) return a.uppercase()
            }
        }
        return if (fallback.startsWith("CVE-", ignoreCase = true)) fallback.uppercase() else ""
    }

    private fun extractOsvSeverity(vuln: JSONObject): String {
        val dbSpecific = vuln.optJSONObject("database_specific")
        val dbSev = dbSpecific?.optString("severity")?.trim().orEmpty()
        if (dbSev.isNotEmpty()) return dbSev.uppercase()
        val sevArr = vuln.optJSONArray("severity")
        if (sevArr != null && sevArr.length() > 0) {
            val first = sevArr.optJSONObject(0)
            val type = first?.optString("type").orEmpty()
            if (type.isNotBlank()) return type
        }
        return "ADVISORY"
    }

    private fun extractOsvRefUrl(refs: JSONArray?, id: String): String {
        if (refs != null) {
            for (i in 0 until refs.length()) {
                val url = refs.optJSONObject(i)?.optString("url")?.trim().orEmpty()
                if (isSafeHttpsReference(url)) return url
            }
        }
        return "https://osv.dev/vulnerability/${URLEncoder.encode(id, "UTF-8")}"
    }

    private fun extractNvdDescription(descriptions: JSONArray?): String {
        if (descriptions == null) return ""
        for (i in 0 until descriptions.length()) {
            val d = descriptions.optJSONObject(i) ?: continue
            if (d.optString("lang") == "en") return d.optString("value").trim()
        }
        return descriptions.optJSONObject(0)?.optString("value")?.trim().orEmpty()
    }

    private fun extractNvdSeverity(metrics: JSONObject?): String {
        if (metrics == null) return "CVE"
        val v31 = metrics.optJSONArray("cvssMetricV31")?.optJSONObject(0)?.optJSONObject("cvssData")
        val v31Sev = v31?.optString("baseSeverity")?.trim().orEmpty()
        if (v31Sev.isNotEmpty()) {
            val score = v31?.optDouble("baseScore", Double.NaN)
            return if (score != null && !score.isNaN()) "$v31Sev ($score)" else v31Sev
        }
        val v30 = metrics.optJSONArray("cvssMetricV30")?.optJSONObject(0)?.optJSONObject("cvssData")
        val v30Sev = v30?.optString("baseSeverity")?.trim().orEmpty()
        if (v30Sev.isNotEmpty()) return v30Sev
        return "CVE"
    }

    private fun extractNvdRefUrl(refs: JSONArray?, id: String): String {
        if (refs != null) {
            for (i in 0 until refs.length()) {
                val url = refs.optJSONObject(i)?.optString("url")?.trim().orEmpty()
                if (isSafeHttpsReference(url)) return url
            }
        }
        return "https://nvd.nist.gov/vuln/detail/${URLEncoder.encode(id, "UTF-8")}"
    }

    suspend fun testConnection(config: CveFeedConfig, isId: Boolean): CveConnectionTestResult =
        withContext(Dispatchers.IO) {
            if (!config.hasAnyEnabled) {
                return@withContext CveConnectionTestResult(
                    ok = false,
                    osvOk = null,
                    nvdOk = null,
                    latencyMs = 0L,
                    messageId = "Aktifkan minimal satu feed (OSV.dev atau NVD NIST).",
                    messageEn = "Enable at least one feed (OSV.dev or NVD NIST)."
                )
            }
            val start = System.currentTimeMillis()
            val notesId = mutableListOf<String>()
            val notesEn = mutableListOf<String>()
            var osvOk: Boolean? = null
            var nvdOk: Boolean? = null

            if (config.osvEnabled) {
                try {
                    val body = JSONObject().apply {
                        put("version", "1.0.0")
                        put("package", JSONObject().apply {
                            put("name", "hackde-connectivity-check")
                            put("ecosystem", "npm")
                        })
                    }.toString()
                    val req = Request.Builder()
                        .url(OSV_QUERY_URL)
                        .post(body.toRequestBody(JSON_MEDIA_TYPE))
                        .build()
                    require(isAllowedFeedUrl(req.url.toString()))
                    httpClient.newCall(req).execute().use { resp ->
                        val text = resp.body?.string().orEmpty()
                        if (resp.isSuccessful && text.trimStart().startsWith("{")) {
                            osvOk = true
                            notesId += "OSV.dev terhubung (HTTP ${resp.code})"
                            notesEn += "OSV.dev connected (HTTP ${resp.code})"
                        } else {
                            osvOk = false
                            notesId += "OSV.dev gagal (HTTP ${resp.code})"
                            notesEn += "OSV.dev failed (HTTP ${resp.code})"
                        }
                    }
                } catch (e: IOException) {
                    osvOk = false
                    notesId += "OSV.dev tidak terjangkau: ${e.javaClass.simpleName}"
                    notesEn += "OSV.dev unreachable: ${e.javaClass.simpleName}"
                }
            }

            if (config.nvdEnabled) {
                try {
                    val url = "$NVD_API_URL?resultsPerPage=1&keywordSearch=openssl"
                    val reqBuilder = Request.Builder()
                        .url(url)
                        .get()
                    val cleanKey = config.nvdApiKey.trim()
                    if (cleanKey.isNotEmpty()) {
                        reqBuilder.header("apiKey", cleanKey)
                    }
                    val req = reqBuilder.build()
                    require(isAllowedFeedUrl(req.url.toString()))
                    httpClient.newCall(req).execute().use { resp ->
                        val text = resp.body?.string().orEmpty()
                        when {
                            resp.isSuccessful && text.trimStart().startsWith("{") -> {
                                nvdOk = true
                                val modeId = if (cleanKey.isNotEmpty()) "dengan API key" else "tanpa API key"
                                val modeEn = if (cleanKey.isNotEmpty()) "with API key" else "anonymous"
                                notesId += "NVD NIST terhubung ($modeId)"
                                notesEn += "NVD NIST connected ($modeEn)"
                            }
                            resp.code == 403 || resp.code == 429 -> {
                                nvdOk = false
                                notesId += "NVD NIST dibatasi (HTTP ${resp.code}): periksa API key atau tunggu 30 detik."
                                notesEn += "NVD NIST throttled (HTTP ${resp.code}): verify API key or wait 30s."
                            }
                            else -> {
                                nvdOk = false
                                notesId += "NVD NIST gagal (HTTP ${resp.code})"
                                notesEn += "NVD NIST failed (HTTP ${resp.code})"
                            }
                        }
                    }
                } catch (e: IOException) {
                    nvdOk = false
                    notesId += "NVD NIST tidak terjangkau: ${e.javaClass.simpleName}"
                    notesEn += "NVD NIST unreachable: ${e.javaClass.simpleName}"
                }
            }

            val latency = (System.currentTimeMillis() - start).coerceAtLeast(1L)
            val anyOk = (osvOk == true) || (nvdOk == true)
            CveConnectionTestResult(
                ok = anyOk,
                osvOk = osvOk,
                nvdOk = nvdOk,
                latencyMs = latency,
                messageId = notesId.joinToString(" • "),
                messageEn = notesEn.joinToString(" • ")
            )
        }

    suspend fun lookupVulnerabilities(
        code: String,
        filePath: String,
        config: CveFeedConfig,
        isId: Boolean
    ): CveLookupResult = withContext(Dispatchers.IO) {
        val parsed = parseManifestDependencies(code, filePath)
        if (parsed.isEmpty()) {
            return@withContext CveLookupResult(
                parsedCount = 0,
                queriedCount = 0,
                matches = emptyList(),
                warnings = listOf(
                    if (isId) "Tidak ditemukan dependensi versi terpin (contoh: group:artifact:1.2.3, \"pkg\": \"1.2.3\", atau pkg==1.2.3)."
                    else "No pinned dependencies found (e.g., group:artifact:1.2.3, \"pkg\": \"1.2.3\", or pkg==1.2.3)."
                )
            )
        }
        val toQuery = parsed.take(MAX_QUERIED_DEPENDENCIES)
        val matches = mutableListOf<CveAdvisoryMatch>()
        val warnings = mutableListOf<String>()

        if (parsed.size > MAX_QUERIED_DEPENDENCIES) {
            warnings += if (isId) {
                "Memeriksa $MAX_QUERIED_DEPENDENCIES dari ${parsed.size} dependensi untuk menjaga batas laju."
            } else {
                "Checking $MAX_QUERIED_DEPENDENCIES of ${parsed.size} dependencies to respect rate limits."
            }
        }

        if (config.osvEnabled) {
            toQuery.forEach { pkg ->
                try {
                    val payload = JSONObject().apply {
                        put("version", pkg.version)
                        put("package", JSONObject().apply {
                            put("name", pkg.name)
                            put("ecosystem", pkg.ecosystem)
                        })
                    }.toString()
                    val req = Request.Builder()
                        .url(OSV_QUERY_URL)
                        .post(payload.toRequestBody(JSON_MEDIA_TYPE))
                        .build()
                    require(isAllowedFeedUrl(req.url.toString()))
                    httpClient.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val body = resp.body?.string().orEmpty()
                            if (body.isNotBlank()) {
                                matches += parseOsvResponse(body, pkg).take(5)
                            }
                        } else {
                            warnings += "OSV.dev HTTP ${resp.code} (${pkg.name})"
                        }
                    }
                } catch (e: IOException) {
                    warnings += if (isId) "Gagal menghubungi OSV.dev untuk ${pkg.name}."
                    else "Failed to reach OSV.dev for ${pkg.name}."
                }
            }
        }

        if (config.nvdEnabled) {
            val hasKey = config.nvdApiKey.isNotBlank()
            val nvdLimit = if (hasKey) 5 else 2
            val nvdTargets = toQuery.take(nvdLimit)
            nvdTargets.forEachIndexed { idx, pkg ->
                if (idx > 0) {
                    delay(if (hasKey) 700L else 6100L)
                }
                val keyword = pkg.name.substringAfterLast(":").substringAfterLast("/")
                try {
                    val encoded = URLEncoder.encode(keyword, "UTF-8")
                    val url = "$NVD_API_URL?resultsPerPage=3&keywordSearch=$encoded"
                    val reqBuilder = Request.Builder().url(url).get()
                    if (hasKey) reqBuilder.header("apiKey", config.nvdApiKey.trim())
                    val req = reqBuilder.build()
                    require(isAllowedFeedUrl(req.url.toString()))
                    httpClient.newCall(req).execute().use { resp ->
                        when {
                            resp.isSuccessful -> {
                                val body = resp.body?.string().orEmpty()
                                if (body.isNotBlank()) {
                                    matches += parseNvdResponse(body, "${pkg.name} (${pkg.ecosystem})")
                                }
                            }
                            resp.code == 403 || resp.code == 429 -> {
                                warnings += if (isId) {
                                    "NVD NIST dibatasi (HTTP ${resp.code}). Tambahkan API key NVD di Pengaturan atau tunggu 30 detik."
                                } else {
                                    "NVD NIST throttled (HTTP ${resp.code}). Add an NVD API key in Settings or wait 30s."
                                }
                                return@forEachIndexed
                            }
                            else -> warnings += "NVD NIST HTTP ${resp.code} ($keyword)"
                        }
                    }
                } catch (_: IOException) {
                    warnings += if (isId) "Gagal menghubungi NVD NIST untuk $keyword."
                    else "Failed to reach NVD NIST for $keyword."
                }
            }
        }

        CveLookupResult(
            parsedCount = parsed.size,
            queriedCount = toQuery.size,
            matches = matches.distinctBy { "${it.source}:${it.advisoryId}:${it.packageLabel}" },
            warnings = warnings.distinct()
        )
    }
}
