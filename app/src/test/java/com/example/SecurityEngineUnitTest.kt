package com.example

import com.example.data.model.AuthorizedTarget
import com.example.data.model.ModuleSupportStatus
import com.example.engine.NetworkDiscoveryEngine
import com.example.engine.NetworkScopeValidationResult
import com.example.engine.ScopeValidationResult
import com.example.engine.ScopeValidator
import com.example.engine.SecurityModuleCatalog
import com.example.engine.SecurityTestingEngine
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket

class SecurityEngineUnitTest {

    private val engine = SecurityTestingEngine()

    @Test
    fun scopeValidator_blocksCleartextHttp() {
        val res = ScopeValidator.validateUrlTarget("http://example.com", false, "")
        assertTrue(res is ScopeValidationResult.Blocked)
    }

    @Test
    fun scopeValidator_blocksEmbeddedCredentials() {
        val res = ScopeValidator.validateUrlTarget("https://user:pass@example.com", false, "")
        assertTrue(res is ScopeValidationResult.Blocked)
    }

    @Test
    fun scopeValidator_blocksPrivateAndMetadataAddresses() {
        assertTrue(ScopeValidator.isPrivateOrReserved(InetAddress.getByName("127.0.0.1")))
        assertTrue(ScopeValidator.isPrivateOrReserved(InetAddress.getByName("10.0.0.5")))
        assertTrue(ScopeValidator.isPrivateOrReserved(InetAddress.getByName("172.16.10.2")))
        assertTrue(ScopeValidator.isPrivateOrReserved(InetAddress.getByName("192.168.1.1")))
        assertTrue(ScopeValidator.isPrivateOrReserved(InetAddress.getByName("169.254.169.254")))
        val meta = ScopeValidator.validateUrlTarget("https://169.254.169.254/latest", true, "")
        assertTrue(meta is ScopeValidationResult.Blocked)
    }

    @Test
    fun scopeValidator_blocksExcludedPaths() {
        val res = ScopeValidator.validateUrlTarget("https://127.0.0.1/admin/delete", true, "/admin")
        assertTrue(res is ScopeValidationResult.Blocked)
    }

    @Test
    fun networkScopeValidator_enforcesRfc1918AndMaxSlash24() {
        assertTrue(ScopeValidator.validateNetworkScope("8.8.8.8") is NetworkScopeValidationResult.Blocked)
        assertTrue(ScopeValidator.validateNetworkScope("8.8.8.0/24") is NetworkScopeValidationResult.Blocked)
        assertTrue(ScopeValidator.validateNetworkScope("169.254.169.254") is NetworkScopeValidationResult.Blocked)
        assertTrue(ScopeValidator.validateNetworkScope("192.168.0.0/16") is NetworkScopeValidationResult.Blocked)
        assertTrue(ScopeValidator.validateNetworkScope("0.0.0.0") is NetworkScopeValidationResult.Blocked)

        val validSubnet = ScopeValidator.validateNetworkScope("192.168.1.0/24")
        assertTrue(validSubnet is NetworkScopeValidationResult.Valid)
        assertEquals(254, (validSubnet as NetworkScopeValidationResult.Valid).hosts.size)

        val validLocal = ScopeValidator.validateNetworkScope("localhost")
        assertTrue(validLocal is NetworkScopeValidationResult.Valid)
        assertEquals(listOf("127.0.0.1"), (validLocal as NetworkScopeValidationResult.Valid).hosts)
    }

