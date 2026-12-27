package com.example

import com.example.data.model.AuthorizedTarget
import com.example.data.model.SeverityLevel
import com.example.engine.DeepActiveCrawlChecks
import okhttp3.Headers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeepActiveCrawlChecksTest {

    private val target = AuthorizedTarget(
        id = "t_deep",
        name = "Deep Target",
        urlOrScope = "https://example.com",
        authorizationConfirmed = true
    )

    @Test
    fun corsProbeFlagsArbitraryOriginWithAndWithoutCredentials() {
        val withCredsHeaders = Headers.Builder()
            .add("Access-Control-Allow-Origin", DeepActiveCrawlChecks.PROBE_ORIGIN)
            .add("Access-Control-Allow-Credentials", "true")
            .build()
        val high = DeepActiveCrawlChecks.evaluateCorsProbeResponse(target, "a1", "https://example.com/api", withCredsHeaders)
        assertNotNull(high)
        assertEquals(SeverityLevel.HIGH.name, high!!.severity)

        val noCredsHeaders = Headers.Builder()
            .add("Access-Control-Allow-Origin", DeepActiveCrawlChecks.PROBE_ORIGIN)
            .build()
        val medium = DeepActiveCrawlChecks.evaluateCorsProbeResponse(target, "a1", "https://example.com/api", noCredsHeaders)
        assertNotNull(medium)
        assertEquals(SeverityLevel.MEDIUM.name, medium!!.severity)

        val safeHeaders = Headers.Builder()
            .add("Access-Control-Allow-Origin", "https://example.com")
            .build()
        assertNull(DeepActiveCrawlChecks.evaluateCorsProbeResponse(target, "a1", "https://example.com/api", safeHeaders))
    }

    @Test
    fun optionsCheckFlagsRiskyMethods() {
        val traceHeaders = Headers.Builder().add("Allow", "GET, HEAD, OPTIONS, TRACE").build()
        val finding = DeepActiveCrawlChecks.evaluateOptionsMethodsResponse(target, "a1", "https://example.com/", traceHeaders)
        assertNotNull(finding)
        assertEquals(SeverityLevel.MEDIUM.name, finding!!.severity)
        assertTrue(finding.title.contains("TRACE"))

        val safeHeaders = Headers.Builder().add("Allow", "GET, HEAD, OPTIONS").build()
        assertNull(DeepActiveCrawlChecks.evaluateOptionsMethodsResponse(target, "a1", "https://example.com/", safeHeaders))
    }

    @Test
    fun canaryReflectionDetectsEchoedInertToken() {
        val htmlBody = "<html><body>Search: ${DeepActiveCrawlChecks.CANARY_VALUE}</body></html>"
        val finding = DeepActiveCrawlChecks.evaluateCanaryReflection(target, "a1", "https://example.com/search", htmlBody, "text/html")
        assertNotNull(finding)
        assertEquals(SeverityLevel.MEDIUM.name, finding!!.severity)

        assertNull(DeepActiveCrawlChecks.evaluateCanaryReflection(target, "a1", "https://example.com/search", "<html>ok</html>", "text/html"))
    }

    @Test
    fun apiHygieneChecksJsonCacheControlAnd401Challenge() {
        val jsonHeaders = Headers.Builder().add("Content-Type", "application/json").build()
        val findings = DeepActiveCrawlChecks.evaluateApiHygiene(target, "a1", "https://example.com/api/me", 401, jsonHeaders)
        assertEquals(2, findings.size)
        assertTrue(findings.any { it.title.contains("Cache-Control") })
        assertTrue(findings.any { it.title.contains("WWW-Authenticate") })

        val cleanHeaders = Headers.Builder()
            .add("Content-Type", "application/json")
            .add("Cache-Control", "no-store")
            .add("WWW-Authenticate", "Bearer")
            .build()
        assertTrue(DeepActiveCrawlChecks.evaluateApiHygiene(target, "a1", "https://example.com/api/me", 401, cleanHeaders).isEmpty())
    }

    @Test
    fun metadataEvaluatorsParseRobotsSecurityTxtAndCrossdomain() {
        val robots = DeepActiveCrawlChecks.evaluateMetadataFile(
            target, "a1", "https://example.com/robots.txt", "/robots.txt", 200, "User-agent: *\nDisallow: /internal\n"
        )
        assertNotNull(robots)
        assertTrue(robots!!.title.contains("robots.txt"))

        val secTxt = DeepActiveCrawlChecks.evaluateMetadataFile(
            target, "a1", "https://example.com/.well-known/security.txt", "/.well-known/security.txt", 200, "Contact: mailto:sec@example.com"
        )
        assertNotNull(secTxt)
        assertTrue(secTxt!!.title.contains("security.txt"))

        val cross = DeepActiveCrawlChecks.evaluateMetadataFile(
            target, "a1", "https://example.com/crossdomain.xml", "/crossdomain.xml", 200, "<cross-domain-policy><allow-access-from domain=\"*\"/></cross-domain-policy>"
        )
        assertNotNull(cross)
        assertEquals(SeverityLevel.LOW.name, cross!!.severity)
    }
}
