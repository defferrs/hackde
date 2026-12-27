package com.example

import com.example.engine.SecurityTestingEngine
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StaticAnalysisRulesTest {

    private val engine = SecurityTestingEngine()

    @Test
    fun detectsRceCommandExecutionPatternsAcrossLanguages() {
        val sample = """
            val p1 = Runtime.getRuntime().exec(cmd)
            val pb = ProcessBuilder("sh", "-c", userCmd)
            subprocess.run(cmd, shell=True)
            os.system(command)
            ${'$'}out = shell_exec(${'$'}userInput);
            exec("ping " . ${'$'}host);
        """.trimIndent()

        val matches = engine.analyzeSourceCodeLocally(sample, "mixed.txt")
        assertTrue(matches.any { it.cweId == "CWE-78" && it.matchedSnippet.contains("Runtime.getRuntime().exec") })
        assertTrue(matches.any { it.cweId == "CWE-78" && it.matchedSnippet.contains("ProcessBuilder") })
        assertTrue(matches.any { it.cweId == "CWE-78" && it.matchedSnippet.contains("subprocess.run") })
        assertTrue(matches.any { it.cweId == "CWE-78" && it.matchedSnippet.contains("os.system") })
        assertTrue(matches.any { it.cweId == "CWE-78" && it.matchedSnippet.contains("shell_exec") })
        assertTrue(matches.any { it.cweId == "CWE-78" && it.matchedSnippet.contains("exec(") })
    }

    @Test
    fun avoidsFalsePositiveOnSafeSubprocessAndRegexExec() {
        val safeSample = """
            subprocess.run(["ls", "-la"], shell=False)
            val match = regex.exec(text)
            yaml.load(stream, Loader=yaml.SafeLoader)
        """.trimIndent()

        val matches = engine.analyzeSourceCodeLocally(safeSample, "safe.py")
        assertFalse(matches.any { it.cweId == "CWE-78" })
        assertFalse(matches.any { it.cweId == "CWE-502" })
    }

    @Test
    fun detectsUnsafeDeserializationVectors() {
        val sample = """
            val data = pickle.loads(payload)
            ${'$'}obj = unserialize(${'$'}cookie);
        """.trimIndent()

        val matches = engine.analyzeSourceCodeLocally(sample, "deser.txt")
        assertTrue(matches.count { it.cweId == "CWE-502" } >= 2)
    }

    @Test
    fun detectsSsrfOutboundRequestsFromDynamicInput() {
        val sample = """
            await fetch(req.query.targetUrl)
            requests.get(request.args["url"])
            val url = URL(params.callback)
            curl_setopt(${'$'}ch, CURLOPT_URL, ${'$'}inputUrl);
        """.trimIndent()

        val matches = engine.analyzeSourceCodeLocally(sample, "ssrf.txt")
        assertTrue(matches.any { it.cweId == "CWE-918" && it.matchedSnippet.contains("fetch(") })
        assertTrue(matches.any { it.cweId == "CWE-918" && it.matchedSnippet.contains("requests.get(") })
        assertTrue(matches.any { it.cweId == "CWE-918" && it.matchedSnippet.contains("URL(") })
        assertTrue(matches.any { it.cweId == "CWE-918" && it.matchedSnippet.contains("CURLOPT_URL") })
    }

    @Test
    fun detectsOrmRawQueriesForSqli() {
        val sample = """
            db.rawQuery("SELECT * FROM users WHERE name = " + name, null)
            prisma.${'$'}queryRawUnsafe(query)
            User.objects.raw(sql)
            DB::raw(${'$'}clause)
            cursor.execute(f"SELECT * FROM items WHERE id={item_id}")
        """.trimIndent()

        val matches = engine.analyzeSourceCodeLocally(sample, "sqli.txt")
        assertTrue(matches.count { it.cweId == "CWE-89" } >= 5)
    }

    @Test
    fun detectsUnescapedRenderingPatternsForXss() {
        val sample = """
            <div v-html="userBio"></div>
            this.sanitizer.bypassSecurityTrustHtml(raw)
            return mark_safe(html)
            {!! ${'$'}userHtml !!}
            echo ${'$'}_GET['q'];
            res.send("<h1>" + req.query.name + "</h1>")
        """.trimIndent()

        val matches = engine.analyzeSourceCodeLocally(sample, "xss.txt")
        assertTrue(matches.count { it.cweId == "CWE-79" } >= 6)
    }
}
