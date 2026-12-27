package com.example.engine

import com.example.data.model.AuthorizedTarget
import com.example.data.model.EvidenceOrigin
import com.example.data.model.FindingClassification
import com.example.data.model.SecurityFinding
import com.example.data.model.SeverityLevel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.Headers
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.ArrayDeque
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

data class CrawledUrlItem(
    val url: String,
    val path: String,
    val depth: Int,
    val statusCode: Int? = null,
    val contentType: String = "",
    val findingsCount: Int = 0,
    val error: String = ""
)

data class CrawlProgressUpdate(
    val stage: String,
    val discoveredCount: Int,
    val testedCount: Int,
    val findingsCount: Int,
    val errorCount: Int,
    val urls: List<CrawledUrlItem>
)

data class CrawlExecutionResult(
    val crawledUrls: List<CrawledUrlItem>,
    val findings: List<SecurityFinding>,
    val errorCount: Int,
    val elapsedMs: Long,
    val observationsSummary: String,
    val blockedReason: String = ""
)

object WebCrawlerEngine {
    const val MAX_URLS = 20
    const val MAX_DEPTH = 2
    const val MAX_BODY_CHARS = 65_536
    private const val USER_AGENT = "Hackde-DefensiveCrawler/1.0"

    private val STATIC_EXTENSIONS = setOf(
        ".png", ".jpg", ".jpeg", ".gif", ".svg", ".webp", ".ico", ".bmp",
        ".css", ".js", ".mjs", ".map", ".json", ".xml",
        ".woff", ".woff2", ".ttf", ".eot", ".otf",
        ".pdf", ".zip", ".tar", ".gz", ".rar", ".7z",
        ".mp4", ".mp3", ".avi", ".mov", ".webm", ".wav"
    )

