package com.example

import com.example.lab.data.LabScenarioCatalog
import com.example.lab.engine.LabSandboxEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LabSandboxEngineTest {

    @Test
    fun allScenariosHaveMappedLabTargetsAndResponses() {
        assertEquals(LabScenarioCatalog.scenarios.size, LabSandboxEngine.targets.size)
        LabScenarioCatalog.scenarios.forEach { scenario ->
            val target = LabSandboxEngine.targetForScenario(scenario.id)
            assertEquals(scenario.id, target.scenarioId)
            assertTrue(target.url.startsWith("lab://"))
            val vulnResp = LabSandboxEngine.simulateRequest(scenario.id, target.defaultInput, target.defaultSecondary, false)
            val patchResp = LabSandboxEngine.simulateRequest(scenario.id, target.defaultInput, target.defaultSecondary, true)
            assertTrue(vulnResp.preview.isNotBlank())
            assertTrue(patchResp.headers.isNotBlank())
        }
    }

    @Test
    fun campusLibraryResolvesAndSeparatesVulnerableFromPatched() {
        val target = LabSandboxEngine.resolveLabUrl("lab://campus-library.local")
        assertNotNull(target)
        assertEquals("scn_sqli", target?.scenarioId)

        val vuln = LabSandboxEngine.simulateRequest("scn_sqli", "alice'demo", isPatched = false)
        assertEquals(500, vuln.statusCode)
        assertTrue(vuln.preview.contains("SQLSTATE"))

        val patched = LabSandboxEngine.simulateRequest("scn_sqli", "alice'demo", isPatched = true)
        assertEquals(401, patched.statusCode)
        assertTrue(patched.serverLog.contains("Prepared statement"))
    }

    @Test
    fun externalUrlsAreRejectedInSandbox() {
        assertFalse(LabSandboxEngine.isAllowedLabUrl("https://example.com"))
        assertNull(LabSandboxEngine.resolveLabUrl("https://example.com"))

        val cmdResult = LabSandboxEngine.executeCommand("open https://example.com", "scn_sqli", false, isEnglish = true)
        assertNotNull(cmdResult.entry)
        assertTrue(cmdResult.entry!!.isError)
        assertTrue(cmdResult.entry!!.output.contains("Blocked"))
    }

    @Test
    fun terminalCommandsNavigateTogglePatchAndClear() {
        val ls = LabSandboxEngine.executeCommand("ls", "scn_sqli", false, isEnglish = true)
        assertTrue(ls.entry!!.output.contains("lab://campus-library.local"))

        val openForum = LabSandboxEngine.executeCommand("open lab://forum.local/search", "scn_sqli", false, isEnglish = true)
        assertEquals("scn_xss", openForum.nextScenarioId)

        val patch = LabSandboxEngine.executeCommand("patch", "scn_sqli", false, isEnglish = true)
        assertTrue(patch.togglePatched)

        val clear = LabSandboxEngine.executeCommand("clear", "scn_sqli", false, isEnglish = true)
        assertTrue(clear.clearHistory)

        val unknown = LabSandboxEngine.executeCommand("rm -rf /", "scn_sqli", false, isEnglish = true)
        assertTrue(unknown.entry!!.isError)
    }
}
