package com.example

import com.example.engine.CveFeedClient
import com.example.engine.CveFeedConfig
import com.example.engine.CveFeedStatus
import com.example.engine.ParsedDependency
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CveFeedClientTest {

    @Test
    fun parseGradleDependenciesExtractsPinnedMavenCoords() {
        val gradle = """
            dependencies {
                // implementation("com.ignored:comment:1.0.0")
                implementation("com.squareup.okhttp3:okhttp:4.12.0")
                api 'org.apache.logging.log4j:log4j-core:2.14.1'
                implementation("com.example:dynamic:+")
            }
        """.trimIndent()

        val parsed = CveFeedClient.parseManifestDependencies(gradle, "app/build.gradle.kts")
        assertEquals(2, parsed.size)
        assertEquals("Maven", parsed[0].ecosystem)
        assertEquals("com.squareup.okhttp3:okhttp", parsed[0].name)
        assertEquals("4.12.0", parsed[0].version)
        assertEquals("org.apache.logging.log4j:log4j-core", parsed[1].name)
        assertEquals("2.14.1", parsed[1].version)
    }

    @Test
    fun parsePackageJsonExtractsPinnedNpmDepsAndSkipsWildcards() {
        val pkgJson = """
            {
              "name": "demo-app",
              "version": "1.0.0",
              "dependencies": {
                "lodash": "^4.17.20",
                "express": "4.18.2",
                "unsafe-lib": "latest"
              },
              "devDependencies": {
                "@babel/core": "~7.22.0"
              }
            }
        """.trimIndent()

        val parsed = CveFeedClient.parseManifestDependencies(pkgJson, "package.json")
        assertEquals(3, parsed.size)
        assertTrue(parsed.any { it.ecosystem == "npm" && it.name == "lodash" && it.version == "4.17.20" })
        assertTrue(parsed.any { it.ecosystem == "npm" && it.name == "express" && it.version == "4.18.2" })
        assertTrue(parsed.any { it.ecosystem == "npm" && it.name == "@babel/core" && it.version == "7.22.0" })
    }

    @Test
    fun parseRequirementsTxtExtractsPinnedPyPiPackages() {
        val reqs = """
            # Python dependencies
            jinja2==3.1.2
            requests==2.31.0 # http client
            --index-url https://pypi.org/simple
            flask>=2.0
        """.trimIndent()

        val parsed = CveFeedClient.parseManifestDependencies(reqs, "requirements.txt")
        assertEquals(2, parsed.size)
        assertEquals("PyPI", parsed[0].ecosystem)
        assertEquals("jinja2", parsed[0].name)
        assertEquals("3.1.2", parsed[0].version)
        assertEquals("requests", parsed[1].name)
        assertEquals("2.31.0", parsed[1].version)
    }

    @Test
    fun parseOsvResponseExtractsAliasSeverityAndHttpsReference() {
        val json = """
            {
              "vulns": [
                {
                  "id": "GHSA-jfh8-c2jp-5v3q",
                  "aliases": ["CVE-2021-44228"],
                  "summary": "Remote code execution in Log4j2",
                  "database_specific": { "severity": "CRITICAL" },
                  "references": [
                    { "url": "javascript:alert(1)" },
                    { "url": "https://nvd.nist.gov/vuln/detail/CVE-2021-44228" }
                  ]
                }
              ]
            }
        """.trimIndent()
        val pkg = ParsedDependency("Maven", "org.apache.logging.log4j:log4j-core", "2.14.1", 1)
        val matches = CveFeedClient.parseOsvResponse(json, pkg)
        assertEquals(1, matches.size)
        assertEquals("OSV.dev", matches[0].source)
        assertEquals("GHSA-jfh8-c2jp-5v3q", matches[0].advisoryId)
        assertEquals("CVE-2021-44228", matches[0].cveAlias)
        assertEquals("CRITICAL", matches[0].severity)
        assertEquals("https://nvd.nist.gov/vuln/detail/CVE-2021-44228", matches[0].referenceUrl)
    }

    @Test
    fun parseNvdResponseExtractsCvssAndDescription() {
        val json = """
            {
              "vulnerabilities": [
                {
                  "cve": {
                    "id": "CVE-2023-12345",
                    "descriptions": [
                      { "lang": "en", "value": "Sample advisory description for parser verification." }
                    ],
                    "metrics": {
                      "cvssMetricV31": [
                        {
                          "cvssData": {
                            "baseSeverity": "HIGH",
                            "baseScore": 7.5
                          }
                        }
                      ]
                    },
                    "references": [
                      { "url": "https://nvd.nist.gov/vuln/detail/CVE-2023-12345" }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()

        val matches = CveFeedClient.parseNvdResponse(json, "openssl (Maven)")
        assertEquals(1, matches.size)
        assertEquals("NVD NIST", matches[0].source)
        assertEquals("CVE-2023-12345", matches[0].advisoryId)
        assertEquals("HIGH (7.5)", matches[0].severity)
        assertTrue(matches[0].summary.contains("Sample advisory"))
    }

    @Test
    fun allowedFeedUrlAllowlistBlocksHttpAndForeignHosts() {
        assertTrue(CveFeedClient.isAllowedFeedUrl("https://api.osv.dev/v1/query"))
        assertTrue(CveFeedClient.isAllowedFeedUrl("https://services.nvd.nist.gov/rest/json/cves/2.0?resultsPerPage=1"))

        assertFalse(CveFeedClient.isAllowedFeedUrl("http://api.osv.dev/v1/query"))
        assertFalse(CveFeedClient.isAllowedFeedUrl("https://evil.example.com/v1/query"))
        assertFalse(CveFeedClient.isAllowedFeedUrl("https://127.0.0.1/rest/json/cves/2.0"))
        assertFalse(CveFeedClient.isAllowedFeedUrl("https://169.254.169.254/latest/meta-data"))
    }

    @Test
    fun safeReferenceRejectsNonHttpsSchemes() {
        assertTrue(CveFeedClient.isSafeHttpsReference("https://osv.dev/vulnerability/GHSA-1234"))
        assertFalse(CveFeedClient.isSafeHttpsReference("http://example.com"))
        assertFalse(CveFeedClient.isSafeHttpsReference("javascript:alert(1)"))
    }

    @Test
    fun cveFeedConfigConnectedStateRequiresEnabledFeedAndConnectedStatus() {
        assertFalse(CveFeedConfig(osvEnabled = false, nvdEnabled = false, lastStatus = CveFeedStatus.CONNECTED).isConnected)
        assertFalse(CveFeedConfig(osvEnabled = true, lastStatus = CveFeedStatus.ERROR).isConnected)
        assertTrue(CveFeedConfig(osvEnabled = true, lastStatus = CveFeedStatus.CONNECTED).isConnected)
        assertEquals("OSV.dev + NVD NIST", CveFeedConfig(osvEnabled = true, nvdEnabled = true).activeProviderLabel())
    }
}
