package com.example.engine

import com.example.data.model.AuthorizedTarget
import com.example.data.model.EvidenceOrigin
import com.example.data.model.FindingClassification
import com.example.data.model.SecurityFinding
import com.example.data.model.SeverityLevel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import okhttp3.Headers
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import kotlin.coroutines.coroutineContext

enum class CrawlMode {
    FAST_PASSIVE,
    DEEP_ACTIVE
}

/**
 * Pure evaluators and safe network probes for Deep (Active Non-Destructive) crawling mode.
 *
 * Strictly executes read-only / non-destructive checks:
 * - Arbitrary-origin CORS reflection probe (no credentials sent).
 * - HTTP OPTIONS method exposure inspection.
 * - Harmless alphanumeric canary reflection check (?es_check=escanary7391).
 * - API hygiene (Content-Type, Cache-Control on JSON, WWW-Authenticate on 401).
 * - Standard public metadata files (robots.txt, security.txt, sitemap.xml, crossdomain.xml).
 *
 * Never sends exploit payloads, credentials, brute-force requests, or state-changing verbs.
 */
object DeepActiveCrawlChecks {
    const val PROBE_ORIGIN = ActiveWebTestingEngine.PROBE_ORIGIN
    const val CANARY_PARAM = ActiveWebTestingEngine.CANARY_PARAM
    const val CANARY_VALUE = ActiveWebTestingEngine.CANARY_VALUE
    private const val USER_AGENT = "Hackde-DeepNonDestructive/1.0"
    private const val MAX_BODY_CHARS = 65_536

    val METADATA_PATHS = listOf(
        "/robots.txt",
        "/.well-known/security.txt",
        "/sitemap.xml",
        "/crossdomain.xml"
    )

    private val RISKY_HTTP_METHODS = setOf("TRACE", "TRACK", "PUT", "DELETE", "CONNECT")

    private fun buildFinding(
        target: AuthorizedTarget,
        assessmentId: String,
        url: String,
        title: String,
        severity: SeverityLevel,
        confidence: Long,
        cwe: String,
        owasp: String,
        category: String,
        detectionMethod: String,
        description: String,
        evidence: String,
        remediation: String
    ): SecurityFinding = SecurityFinding(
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
        safeVerificationSteps = "Re-verify defensively on $url using safe GET/OPTIONS requests.",
        expectedBehavior = "Defensive headers, strict CORS, minimal methods, and standard policies are enforced.",
        observedBehavior = description,
        technicalExplanation = description,
        potentialImpact = "Misconfiguration may broaden attack surface on $url.",
        remediationAdvice = remediation,
        moduleName = "Deep Active Crawl (Non-Destructive)",
        vulnerabilityCategory = category,
        detectionMethod = detectionMethod
    )

    internal fun evaluateCorsProbeResponse(
        target: AuthorizedTarget,
        assessmentId: String,
        url: String,
        headers: Headers
    ): SecurityFinding? {
        val acao = headers["Access-Control-Allow-Origin"]?.trim().orEmpty()
        if (!acao.equals(PROBE_ORIGIN, ignoreCase = true)) return null
        val acac = headers["Access-Control-Allow-Credentials"]?.trim().orEmpty()
        val withCreds = acac.equals("true", ignoreCase = true)
        return buildFinding(
            target = target,
            assessmentId = assessmentId,
            url = url,
            title = if (withCreds) {
                "CORS Reflects Arbitrary Origin With Credentials"
            } else {
                "CORS Reflects Arbitrary Origin"
            },
            severity = if (withCreds) SeverityLevel.HIGH else SeverityLevel.MEDIUM,
            confidence = 92L,
            cwe = "CWE-942",
            owasp = "A05:2021 Security Misconfiguration",
            category = "CORS",
            detectionMethod = "Non-Destructive Origin Reflection Probe",
            description = "Sending Origin: $PROBE_ORIGIN returned ACAO=$acao and ACAC=${acac.ifBlank { "none" }}.",
            evidence = "Origin: $PROBE_ORIGIN -> ACAO: $acao, ACAC: ${acac.ifBlank { "(absent)" }}",
            remediation = "Validate request Origin against an explicit trusted allowlist instead of reflecting arbitrary origins."
        )
    }