    private val LINK_ATTR_REGEX = Regex(
        """(?i)(?:href|action)\s*=\s*(?:"([^"]+)"|'([^']+)'|([^\s>"']+))"""
    )
    private val FORM_POST_REGEX = Regex(
        """(?is)<form\b[^>]*method\s*=\s*["']?post["']?[^>]*>(.*?)</form>"""
    )
    private val CSRF_HINT_REGEX = Regex(
        """(?i)(csrf|xsrf|__requestverificationtoken|authenticity_token|_token)"""
    )
    private val MIXED_CONTENT_REGEX = Regex(
        """(?i)(?:src|href)\s*=\s*["']http://(?!localhost|127\.0\.0\.1)[^"']+["']"""
    )
    private val VERBOSE_ERROR_REGEX = Regex(
        """(?i)(traceback \(most recent call last\)|sqlexception|fatal error:|warning:\s+mysqli|exception in thread|stack trace:)"""
    )

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
    }

    private fun sanitizeHeader(value: String): String =
        value.take(220).replace(
            Regex("(?i)(bearer|token|session|secret|key)[=:\\s]+[^;\\s]+"),
            "$1=[REDACTED]"
        )

    private fun normalizeUrl(httpUrl: HttpUrl): String =
        httpUrl.newBuilder().fragment(null).build().toString()

    internal fun isExcludedPath(path: String, excludedPathsCsv: String): Boolean {
        if (excludedPathsCsv.isBlank()) return false
        val excluded = excludedPathsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        return excluded.any { path.startsWith(it, ignoreCase = true) }
    }

    internal fun hasStaticExtension(path: String): Boolean {
        val lower = path.lowercase()
        return STATIC_EXTENSIONS.any { lower.endsWith(it) }
    }

    internal fun isSameOrigin(candidate: HttpUrl, origin: HttpUrl): Boolean =
        candidate.scheme.equals(origin.scheme, ignoreCase = true) &&
            candidate.host.equals(origin.host, ignoreCase = true) &&
            candidate.port == origin.port

    /**
     * Extracts normalized same-origin links from HTML href/action attributes.
     * Forms are mapped for passive URL discovery only and never submitted.
     */
    fun extractSameOriginLinks(
        html: String,
        baseUrl: String,
        excludedPathsCsv: String
    ): List<String> {
        val base = baseUrl.toHttpUrlOrNull() ?: return emptyList()
        val results = linkedSetOf<String>()
        LINK_ATTR_REGEX.findAll(html).forEach { match ->
            val raw = match.groupValues[1]
                .ifEmpty { match.groupValues[2] }
                .ifEmpty { match.groupValues[3] }
                .trim()
            if (raw.isEmpty()) return@forEach
            val lower = raw.lowercase()
            if (lower.startsWith("javascript:") ||
                lower.startsWith("mailto:") ||
                lower.startsWith("tel:") ||
                lower.startsWith("data:") ||
                lower.startsWith("blob:")
            ) {
                return@forEach
            }
            val resolved = base.resolve(raw) ?: return@forEach
            if (resolved.username.isNotEmpty() || resolved.password.isNotEmpty()) return@forEach
            if (resolved.scheme != "http" && resolved.scheme != "https") return@forEach
            if (!isSameOrigin(resolved, base)) return@forEach
            val path = resolved.encodedPath.ifEmpty { "/" }
            if (hasStaticExtension(path)) return@forEach
            if (isExcludedPath(path, excludedPathsCsv)) return@forEach
            results += normalizeUrl(resolved)
        }
        return results.toList()
    }

    /**
     * Runs passive, non-destructive security checks on a single crawled URL response.
     */
    internal fun analyzePageResponse(
        target: AuthorizedTarget,
        assessmentId: String,
        url: String,
        headers: Headers,
        body: String,
        isHttps: Boolean
    ): List<SecurityFinding> {
        val out = mutableListOf<SecurityFinding>()
        val path = url.toHttpUrlOrNull()?.encodedPath?.ifEmpty { "/" } ?: url

        fun addFinding(
            title: String,
            severity: SeverityLevel,
            confidence: Long,
            cwe: String,
            owasp: String,
            category: String,
            description: String,
            evidence: String,
            remediation: String
        ) {
            out += SecurityFinding(
                assessmentId = assessmentId,
                targetId = target.id,
                targetName = target.name,
                title = title,
                description = description,
                affectedComponent = url,
                severity = severity.name,
                confidence = confidence,
                classification = FindingClassification.CONFIRMED.name,
                evidenceOrigin = EvidenceOrigin.TECHNICAL_OBSERVATION.name,
                cweId = cwe,
                owaspRef = owasp,
                evidenceCollected = evidence.take(800),
                safeVerificationSteps = "Inspect HTTP response headers/HTML on $path using safe GET.",
                expectedBehavior = "Defensive HTTP security controls are present and properly scoped.",
                observedBehavior = description,
                technicalExplanation = description,
                potentialImpact = "Weakened browser or transport protection on endpoint $path.",
                remediationAdvice = remediation,
                moduleName = "Web Crawler & Spider",
                vulnerabilityCategory = category,
                detectionMethod = "Same-Origin Passive Crawl"
            )
        }

        // 1. Security Headers
        if (isHttps && headers["Strict-Transport-Security"].isNullOrBlank()) {
            addFinding(
                title = "Missing Strict-Transport-Security (HSTS)",
                severity = SeverityLevel.MEDIUM,
                confidence = 95L,
                cwe = "CWE-319",
                owasp = "A02:2021 Cryptographic Failures",
                category = "SECURITY_HEADERS",
                description = "HSTS header is absent on $path.",
                evidence = "GET $path -> no Strict-Transport-Security header.",
                remediation = "Send Strict-Transport-Security: max-age=31536000; includeSubDomains."
            )
        }
        if (headers["Content-Security-Policy"].isNullOrBlank()) {
            addFinding(
                title = "Missing Content-Security-Policy (CSP)",
                severity = SeverityLevel.MEDIUM,
                confidence = 92L,
                cwe = "CWE-693",
                owasp = "A05:2021 Security Misconfiguration",
                category = "SECURITY_HEADERS",
                description = "Content-Security-Policy header is absent on $path.",
                evidence = "GET $path -> no Content-Security-Policy header.",
                remediation = "Define a restrictive Content-Security-Policy tailored to your scripts and assets."
            )
        }
        if (headers["X-Frame-Options"].isNullOrBlank() &&
            !headers["Content-Security-Policy"].orEmpty().contains("frame-ancestors", ignoreCase = true)
        ) {
            addFinding(
                title = "Missing Clickjacking Protection",
                severity = SeverityLevel.LOW,
                confidence = 90L,
                cwe = "CWE-1021",
                owasp = "A05:2021 Security Misconfiguration",
                category = "SECURITY_HEADERS",
                description = "Neither X-Frame-Options nor CSP frame-ancestors is set on $path.",
                evidence = "GET $path -> no X-Frame-Options / frame-ancestors.",
                remediation = "Add X-Frame-Options: DENY (or SAMEORIGIN) or CSP frame-ancestors 'self'."
            )
        }
        if (!headers["X-Content-Type-Options"].orEmpty().equals("nosniff", ignoreCase = true)) {
            addFinding(
                title = "Missing X-Content-Type-Options: nosniff",
                severity = SeverityLevel.LOW,
                confidence = 90L,
                cwe = "CWE-16",
                owasp = "A05:2021 Security Misconfiguration",
                category = "SECURITY_HEADERS",
                description = "X-Content-Type-Options is missing or not set to nosniff on $path.",
                evidence = "X-Content-Type-Options: ${headers["X-Content-Type-Options"] ?: "(missing)"}",
                remediation = "Set X-Content-Type-Options: nosniff on all HTTP responses."
            )
        }
        if (headers["Referrer-Policy"].isNullOrBlank()) {
            addFinding(
                title = "Missing Referrer-Policy",
                severity = SeverityLevel.INFO,
                confidence = 85L,
                cwe = "CWE-200",
                owasp = "A05:2021 Security Misconfiguration",
                category = "SECURITY_HEADERS",
                description = "Referrer-Policy header is not set on $path.",
                evidence = "GET $path -> no Referrer-Policy header.",
                remediation = "Add Referrer-Policy: strict-origin-when-cross-origin."
            )
        }

        // 2. Cookie Security Flags
        headers.values("Set-Cookie").forEach { rawCookie ->
            val name = rawCookie.substringBefore("=").trim().take(48)
            val missing = buildList {
                if (isHttps && !rawCookie.contains("Secure", ignoreCase = true)) add("Secure")
                if (!rawCookie.contains("HttpOnly", ignoreCase = true)) add("HttpOnly")
                if (!rawCookie.contains("SameSite", ignoreCase = true)) add("SameSite")
            }
            if (missing.isNotEmpty()) {
                addFinding(
                    title = "Cookie '$name' Missing Flags (${missing.joinToString(", ")})",
                    severity = SeverityLevel.MEDIUM,
                    confidence = 88L,
                    cwe = "CWE-614",
                    owasp = "A05:2021 Security Misconfiguration",
                    category = "COOKIE_SECURITY",
                    description = "Set-Cookie '$name' on $path lacks ${missing.joinToString(", ")}.",
                    evidence = sanitizeHeader(rawCookie),
                    remediation = "Set Secure, HttpOnly, and SameSite=Lax or Strict on session cookies."
                )
            }
        }

        // 3. Banner Exposure & Wildcard CORS
        listOf("Server", "X-Powered-By", "X-AspNet-Version").forEach { hdr ->
            val value = headers[hdr]?.trim()
            if (!value.isNullOrEmpty() && Regex("""\d+\.\d+""").containsMatchIn(value)) {
                addFinding(
                    title = "Version Banner Exposed ($hdr)",
                    severity = SeverityLevel.INFO,
                    confidence = 88L,
                    cwe = "CWE-200",
                    owasp = "A05:2021 Security Misconfiguration",
                    category = "INFO_EXPOSURE",
                    description = "Header $hdr discloses version detail on $path.",
                    evidence = "$hdr: ${sanitizeHeader(value)}",
                    remediation = "Suppress detailed version banners in server/framework configuration."
                )
            }
        }
        val acao = headers["Access-Control-Allow-Origin"]?.trim()
        if (acao == "*") {
            addFinding(
                title = "Permissive Wildcard CORS Header",
                severity = SeverityLevel.LOW,
                confidence = 86L,
                cwe = "CWE-942",
                owasp = "A05:2021 Security Misconfiguration",
                category = "CORS",
                description = "Endpoint $path returns Access-Control-Allow-Origin: *.",
                evidence = "Access-Control-Allow-Origin: *",
                remediation = "Restrict CORS origins to an explicit allowlist if serving non-public data."
            )
        }

        // 4. Passive HTML Checks (Form Anti-CSRF, Mixed Content, Verbose Error)
        if (body.isNotBlank()) {
            val contentType = headers["Content-Type"].orEmpty().lowercase()
            if (contentType.contains("html")) {
                val postForms = FORM_POST_REGEX.findAll(body).toList()
                val unprotectedCount = postForms.count { !CSRF_HINT_REGEX.containsMatchIn(it.groupValues[1]) }
                if (unprotectedCount > 0) {
                    addFinding(
                        title = "HTML POST Form Without Visible Anti-CSRF Token",
                        severity = SeverityLevel.MEDIUM,
                        confidence = 72L,
                        cwe = "CWE-352",
                        owasp = "A01:2021 Broken Access Control",
                        category = "CSRF_HYGIENE",
                        description = "Found $unprotectedCount POST form(s) on $path without a recognizable CSRF field.",
                        evidence = "Passive HTML inspection on $path (forms were NOT submitted).",
                        remediation = "Protect state-changing POST forms with unpredictable per-session anti-CSRF tokens and SameSite cookies."
                    )
                }
                if (isHttps && MIXED_CONTENT_REGEX.containsMatchIn(body)) {
                    addFinding(
                        title = "Mixed Content HTTP Reference on HTTPS Page",
                        severity = SeverityLevel.LOW,
                        confidence = 80L,
                        cwe = "CWE-319",
                        owasp = "A02:2021 Cryptographic Failures",
                        category = "MIXED_CONTENT",
                        description = "HTTPS page $path references one or more cleartext http:// assets or links.",
                        evidence = "Passive HTML scan detected http:// src/href attribute.",
                        remediation = "Upgrade all sub-resource links to https://."
                    )
                }
            }
            if (VERBOSE_ERROR_REGEX.containsMatchIn(body)) {
                addFinding(
                    title = "Potential Verbose Error or Stack Trace Exposure",
                    severity = SeverityLevel.LOW,
                    confidence = 70L,
                    cwe = "CWE-209",
                    owasp = "A05:2021 Security Misconfiguration",
                    category = "INFO_EXPOSURE",
                    description = "Response body on $path contains stack-trace or detailed error indicators.",
                    evidence = "Matched verbose error pattern in read-only GET response.",
                    remediation = "Disable debug error pages in production and log traces server-side."
                )
            }
        }

        return out
    }

    /**
     * Bounded BFS same-origin website crawl + passive or deep non-destructive checks on each URL.
     * Strictly honors MAX_URLS (20), MAX_DEPTH (2), ScopeValidator, excludedPaths, and rateLimitDelayMs.
     */
    suspend fun crawlAndAssessTarget(
        target: AuthorizedTarget,
        assessmentId: String,
        rateLimitDelayMs: Long,
        testingEngine: SecurityTestingEngine,
        crawlMode: CrawlMode = CrawlMode.FAST_PASSIVE,
        onProgress: suspend (CrawlProgressUpdate) -> Unit
    ): CrawlExecutionResult = withContext(Dispatchers.IO) {
        val startMs = System.currentTimeMillis()
        val delayMs = rateLimitDelayMs.coerceIn(100L, 5000L)

        val scope = ScopeValidator.validateUrlTarget(
            rawUrl = target.urlOrScope,
            allowPrivateAddresses = target.allowPrivateAddresses,
            excludedPathsCsv = target.excludedPaths
        )
        if (scope is ScopeValidationResult.Blocked) {
            return@withContext CrawlExecutionResult(
                crawledUrls = emptyList(),
                findings = emptyList(),
                errorCount = 1,
                elapsedMs = System.currentTimeMillis() - startMs,
                observationsSummary = "BLOCKED: ${scope.reasonEn}",
                blockedReason = scope.reasonId
            )
        }
        val validScope = scope as ScopeValidationResult.Valid
        val seedUrl = validScope.normalizedUrl.toHttpUrlOrNull()
            ?: return@withContext CrawlExecutionResult(
                crawledUrls = emptyList(),
                findings = emptyList(),
                errorCount = 1,
                elapsedMs = System.currentTimeMillis() - startMs,
                observationsSummary = "BLOCKED: Invalid normalized URL.",
                blockedReason = "Format URL tidak valid."
            )

        val seedNorm = normalizeUrl(seedUrl)
        val queue = ArrayDeque<Pair<String, Int>>()
        val queuedSet = linkedSetOf<String>()
        val results = mutableListOf<CrawledUrlItem>()
        val allFindings = mutableListOf<SecurityFinding>()
        val dedupKeys = mutableSetOf<String>()
        var errorCount = 0

        queue.add(seedNorm to 0)
        queuedSet += seedNorm

        // Run TLS inspection ONCE on the seed host
        onProgress(
            CrawlProgressUpdate(
                stage = "TLS & Validasi Host",
                discoveredCount = queuedSet.size,
                testedCount = 0,
                findingsCount = 0,
                errorCount = 0,
                urls = emptyList()
            )
        )
        if (seedUrl.isHttps) {
            try {
                val tlsRun = testingEngine.runDefensiveWebAssessment(
                    target = target,
                    assessmentId = assessmentId,
                    selectedModules = listOf(SecurityModuleCatalog.MOD_TLS),
                    rateLimitDelayMs = delayMs
                ) { _, _, _, _, _ -> }
                tlsRun.findings.forEach { f ->
                    val k = "${f.title}|${f.affectedComponent}"
                    if (dedupKeys.add(k)) allFindings += f
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                errorCount++
            }
        }

        if (crawlMode == CrawlMode.DEEP_ACTIVE) {
            onProgress(
                CrawlProgressUpdate(
                    stage = "Metadata Publik (robots/security.txt/sitemap)",
                    discoveredCount = queuedSet.size,
                    testedCount = 0,
                    findingsCount = allFindings.size,
                    errorCount = errorCount,
                    urls = emptyList()
                )
            )
            val (metaFindings, metaErrors) = DeepActiveCrawlChecks.runOriginMetadataChecks(
                httpClient = httpClient,
                target = target,
                assessmentId = assessmentId,
                seedUrl = seedUrl,
                rateLimitDelayMs = delayMs
            )
            errorCount += metaErrors
            metaFindings.forEach { f ->
                val k = "${f.title}|${f.affectedComponent}"
                if (dedupKeys.add(k)) allFindings += f
            }
        }

        while (queue.isNotEmpty() && results.size < MAX_URLS) {
            coroutineContext.ensureActive()
            val (currentUrl, depth) = queue.removeFirst()
            val parsedCurrent = currentUrl.toHttpUrlOrNull() ?: continue
            val path = parsedCurrent.encodedPath.ifEmpty { "/" }

            if (results.isNotEmpty()) delay(delayMs)

            onProgress(
                CrawlProgressUpdate(
                    stage = "Crawling & Uji $path (D$depth)",
                    discoveredCount = queuedSet.size.coerceAtMost(MAX_URLS),
                    testedCount = results.size,
                    findingsCount = allFindings.size,
                    errorCount = errorCount,
                    urls = results.toList()
                )
            )

            try {
                val req = Request.Builder()
                    .url(currentUrl)
                    .get()
                    .header("User-Agent", USER_AGENT)
                    .build()

                httpClient.newCall(req).execute().use { resp ->
                    val code = resp.code
                    val contentType = resp.header("Content-Type").orEmpty()
                    val body = if (contentType.contains("html", ignoreCase = true) ||
                        contentType.contains("text", ignoreCase = true) ||
                        contentType.contains("json", ignoreCase = true)
                    ) {
                        resp.body?.string()?.take(MAX_BODY_CHARS).orEmpty()
                    } else {
                        ""
                    }

                    // Follow same-origin redirect ONLY as a newly discovered URL
                    val location = resp.header("Location")
                    if (code in 300..399 && !location.isNullOrBlank() && depth < MAX_DEPTH && queuedSet.size < MAX_URLS) {
                        val redirectTarget = parsedCurrent.resolve(location)
                        if (redirectTarget != null &&
                            isSameOrigin(redirectTarget, seedUrl) &&
                            !hasStaticExtension(redirectTarget.encodedPath) &&
                            !isExcludedPath(redirectTarget.encodedPath.ifEmpty { "/" }, target.excludedPaths)
                        ) {
                            val normRedirect = normalizeUrl(redirectTarget)
                            if (queuedSet.add(normRedirect)) {
                                queue.add(normRedirect to (depth + 1))
                            }
                        }
                    }

                    // Run passive non-destructive checks on this URL
                    val urlFindings = analyzePageResponse(
                        target = target,
                        assessmentId = assessmentId,
                        url = currentUrl,
                        headers = resp.headers,
                        body = body,
                        isHttps = parsedCurrent.isHttps
                    )
                    var addedForUrl = 0
                    urlFindings.forEach { f ->
                        val k = "${f.title}|${f.affectedComponent}"
                        if (dedupKeys.add(k)) {
                            allFindings += f
                            addedForUrl++
                        }
                    }

                    // In DEEP_ACTIVE mode, run non-destructive CORS, OPTIONS, canary, and API hygiene probes on each URL
                    if (crawlMode == CrawlMode.DEEP_ACTIVE) {
                        onProgress(
                            CrawlProgressUpdate(
                                stage = "Uji Aktif Aman $path (CORS/OPTIONS/Kanari)",
                                discoveredCount = queuedSet.size.coerceAtMost(MAX_URLS),
                                testedCount = results.size,
                                findingsCount = allFindings.size,
                                errorCount = errorCount,
                                urls = results.toList()
                            )
                        )
                        val (deepFindings, deepErrors) = DeepActiveCrawlChecks.runDeepChecksForUrl(
                            httpClient = httpClient,
                            target = target,
                            assessmentId = assessmentId,
                            url = currentUrl,
                            baseStatusCode = code,
                            baseHeaders = resp.headers,
                            rateLimitDelayMs = delayMs
                        )
                        errorCount += deepErrors
                        deepFindings.forEach { f ->
                            val k = "${f.title}|${f.affectedComponent}"
                            if (dedupKeys.add(k)) {
                                allFindings += f
                                addedForUrl++
                            }
                        }
                    }

                    results += CrawledUrlItem(
                        url = currentUrl,
                        path = path,
                        depth = depth,
                        statusCode = code,
                        contentType = contentType.substringBefore(";").trim(),
                        findingsCount = addedForUrl
                    )

                    // Extract same-origin links for BFS expansion up to MAX_DEPTH & MAX_URLS
                    if (depth < MAX_DEPTH && contentType.contains("html", ignoreCase = true) && queuedSet.size < MAX_URLS) {
                        val links = extractSameOriginLinks(body, currentUrl, target.excludedPaths)
                        for (link in links) {
                            if (queuedSet.size >= MAX_URLS) break
                            if (queuedSet.add(link)) {
                                queue.add(link to (depth + 1))
                            }
                        }
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (io: IOException) {
                errorCount++
                results += CrawledUrlItem(
                    url = currentUrl,
                    path = path,
                    depth = depth,
                    error = io.javaClass.simpleName
                )
            }
        }

        val elapsed = System.currentTimeMillis() - startMs
        val modeLabel = if (crawlMode == CrawlMode.DEEP_ACTIVE) "deep non-destructive active" else "fast passive"
        val summary = "Crawled ${results.size} same-origin URL(s) in $modeLabel mode (max depth $MAX_DEPTH, limit $MAX_URLS). Found ${allFindings.size} deduplicated finding(s)."
        onProgress(
            CrawlProgressUpdate(
                stage = "Selesai",
                discoveredCount = results.size,
                testedCount = results.size,
                findingsCount = allFindings.size,
                errorCount = errorCount,
                urls = results.toList()
            )
        )

        CrawlExecutionResult(
            crawledUrls = results,
            findings = allFindings,
            errorCount = errorCount,
            elapsedMs = elapsed,
            observationsSummary = summary
        )
    }
}