    @Test
    fun activeWebTesting_detectsFindingsOnVulnerableLoopbackServer() = runBlocking {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val port = server.address.port
        try {
            server.createContext("/robots.txt") { ex ->
                val body = "User-agent: *\nDisallow: /admin-internal\n".toByteArray()
                ex.responseHeaders.add("Content-Type", "text/plain")
                ex.sendResponseHeaders(200, body.size.toLong())
                ex.responseBody.use { it.write(body) }
            }
            server.createContext("/") { ex ->
                val origin = ex.requestHeaders.getFirst("Origin")
                if (origin != null) {
                    ex.responseHeaders.add("Access-Control-Allow-Origin", origin)
                    ex.responseHeaders.add("Access-Control-Allow-Credentials", "true")
                }
                if (ex.requestMethod.equals("OPTIONS", ignoreCase = true)) {
                    ex.responseHeaders.add("Allow", "GET, POST, OPTIONS, TRACE, PUT")
                    ex.sendResponseHeaders(204, -1)
                    return@createContext
                }
                val query = ex.requestURI.rawQuery.orEmpty()
                val echo = if (query.contains("escanary7391")) "escanary7391" else ""
                val html = """
                    <html><body>
                    <p>Search: $echo</p>
                    <form method="POST" action="/update"><input name="x"/><input type="password" name="pw"/></form>
                    <p>Exception in thread "main" java.lang.IllegalStateException</p>
                    </body></html>
                """.trimIndent().toByteArray()
                ex.responseHeaders.add("Content-Type", "text/html; charset=utf-8")
                ex.sendResponseHeaders(200, html.size.toLong())
                ex.responseBody.use { it.write(html) }
            }
            server.start()

            val target = AuthorizedTarget(
                id = "t1",
                name = "Loopback Lab",
                targetType = "WEB_APP",
                urlOrScope = "http://127.0.0.1:$port/",
                authorizationConfirmed = true,
                allowPrivateAddresses = true
            )
            val result = engine.runDefensiveWebAssessment(
                target = target,
                assessmentId = "a1",
                selectedModules = listOf(SecurityModuleCatalog.MOD_HEADERS, SecurityModuleCatalog.MOD_ACTIVE_WEB),
                rateLimitDelayMs = 100L,
                allowLoopbackHttpForTest = true
            ) { _, _, _, _, _ -> }

            assertEquals(ModuleSupportStatus.COMPLETED, result.executionState)
            val titles = result.findings.map { it.title }
            assertTrue("Expected CORS reflection finding, got: $titles", titles.any { it.contains("Arbitrary CORS Origin Reflection with Credentials") })
            assertTrue("Expected OPTIONS TRACE finding, got: $titles", titles.any { it.contains("TRACE/TRACK") })
            assertTrue("Expected OPTIONS PUT/DELETE finding, got: $titles", titles.any { it.contains("Write HTTP Methods") })
            assertTrue("Expected CSRF form indicator, got: $titles", titles.any { it.contains("Anti-CSRF") })
            assertTrue("Expected robots.txt hint finding, got: $titles", titles.any { it.contains("robots.txt") })
            assertTrue("Expected harmless canary reflection indicator, got: $titles", titles.any { it.contains("Query Parameter Reflected") })
            assertTrue("Expected verbose error finding, got: $titles", titles.any { it.contains("Stack Trace") })
            assertTrue("Every finding must include category & detectionMethod", result.findings.all {
                it.vulnerabilityCategory.isNotBlank() && it.detectionMethod.isNotBlank()
            })
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun activeWebTesting_noFalsePositivesOnHardenedLoopbackServer() = runBlocking {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val port = server.address.port
        try {
            server.createContext("/") { ex ->
                ex.responseHeaders.add("Strict-Transport-Security", "max-age=31536000; includeSubDomains")
                ex.responseHeaders.add("Content-Security-Policy", "default-src 'self'; frame-ancestors 'none'")
                ex.responseHeaders.add("X-Content-Type-Options", "nosniff")
                ex.responseHeaders.add("Referrer-Policy", "strict-origin-when-cross-origin")
                ex.responseHeaders.add("Permissions-Policy", "camera=(), microphone=()")
                if (ex.requestMethod.equals("OPTIONS", ignoreCase = true)) {
                    ex.responseHeaders.add("Allow", "GET, HEAD, OPTIONS")
                    ex.sendResponseHeaders(204, -1)
                    return@createContext
                }
                val html = "<html><body><h1>Clean Page</h1><form method='POST'><input type='hidden' name='_csrf_token' value='ok'/></form></body></html>".toByteArray()
                ex.responseHeaders.add("Content-Type", "text/html; charset=utf-8")
                ex.sendResponseHeaders(200, html.size.toLong())
                ex.responseBody.use { it.write(html) }
            }
            server.start()

            val target = AuthorizedTarget(
                id = "t2",
                name = "Hardened Loopback",
                targetType = "WEB_APP",
                urlOrScope = "http://127.0.0.1:$port/",
                authorizationConfirmed = true,
                allowPrivateAddresses = true
            )
            val result = engine.runDefensiveWebAssessment(
                target = target,
                assessmentId = "a2",
                selectedModules = listOf(SecurityModuleCatalog.MOD_HEADERS, SecurityModuleCatalog.MOD_ACTIVE_WEB),
                rateLimitDelayMs = 100L,
                allowLoopbackHttpForTest = true
            ) { _, _, _, _, _ -> }

            assertEquals("Expected zero findings on hardened endpoint, got: ${result.findings.map { it.title }}", 0, result.findings.size)
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun networkDiscovery_discoversOpenLoopbackPortAndHandlesCancellation() = runBlocking {
        val disc = NetworkDiscoveryEngine()
        ServerSocket(0, 5, InetAddress.getByName("127.0.0.1")).use { openSock ->
            val openPort = openSock.localPort
            val closedPort = ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { it.localPort }

            val target = AuthorizedTarget(
                id = "net1",
                name = "Loopback Net",
                targetType = "NETWORK_CONFIG",
                urlOrScope = "127.0.0.1",
                authorizationConfirmed = true,
                allowPrivateAddresses = true
            )
            val res = disc.runAuthorizedDiscovery(
                scopeInput = "127.0.0.1",
                portsToCheck = listOf(openPort, closedPort),
                assessmentId = "net_a1",
                target = target,
                timeoutMs = 300,
                rateLimitMs = 5L,
                maxConcurrency = 2
            ) { _, _, _, _, _ -> }

            assertEquals(ModuleSupportStatus.COMPLETED, res.executionState)
            val host = res.discoveredHosts.firstOrNull { it.ipAddress == "127.0.0.1" }
            assertTrue("Expected loopback host to be discovered", host != null)
            assertTrue("Expected openPort $openPort detected", host!!.openServices.any { it.port == openPort })
            assertFalse("Closed port $closedPort must not be reported open", host.openServices.any { it.port == closedPort })

            // Verify blocked scope returns FAILED
            val blocked = disc.runAuthorizedDiscovery(
                scopeInput = "8.8.8.0/24",
                portsToCheck = listOf(80),
                assessmentId = "net_blocked",
                target = target
            ) { _, _, _, _, _ -> }
            assertEquals(ModuleSupportStatus.FAILED, blocked.executionState)

            // Verify cooperative cancellation works quickly
            var cancelled = false
            val job = launch {
                try {
                    disc.runAuthorizedDiscovery(
                        scopeInput = "192.168.250.0/24",
                        portsToCheck = listOf(openPort),
                        assessmentId = "net_cancel",
                        target = target,
                        timeoutMs = 200,
                        rateLimitMs = 40L,
                        maxConcurrency = 2
                    ) { _, _, _, _, _ -> }
                } catch (_: CancellationException) {
                    cancelled = true
                }
            }
            delay(80L)
            job.cancelAndJoin()
            assertTrue("Discovery coroutine must support cooperative cancellation", cancelled)
        }
    }

    @Test
    fun staticAnalyzer_detectsKnownInsecurePatterns() {
        val sample = """
            val apiKey = "abcd1234EFGH5678ijkl9012"
            val digest = MessageDigest.getInstance("MD5")
            val query = "SELECT * FROM users WHERE name = " + userInput
            val verify = false
        """.trimIndent()
        val matches = engine.analyzeSourceCodeLocally(sample, "Sample.kt")
        val cwes = matches.map { it.cweId }.toSet()
        assertTrue("Expected CWE-798 secret finding", "CWE-798" in cwes)
        assertTrue("Expected CWE-328 weak hash finding", "CWE-328" in cwes)
        assertTrue("Expected CWE-89 SQL concat finding", "CWE-89" in cwes)
        assertTrue("Expected CWE-295 TLS verification finding", "CWE-295" in cwes)
    }

    @Test
    fun staticAnalyzer_ignoresCommentsAndCleanCode() {
        val clean = """
            // val apiKey = "abcd1234EFGH5678ijkl9012"
            fun greet(name: String): String = "Hello, ${'$'}name"
        """.trimIndent()
        val matches = engine.analyzeSourceCodeLocally(clean, "Clean.kt")
        assertEquals(0, matches.size)
    }
}
