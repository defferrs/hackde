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
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.coroutineContext

data class ActiveWebProbeResult(
    val findings: List<SecurityFinding>,
    val completedChecks: Int,
    val errorCount: Int,
    val observations: List<String>,
    val limitations: List<String>
)

/**
 * Authorized, non-destructive Active Web Security Testing Engine.
 *
 * Strictly executes safe checks only:
 * 1. Arbitrary-origin CORS reflection probe (no credentials sent).
 * 2. HTTP OPTIONS method exposure probe (checks Allow / Access-Control-Allow-Methods).
 * 3. HTML form anti-CSRF, autocomplete, mixed-content & verbose error inspection.
 * 4. API hygiene check (Content-Type, Cache-Control on JSON, WWW-Authenticate on 401).
 * 5. robots.txt and /.well-known/security.txt exposure review.
 * 6. Harmless inert alphanumeric canary reflection check (?es_check=escanary7391).
 *
 * Explicitly does NOT run exploit payloads (SQLi/XSS/SSRF/RCE), brute force,
 * destructive HTTP verbs, or unauthorized data extraction.
 */
class ActiveWebTestingEngine(
    private val httpClient: OkHttpClient
) {
    companion object {
        const val PROBE_ORIGIN = "https://ethical-security-probe.invalid"
        const val CANARY_PARAM = "es_check"
        const val CANARY_VALUE = "escanary7391"
        const val USER_AGENT = "EthicalSecurity-ActiveNonDestructive/1.0"
        const val MAX_BODY_READ_CHARS = 65_536
    }

    private fun utcTimestamp(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }

    private fun sanitizeValue(value: String): String =
        value.take(240).replace(
            Regex("(?i)(bearer|token|session|secret|key)[=:\\s]+[^;\\s]+"),
            "$1=[REDACTED]"
        )

    private fun readBodySafely(body: okhttp3.ResponseBody?): String {
        if (body == null) return ""
        return try {
            body.string().take(MAX_BODY_READ_CHARS)
        } catch (_: Exception) {
            ""
        }
    }

    suspend fun runNonDestructiveActiveChecks(
        target: AuthorizedTarget,
        assessmentId: String,
        validatedUrl: String,
        baseStatusCode: Int,
        baseHeaders: Headers?,
        baseBodySnippet: String,
        rateLimitDelayMs: Long,
        onProgress: suspend (stage: String, completedDelta: Int, foundSoFar: Int) -> Unit
    ): ActiveWebProbeResult {
        val findings = mutableListOf<SecurityFinding>()
        val observations = mutableListOf<String>()
        val limitations = mutableListOf<String>()
        var completed = 0
        var errors = 0
        val delayMs = rateLimitDelayMs.coerceIn(100L, 5000L)
        val ts = utcTimestamp()

        val parsedBase = validatedUrl.toHttpUrlOrNull()
        if (parsedBase == null) {
            return ActiveWebProbeResult(
                findings = emptyList(),
                completedChecks = 0,
                errorCount = 1,
                observations = listOf("Active web checks aborted: invalid URL '$validatedUrl'."),
                limitations = listOf("Active web probes skipped because the URL could not be parsed.")
            )
        }

        // Check 1: Arbitrary-origin CORS reflection probe (safe GET with synthetic .invalid Origin)
        coroutineContext.ensureActive()
        delay(delayMs)
        try {
            val req = Request.Builder()
                .url(validatedUrl)
                .get()
                .header("User-Agent", USER_AGENT)
                .header("Origin", PROBE_ORIGIN)
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val acao = resp.header("Access-Control-Allow-Origin")?.trim()
                val acac = resp.header("Access-Control-Allow-Credentials")?.trim()
                val vary = resp.header("Vary").orEmpty()
                observations += "CORS probe (Origin=$PROBE_ORIGIN): HTTP ${resp.code}, ACAO=${acao ?: "none"}, ACAC=${acac ?: "none"}"

                if (acao != null && acao.equals(PROBE_ORIGIN, ignoreCase = true)) {
                    val withCreds = acac.equals("true", ignoreCase = true)
                    findings += SecurityFinding(
                        assessmentId = assessmentId,
                        targetId = target.id,
                        targetName = target.name,
                        title = if (withCreds) {
                            "Arbitrary CORS Origin Reflection with Credentials"
                        } else {
                            "Arbitrary CORS Origin Reflection"
                        },
                        description = "The server echoed an arbitrary untrusted Origin header ($PROBE_ORIGIN) in Access-Control-Allow-Origin" +
                            if (withCreds) " alongside Access-Control-Allow-Credentials: true." else ".",
                        affectedComponent = validatedUrl,
                        severity = if (withCreds) SeverityLevel.HIGH.name else SeverityLevel.MEDIUM.name,
                        confidence = 95L,
                        cvssScore = if (withCreds) 7.5 else 5.3,
                        classification = FindingClassification.CONFIRMED.name,
                        evidenceOrigin = EvidenceOrigin.TECHNICAL_OBSERVATION.name,
                        cweId = "CWE-942",
                        owaspRef = "A05:2021 Security Misconfiguration",
                        vulnerabilityCategory = "CORS Misconfiguration",
                        detectionMethod = "Active Non-Destructive Origin Reflection Probe",
                        evidenceCollected = "Timestamp: $ts\nGET $validatedUrl\nRequest Header: Origin: $PROBE_ORIGIN\nResponse HTTP ${resp.code}\nAccess-Control-Allow-Origin: $acao\nAccess-Control-Allow-Credentials: ${acac ?: "(absent)"}\nVary: ${vary.ifBlank { "(absent)" }}",
                        reproductionPrereqs = "Authorized HTTP access to $validatedUrl.",
                        safeVerificationSteps = "1. Send a GET request with header 'Origin: $PROBE_ORIGIN'.\n2. Observe whether Access-Control-Allow-Origin echoes the untrusted origin.",
                        expectedBehavior = "Only explicitly allowlisted trusted origins should be echoed in Access-Control-Allow-Origin.",
                        observedBehavior = "ACAO echoed '$acao' (ACAC=${acac ?: "absent"}).",
                        technicalExplanation = "Reflecting arbitrary request origins defeats the browser Same-Origin Policy. When combined with credentials, untrusted sites may read authenticated responses.",
                        potentialImpact = if (withCreds) "Authenticated cross-origin data exposure." else "Cross-origin response reading for unauthenticated or IP-trusted endpoints.",
                        remediationAdvice = "Validate Origin against an exact server-side allowlist and include 'Vary: Origin'. Never echo untrusted origins or combine arbitrary reflection with Access-Control-Allow-Credentials: true.",
                        moduleName = "Active Web Security Testing"
                    )
                } else if (acao == "*") {
                    observations += "CORS returned wildcard '*' (no credentials echoed on probe)."
                }
            }
            completed++
            onProgress("CORS Origin Reflection Probe", 1, findings.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            errors++
            observations += "CORS probe error: ${e.javaClass.simpleName}: ${e.message}"
        }

        // Check 2: HTTP OPTIONS method exposure check
        coroutineContext.ensureActive()
        delay(delayMs)
        try {
            val req = Request.Builder()
                .url(validatedUrl)
                .method("OPTIONS", null)
                .header("User-Agent", USER_AGENT)
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val allowHeader = resp.header("Allow").orEmpty()
                val acam = resp.header("Access-Control-Allow-Methods").orEmpty()
                val combined = listOf(allowHeader, acam).filter { it.isNotBlank() }.joinToString(", ")
                observations += "OPTIONS probe: HTTP ${resp.code}, Allow=${allowHeader.ifBlank { "none" }}, ACAM=${acam.ifBlank { "none" }}"

                val parsedMethods = combined.split(Regex("[,\\s]+"))
                    .map { it.trim().uppercase(Locale.US) }
                    .filter { it.isNotEmpty() }
                    .toSet()
                val risky = parsedMethods.intersect(setOf("TRACE", "TRACK", "PUT", "DELETE"))
                if ("TRACE" in risky || "TRACK" in risky) {
                    findings += SecurityFinding(
                        assessmentId = assessmentId,
                        targetId = target.id,
                        targetName = target.name,
                        title = "Potentially Unsafe HTTP TRACE/TRACK Method Advertised",
                        description = "OPTIONS response advertised diagnostic HTTP method(s): ${risky.intersect(setOf("TRACE", "TRACK")).joinToString(", ")}.",
                        affectedComponent = validatedUrl,
                        severity = SeverityLevel.LOW.name,
                        confidence = 90L,
                        cvssScore = 3.7,
                        classification = FindingClassification.CONFIRMED.name,
                        evidenceOrigin = EvidenceOrigin.TECHNICAL_OBSERVATION.name,
                        cweId = "CWE-693",
                        owaspRef = "A05:2021 Security Misconfiguration",
                        vulnerabilityCategory = "HTTP Method Exposure",
                        detectionMethod = "Active Non-Destructive HTTP OPTIONS Probe",
                        evidenceCollected = "Timestamp: $ts\nOPTIONS $validatedUrl -> HTTP ${resp.code}\nAllow: ${allowHeader.ifBlank { "(absent)" }}\nAccess-Control-Allow-Methods: ${acam.ifBlank { "(absent)" }}",
                        safeVerificationSteps = "1. Run curl -si -X OPTIONS \"$validatedUrl\"\n2. Verify TRACE/TRACK are disabled in server configuration.",
                        expectedBehavior = "Only required safe/business HTTP methods (e.g., GET, HEAD, POST, OPTIONS) should be advertised.",
                        observedBehavior = "Advertised methods include: ${parsedMethods.joinToString(", ")}.",
                        technicalExplanation = "TRACE/TRACK echo received request headers and are disabled in hardened production servers (Cross-Site Tracing defense-in-depth).",
                        potentialImpact = "Diagnostic reflection can assist header disclosure in legacy clients or misconfigured proxies.",
                        remediationAdvice = "Disable TRACE and TRACK methods on your web server, load balancer, or reverse proxy.",
                        moduleName = "Active Web Security Testing"
                    )
                }
                val writeMethods = parsedMethods.intersect(setOf("PUT", "DELETE"))
                if (writeMethods.isNotEmpty()) {
                    findings += SecurityFinding(
                        assessmentId = assessmentId,
                        targetId = target.id,
                        targetName = target.name,
                        title = "Write HTTP Methods Advertised on Endpoint (${writeMethods.joinToString("/")})",
                        description = "OPTIONS response advertised state-changing HTTP method(s) ${writeMethods.joinToString(", ")}. Verify authorization enforcement; this engine did NOT execute PUT/DELETE requests.",
                        affectedComponent = validatedUrl,
                        severity = SeverityLevel.INFO.name,
                        confidence = 80L,
                        cvssScore = 2.5,
                        classification = FindingClassification.NEEDS_REVIEW.name,
                        evidenceOrigin = EvidenceOrigin.TECHNICAL_OBSERVATION.name,
                        cweId = "CWE-749",
                        owaspRef = "A05:2021 Security Misconfiguration",
                        vulnerabilityCategory = "HTTP Method Exposure",
                        detectionMethod = "Active Non-Destructive HTTP OPTIONS Probe",
                        evidenceCollected = "Timestamp: $ts\nOPTIONS $validatedUrl -> HTTP ${resp.code}\nAllow: ${allowHeader.ifBlank { "(absent)" }}\nAccess-Control-Allow-Methods: ${acam.ifBlank { "(absent)" }}",
                        safeVerificationSteps = "1. Confirm whether ${writeMethods.joinToString("/")} are intentionally exposed on this endpoint.\n2. Verify strict authentication and authorization in staging.",
                        expectedBehavior = "Unused write methods are disabled or strictly restricted behind authenticated roles.",
                        observedBehavior = "Advertised methods: ${parsedMethods.joinToString(", ")}.",
                        technicalExplanation = "Non-destructive OPTIONS probe observed advertised write verbs without issuing destructive requests.",
                        potentialImpact = "Potential unauthorized modification if authentication/authorization checks are missing.",
                        remediationAdvice = "Restrict HTTP method allowlists per route and enforce authentication/authorization on all state-changing verbs.",
                        moduleName = "Active Web Security Testing"
                    )
                }
            }
            completed++
            onProgress("HTTP OPTIONS Method Check", 1, findings.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            errors++
            observations += "OPTIONS probe error: ${e.javaClass.simpleName}: ${e.message}"
        }

        // Check 3: HTML Form Anti-CSRF, Password Autocomplete, Mixed Content & Verbose Errors
        coroutineContext.ensureActive()
        val bodyToInspect = baseBodySnippet
        val contentType = baseHeaders?.get("Content-Type").orEmpty().lowercase(Locale.US)
        if (bodyToInspect.isNotBlank()) {
            findings += inspectHtmlAndErrors(
                target, assessmentId, validatedUrl, contentType, baseStatusCode, baseHeaders, bodyToInspect, ts
            )
            observations += "Passive HTML/API content inspection completed (${bodyToInspect.length} chars analyzed)."
        } else {
            observations += "HTML/API content inspection skipped (empty response body)."
        }
        completed++
        onProgress("HTML Forms, CSRF & API Hygiene", 1, findings.size)

        // Check 4: robots.txt & /.well-known/security.txt inspection
        coroutineContext.ensureActive()
        delay(delayMs)
        val rootBase = parsedBase.newBuilder().encodedPath("/").query(null).fragment(null).build()
        try {
            val robotsUrl = rootBase.newBuilder().encodedPath("/robots.txt").build()
            val req = Request.Builder().url(robotsUrl).get().header("User-Agent", USER_AGENT).build()
            httpClient.newCall(req).execute().use { resp ->
                if (resp.code == 200) {
                    val robotsText = readBodySafely(resp.body)
                    val sensitiveHints = Regex("(?i)^\\s*disallow\\s*:\\s*(.*(admin|backup|config|internal|debug|secret|private|dump|staging|api/v\\d+/internal).*)$", RegexOption.MULTILINE)
                        .findAll(robotsText)
                        .map { it.groupValues[1].trim() }
                        .distinct()
                        .take(10)
                        .toList()
                    observations += "robots.txt: HTTP 200 (${sensitiveHints.size} sensitive-looking Disallow hints)"
                    if (sensitiveHints.isNotEmpty()) {
                        findings += SecurityFinding(
                            assessmentId = assessmentId,
                            targetId = target.id,
                            targetName = target.name,
                            title = "Sensitive-Looking Paths Disclosed in robots.txt",
                            description = "robots.txt lists Disallow entries that may reveal administrative, internal, or backup route names.",
                            affectedComponent = robotsUrl.toString(),
                            severity = SeverityLevel.INFO.name,
                            confidence = 85L,
                            cvssScore = 2.0,
                            classification = FindingClassification.POTENTIAL.name,
                            evidenceOrigin = EvidenceOrigin.TECHNICAL_OBSERVATION.name,
                            cweId = "CWE-200",
                            owaspRef = "A01:2021 Broken Access Control",
                            vulnerabilityCategory = "Information Exposure",
                            detectionMethod = "Active Non-Destructive Resource Inspection (robots.txt)",
                            evidenceCollected = "Timestamp: $ts\nGET $robotsUrl -> HTTP 200\nMatched Disallow paths:\n${sensitiveHints.joinToString("\n") { "- $it" }}",
                            safeVerificationSteps = "1. Open $robotsUrl in a browser or curl.\n2. Confirm listed paths enforce strict authentication and do not expose backups or admin panels.",
                            expectedBehavior = "Avoid relying on robots.txt to hide sensitive routes; enforce authentication instead.",
                            observedBehavior = "Found ${sensitiveHints.size} Disallow entry hint(s).",
                            technicalExplanation = "robots.txt is publicly readable and often reviewed during reconnaissance.",
                            potentialImpact = "Assists discovery of administrative or legacy endpoints if weak access control exists.",
                            remediationAdvice = "Enforce proper authentication/authorization on all internal routes and avoid enumerating private paths in robots.txt.",
                            moduleName = "Active Web Security Testing"
                        )
                    }
                } else {
                    observations += "robots.txt: HTTP ${resp.code}"
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            errors++
            observations += "robots.txt check error: ${e.message}"
        }

        coroutineContext.ensureActive()
        delay(delayMs)
        try {
            val secTxtUrl = rootBase.newBuilder().encodedPath("/.well-known/security.txt").build()
            val req = Request.Builder().url(secTxtUrl).get().header("User-Agent", USER_AGENT).build()
            httpClient.newCall(req).execute().use { resp ->
                observations += "security.txt: HTTP ${resp.code}"
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Non-fatal informational check
        }
        completed++
        onProgress("robots.txt & security.txt Check", 1, findings.size)

        // Check 5: Harmless inert alphanumeric canary reflection & error indicator check
        // NEVER sends HTML/JS/SQL/shell metacharacters — strictly plain alphanumeric string.
        coroutineContext.ensureActive()
        delay(delayMs)
        try {
            val canaryUrl = parsedBase.newBuilder()
                .setQueryParameter(CANARY_PARAM, CANARY_VALUE)
                .build()
            val req = Request.Builder()
                .url(canaryUrl)
                .get()
                .header("User-Agent", USER_AGENT)
                .build()
            httpClient.newCall(req).execute().use { resp ->
                val canaryBody = readBodySafely(resp.body)
                val canaryCt = resp.header("Content-Type").orEmpty().lowercase(Locale.US)
                val reflectedInHtml = canaryCt.contains("text/html") && canaryBody.contains(CANARY_VALUE)
                val serverError = resp.code >= 500
                observations += "Inert canary probe (?$CANARY_PARAM=$CANARY_VALUE): HTTP ${resp.code}, reflected=$reflectedInHtml"

                if (reflectedInHtml) {
                    findings += SecurityFinding(
                        assessmentId = assessmentId,
                        targetId = target.id,
                        targetName = target.name,
                        title = "Query Parameter Reflected in HTML Response (Indicator)",
                        description = "A harmless alphanumeric canary (?$CANARY_PARAM=$CANARY_VALUE) appeared inside the HTML response body. This is ONLY a reflection indicator—no XSS exploit payload was sent.",
                        affectedComponent = canaryUrl.toString(),
                        severity = SeverityLevel.LOW.name,
                        confidence = 65L,
                        cvssScore = 3.5,
                        classification = FindingClassification.NEEDS_REVIEW.name,
                        evidenceOrigin = EvidenceOrigin.TECHNICAL_OBSERVATION.name,
                        cweId = "CWE-79",
                        owaspRef = "A03:2021 Injection",
                        vulnerabilityCategory = "Input Reflection / Potential XSS",
                        detectionMethod = "Harmless Alphanumeric Canary Probe (Non-Destructive)",
                        evidenceCollected = "Timestamp: $ts\nGET $canaryUrl -> HTTP ${resp.code}\nContent-Type: $canaryCt\nHarmless canary '$CANARY_VALUE' was present in the HTML response body.",
                        reproductionPrereqs = "Authorized access to $validatedUrl.",
                        safeVerificationSteps = "1. Review server template code for how query parameter '$CANARY_PARAM' is rendered.\n2. Confirm context-aware HTML output encoding is applied in your staging environment.",
                        expectedBehavior = "Untrusted query parameters should not be rendered verbatim into HTML contexts without strict output encoding.",
                        observedBehavior = "Plain alphanumeric marker '$CANARY_VALUE' appeared in returned HTML.",
                        technicalExplanation = "Reflecting input alone does not confirm XSS because output encoding may be present; manual code review or authorized staging verification is required.",
                        potentialImpact = "If output encoding is absent, reflected input could lead to Cross-Site Scripting (XSS).",
                        remediationAdvice = "Apply context-aware output encoding, use safe template engines that auto-escape by default, and enforce a strict Content-Security-Policy.",
                        moduleName = "Active Web Security Testing"
                    )
                }

                if (serverError) {
                    findings += SecurityFinding(
                        assessmentId = assessmentId,
                        targetId = target.id,
                        targetName = target.name,
                        title = "Unexpected HTTP ${resp.code} on Benign Query Parameter",
                        description = "Adding a harmless alphanumeric query parameter (?$CANARY_PARAM=$CANARY_VALUE) triggered an HTTP ${resp.code} server error.",
                        affectedComponent = canaryUrl.toString(),
                        severity = SeverityLevel.LOW.name,
                        confidence = 75L,
                        cvssScore = 3.7,
                        classification = FindingClassification.POTENTIAL.name,
                        evidenceOrigin = EvidenceOrigin.TECHNICAL_OBSERVATION.name,
                        cweId = "CWE-755",
                        owaspRef = "A05:2021 Security Misconfiguration",
                        vulnerabilityCategory = "Error Handling / Input Validation",
                        detectionMethod = "Harmless Alphanumeric Canary Probe (Non-Destructive)",
                        evidenceCollected = "Timestamp: $ts\nGET $canaryUrl -> HTTP ${resp.code}\nBase status was HTTP $baseStatusCode.",
                        safeVerificationSteps = "1. Inspect application server logs for query parameter handling on '$validatedUrl'.\n2. Ensure unexpected query parameters return safe 400/200 responses without unhandled exceptions.",
                        expectedBehavior = "Benign unknown parameters are ignored or cleanly rejected with HTTP 400.",
                        observedBehavior = "HTTP ${resp.code} returned when '$CANARY_PARAM=$CANARY_VALUE' was supplied.",
                        technicalExplanation = "Unhandled server errors on simple input suggest brittle input validation or routing error handling.",
                        potentialImpact = "Potential availability degradation or stack trace disclosure.",
                        remediationAdvice = "Validate and whitelist accepted query parameters and configure generic error handlers that avoid exposing internal details.",
                        moduleName = "Active Web Security Testing"
                    )
                }
            }
            completed++
            onProgress("Harmless Canary Reflection Probe", 1, findings.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            errors++
            observations += "Canary probe error: ${e.javaClass.simpleName}: ${e.message}"
        }

        limitations += "UNSUPPORTED (Safety Policy): Destructive exploit payloads (SQLi, XSS script execution, SSRF metadata fetches, command injection, brute force, automated IDOR dumping) are intentionally excluded and never executed."
        limitations += "Authenticated access-control checks require dedicated test accounts in staging and are not run automatically against unauthenticated URLs."

        return ActiveWebProbeResult(
            findings = findings,
            completedChecks = completed,
            errorCount = errors,
            observations = observations,
            limitations = limitations
        )
    }

    private fun inspectHtmlAndErrors(
        target: AuthorizedTarget,
        assessmentId: String,
        url: String,
        contentType: String,
        statusCode: Int,
        headers: Headers?,
        body: String,
        ts: String
    ): List<SecurityFinding> {
        val out = mutableListOf<SecurityFinding>()

        // 1. HTML POST forms missing hidden anti-CSRF token field indicator
        val postFormRegex = Regex("(?is)<form\\b[^>]*method\\s*=\\s*[\"']?post[\"']?[^>]*>(.*?)</form>")
        val csrfNameRegex = Regex("(?i)(csrf|xsrf|__requestverificationtoken|authenticity_token|_token|anti[_-]?forgery)")
        val postForms = postFormRegex.findAll(body).toList()
        if (postForms.isNotEmpty()) {
            val missingCsrfForms = postForms.count { match ->
                !csrfNameRegex.containsMatchIn(match.groupValues[1])
            }
            if (missingCsrfForms > 0) {
                out += SecurityFinding(
                    assessmentId = assessmentId,
                    targetId = target.id,
                    targetName = target.name,
                    title = "HTML POST Form Missing Visible Anti-CSRF Token Indicator",
                    description = "Detected $missingCsrfForms of ${postForms.size} HTML POST form(s) without a common hidden anti-CSRF field name. Verify whether SameSite cookies or custom headers provide CSRF defense.",
                    affectedComponent = url,
                    severity = SeverityLevel.MEDIUM.name,
                    confidence = 72L,
                    cvssScore = 5.4,
                    classification = FindingClassification.POTENTIAL.name,
                    evidenceOrigin = EvidenceOrigin.TECHNICAL_OBSERVATION.name,
                    cweId = "CWE-352",
                    owaspRef = "A01:2021 Broken Access Control",
                    vulnerabilityCategory = "CSRF Protection",
                    detectionMethod = "Passive HTML Form Structure Inspection",
                    evidenceCollected = "Timestamp: $ts\nURL: $url\nPOST forms inspected: ${postForms.size}\nForms missing common CSRF field marker: $missingCsrfForms",
                    safeVerificationSteps = "1. Inspect the POST form HTML on $url.\n2. Confirm whether server validates synchronizer tokens, custom Origin/Referer checks, or SameSite=Strict/Lax cookies.",
                    expectedBehavior = "State-changing forms include unpredictable anti-CSRF tokens validated server-side.",
                    observedBehavior = "$missingCsrfForms POST form(s) lack common CSRF hidden input names.",
                    technicalExplanation = "Static form inspection cannot see JS-injected headers or server-side Origin checks, so this is classified as POTENTIAL requiring verification.",
                    potentialImpact = "Authenticated users could be tricked into submitting unintended state-changing requests.",
                    remediationAdvice = "Add server-validated anti-CSRF synchronizer tokens to POST forms and enforce SameSite=Lax/Strict cookies plus Origin validation.",
                    moduleName = "Active Web Security Testing"
                )
            }
        }

        // 2. Password input with autocomplete enabled indicator
        val pwRegex = Regex("(?i)<input\\b[^>]*type\\s*=\\s*[\"']?password[\"']?[^>]*>")
        val weakPwInputs = pwRegex.findAll(body).filter { match ->
            val tag = match.value.lowercase(Locale.US)
            !tag.contains("autocomplete=\"off\"") && !tag.contains("autocomplete='off'") &&
                !tag.contains("autocomplete=\"new-password\"") && !tag.contains("autocomplete=\"current-password\"")
        }.toList()
        if (weakPwInputs.isNotEmpty()) {
            out += SecurityFinding(
                assessmentId = assessmentId,
                targetId = target.id,
                targetName = target.name,
                title = "Password Input Missing Explicit Autocomplete Directive",
                description = "Found ${weakPwInputs.size} password field(s) without an explicit autocomplete attribute.",
                affectedComponent = url,
                severity = SeverityLevel.INFO.name,
                confidence = 78L,
                cvssScore = 2.0,
                classification = FindingClassification.POTENTIAL.name,
                evidenceOrigin = EvidenceOrigin.TECHNICAL_OBSERVATION.name,
                cweId = "CWE-522",
                owaspRef = "A07:2021 Identification and Authentication Failures",
                vulnerabilityCategory = "Authentication Hygiene",
                detectionMethod = "Passive HTML Input Attribute Inspection",
                evidenceCollected = "Timestamp: $ts\nMatched input tags count: ${weakPwInputs.size}",
                safeVerificationSteps = "1. Review login/password change forms.\n2. Set autocomplete='current-password' or 'new-password' per UX/security standards.",
                expectedBehavior = "Explicit autocomplete attribute aligned with form intent.",
                observedBehavior = "Attribute omitted on ${weakPwInputs.size} password input(s).",
                remediationAdvice = "Add explicit autocomplete='current-password' or 'new-password' attributes on password fields.",
                moduleName = "Active Web Security Testing"
            )
        }

        // 3. Verbose stack trace / framework error signatures
        val stackTracePatterns = listOf(
            "Exception in thread", "Traceback (most recent call last)",
            "SQLSTATE[", "ORA-009", "Fatal error: Uncaught",
            "at org.springframework.", "SyntaxError:", "ReferenceError:"
        )
        val matchedSig = stackTracePatterns.firstOrNull { body.contains(it, ignoreCase = true) }
        if (matchedSig != null) {
            out += SecurityFinding(
                assessmentId = assessmentId,
                targetId = target.id,
                targetName = target.name,
                title = "Verbose Error / Stack Trace Signature Detected",
                description = "Response body contained a diagnostic error signature ('$matchedSig').",
                affectedComponent = url,
                severity = SeverityLevel.MEDIUM.name,
                confidence = 85L,
                cvssScore = 5.3,
                classification = FindingClassification.CONFIRMED.name,
                evidenceOrigin = EvidenceOrigin.TECHNICAL_OBSERVATION.name,
                cweId = "CWE-209",
                owaspRef = "A05:2021 Security Misconfiguration",
                vulnerabilityCategory = "Information Exposure",
                detectionMethod = "Passive Response Signature Analysis",
                evidenceCollected = "Timestamp: $ts\nHTTP $statusCode\nMatched signature: $matchedSig",
                safeVerificationSteps = "1. Fetch $url and review error handling behavior.\n2. Ensure debug mode is disabled in production.",
                expectedBehavior = "Return generic error pages without internal stack traces or database messages.",
                observedBehavior = "Found signature '$matchedSig' in response body.",
                potentialImpact = "Exposes internal file paths, framework versions, or database schema details.",
                remediationAdvice = "Disable debug/stack trace output in production and log diagnostics only server-side.",
                moduleName = "Active Web Security Testing"
            )
        }

        // 4. API Hygiene: JSON response missing Cache-Control: no-store or HTTP 401 missing WWW-Authenticate
        if (contentType.contains("application/json")) {
            val cacheControl = headers?.get("Cache-Control").orEmpty().lowercase(Locale.US)
            if (cacheControl.isBlank() || (!cacheControl.contains("no-store") && !cacheControl.contains("private"))) {
                out += SecurityFinding(
                    assessmentId = assessmentId,
                    targetId = target.id,
                    targetName = target.name,
                    title = "API JSON Response Missing Strict Cache-Control",
                    description = "JSON API endpoint returned without 'Cache-Control: no-store' or 'private'. Confirm whether response data is public or sensitive.",
                    affectedComponent = url,
                    severity = SeverityLevel.INFO.name,
                    confidence = 75L,
                    cvssScore = 2.6,
                    classification = FindingClassification.NEEDS_REVIEW.name,
                    evidenceOrigin = EvidenceOrigin.TECHNICAL_OBSERVATION.name,
                    cweId = "CWE-524",
                    owaspRef = "A05:2021 Security Misconfiguration",
                    vulnerabilityCategory = "API Security Hygiene",
                    detectionMethod = "API Response Header Inspection",
                    evidenceCollected = "Timestamp: $ts\nContent-Type: $contentType\nCache-Control: ${headers?.get("Cache-Control")?.let(::sanitizeValue) ?: "(absent)"}",
                    safeVerificationSteps = "1. Run curl -sI \"$url\"\n2. If endpoint returns private/user data, require 'Cache-Control: no-store'.",
                    expectedBehavior = "Sensitive API responses emit Cache-Control: no-store, private.",
                    observedBehavior = "Cache-Control='${headers?.get("Cache-Control") ?: "absent"}'.",
                    remediationAdvice = "Add 'Cache-Control: no-store' and 'Pragma: no-cache' to non-public JSON API endpoints.",
                    moduleName = "Active Web Security Testing"
                )
            }
        }
        if (statusCode == 401 && headers?.get("WWW-Authenticate").isNullOrBlank()) {
            out += SecurityFinding(
                assessmentId = assessmentId,
                targetId = target.id,
                targetName = target.name,
                title = "HTTP 401 Response Missing WWW-Authenticate Header",
                description = "Endpoint returned HTTP 401 Unauthorized without a standard WWW-Authenticate challenge header.",
                affectedComponent = url,
                severity = SeverityLevel.INFO.name,
                confidence = 82L,
                cvssScore = 1.5,
                classification = FindingClassification.CONFIRMED.name,
                evidenceOrigin = EvidenceOrigin.TECHNICAL_OBSERVATION.name,
                cweId = "CWE-287",
                owaspRef = "A07:2021 Identification and Authentication Failures",
                vulnerabilityCategory = "API Authentication Hygiene",
                detectionMethod = "API Auth Challenge Inspection",
                evidenceCollected = "Timestamp: $ts\nHTTP 401 returned without WWW-Authenticate header.",
                safeVerificationSteps = "1. Inspect HTTP 401 response headers on $url.",
                expectedBehavior = "RFC 9110 recommends sending WWW-Authenticate on 401 responses.",
                observedBehavior = "Header absent.",
                remediationAdvice = "Return an appropriate WWW-Authenticate scheme (e.g., Bearer realm=\"api\") on 401 responses.",
                moduleName = "Active Web Security Testing"
            )
        }

        // 5. Mixed content references in HTTPS HTML responses
        if (url.startsWith("https://", ignoreCase = true) && contentType.contains("text/html")) {
            val mixedRegex = Regex("(?i)(src|href|action)\\s*=\\s*[\"']http://(?!localhost|127\\.0\\.0\\.1)[a-zA-Z0-9.\\-]+")
            val mixedHits = mixedRegex.findAll(body).map { it.value.take(80) }.distinct().take(5).toList()
            if (mixedHits.isNotEmpty()) {
                out += SecurityFinding(
                    assessmentId = assessmentId,
                    targetId = target.id,
                    targetName = target.name,
                    title = "Potential Mixed Content (Plaintext HTTP Reference in HTTPS Page)",
                    description = "HTTPS HTML response references one or more plaintext http:// resources or links.",
                    affectedComponent = url,
                    severity = SeverityLevel.LOW.name,
                    confidence = 78L,
                    cvssScore = 3.7,
                    classification = FindingClassification.POTENTIAL.name,
                    evidenceOrigin = EvidenceOrigin.TECHNICAL_OBSERVATION.name,
                    cweId = "CWE-319",
                    owaspRef = "A02:2021 Cryptographic Failures",
                    vulnerabilityCategory = "Transport Security",
                    detectionMethod = "Passive HTML Mixed-Content Inspection",
                    evidenceCollected = "Timestamp: $ts\nSample references:\n${mixedHits.joinToString("\n") { "- $it" }}",
                    safeVerificationSteps = "1. Inspect browser DevTools Console/Network tab for mixed-content warnings on $url.",
                    expectedBehavior = "All embedded assets and form actions load over https://.",
                    observedBehavior = "${mixedHits.size} plaintext http:// reference(s) detected.",
                    remediationAdvice = "Update embedded resources and actions to https:// and consider CSP 'upgrade-insecure-requests'.",
                    moduleName = "Active Web Security Testing"
                )
            }
        }

        return out
    }
}
