package com.example

import com.example.engine.ScopeValidationResult
import com.example.engine.ScopeValidator
import com.example.engine.SecurityTestingEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress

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