    internal fun evaluateOptionsMethodsResponse(
        target: AuthorizedTarget,
        assessmentId: String,
        url: String,
        headers: Headers
    ): SecurityFinding? {
        val allowHeader = listOfNotNull(
            headers["Allow"],
            headers["Access-Control-Allow-Methods"]
        ).joinToString(",")
        if (allowHeader.isBlank()) return null
        val exposed = allowHeader
            .split(",", " ")
            .map { it.trim().uppercase() }
            .filter { it in RISKY_HTTP_METHODS }
            .distinct()
        if (exposed.isEmpty()) return null
        val severity = if ("TRACE" in exposed || "TRACK" in exposed) {
            SeverityLevel.MEDIUM
        } else {
            SeverityLevel.LOW
        }
        return buildFinding(
            target = target,
            assessmentId = assessmentId,
            url = url,
            title = "HTTP OPTIONS Exposes Potentially Risky Methods (${exposed.joinToString(", ")})",
            severity = severity,
            confidence = 85L,
            cwe = "CWE-749",
            owasp = "A05:2021 Security Misconfiguration",
            category = "HTTP_METHODS",
            detectionMethod = "HTTP OPTIONS Header Inspection",
            description = "OPTIONS response advertises methods: ${exposed.joinToString(", ")}.",
            evidence = "Allow / ACAM: ${allowHeader.take(200)}",
            remediation = "Disable unnecessary HTTP methods (especially TRACE/TRACK) on web servers and restrict PUT/DELETE behind strict auth."
        )
    }

    internal fun evaluateCanaryReflection(
        target: AuthorizedTarget,
        assessmentId: String,
        url: String,
        body: String,
        contentType: String
    ): SecurityFinding? {
        if (!body.contains(CANARY_VALUE)) return null
        val isHtml = contentType.contains("html", ignoreCase = true)
        return buildFinding(
            target = target,
            assessmentId = assessmentId,
            url = url,
            title = if (isHtml) {
                "Harmless Query Canary Reflected in HTML Response"
            } else {
                "Harmless Query Canary Reflected in Response"
            },
            severity = if (isHtml) SeverityLevel.MEDIUM else SeverityLevel.LOW,
            confidence = 80L,
            cwe = "CWE-79",
            owasp = "A03:2021 Injection",
            category = "INPUT_REFLECTION",
            detectionMethod = "Inert Alphanumeric Canary Check",
            description = "Harmless query parameter ?$CANARY_PARAM=$CANARY_VALUE was reflected verbatim in the response body.",
            evidence = "GET with ?$CANARY_PARAM=$CANARY_VALUE reflected inert alphanumeric string in ${contentType.ifBlank { "response" }}.",
            remediation = "Ensure all reflected query parameters are strictly context-encoded/escaped before rendering."
        )
    }

    internal fun evaluateApiHygiene(
        target: AuthorizedTarget,
        assessmentId: String,
        url: String,
        statusCode: Int,
        headers: Headers
    ): List<SecurityFinding> {
        val out = mutableListOf<SecurityFinding>()
        val contentType = headers["Content-Type"].orEmpty().lowercase()
        if (contentType.contains("application/json")) {
            val cc = headers["Cache-Control"].orEmpty().lowercase()
            if (cc.isBlank() || (!cc.contains("no-store") && !cc.contains("private"))) {
                out += buildFinding(
                    target = target,
                    assessmentId = assessmentId,
                    url = url,
                    title = "API JSON Response Missing Strict Cache-Control",
                    severity = SeverityLevel.INFO,
                    confidence = 76L,
                    cwe = "CWE-524",
                    owasp = "A05:2021 Security Misconfiguration",
                    category = "API_HYGIENE",
                    detectionMethod = "API Header Inspection",
                    description = "JSON response lacks 'Cache-Control: no-store' or 'private'.",
                    evidence = "Content-Type: $contentType | Cache-Control: ${headers["Cache-Control"] ?: "(absent)"}",
                    remediation = "Add Cache-Control: no-store, private on JSON endpoints serving non-public data."
                )
            }
        }
        if (statusCode == 401 && headers["WWW-Authenticate"].isNullOrBlank()) {
            out += buildFinding(
                target = target,
                assessmentId = assessmentId,
                url = url,
                title = "HTTP 401 Missing WWW-Authenticate Header",
                severity = SeverityLevel.INFO,
                confidence = 82L,
                cwe = "CWE-287",
                owasp = "A07:2021 Identification and Authentication Failures",
                category = "API_HYGIENE",
                detectionMethod = "API Auth Challenge Inspection",
                description = "HTTP 401 response does not include a standard WWW-Authenticate header.",
                evidence = "HTTP 401 returned without WWW-Authenticate.",
                remediation = "Emit an appropriate WWW-Authenticate challenge header (e.g., Bearer realm=\"api\")."
            )
        }
        if (contentType.isBlank() && statusCode in 200..299) {
            out += buildFinding(
                target = target,
                assessmentId = assessmentId,
                url = url,
                title = "HTTP 2xx Response Missing Content-Type",
                severity = SeverityLevel.INFO,
                confidence = 74L,
                cwe = "CWE-436",
                owasp = "A05:2021 Security Misconfiguration",
                category = "API_HYGIENE",
                detectionMethod = "Response Header Hygiene Check",
                description = "Successful response lacks an explicit Content-Type header.",
                evidence = "HTTP $statusCode returned with empty Content-Type.",
                remediation = "Always return an explicit Content-Type header paired with X-Content-Type-Options: nosniff."
            )
        }
        return out
    }

