package com.example.engine

import com.example.data.model.AuthorizedTarget
import com.example.data.model.EvidenceOrigin
import com.example.data.model.FindingClassification
import com.example.data.model.SecurityFinding
import com.example.data.model.SeverityLevel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.security.cert.X509Certificate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

import com.example.data.model.ModuleSupportStatus

data class AssessmentExecutionResult(
    val findings: List<SecurityFinding>,
    val completedChecks: Int,
    val errorCount: Int,
    val limitations: String,
    val observationsSummary: String,
    val elapsedMs: Long,
    val executionState: ModuleSupportStatus = ModuleSupportStatus.COMPLETED
)

data class StaticAnalysisMatch(
    val title: String,
    val severity: SeverityLevel,
    val confidence: Long,
    val cweId: String,
    val owaspRef: String,
    val lineNumber: Int,
    val matchedSnippet: String,
    val explanation: String,
    val impact: String,
    val remediation: String
)

class SecurityTestingEngine {

    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(false) // Strict redirect restriction for scope enforcement
        .followSslRedirects(false)
        .build()

    private val activeWebEngine = ActiveWebTestingEngine(httpClient)
    val networkDiscoveryEngine = NetworkDiscoveryEngine()

    private fun utcTimestamp(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }

    private fun sanitizeHeaderValue(value: String): String {
        return value.take(220)
            .replace(Regex("(?i)(bearer|token|session|secret|key)[=:\\s]+[^;\\s]+"), "$1=[REDACTED]")
    }

