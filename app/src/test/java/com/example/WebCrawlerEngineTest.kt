package com.example

import com.example.data.model.AuthorizedTarget
import com.example.engine.WebCrawlerEngine
import okhttp3.Headers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WebCrawlerEngineTest {

    @Test
    fun extractSameOriginLinksFiltersExternalStaticExcludedAndUnsafeSchemes() {
        val html = """
            <html>
              <body>
                <a href="/about">About</a>
                <a href="/docs/guide#section2">Guide</a>
                <a href="https://example.com/contact?ref=nav">Contact</a>
                <a href="https://external.example.org/out">External</a>
                <a href="https://example.com:8443/other-port">Other Port</a>
                <a href="/static/logo.png">Image</a>
                <a href="/assets/app.js">Script</a>
                <a href="/admin/secret">Excluded Admin</a>
                <a href="javascript:alert(1)">JS</a>
                <a href="mailto:test@example.com">Mail</a>
                <a href="https://user:pass@example.com/cred">Creds</a>
                <form method="post" action="/login"></form>
              </body>
            </html>
        """.trimIndent()

        val links = WebCrawlerEngine.extractSameOriginLinks(
            html = html,
            baseUrl = "https://example.com/",
            excludedPathsCsv = "/admin"
        )

        assertEquals(
            listOf(
                "https://example.com/about",
                "https://example.com/docs/guide",
                "https://example.com/contact?ref=nav",
                "https://example.com/login"
            ),
            links
        )
    }

    @Test
    fun crawlerLimitsAreSetToMax20UrlsAndDepth2() {
        assertEquals(20, WebCrawlerEngine.MAX_URLS)
        assertEquals(2, WebCrawlerEngine.MAX_DEPTH)
    }

    @Test
    fun analyzePageResponseFlagsMissingHeadersWeakCookieBannerAndPostForm() {
        val target = AuthorizedTarget(
            id = "t_crawl",
            name = "Demo Web",
            urlOrScope = "https://example.com",
            authorizationConfirmed = true
        )
        val headers = Headers.Builder()
            .add("Content-Type", "text/html; charset=utf-8")
            .add("Server", "Apache/2.4.52")
            .add("Set-Cookie", "sid=abc123; Path=/")
            .add("Access-Control-Allow-Origin", "*")
            .build()
        val body = """
            <html>
              <body>
                <img src="http://cdn.example.com/pic.png" />
                <form method="POST" action="/profile"><input name="bio" /></form>
              </body>
            </html>
        """.trimIndent()

        val findings = WebCrawlerEngine.analyzePageResponse(
            target = target,
            assessmentId = "a_1",
            url = "https://example.com/profile",
            headers = headers,
            body = body,
            isHttps = true
        )

        assertTrue(findings.all { it.targetId == "t_crawl" })
        assertTrue(findings.all { it.affectedComponent == "https://example.com/profile" })
        assertTrue(findings.any { it.title.contains("HSTS") })
        assertTrue(findings.any { it.title.contains("CSP") })
        assertTrue(findings.any { it.title.contains("Cookie 'sid'") })
        assertTrue(findings.any { it.title.contains("Version Banner Exposed") })
        assertTrue(findings.any { it.title.contains("Wildcard CORS") })
        assertTrue(findings.any { it.title.contains("Anti-CSRF") })
        assertTrue(findings.any { it.title.contains("Mixed Content") })
    }

    @Test
    fun staticExtensionAndExcludedPathHelpersWorkCorrectly() {
        assertTrue(WebCrawlerEngine.hasStaticExtension("/images/photo.WEBP"))
        assertTrue(WebCrawlerEngine.hasStaticExtension("/bundle.js"))
        assertFalse(WebCrawlerEngine.hasStaticExtension("/api/users"))
        assertTrue(WebCrawlerEngine.isExcludedPath("/logout/confirm", "/admin, /logout"))
        assertFalse(WebCrawlerEngine.isExcludedPath("/dashboard", "/admin, /logout"))
    }
}