    internal fun evaluateMetadataFile(
        target: AuthorizedTarget,
        assessmentId: String,
        url: String,
        path: String,
        statusCode: Int,
        body: String
    ): SecurityFinding? {
        if (statusCode !in 200..299 || body.isBlank()) return null
        return when (path) {
            "/.well-known/security.txt" -> buildFinding(
                target = target,
                assessmentId = assessmentId,
                url = url,
                title = "security.txt Policy Found (Good Practice)",
                severity = SeverityLevel.INFO,
                confidence = 95L,
                cwe = "CWE-16",
                owasp = "A05:2021 Security Misconfiguration",
                category = "SECURITY_METADATA",
                detectionMethod = "Standard Policy File Check",
                description = "Public vulnerability disclosure policy (/.well-known/security.txt) is published.",
                evidence = "HTTP $statusCode on $path (${body.length} bytes).",
                remediation = "Keep Contact and Expires fields in security.txt updated."
            )
            "/crossdomain.xml" -> {
                if (body.contains("domain=\"*\"", ignoreCase = true) || body.contains("domain='*'", ignoreCase = true)) {
                    buildFinding(
                        target = target,
                        assessmentId = assessmentId,
                        url = url,
                        title = "Permissive Wildcard crossdomain.xml Policy",
                        severity = SeverityLevel.LOW,
                        confidence = 90L,
                        cwe = "CWE-942",
                        owasp = "A05:2021 Security Misconfiguration",
                        category = "SECURITY_METADATA",
                        detectionMethod = "Standard Policy File Check",
                        description = "crossdomain.xml permits wildcard access (domain=\"*\").",
                        evidence = "HTTP $statusCode on $path contains wildcard domain rule.",
                        remediation = "Remove legacy crossdomain.xml if unused, or restrict allowed domains explicitly."
                    )
                } else null
            }
            "/robots.txt" -> {
                val disallowLines = body.lines()
                    .map { it.trim() }
                    .filter { it.startsWith("Disallow:", ignoreCase = true) }
                if (disallowLines.isNotEmpty()) {
                    buildFinding(
                        target = target,
                        assessmentId = assessmentId,
                        url = url,
                        title = "robots.txt Lists Disallowed Paths (${disallowLines.size})",
                        severity = SeverityLevel.INFO,
                        confidence = 88L,
                        cwe = "CWE-200",
                        owasp = "A05:2021 Security Misconfiguration",
                        category = "SECURITY_METADATA",
                        detectionMethod = "Standard Metadata File Check",
                        description = "robots.txt discloses ${disallowLines.size} Disallow directive(s). Remember robots.txt does not enforce access control.",
                        evidence = disallowLines.take(6).joinToString("\n"),
                        remediation = "Protect sensitive routes with proper authentication and authorization instead of relying on robots.txt."
                    )
                } else null
            }
            else -> null
        }
    }