    suspend fun runDefensiveWebAssessment(
        target: AuthorizedTarget,
        assessmentId: String,
        selectedModules: List<String>,
        rateLimitDelayMs: Long,
        allowLoopbackHttpForTest: Boolean = false,
        onProgress: suspend (stage: String, completed: Int, pending: Int, found: Int, errors: Int) -> Unit
    ): AssessmentExecutionResult = withContext(Dispatchers.IO) {
        val startMs = System.currentTimeMillis()
        val findings = mutableListOf<SecurityFinding>()
        val limitationsList = mutableListOf<String>()
        val observationsLog = StringBuilder()
        var completed = 0
        var errors = 0

        val runnableModules = selectedModules.filter {
            it in setOf(
                SecurityModuleCatalog.MOD_HEADERS,
                SecurityModuleCatalog.MOD_TLS,
                SecurityModuleCatalog.MOD_COOKIES,
                SecurityModuleCatalog.MOD_EXPOSURE,
                SecurityModuleCatalog.MOD_ACTIVE_WEB,
                SecurityModuleCatalog.MOD_NETWORK_DISCOVERY
            )
        }
        val skippedLabModules = selectedModules - runnableModules.toSet()
        if (skippedLabModules.isNotEmpty()) {
            limitationsList.add(
                "Skipped unsupported modules: ${skippedLabModules.joinToString(", ")}. Never reported as completed."
            )
        }

        val activeStepCount = if (SecurityModuleCatalog.MOD_ACTIVE_WEB in runnableModules) 4 else 0
        val totalChecks = runnableModules.size + 1 + activeStepCount
        onProgress("Scope & DNS Validation", completed, (totalChecks - completed).coerceAtLeast(0), findings.size, errors)
        val scope = ScopeValidator.validateUrlTarget(
            rawUrl = target.urlOrScope,
            allowPrivateAddresses = target.allowPrivateAddresses,
            excludedPathsCsv = target.excludedPaths,
            allowLoopbackHttpForTest = allowLoopbackHttpForTest
        )
        completed++

        if (scope is ScopeValidationResult.Blocked) {
            errors++
            return@withContext AssessmentExecutionResult(
                findings = emptyList(),
                completedChecks = completed,
                errorCount = errors,
                limitations = scope.reasonEn,
                observationsSummary = "BLOCKED by ScopeValidator: ${scope.reasonEn}",
                elapsedMs = System.currentTimeMillis() - startMs,
                executionState = ModuleSupportStatus.FAILED
            )
        }
        val validScope = scope as ScopeValidationResult.Valid
        observationsLog.appendLine("Target: ${validScope.normalizedUrl}")
        observationsLog.appendLine("Resolved IPs: ${validScope.resolvedAddresses.joinToString { it.hostAddress ?: "?" }}")
        observationsLog.appendLine("Timestamp (UTC): ${utcTimestamp()}")

        // Step 2: Single Safe Non-Destructive HTTP GET (no redirects, no payloads)
        var responseHeaders: okhttp3.Headers? = null
        var responseBodySnippet = ""
        var statusCode = -1
        var protocol = ""
        val needsHttp = runnableModules.any {
            it != SecurityModuleCatalog.MOD_TLS && it != SecurityModuleCatalog.MOD_NETWORK_DISCOVERY
        }
        if (needsHttp) {
            delay(rateLimitDelayMs.coerceIn(100L, 5000L))
            try {
                val request = Request.Builder()
                    .url(validScope.normalizedUrl)
                    .get()
                    .header("User-Agent", "EthicalSecurity-DefensiveInspector/1.0")
                    .header("Accept", "text/html,application/json;q=0.9,*/*;q=0.5")
                    .build()
                httpClient.newCall(request).execute().use { resp ->
                    statusCode = resp.code
                    protocol = resp.protocol.toString()
                    responseHeaders = resp.headers
                    if (SecurityModuleCatalog.MOD_ACTIVE_WEB in runnableModules) {
                        responseBodySnippet = try {
                            resp.body?.string()?.take(ActiveWebTestingEngine.MAX_BODY_READ_CHARS).orEmpty()
                        } catch (_: Exception) {
                            ""
                        }
                    }
                    observationsLog.appendLine("HTTP Status: $statusCode ($protocol)")
                    val loc = resp.header("Location")
                    if (loc != null) {
                        observationsLog.appendLine("Redirect blocked (scope guard): Location=${sanitizeHeaderValue(loc)}")
                        limitationsList.add("HTTP redirect to '$loc' was NOT followed automatically to respect scope boundaries.")
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errors++
                observationsLog.appendLine("HTTP request error: ${e.javaClass.simpleName}: ${e.message}")
                limitationsList.add("HTTP inspection failed: ${e.message}")
            }
        }

        // Step 3: Run selected modules
        for (modId in runnableModules) {
            delay(120L)
            try {
                when (modId) {
                    SecurityModuleCatalog.MOD_HEADERS -> {
                        onProgress("HTTP Security Headers", completed, totalChecks - completed, findings.size, errors)
                        val headers = responseHeaders
                        if (headers != null) {
                            findings += inspectSecurityHeaders(target, assessmentId, validScope.normalizedUrl, statusCode, headers)
                        } else {
                            errors++
                        }
                    }

                    SecurityModuleCatalog.MOD_COOKIES -> {
                        onProgress("Cookie Security Attributes", completed, totalChecks - completed, findings.size, errors)
                        val headers = responseHeaders
                        if (headers != null) {
                            findings += inspectCookies(target, assessmentId, validScope.normalizedUrl, headers)
                        } else {
                            errors++
                        }
                    }

                    SecurityModuleCatalog.MOD_EXPOSURE -> {
                        onProgress("Info Exposure & CORS", completed, totalChecks - completed, findings.size, errors)
                        val headers = responseHeaders
                        if (headers != null) {
                            findings += inspectExposureAndCors(target, assessmentId, validScope.normalizedUrl, headers)
                        } else {
                            errors++
                        }
                    }

                    SecurityModuleCatalog.MOD_TLS -> {
                        onProgress("TLS / Certificate Handshake", completed, (totalChecks - completed).coerceAtLeast(0), findings.size, errors)
                        if (validScope.normalizedUrl.startsWith("http://", ignoreCase = true)) {
                            observationsLog.appendLine("TLS check skipped for loopback HTTP test target.")
                        } else {
                            val tlsFindings = inspectTls(target, assessmentId, validScope.host, validScope.port, observationsLog)
                            findings += tlsFindings
                        }
                    }

                    SecurityModuleCatalog.MOD_ACTIVE_WEB -> {
                        onProgress("Active Web Testing (Non-Destructive)", completed, (totalChecks - completed).coerceAtLeast(0), findings.size, errors)
                        val activeResult = activeWebEngine.runNonDestructiveActiveChecks(
                            target = target,
                            assessmentId = assessmentId,
                            validatedUrl = validScope.normalizedUrl,
                            baseStatusCode = statusCode,
                            baseHeaders = responseHeaders,
                            baseBodySnippet = responseBodySnippet,
                            rateLimitDelayMs = rateLimitDelayMs
                        ) { stage, delta, found ->
                            completed += delta
                            onProgress(stage, completed, (totalChecks - completed).coerceAtLeast(0), findings.size + found, errors)
                        }
                        findings += activeResult.findings
                        errors += activeResult.errorCount
                        activeResult.observations.forEach { observationsLog.appendLine(it) }
                        limitationsList += activeResult.limitations
                        continue
                    }

                    SecurityModuleCatalog.MOD_NETWORK_DISCOVERY -> {
                        onProgress("Network Service Exposure Check", completed, (totalChecks - completed).coerceAtLeast(0), findings.size, errors)
                        val firstIp = validScope.resolvedAddresses.firstOrNull()?.hostAddress
                        if (firstIp != null && ScopeValidator.isRfc1918OrLoopback(validScope.resolvedAddresses.first())) {
                            val disc = networkDiscoveryEngine.runAuthorizedDiscovery(
                                scopeInput = firstIp,
                                portsToCheck = NetworkDiscoveryEngine.ESSENTIAL_PORTS,
                                assessmentId = assessmentId,
                                target = target,
                                timeoutMs = 350,
                                rateLimitMs = 15L,
                                maxConcurrency = 4
                            ) { stage, _, _, _, found ->
                                onProgress(stage, completed, (totalChecks - completed).coerceAtLeast(0), findings.size + found, errors)
                            }
                            findings += disc.findings
                            errors += disc.errorCount
                            observationsLog.appendLine(disc.observationsSummary)
                        } else {
                            limitationsList.add("Network discovery skipped for public web host '$firstIp'; use the Network Discovery screen for authorized RFC1918/loopback targets.")
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errors++
                limitationsList.add("Module $modId error: ${e.message}")
            }
            completed++
            onProgress("Module $modId completed", completed, (totalChecks - completed).coerceAtLeast(0), findings.size, errors)
        }

        limitationsList.add("Non-destructive checks cannot detect business-logic flaws, authenticated IDOR without test accounts, or unknown zero-day vulnerabilities.")
        val finalState = when {
            findings.isEmpty() && errors >= totalChecks -> ModuleSupportStatus.FAILED
            errors > 0 -> ModuleSupportStatus.PARTIAL
            else -> ModuleSupportStatus.COMPLETED
        }

        AssessmentExecutionResult(
            findings = findings,
            completedChecks = completed,
            errorCount = errors,
            limitations = limitationsList.distinct().joinToString("\n• ", prefix = "• "),
            observationsSummary = observationsLog.toString(),
            elapsedMs = System.currentTimeMillis() - startMs,
            executionState = finalState
        )
    }

    private fun inspectSecurityHeaders(
        target: AuthorizedTarget,
        assessmentId: String,
        url: String,
        statusCode: Int,
        headers: okhttp3.Headers
    ): List<SecurityFinding> {
        val out = mutableListOf<SecurityFinding>()
        val ts = utcTimestamp()

        fun addHeaderFinding(
            title: String,
            desc: String,
            severity: SeverityLevel,
            confidence: Long,
            cvss: Double,
            cwe: String,
            owasp: String,
            headerName: String,
            expected: String,
            observed: String,
            impact: String,
            remediation: String
        ) {
            out += SecurityFinding(
                assessmentId = assessmentId,
                targetId = target.id,
                targetName = target.name,
                title = title,
                description = desc,
                affectedComponent = url,
                severity = severity.name,
                confidence = confidence,
                cvssScore = cvss,
                classification = FindingClassification.CONFIRMED.name,
                evidenceOrigin = EvidenceOrigin.TECHNICAL_OBSERVATION.name,
                cweId = cwe,
                owaspRef = owasp,
                evidenceCollected = "Timestamp: $ts\nGET $url -> HTTP $statusCode\nHeader inspected: $headerName\nObserved: $observed",
                reproductionPrereqs = "HTTPS access to authorized target $url.",
                safeVerificationSteps = "1. Send a single safe HEAD/GET request:\n   curl -sI \"$url\"\n2. Inspect whether '$headerName' is returned with a hardened value.",
                expectedBehavior = expected,
                observedBehavior = observed,
                technicalExplanation = desc,
                potentialImpact = impact,
                remediationAdvice = remediation,
                moduleName = "HTTP Security Headers",
                vulnerabilityCategory = "Security Headers",
                detectionMethod = "HTTP Response Header Inspection"
            )
        }

        if (headers["Strict-Transport-Security"].isNullOrBlank()) {
            addHeaderFinding(
                title = "Missing Strict-Transport-Security (HSTS)",
                desc = "The HTTPS response did not include the Strict-Transport-Security header to force browsers onto encrypted connections.",
                severity = SeverityLevel.MEDIUM,
                confidence = 95L,
                cvss = 5.3,
                cwe = "CWE-319",
                owasp = "A05:2021 Security Misconfiguration",
                headerName = "Strict-Transport-Security",
                expected = "Strict-Transport-Security: max-age=31536000; includeSubDomains",
                observed = "Header not present in HTTP $statusCode response.",
                impact = "First-time or downgraded HTTP visits could be exposed to man-in-the-middle interception.",
                remediation = "Configure your web server or reverse proxy to emit 'Strict-Transport-Security: max-age=31536000; includeSubDomains' over HTTPS."
            )
        }

        if (headers["Content-Security-Policy"].isNullOrBlank()) {
            addHeaderFinding(
                title = "Missing Content-Security-Policy (CSP)",
                desc = "No Content-Security-Policy header was returned to restrict executable scripts, styles, or embedded frames.",
                severity = SeverityLevel.MEDIUM,
                confidence = 90L,
                cvss = 5.4,
                cwe = "CWE-693",
                owasp = "A05:2021 Security Misconfiguration",
                headerName = "Content-Security-Policy",
                expected = "Content-Security-Policy restricting default-src, script-src, and frame-ancestors.",
                observed = "Header not present in HTTP $statusCode response.",
                impact = "If an injection bug exists elsewhere in the app, the browser lacks a defense-in-depth script execution policy.",
                remediation = "Start with a Content-Security-Policy-Report-Only header, then enforce strict directives such as default-src 'self'; object-src 'none'; frame-ancestors 'none'."
            )
        }

        if (!headers["X-Content-Type-Options"].equals("nosniff", ignoreCase = true)) {
            addHeaderFinding(
                title = "Missing X-Content-Type-Options: nosniff",
                desc = "The response lacks 'X-Content-Type-Options: nosniff', permitting legacy MIME type sniffing.",
                severity = SeverityLevel.LOW,
                confidence = 95L,
                cvss = 3.7,
                cwe = "CWE-16",
                owasp = "A05:2021 Security Misconfiguration",
                headerName = "X-Content-Type-Options",
                expected = "X-Content-Type-Options: nosniff",
                observed = headers["X-Content-Type-Options"] ?: "Header not present",
                impact = "Browsers may reinterpret uploaded or ambiguous files as executable scripts.",
                remediation = "Add 'X-Content-Type-Options: nosniff' to all HTTP responses."
            )
        }

        val csp = headers["Content-Security-Policy"].orEmpty()
        val hasFrameAncestors = csp.contains("frame-ancestors", ignoreCase = true)
        if (headers["X-Frame-Options"].isNullOrBlank() && !hasFrameAncestors) {
            addHeaderFinding(
                title = "Missing Clickjacking Protection",
                desc = "Neither X-Frame-Options nor CSP frame-ancestors is configured.",
                severity = SeverityLevel.LOW,
                confidence = 92L,
                cvss = 4.3,
                cwe = "CWE-1021",
                owasp = "A05:2021 Security Misconfiguration",
                headerName = "X-Frame-Options / frame-ancestors",
                expected = "X-Frame-Options: DENY or SAMEORIGIN (or CSP frame-ancestors 'none')",
                observed = "Both X-Frame-Options and CSP frame-ancestors are absent.",
                impact = "Attackers could embed sensitive pages inside a disguised iframe to trick users into unintended clicks.",
                remediation = "Set 'Content-Security-Policy: frame-ancestors 'none'' and optionally 'X-Frame-Options: DENY'."
            )
        }

        if (headers["Referrer-Policy"].isNullOrBlank()) {
            addHeaderFinding(
                title = "Missing Referrer-Policy Header",
                desc = "No Referrer-Policy header controls how much URL information leaks to third-party links.",
                severity = SeverityLevel.INFO,
                confidence = 95L,
                cvss = 2.6,
                cwe = "CWE-200",
                owasp = "A05:2021 Security Misconfiguration",
                headerName = "Referrer-Policy",
                expected = "Referrer-Policy: strict-origin-when-cross-origin",
                observed = "Header not present",
                impact = "Query parameters or internal route paths may leak via HTTP Referer headers.",
                remediation = "Add 'Referrer-Policy: strict-origin-when-cross-origin' globally."
            )
        }

        if (headers["Permissions-Policy"].isNullOrBlank()) {
            addHeaderFinding(
                title = "Missing Permissions-Policy Header",
                desc = "Browser features such as camera, microphone, and geolocation are not explicitly restricted.",
                severity = SeverityLevel.INFO,
                confidence = 90L,
                cvss = 2.0,
                cwe = "CWE-693",
                owasp = "A05:2021 Security Misconfiguration",
                headerName = "Permissions-Policy",
                expected = "Permissions-Policy: camera=(), microphone=(), geolocation=()",
                observed = "Header not present",
                impact = "Embedded third-party scripts might request browser capabilities unnecessarily.",
                remediation = "Emit a least-privilege Permissions-Policy header disabling unused browser APIs."
            )
        }
        return out
    }

    private fun inspectCookies(
        target: AuthorizedTarget,
        assessmentId: String,
        url: String,
        headers: okhttp3.Headers
    ): List<SecurityFinding> {
        val out = mutableListOf<SecurityFinding>()
        val setCookies = headers.values("Set-Cookie")
        val ts = utcTimestamp()

        for (rawCookie in setCookies) {
            val cookieName = rawCookie.substringBefore("=", "cookie").trim().take(60)
            val sanitized = sanitizeHeaderValue(rawCookie)
            val lower = rawCookie.lowercase(Locale.US)
            val missing = mutableListOf<String>()
            if (!lower.contains("; secure") && !lower.endsWith("secure")) missing += "Secure"
            if (!lower.contains("httponly")) missing += "HttpOnly"
            if (!lower.contains("samesite=")) missing += "SameSite"

            if (missing.isNotEmpty()) {
                val severity = if ("Secure" in missing) SeverityLevel.MEDIUM else SeverityLevel.LOW
                out += SecurityFinding(
                    assessmentId = assessmentId,
                    targetId = target.id,
                    targetName = target.name,
                    title = "Cookie '$cookieName' Missing ${missing.joinToString(", ")}",
                    description = "Observed Set-Cookie header for '$cookieName' omits recommended protection flags: ${missing.joinToString(", ")}.",
                    affectedComponent = "$url (Cookie: $cookieName)",
                    severity = severity.name,
                    confidence = 88L,
                    cvssScore = if ("Secure" in missing) 5.0 else 3.7,
                    classification = FindingClassification.POTENTIAL.name, // Could be non-sensitive preference cookie
                    evidenceOrigin = EvidenceOrigin.TECHNICAL_OBSERVATION.name,
                    cweId = "CWE-614",
                    owaspRef = "A07:2021 Identification and Authentication Failures",
                    evidenceCollected = "Timestamp: $ts\nSet-Cookie (sanitized): $sanitized",
                    reproductionPrereqs = "HTTPS response that sets cookie '$cookieName'.",
                    safeVerificationSteps = "1. Run curl -sI \"$url\" | grep -i set-cookie\n2. Confirm whether '$cookieName' stores session/auth state and check flags.",
                    expectedBehavior = "Sensitive cookies include Secure, HttpOnly, and SameSite=Lax or Strict.",
                    observedBehavior = "Missing flags: ${missing.joinToString(", ")}.",
                    technicalExplanation = "Verify whether this cookie carries session or CSRF tokens; if so, missing flags elevate theft/CSRF risk.",
                    potentialImpact = "Exposure over plaintext HTTP (without Secure), JS access (without HttpOnly), or cross-site requests (without SameSite).",
                    remediationAdvice = "Add '; Secure; HttpOnly; SameSite=Lax' to sensitive session cookies.",
                    moduleName = "Cookie Security Attributes",
                    vulnerabilityCategory = "Cookie & Session Security",
                    detectionMethod = "Set-Cookie Header Inspection"
                )
            }
        }
        return out
    }

    private fun inspectExposureAndCors(
        target: AuthorizedTarget,
        assessmentId: String,
        url: String,
        headers: okhttp3.Headers
    ): List<SecurityFinding> {
        val out = mutableListOf<SecurityFinding>()
        val ts = utcTimestamp()

        val serverBanner = headers["Server"]
        val poweredBy = headers["X-Powered-By"]
        if (!serverBanner.isNullOrBlank() && Regex("\\d+\\.\\d+").containsMatchIn(serverBanner) ||
            !poweredBy.isNullOrBlank()
        ) {
            val detail = listOfNotNull(
                serverBanner?.let { "Server: ${sanitizeHeaderValue(it)}" },
                poweredBy?.let { "X-Powered-By: ${sanitizeHeaderValue(it)}" }
            ).joinToString("\n")
            out += SecurityFinding(
                assessmentId = assessmentId,
                targetId = target.id,
                targetName = target.name,
                title = "Server / Technology Version Disclosure",
                description = "HTTP response headers disclose server software or framework version details.",
                affectedComponent = url,
                severity = SeverityLevel.LOW.name,
                confidence = 95L,
                cvssScore = 3.1,
                classification = FindingClassification.CONFIRMED.name,
                evidenceOrigin = EvidenceOrigin.TECHNICAL_OBSERVATION.name,
                cweId = "CWE-200",
                owaspRef = "A05:2021 Security Misconfiguration",
                evidenceCollected = "Timestamp: $ts\n$detail",
                reproductionPrereqs = "Public HTTPS GET request to $url.",
                safeVerificationSteps = "1. Run curl -sI \"$url\"\n2. Inspect Server and X-Powered-By headers.",
                expectedBehavior = "Suppress version numbers and framework banners in production responses.",
                observedBehavior = detail,
                technicalExplanation = "Technology fingerprinting reduces reconnaissance effort when correlating software against advisories.",
                potentialImpact = "Assists attackers in identifying software versions quickly.",
                remediationAdvice = "Disable 'server_tokens' (Nginx), set 'ServerTokens Prod' (Apache), or disable 'x-powered-by' in Express/frameworks.",
                moduleName = "Information Exposure & CORS",
                vulnerabilityCategory = "Information Exposure",
                detectionMethod = "HTTP Response Banner Inspection"
            )
        }

        val acao = headers["Access-Control-Allow-Origin"]
        val acac = headers["Access-Control-Allow-Credentials"]
        if (acao == "*" && acac.equals("true", ignoreCase = true)) {
            out += SecurityFinding(
                assessmentId = assessmentId,
                targetId = target.id,
                targetName = target.name,
                title = "Unsafe Wildcard CORS with Credentials",
                description = "Server returned Access-Control-Allow-Origin: * alongside Access-Control-Allow-Credentials: true.",
                affectedComponent = url,
                severity = SeverityLevel.HIGH.name,
                confidence = 92L,
                cvssScore = 7.1,
                classification = FindingClassification.CONFIRMED.name,
                evidenceOrigin = EvidenceOrigin.TECHNICAL_OBSERVATION.name,
                cweId = "CWE-942",
                owaspRef = "A05:2021 Security Misconfiguration",
                evidenceCollected = "Timestamp: $ts\nAccess-Control-Allow-Origin: $acao\nAccess-Control-Allow-Credentials: $acac",
                reproductionPrereqs = "Public GET request to $url.",
                safeVerificationSteps = "1. Run curl -sI \"$url\" | grep -i access-control\n2. Confirm ACAO allowlist instead of wildcard.",
                expectedBehavior = "Reflect only explicitly trusted origins when credentials are enabled.",
                observedBehavior = "ACAO='*', ACAC='$acac'",
                technicalExplanation = "Overly broad CORS policies expose sensitive API responses to untrusted browser origins.",
                potentialImpact = "Cross-origin data exposure if browsers or proxies allow credentialed sharing.",
                remediationAdvice = "Replace wildcard '*' with a strict server-side allowlist of trusted HTTPS origins.",
                moduleName = "Information Exposure & CORS",
                vulnerabilityCategory = "CORS Misconfiguration",
                detectionMethod = "HTTP CORS Header Inspection"
            )
        }
        return out
    }

    private fun inspectTls(
        target: AuthorizedTarget,
        assessmentId: String,
        host: String,
        port: Int,
        log: StringBuilder
    ): List<SecurityFinding> {
        val out = mutableListOf<SecurityFinding>()
        val ts = utcTimestamp()
        val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
        val socket = factory.createSocket(host, port) as SSLSocket
        socket.soTimeout = 10_000
        socket.use { ssl ->
            ssl.startHandshake()
            val session = ssl.session
            val proto = session.protocol.orEmpty()
            val cipher = session.cipherSuite.orEmpty()
            log.appendLine("TLS Protocol: $proto | Cipher: $cipher")

            val hostnameOk = HttpsURLConnection.getDefaultHostnameVerifier().verify(host, session)
            val peerCerts = session.peerCertificates
            val leaf = peerCerts.firstOrNull() as? X509Certificate
            if (leaf != null) {
                val daysLeft = ((leaf.notAfter.time - System.currentTimeMillis()) / (1000L * 60 * 60 * 24)).toInt()
                log.appendLine("Cert Subject: ${leaf.subjectX500Principal.name} | Days left: $daysLeft | HostnameOK: $hostnameOk")

                if (!hostnameOk) {
                    out += SecurityFinding(
                        assessmentId = assessmentId,
                        targetId = target.id,
                        targetName = target.name,
                        title = "TLS Certificate Hostname Mismatch",
                        description = "The server certificate does not match hostname '$host'.",
                        affectedComponent = "$host:$port",
                        severity = SeverityLevel.HIGH.name,
                        confidence = 95L,
                        cvssScore = 7.4,
                        classification = FindingClassification.CONFIRMED.name,
                        evidenceOrigin = EvidenceOrigin.TECHNICAL_OBSERVATION.name,
                        cweId = "CWE-297",
                        owaspRef = "A02:2021 Cryptographic Failures",
                        evidenceCollected = "Timestamp: $ts\nHost: $host:$port\nSubject: ${leaf.subjectX500Principal.name}\nIssuer: ${leaf.issuerX500Principal.name}",
                        safeVerificationSteps = "1. Run openssl s_client -connect $host:$port -servername $host </dev/null 2>/dev/null | openssl x509 -noout -ext subjectAltName",
                        expectedBehavior = "Certificate SAN must match '$host'.",
                        observedBehavior = "Hostname verification returned false.",
                        potentialImpact = "Clients reject the connection or become exposed to interception if validation is bypassed.",
                        remediationAdvice = "Issue a TLS certificate containing '$host' in its Subject Alternative Name (SAN) extension.",
                        moduleName = "TLS/SSL Certificate & Protocol",
                        vulnerabilityCategory = "TLS Configuration",
                        detectionMethod = "TLS Handshake & Certificate Inspection"
                    )
                }

                if (daysLeft < 30) {
                    val sev = if (daysLeft <= 0) SeverityLevel.CRITICAL else SeverityLevel.MEDIUM
                    out += SecurityFinding(
                        assessmentId = assessmentId,
                        targetId = target.id,
                        targetName = target.name,
                        title = if (daysLeft <= 0) "TLS Certificate Expired" else "TLS Certificate Expiring Soon ($daysLeft days)",
                        description = "Certificate validity ends at ${leaf.notAfter}.",
                        affectedComponent = "$host:$port",
                        severity = sev.name,
                        confidence = 100L,
                        cvssScore = if (daysLeft <= 0) 7.5 else 4.3,
                        classification = FindingClassification.CONFIRMED.name,
                        evidenceOrigin = EvidenceOrigin.TECHNICAL_OBSERVATION.name,
                        cweId = "CWE-298",
                        owaspRef = "A02:2021 Cryptographic Failures",
                        evidenceCollected = "Timestamp: $ts\nIssuer: ${leaf.issuerX500Principal.name}\nNotAfter: ${leaf.notAfter}\nDays Remaining: $daysLeft",
                        safeVerificationSteps = "1. Inspect expiry with: echo | openssl s_client -connect $host:$port -servername $host 2>/dev/null | openssl x509 -noout -dates",
                        expectedBehavior = "Certificate should remain valid with automated renewal (>30 days buffer).",
                        observedBehavior = "Days remaining: $daysLeft (expires ${leaf.notAfter}).",
                        potentialImpact = "Expired certificates break HTTPS trust and cause outages.",
                        remediationAdvice = "Renew the certificate and configure automated renewal (e.g., ACME/Let's Encrypt).",
                        moduleName = "TLS/SSL Certificate & Protocol",
                        vulnerabilityCategory = "TLS Certificate Lifecycle",
                        detectionMethod = "TLS Handshake & Certificate Inspection"
                    )
                }
            }

            if (proto in setOf("TLSv1", "TLSv1.1", "SSLv3")) {
                out += SecurityFinding(
                    assessmentId = assessmentId,
                    targetId = target.id,
                    targetName = target.name,
                    title = "Deprecated TLS Protocol Negotiated ($proto)",
                    description = "Server negotiated deprecated protocol '$proto' instead of TLS 1.2 or TLS 1.3.",
                    affectedComponent = "$host:$port",
                    severity = SeverityLevel.HIGH.name,
                    confidence = 98L,
                    cvssScore = 7.4,
                    classification = FindingClassification.CONFIRMED.name,
                    evidenceOrigin = EvidenceOrigin.TECHNICAL_OBSERVATION.name,
                    cweId = "CWE-327",
                    owaspRef = "A02:2021 Cryptographic Failures",
                    evidenceCollected = "Timestamp: $ts\nProtocol: $proto\nCipher: $cipher",
                    safeVerificationSteps = "1. Verify negotiated TLS version using openssl s_client -connect $host:$port -servername $host",
                    expectedBehavior = "TLSv1.2 or TLSv1.3 only.",
                    observedBehavior = "Negotiated: $proto ($cipher)",
                    potentialImpact = "Legacy TLS versions have known protocol weaknesses.",
                    remediationAdvice = "Disable SSLv3, TLSv1.0, and TLSv1.1; enforce TLSv1.2 and TLSv1.3 with AEAD ciphers.",
                    moduleName = "TLS/SSL Certificate & Protocol",
                    vulnerabilityCategory = "TLS Protocol Weakness",
                    detectionMethod = "TLS Handshake Protocol Check"
                )
            }
        }
        return out
    }

    /**
     * Local, offline static pattern analyzer for user-supplied source code & manifests.
     * Supports Kotlin, Java, JS/TS, Python, PHP, Go, C#, C/C++, XML, Gradle, package.json, requirements.txt.
     */
    fun analyzeSourceCodeLocally(code: String, filePath: String): List<StaticAnalysisMatch> {
        if (code.isBlank()) return emptyList()
        val lines = code.lines()
        val results = mutableListOf<StaticAnalysisMatch>()

        data class Rule(
            val title: String,
            val regex: Regex,
            val severity: SeverityLevel,
            val confidence: Long,
            val cwe: String,
            val owasp: String,
            val explanation: String,
            val impact: String,
            val remediation: String
        )

        val rules = listOf(
            Rule(
                "Possible Hardcoded Secret or API Key",
                Regex("""(?i)(api[_-]?key|secret[_-]?key|client[_-]?secret|password|auth[_-]?token|private[_-]?key)\s*[:=]\s*["'][A-Za-z0-9+/=_\-]{12,}["']"""),
                SeverityLevel.HIGH, 82L, "CWE-798", "A07:2021 Identification and Authentication Failures",
                "A literal credential-like string appears hardcoded in source code.",
                "Secrets committed to source repositories can be extracted and abused.",
                "Move secrets to environment variables, secret managers, or BuildConfig injection."
            ),
            Rule(
                "Weak Cryptographic Hash (MD5 / SHA-1)",
                Regex("""(?i)(MessageDigest\.getInstance\(\s*["'](MD5|SHA-?1)["']|hashlib\.(md5|sha1)\(|md5\(|sha1\()"""),
                SeverityLevel.MEDIUM, 90L, "CWE-328", "A02:2021 Cryptographic Failures",
                "MD5 and SHA-1 are collision-prone and unsuitable for passwords or integrity signatures.",
                "Attackers may forge colliding inputs or crack password hashes rapidly.",
                "Use SHA-256/SHA-3 for digests and Argon2id/bcrypt/scrypt for password hashing."
            ),
            Rule(
                "Raw SQL String Concatenation Indicator",
                Regex("""(?i)(SELECT|INSERT|UPDATE|DELETE)\s+.+[\+\$]\{?.+"""),
                SeverityLevel.HIGH, 70L, "CWE-89", "A03:2021 Injection",
                "Dynamic string concatenation inside a SQL-like statement may indicate SQL injection risk.",
                "Untrusted user input could alter query structure if not parameterized.",
                "Use parameterized queries / prepared statements instead of string concatenation."
            ),
            Rule(
                "Unsafe Dynamic Evaluation / HTML Injection Sink",
                Regex("""(?i)(\beval\s*\(|innerHTML\s*=|outerHTML\s*=|dangerouslySetInnerHTML|document\.write\()"""),
                SeverityLevel.HIGH, 78L, "CWE-79", "A03:2021 Injection",
                "Direct DOM HTML injection or eval() can execute untrusted scripts.",
                "Cross-site scripting (XSS) if untrusted data reaches this sink.",
                "Use safe text bindings/escaping and avoid eval()."
            ),
            Rule(
                "Disabled TLS Certificate Verification",
                Regex("""(?i)(TrustAllCerts|X509TrustManager|ALLOW_ALL_HOSTNAME_VERIFIER|rejectUnauthorized\s*:\s*false|verify\s*=\s*False)"""),
                SeverityLevel.CRITICAL, 88L, "CWE-295", "A02:2021 Cryptographic Failures",
                "TLS certificate or hostname verification appears disabled.",
                "Enables trivial man-in-the-middle interception of encrypted traffic.",
                "Remove custom trust-all handlers and use the platform's default certificate validation."
            ),
            Rule(
                "Insecure Cleartext HTTP URL or Registry",
                Regex("""http://(?!localhost|127\.0\.0\.1|schemas\.android\.com|www\.w3\.org)[a-zA-Z0-9.\-]+"""),
                SeverityLevel.LOW, 75L, "CWE-319", "A02:2021 Cryptographic Failures",
                "Plaintext http:// endpoint or dependency repository detected.",
                "Traffic could be intercepted or tampered with in transit.",
                "Upgrade URLs and package registries to https://."
            ),
            Rule(
                "Android Hardening Flag (Cleartext / Backup)",
                Regex("""android:(usesCleartextTraffic|allowBackup)\s*=\s*["']true["']"""),
                SeverityLevel.MEDIUM, 85L, "CWE-312", "A05:2021 Security Misconfiguration",
                "Android manifest enables cleartext network traffic or full app data backup.",
                "Sensitive local data or network traffic may be exposed.",
                "Set android:usesCleartextTraffic=\"false\" and android:allowBackup=\"false\" unless explicitly needed."
            ),
            Rule(
                "WebView JavaScript Interface / File Access Risk",
                Regex("""(setJavaScriptEnabled\s*\(\s*true\s*\)|setAllowFileAccess\s*\(\s*true\s*\))"""),
                SeverityLevel.MEDIUM, 72L, "CWE-749", "A05:2021 Security Misconfiguration",
                "WebView enables JavaScript or local file access; ensure untrusted URLs cannot load.",
                "Could enable script execution or local file reading inside the app sandbox.",
                "Disable file access and restrict allowed navigation origins strictly."
            ),
            Rule(
                "Potential Dynamic / Unpinned Dependency Version",
                Regex("""(?i)(".*"|\'.*\')\s*:\s*["'](\*|latest|>=)"""),
                SeverityLevel.LOW, 74L, "CWE-1104", "A06:2021 Vulnerable and Outdated Components",
                "Wildcard or floating dependency version detected in manifest.",
                "Non-reproducible builds may silently pull breaking or compromised releases.",
                "Pin explicit verified dependency versions and commit lockfiles."
            )
        )

        lines.forEachIndexed { idx, line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("//") || trimmed.startsWith("#")) return@forEachIndexed
            for (rule in rules) {
                if (rule.regex.containsMatchIn(line)) {
                    val redacted = trimmed.take(140).replace(
                        Regex("""(["'])[A-Za-z0-9+/=_\-]{20,}(["'])"""),
                        "$1[REDACTED_LENGTH]$2"
                    )
                    results += StaticAnalysisMatch(
                        title = rule.title,
                        severity = rule.severity,
                        confidence = rule.confidence,
                        cweId = rule.cwe,
                        owaspRef = rule.owasp,
                        lineNumber = idx + 1,
                        matchedSnippet = redacted,
                        explanation = rule.explanation,
                        impact = rule.impact,
                        remediation = rule.remediation
                    )
                }
            }
        }
        return results.take(40)
    }
}