    suspend fun runOriginMetadataChecks(
        httpClient: OkHttpClient,
        target: AuthorizedTarget,
        assessmentId: String,
        seedUrl: HttpUrl,
        rateLimitDelayMs: Long
    ): Pair<List<SecurityFinding>, Int> {
        val findings = mutableListOf<SecurityFinding>()
        var errors = 0
        val delayMs = rateLimitDelayMs.coerceIn(100L, 5000L)
        var securityTxtPresent = false

        for (metaPath in METADATA_PATHS) {
            coroutineContext.ensureActive()
            if (WebCrawlerEngine.isExcludedPath(metaPath, target.excludedPaths)) continue
            delay(delayMs)
            val fullUrl = seedUrl.newBuilder()
                .encodedPath(metaPath)
                .query(null)
                .fragment(null)
                .build()
                .toString()
            try {
                val req = Request.Builder()
                    .url(fullUrl)
                    .get()
                    .header("User-Agent", USER_AGENT)
                    .build()
                httpClient.newCall(req).execute().use { resp ->
                    val code = resp.code
                    val body = resp.body?.string()?.take(MAX_BODY_CHARS).orEmpty()
                    if (metaPath == "/.well-known/security.txt" && code in 200..299 && body.isNotBlank()) {
                        securityTxtPresent = true
                    }
                    evaluateMetadataFile(target, assessmentId, fullUrl, metaPath, code, body)?.let {
                        findings += it
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: IOException) {
                errors++
            }
        }

        if (!securityTxtPresent && !WebCrawlerEngine.isExcludedPath("/.well-known/security.txt", target.excludedPaths)) {
            val url = seedUrl.newBuilder().encodedPath("/.well-known/security.txt").query(null).fragment(null).build().toString()
            findings += buildFinding(
                target = target,
                assessmentId = assessmentId,
                url = url,
                title = "Missing /.well-known/security.txt Policy",
                severity = SeverityLevel.INFO,
                confidence = 86L,
                cwe = "CWE-16",
                owasp = "A05:2021 Security Misconfiguration",
                category = "SECURITY_METADATA",
                detectionMethod = "Standard Policy File Check",
                description = "No /.well-known/security.txt file was found for vulnerability disclosure contact.",
                evidence = "GET /.well-known/security.txt did not return HTTP 2xx.",
                remediation = "Publish a RFC 9116 security.txt file listing a security contact email and expiration date."
            )
        }

        return findings to errors
    }

    suspend fun runDeepChecksForUrl(
        httpClient: OkHttpClient,
        target: AuthorizedTarget,
        assessmentId: String,
        url: String,
        baseStatusCode: Int,
        baseHeaders: Headers,
        rateLimitDelayMs: Long
    ): Pair<List<SecurityFinding>, Int> {
        val findings = mutableListOf<SecurityFinding>()
        var errors = 0
        val delayMs = rateLimitDelayMs.coerceIn(100L, 5000L)

        // 1. API hygiene (uses existing GET response — zero extra requests)
        findings += evaluateApiHygiene(target, assessmentId, url, baseStatusCode, baseHeaders)

        // 2. Arbitrary-origin CORS reflection probe (no credentials sent)
        coroutineContext.ensureActive()
        delay(delayMs)
        try {
            val corsReq = Request.Builder()
                .url(url)
                .get()
                .header("User-Agent", USER_AGENT)
                .header("Origin", PROBE_ORIGIN)
                .build()
            httpClient.newCall(corsReq).execute().use { resp ->
                evaluateCorsProbeResponse(target, assessmentId, url, resp.headers)?.let {
                    findings += it
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: IOException) {
            errors++
        }

        // 3. HTTP OPTIONS method exposure probe
        coroutineContext.ensureActive()
        delay(delayMs)
        try {
            val optReq = Request.Builder()
                .url(url)
                .method("OPTIONS", null)
                .header("User-Agent", USER_AGENT)
                .header("Origin", PROBE_ORIGIN)
                .build()
            httpClient.newCall(optReq).execute().use { resp ->
                evaluateOptionsMethodsResponse(target, assessmentId, url, resp.headers)?.let {
                    findings += it
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: IOException) {
            errors++
        }

        // 4. Harmless inert alphanumeric canary reflection check
        val canaryHttpUrl = url.toHttpUrlOrNull()?.newBuilder()
            ?.setQueryParameter(CANARY_PARAM, CANARY_VALUE)
            ?.fragment(null)
            ?.build()
        if (canaryHttpUrl != null) {
            coroutineContext.ensureActive()
            delay(delayMs)
            try {
                val canaryReq = Request.Builder()
                    .url(canaryHttpUrl)
                    .get()
                    .header("User-Agent", USER_AGENT)
                    .build()
                httpClient.newCall(canaryReq).execute().use { resp ->
                    val ct = resp.header("Content-Type").orEmpty()
                    if (ct.contains("html", ignoreCase = true) || ct.contains("text", ignoreCase = true) || ct.contains("json", ignoreCase = true)) {
                        val body = resp.body?.string()?.take(MAX_BODY_CHARS).orEmpty()
                        evaluateCanaryReflection(target, assessmentId, url, body, ct)?.let {
                            findings += it
                        }
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: IOException) {
                errors++
            }
        }

        return findings to errors
    }
}
