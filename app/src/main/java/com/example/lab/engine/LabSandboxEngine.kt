package com.example.lab.engine

import com.example.lab.data.LabScenarioCatalog

enum class LabSandboxTab { BROWSER, TERMINAL }

data class LabSandboxTarget(
    val scenarioId: String,
    val url: String,
    val method: String,
    val inputLabelId: String,
    val inputLabelEn: String,
    val defaultInput: String,
    val secondaryLabelId: String? = null,
    val secondaryLabelEn: String? = null,
    val defaultSecondary: String = "",
    val quickInputs: List<String> = emptyList()
)

data class LabSandboxResponse(
    val url: String,
    val requestLine: String,
    val statusCode: Int,
    val statusText: String,
    val headers: String,
    val preview: String,
    val serverLog: String,
    val traceSnippet: String,
    val securityNoteId: String,
    val securityNoteEn: String,
    val isPatched: Boolean
)

data class LabTerminalEntry(
    val command: String,
    val output: String,
    val isError: Boolean = false
)

data class LabSandboxCommandResult(
    val entry: LabTerminalEntry?,
    val nextScenarioId: String? = null,
    val togglePatched: Boolean = false,
    val clearHistory: Boolean = false
)

/**
 * 100% offline, deterministic, synthetic laboratory simulator.
 * Zero real network requests, zero WebView/JS execution, zero exploit payloads.
 */
object LabSandboxEngine {
    val targets: List<LabSandboxTarget> = listOf(
        LabSandboxTarget(
            scenarioId = "scn_sqli",
            url = "lab://campus-library.local",
            method = "POST",
            inputLabelId = "Email pengguna (sintetis)",
            inputLabelEn = "User email (synthetic)",
            defaultInput = "alice'demo",
            secondaryLabelId = "Kata sandi (dummy)",
            secondaryLabelEn = "Password (dummy)",
            defaultSecondary = "demo-pass-123",
            quickInputs = listOf("alice@campus.local", "alice'demo", "O'Brien")
        ),
        LabSandboxTarget(
            scenarioId = "scn_xss",
            url = "lab://forum.local/search",
            method = "GET",
            inputLabelId = "Kata kunci pencarian (q)",
            inputLabelEn = "Search query (q)",
            defaultInput = "<b>escanary</b>",
            quickInputs = listOf("security tips", "<b>escanary</b>", "<tag>test</tag>")
        ),
        LabSandboxTarget(
            scenarioId = "scn_csrf",
            url = "lab://profile.local/settings",
            method = "POST",
            inputLabelId = "Email baru (sintetis)",
            inputLabelEn = "New email (synthetic)",
            defaultInput = "student@campus.local",
            secondaryLabelId = "Origin pengirim simulasi",
            secondaryLabelEn = "Simulated Origin header",
            defaultSecondary = "lab://third-party.local",
            quickInputs = listOf("student@campus.local", "new.mail@campus.local")
        ),
        LabSandboxTarget(
            scenarioId = "scn_idor",
            url = "lab://shop.local/api/invoices",
            method = "GET",
            inputLabelId = "ID invoice (milik Anda: 1001)",
            inputLabelEn = "Invoice ID (yours: 1001)",
            defaultInput = "1002",
            quickInputs = listOf("1001", "1002", "1003")
        ),
        LabSandboxTarget(
            scenarioId = "scn_auth_weak",
            url = "lab://auth.local/reset",
            method = "POST",
            inputLabelId = "Akun uji (sintetis)",
            inputLabelEn = "Test account (synthetic)",
            defaultInput = "learner@lab.local",
            secondaryLabelId = "Percobaan kode (1-5)",
            secondaryLabelEn = "Attempt count (1-5)",
            defaultSecondary = "4",
            quickInputs = listOf("learner@lab.local", "demo.user@lab.local")
        ),
        LabSandboxTarget(
            scenarioId = "scn_authz",
            url = "lab://app.local/api/profile",
            method = "PATCH",
            inputLabelId = "displayName",
            inputLabelEn = "displayName",
            defaultInput = "Budi Santoso",
            secondaryLabelId = "Atribut tambahan (role)",
            secondaryLabelEn = "Extra field (role)",
            defaultSecondary = "admin",
            quickInputs = listOf("Budi Santoso", "Siti Rahma")
        ),
        LabSandboxTarget(
            scenarioId = "scn_misconfig",
            url = "lab://portal.local",
            method = "GET",
            inputLabelId = "Path endpoint",
            inputLabelEn = "Endpoint path",
            defaultInput = "/",
            quickInputs = listOf("/", "/status", "/login")
        ),
        LabSandboxTarget(
            scenarioId = "scn_api_insecure",
            url = "lab://api.local/v1/member",
            method = "GET",
            inputLabelId = "Header Authorization (opsional)",
            inputLabelEn = "Authorization header (optional)",
            defaultInput = "",
            quickInputs = listOf("", "Bearer lab-demo-token")
        ),
        LabSandboxTarget(
            scenarioId = "scn_info_exposure",
            url = "lab://app.local/robots.txt",
            method = "GET",
            inputLabelId = "Path simulasi",
            inputLabelEn = "Simulated path",
            defaultInput = "/robots.txt",
            quickInputs = listOf("/robots.txt", "/error-demo")
        ),
        LabSandboxTarget(
            scenarioId = "scn_insecure_code",
            url = "lab://repo/AuthConfig.kt",
            method = "INSPECT",
            inputLabelId = "Bagian kode yang ditinjau",
            inputLabelEn = "Code section to inspect",
            defaultInput = "hashPassword",
            quickInputs = listOf("hashPassword", "apiKey")
        ),
        LabSandboxTarget(
            scenarioId = "scn_clean_control",
            url = "lab://hardened.local/api/v2/profile",
            method = "GET",
            inputLabelId = "Skenario uji kontrol",
            inputLabelEn = "Control test input",
            defaultInput = "O'Brien",
            quickInputs = listOf("O'Brien", "<b>hello</b>", "1002")
        )
    )

    fun targetForScenario(scenarioId: String): LabSandboxTarget =
        targets.firstOrNull { it.scenarioId == scenarioId } ?: targets.first()

    fun resolveLabUrl(rawUrl: String): LabSandboxTarget? {
        val cleaned = rawUrl.trim().lowercase()
        if (!cleaned.startsWith("lab://")) return null
        val normalized = cleaned.removeSuffix("/")
        return targets.firstOrNull {
            val base = it.url.lowercase().removeSuffix("/")
            normalized == base || normalized.startsWith("$base/") || normalized.startsWith("$base?")
        } ?: targets.firstOrNull {
            val host = it.url.lowercase().removePrefix("lab://").substringBefore("/")
            normalized.removePrefix("lab://").substringBefore("/") == host
        }
    }

    fun isAllowedLabUrl(rawUrl: String): Boolean =
        rawUrl.trim().lowercase().startsWith("lab://")

    private fun escapePreviewText(raw: String): String =
        raw.replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    fun simulateRequest(
        scenarioId: String,
        inputPrimary: String,
        inputSecondary: String = "",
        isPatched: Boolean = false
    ): LabSandboxResponse {
        val target = targetForScenario(scenarioId)
        val input = inputPrimary.trim()
        val secondary = inputSecondary.trim()
        val scenario = LabScenarioCatalog.scenarios.firstOrNull { it.id == target.scenarioId }

        return when (target.scenarioId) {
            "scn_sqli" -> {
                val hasApostrophe = input.contains("'")
                val queryPreview = if (isPatched) {
                    "SELECT id, name FROM accounts WHERE email = ?\n-- bound param[0] = \"$input\""
                } else {
                    "SELECT id, name FROM accounts WHERE email = '$input'"
                }
                if (!isPatched && hasApostrophe) {
                    LabSandboxResponse(
                        url = target.url,
                        requestLine = "POST /api/v1/login HTTP/1.1\nBody: {\"email\": \"$input\"}",
                        statusCode = 500,
                        statusText = "Internal Server Error",
                        headers = "HTTP/1.1 500 Internal Server Error\nContent-Type: application/json\nServer: LabMock/1.0\nX-Lab-Mode: VULNERABLE",
                        preview = "{\n  \"error\": \"Database query failed\",\n  \"detail\": \"SQLSTATE[42000]: Syntax error near '$input'\"\n}",
                        serverLog = "[LAB-DB] Executing raw query:\n$queryPreview\n[LAB-DB ERROR] Unterminated string literal near '${input.substringAfter("'")}' at line 1",
                        traceSnippet = scenario?.sourceCodeSnippet.orEmpty(),
                        securityNoteId = "Karakter apostrof merusak struktur query karena input disambung langsung dengan operator '+'. Coba aktifkan mode Diperbaiki (Patch) untuk membandingkan.",
                        securityNoteEn = "An apostrophe broke SQL syntax because input was concatenated directly with '+'. Toggle Patched mode to compare parameterized binding.",
                        isPatched = false
                    )
                } else if (isPatched) {
                    LabSandboxResponse(
                        url = target.url,
                        requestLine = "POST /api/v1/login HTTP/1.1\nBody: {\"email\": \"$input\"}",
                        statusCode = if (input == "alice@campus.local") 200 else 401,
                        statusText = if (input == "alice@campus.local") "OK" else "Unauthorized",
                        headers = "HTTP/1.1 ${if (input == "alice@campus.local") "200 OK" else "401 Unauthorized"}\nContent-Type: application/json\nCache-Control: no-store\nX-Lab-Mode: PATCHED",
                        preview = if (input == "alice@campus.local") {
                            "{\n  \"status\": \"authenticated\",\n  \"user\": \"alice (synthetic)\"\n}"
                        } else {
                            "{\n  \"error\": \"Invalid email or password\"\n}"
                        },
                        serverLog = "[LAB-DB] Prepared statement safely executed:\n$queryPreview\n[LAB-DB] Apostrophe treated strictly as literal data. Zero syntax error.",
                        traceSnippet = scenario?.fixedCodeSnippet.orEmpty(),
                        securityNoteId = "Query terparameterisasi memisahkan sintaks SQL dari data input sehingga input seperti O'Brien atau alice'demo tidak pernah memicu error sintaks.",
                        securityNoteEn = "Parameterized binding separates SQL syntax from data so inputs like O'Brien or alice'demo never trigger syntax errors.",
                        isPatched = true
                    )
                } else {
                    LabSandboxResponse(
                        url = target.url,
                        requestLine = "POST /api/v1/login HTTP/1.1\nBody: {\"email\": \"$input\"}",
                        statusCode = if (input == "alice@campus.local") 200 else 401,
                        statusText = if (input == "alice@campus.local") "OK" else "Unauthorized",
                        headers = "HTTP/1.1 ${if (input == "alice@campus.local") "200 OK" else "401 Unauthorized"}\nContent-Type: application/json\nX-Lab-Mode: VULNERABLE",
                        preview = "{\n  \"message\": \"${if (input == "alice@campus.local") "Login sukses (simulasi)" else "Akun tidak ditemukan"}\"\n}",
                        serverLog = "[LAB-DB] Executing raw query:\n$queryPreview",
                        traceSnippet = scenario?.sourceCodeSnippet.orEmpty(),
                        securityNoteId = "Coba masukkan karakter apostrof tunggal (mis. alice'demo atau O'Brien) untuk melihat bagaimana query mentah bereaksi di sandbox.",
                        securityNoteEn = "Try entering a single apostrophe (e.g., alice'demo or O'Brien) to observe how the raw query reacts in the sandbox.",
                        isPatched = false
                    )
                }
            }

            "scn_xss" -> {
                val hasAngle = input.contains("<") || input.contains(">")
                val encoded = escapePreviewText(input)
                LabSandboxResponse(
                    url = "${target.url}?q=$input",
                    requestLine = "GET /search?q=$input HTTP/1.1",
                    statusCode = 200,
                    statusText = "OK",
                    headers = buildString {
                        appendLine("HTTP/1.1 200 OK")
                        appendLine("Content-Type: text/html; charset=utf-8")
                        if (isPatched) appendLine("Content-Security-Policy: default-src 'self'")
                        append("X-Lab-Mode: ${if (isPatched) "PATCHED" else "VULNERABLE"}")
                    },
                    preview = if (!isPatched && hasAngle) {
                        "[SIMULATED DOM WARNING — No JS executed]\nUnescaped HTML sink received: $input\nBrowser would interpret markup tags directly via innerHTML!"
                    } else {
                        "Search results for: $encoded\n(Rendered safely as plain text via textContent)"
                    },
                    serverLog = "[LAB-WEB] GET /search?q=$input\n[RENDER] Sink=${if (isPatched) "textContent (escaped)" else "innerHTML (raw)"} | AngleBrackets=$hasAngle",
                    traceSnippet = if (isPatched) scenario?.fixedCodeSnippet.orEmpty() else scenario?.sourceCodeSnippet.orEmpty(),
                    securityNoteId = if (isPatched) "Output encoding dan CSP mencegah tag HTML ditafsirkan sebagai markup aktif." else "Refleksi mentah ke innerHTML memungkinkan tag HTML masuk ke DOM tanpa encoding.",
                    securityNoteEn = if (isPatched) "Output encoding and CSP prevent HTML tags from being interpreted as active markup." else "Raw reflection into innerHTML lets HTML tags enter the DOM unescaped.",
                    isPatched = isPatched
                )
            }

            "scn_csrf" -> {
                val origin = secondary.ifBlank { "lab://third-party.local" }
                val crossOrigin = !origin.startsWith("lab://profile.local")
                val blocked = isPatched && crossOrigin
                LabSandboxResponse(
                    url = target.url,
                    requestLine = "POST /profile/email HTTP/1.1\nOrigin: $origin\nBody: {\"email\": \"$input\"}",
                    statusCode = if (blocked) 403 else 200,
                    statusText = if (blocked) "Forbidden" else "OK",
                    headers = if (isPatched) {
                        "HTTP/1.1 ${if (blocked) "403 Forbidden" else "200 OK"}\nSet-Cookie: session=demo; HttpOnly; Secure; SameSite=Strict\nX-CSRF-Check: REQUIRED"
                    } else {
                        "HTTP/1.1 200 OK\nSet-Cookie: session=demo\n(Missing SameSite, Secure, HttpOnly & CSRF token)"
                    },
                    preview = if (blocked) {
                        "{\"error\": \"Invalid or missing CSRF token (cross-origin request blocked)\"}"
                    } else {
                        "{\"status\": \"updated\", \"email\": \"$input\", \"warning\": \"${if (!isPatched && crossOrigin) "Accepted from untrusted origin!" else "Same-origin verified"}\"}"
                    },
                    serverLog = "[LAB-CSRF] Origin=$origin | CrossOrigin=$crossOrigin | TokenVerified=$isPatched",
                    traceSnippet = if (isPatched) scenario?.fixedCodeSnippet.orEmpty() else scenario?.sourceCodeSnippet.orEmpty(),
                    securityNoteId = if (isPatched) "SameSite=Strict dan token anti-CSRF menolak permintaan lintas origin." else "Permintaan lintas origin tetap diterima karena cookie sesi tanpa SameSite dan tanpa token CSRF.",
                    securityNoteEn = if (isPatched) "SameSite=Strict and anti-CSRF tokens reject cross-origin requests." else "Cross-origin requests succeeded because session cookies lack SameSite and CSRF checks.",
                    isPatched = isPatched
                )
            }

            "scn_idor" -> {
                val isOtherUser = input != "1001"
                val blocked = isPatched && isOtherUser
                LabSandboxResponse(
                    url = "${target.url}/$input",
                    requestLine = "GET /api/invoices/$input HTTP/1.1\nAuth-User: user_1001",
                    statusCode = if (blocked) 403 else 200,
                    statusText = if (blocked) "Forbidden" else "OK",
                    headers = "HTTP/1.1 ${if (blocked) "403 Forbidden" else "200 OK"}\nContent-Type: application/json\nX-Lab-Mode: ${if (isPatched) "PATCHED" else "VULNERABLE"}",
                    preview = when {
                        blocked -> "{\"error\": \"Forbidden: invoice $input does not belong to user_1001\"}"
                        isOtherUser -> "{\"invoiceId\": \"$input\", \"owner\": \"user_2042 (OTHER ACCOUNT)\", \"total\": \"IDR 450.000\"}"
                        else -> "{\"invoiceId\": \"1001\", \"owner\": \"user_1001 (YOU)\", \"total\": \"IDR 120.000\"}"
                    },
                    serverLog = "[LAB-IDOR] Requested=$input | Authenticated=user_1001 | OwnerCheck=$isPatched",
                    traceSnippet = if (isPatched) scenario?.fixedCodeSnippet.orEmpty() else scenario?.sourceCodeSnippet.orEmpty(),
                    securityNoteId = if (blocked) "Pemeriksaan kepemilikan di server menolak akses ke invoice milik akun lain." else if (isOtherUser) "Data invoice milik pengguna lain ikut terbuka karena server tidak memverifikasi pemilik resource." else "Coba ubah ID invoice menjadi 1002 untuk melihat dampak ketiadaan pemeriksaan kepemilikan.",
                    securityNoteEn = if (blocked) "Server-side ownership checks deny access to another account's invoice." else if (isOtherUser) "Another user's invoice was exposed because ownership was not verified." else "Try changing invoice ID to 1002 to observe missing ownership verification.",
                    isPatched = isPatched
                )
            }

            "scn_auth_weak" -> {
                val attempts = secondary.toIntOrNull() ?: 4
                val locked = isPatched && attempts >= 3
                LabSandboxResponse(
                    url = target.url,
                    requestLine = "POST /api/auth/reset HTTP/1.1\nBody: {\"email\": \"$input\", \"attempt\": $attempts}",
                    statusCode = if (locked) 429 else 200,
                    statusText = if (locked) "Too Many Requests" else "OK",
                    headers = "HTTP/1.1 ${if (locked) "429 Too Many Requests" else "200 OK"}\n${if (isPatched) "Retry-After: 900" else "X-RateLimit: none"}",
                    preview = if (locked) {
                        "{\"error\": \"Rate limit active after 3 attempts; high-entropy token required.\"}"
                    } else if (isPatched) {
                        "{\"message\": \"256-bit CSPRNG reset link queued (15m expiry)\"}"
                    } else {
                        "{\"message\": \"4-digit numeric reset code issued (no rate limit, no expiry)\"}"
                    },
                    serverLog = "[LAB-AUTH] account=$input attempts=$attempts entropy=${if (isPatched) "256-bit" else "4-digit"} lockout=$locked",
                    traceSnippet = if (isPatched) scenario?.fixedCodeSnippet.orEmpty() else scenario?.sourceCodeSnippet.orEmpty(),
                    securityNoteId = if (isPatched) "Token acak berentropi tinggi + rate limiting mencegah tebak kode reset." else "Kode reset 4 digit tanpa batas percobaan rentan terhadap brute-force.",
                    securityNoteEn = if (isPatched) "High-entropy tokens and rate limits stop reset-code guessing." else "4-digit codes without rate limits are vulnerable to brute-force guessing.",
                    isPatched = isPatched
                )
            }

            "scn_authz" -> {
                val roleAttempt = secondary.ifBlank { "user" }
                val effectiveRole = if (isPatched) "user" else roleAttempt
                LabSandboxResponse(
                    url = target.url,
                    requestLine = "PATCH /api/profile HTTP/1.1\nBody: {\"displayName\": \"$input\", \"role\": \"$roleAttempt\"}",
                    statusCode = 200,
                    statusText = "OK",
                    headers = "HTTP/1.1 200 OK\nContent-Type: application/json\nX-Lab-Mode: ${if (isPatched) "PATCHED" else "VULNERABLE"}",
                    preview = "{\n  \"displayName\": \"$input\",\n  \"role\": \"$effectiveRole\"\n}",
                    serverLog = "[LAB-AUTHZ] Incoming role='$roleAttempt' | AllowlistActive=$isPatched | SavedRole='$effectiveRole'",
                    traceSnippet = if (isPatched) scenario?.fixedCodeSnippet.orEmpty() else scenario?.sourceCodeSnippet.orEmpty(),
                    securityNoteId = if (isPatched) "Allowlist DTO mengabaikan field 'role' sehingga hak akses tidak dapat dinaikkan sendiri." else "Mass-assignment langsung menyimpan field 'role' dari body permintaan pengguna.",
                    securityNoteEn = if (isPatched) "A DTO allowlist ignores 'role' so users cannot self-elevate privileges." else "Mass assignment persists the user-supplied 'role' field directly.",
                    isPatched = isPatched
                )
            }

            "scn_misconfig" -> {
                val path = input.ifBlank { "/" }
                LabSandboxResponse(
                    url = "lab://portal.local$path",
                    requestLine = "GET $path HTTP/1.1",
                    statusCode = 200,
                    statusText = "OK",
                    headers = if (isPatched) {
                        "HTTP/1.1 200 OK\nStrict-Transport-Security: max-age=31536000; includeSubDomains\nContent-Security-Policy: default-src 'self'\nX-Frame-Options: DENY\nX-Content-Type-Options: nosniff\nReferrer-Policy: strict-origin-when-cross-origin"
                    } else {
                        "HTTP/1.1 200 OK\nServer: Apache/2.4.49 (Unix)\nX-Powered-By: PHP/7.4.3\nAccess-Control-Allow-Origin: *"
                    },
                    preview = if (isPatched) "Portal response hardened with security headers." else "Portal loaded — inspect Headers tab to spot missing protections and version banners.",
                    serverLog = "[LAB-CFG] GET $path | SecurityHeaders=${if (isPatched) "COMPLETE" else "MISSING"}",
                    traceSnippet = if (isPatched) scenario?.fixedCodeSnippet.orEmpty() else scenario?.sourceCodeSnippet.orEmpty(),
                    securityNoteId = if (isPatched) "Semua header pertahanan utama aktif dan banner versi server disembunyikan." else "Banner versi server terbuka dan header HSTS/CSP/XFO/XCTO belum terpasang.",
                    securityNoteEn = if (isPatched) "Core security headers are active and server banners are suppressed." else "Version banners are exposed and HSTS/CSP/XFO/XCTO headers are missing.",
                    isPatched = isPatched
                )
            }

            "scn_api_insecure" -> {
                val hasAuth = input.isNotBlank()
                val blocked = isPatched && !hasAuth
                LabSandboxResponse(
                    url = target.url,
                    requestLine = "GET /api/v1/member HTTP/1.1\nAuthorization: ${input.ifBlank { "(none)" }}",
                    statusCode = if (blocked) 401 else 200,
                    statusText = if (blocked) "Unauthorized" else "OK",
                    headers = "HTTP/1.1 ${if (blocked) "401 Unauthorized" else "200 OK"}\nContent-Type: application/json\n${if (isPatched) "Cache-Control: no-store" else "Cache-Control: public, max-age=3600"}",
                    preview = when {
                        blocked -> "{\"error\": \"Authentication required\"}"
                        isPatched -> "{\"id\": \"m_42\", \"displayName\": \"Member Demo\"}"
                        else -> "{\"id\": \"m_42\", \"displayName\": \"Member Demo\", \"internalFlags\": \"beta_admin\", \"phoneMock\": \"0800-DEMO\"}"
                    },
                    serverLog = "[LAB-API] authPresent=$hasAuth | dtoScoped=$isPatched",
                    traceSnippet = if (isPatched) scenario?.fixedCodeSnippet.orEmpty() else scenario?.sourceCodeSnippet.orEmpty(),
                    securityNoteId = if (isPatched) "API mewajibkan autentikasi, menonaktifkan cache publik, dan hanya mengembalikan field minimal." else "Endpoint mengembalikan field internal berlebihan dan mengizinkan cache publik.",
                    securityNoteEn = if (isPatched) "API enforces auth, disables shared caching, and returns minimal DTO fields." else "Endpoint exposes excess internal fields and allows public caching.",
                    isPatched = isPatched
                )
            }

            "scn_info_exposure" -> {
                val path = input.ifBlank { "/robots.txt" }
                val isError = path.contains("error")
                LabSandboxResponse(
                    url = "lab://app.local$path",
                    requestLine = "GET $path HTTP/1.1",
                    statusCode = if (isError) 500 else 200,
                    statusText = if (isError) "Internal Server Error" else "OK",
                    headers = "HTTP/1.1 ${if (isError) "500 Internal Server Error" else "200 OK"}\nContent-Type: ${if (isError) "application/json" else "text/plain"}",
                    preview = when {
                        isError && !isPatched -> "java.sql.SQLException at com.lab.DbPool.connect(DbPool.kt:44)\n  env=staging dbHost=db.internal.lab"
                        isError && isPatched -> "{\"error\": \"Unexpected server error\", \"traceId\": \"req-91a4\"}"
                        isPatched -> "User-agent: *\nDisallow: /"
                        else -> "User-agent: *\nDisallow: /admin-backup/\nDisallow: /internal-metrics/"
                    },
                    serverLog = "[LAB-INFO] GET $path | VerboseErrors=${!isPatched}",
                    traceSnippet = if (isPatched) scenario?.fixedCodeSnippet.orEmpty() else scenario?.sourceCodeSnippet.orEmpty(),
                    securityNoteId = if (isPatched) "Error generik dan traceId menyembunyikan detail internal dari pengguna." else "Stacktrace dan daftar path internal di robots.txt membocorkan informasi arsitektur.",
                    securityNoteEn = if (isPatched) "Generic errors with traceId hide internal architecture details." else "Stack traces and internal robots.txt entries leak architecture details.",
                    isPatched = isPatched
                )
            }

            "scn_insecure_code" -> {
                LabSandboxResponse(
                    url = target.url,
                    requestLine = "INSPECT AuthConfig.kt :: ${input.ifBlank { "hashPassword" }}",
                    statusCode = 200,
                    statusText = "SCANNED (LOCAL)",
                    headers = "Mode: Static Lab Inspection\nTarget: lab://repo/AuthConfig.kt",
                    preview = if (isPatched) {
                        "CLEAN: Uses Argon2id/PBKDF2 with random salt and environment-injected secret configuration."
                    } else {
                        "FINDING: Detected MD5 password hash and hardcoded synthetic placeholder API key."
                    },
                    serverLog = "[LAB-SAST] Inspected symbol=${input.ifBlank { "hashPassword" }} | Patched=$isPatched",
                    traceSnippet = if (isPatched) scenario?.fixedCodeSnippet.orEmpty() else scenario?.sourceCodeSnippet.orEmpty(),
                    securityNoteId = if (isPatched) "Rahasia dipindah ke environment dan hashing memakai algoritma kuat." else "Jangan gunakan MD5 untuk password atau menaruh API key langsung di kode sumber.",
                    securityNoteEn = if (isPatched) "Secrets moved to environment and hashing upgraded to a strong KDF." else "Never use MD5 for passwords or embed API keys directly in source code.",
                    isPatched = isPatched
                )
            }

            else -> { // scn_clean_control
                LabSandboxResponse(
                    url = target.url,
                    requestLine = "GET /api/v2/profile?note=$input HTTP/1.1",
                    statusCode = 200,
                    statusText = "OK (CONTROL)",
                    headers = "HTTP/1.1 200 OK\nStrict-Transport-Security: max-age=31536000\nContent-Security-Policy: default-src 'self'\nX-Content-Type-Options: nosniff\nX-Frame-Options: DENY\nCache-Control: no-store",
                    preview = "{\"status\": \"ok\", \"note\": \"${escapePreviewText(input)}\", \"message\": \"Hardened control target — no vulnerability present.\"}",
                    serverLog = "[LAB-CONTROL] Parameterized query, ownership check, output encoding, and security headers all verified.",
                    traceSnippet = scenario?.sourceCodeSnippet.orEmpty(),
                    securityNoteId = "Target kontrol ini memang aman — tidak ada kerentanan yang perlu dilaporkan (latih membedakan kondisi aman vs rentan).",
                    securityNoteEn = "This control target is intentionally hardened — report zero vulnerability to practice avoiding false positives.",
                    isPatched = true
                )
            }
        }
    }

    fun executeCommand(
        rawCommand: String,
        currentScenarioId: String,
        isPatched: Boolean,
        isEnglish: Boolean
    ): LabSandboxCommandResult {
        val cmd = rawCommand.trim()
        if (cmd.isEmpty()) return LabSandboxCommandResult(entry = null)

        val parts = cmd.split(Regex("\\s+"), limit = 2)
        val verb = parts[0].lowercase()
        val arg = parts.getOrNull(1).orEmpty().trim()
        val target = targetForScenario(currentScenarioId)

        return when (verb) {
            "clear" -> LabSandboxCommandResult(entry = null, clearHistory = true)

            "help" -> LabSandboxCommandResult(
                entry = LabTerminalEntry(
                    command = cmd,
                    output = if (isEnglish) {
                        """
                        Safe Offline Lab Commands:
                          help                  Show this command list
                          ls                    List all synthetic lab:// targets
                          open <lab://url>      Switch active sandbox target
                          curl [input]          Send simulated request with optional input
                          send <input>          Same as curl with custom harmless input
                          headers               Inspect simulated HTTP headers
                          log                   Show simulated server/DB log trace
                          source                Show active code snippet
                          patch                 Toggle Vulnerable vs Patched mode
                          diff                  Show before/after remediation summary
                          pwd | whoami | clear  Basic lab session utilities
                        """.trimIndent()
                    } else {
                        """
                        Perintah Lab Simulasi (Offline & Aman):
                          help                  Tampilkan daftar perintah
                          ls                    Daftar semua target sintetis lab://
                          open <lab://url>      Pindah ke alamat lab:// tertentu
                          curl [input]          Kirim permintaan simulasi dengan input uji
                          send <input>          Uji input sintetis ke skenario aktif
                          headers               Tampilkan header HTTP simulasi
                          log                   Tampilkan log server/DB simulasi
                          source                Tampilkan potongan kode skenario aktif
                          patch                 Ganti mode Rentan ↔ Diperbaiki (Patch)
                          diff                  Bandingkan kode sebelum & sesudah perbaikan
                          pwd | whoami | clear  Utilitas dasar sesi lab
                        """.trimIndent()
                    }
                )
            )

            "ls" -> LabSandboxCommandResult(
                entry = LabTerminalEntry(
                    command = cmd,
                    output = targets.joinToString("\n") { t ->
                        val mark = if (t.scenarioId == currentScenarioId) "*" else " "
                        " $mark ${t.method.padEnd(7)} ${t.url}"
                    }
                )
            )

            "pwd" -> LabSandboxCommandResult(
                entry = LabTerminalEntry(command = cmd, output = target.url)
            )

            "whoami" -> LabSandboxCommandResult(
                entry = LabTerminalEntry(command = cmd, output = "learner@hackde-sandbox (OFFLINE / SIMULATED)")
            )

            "open" -> {
                if (!isAllowedLabUrl(arg)) {
                    LabSandboxCommandResult(
                        entry = LabTerminalEntry(
                            command = cmd,
                            output = if (isEnglish) {
                                "Blocked: Sandbox only allows isolated lab:// addresses. Run 'ls' to list targets."
                            } else {
                                "Ditolak: Sandbox hanya menerima alamat terisolasi lab://. Ketik 'ls' untuk melihat daftar target."
                            },
                            isError = true
                        )
                    )
                } else {
                    val resolved = resolveLabUrl(arg)
                    if (resolved == null) {
                        LabSandboxCommandResult(
                            entry = LabTerminalEntry(
                                command = cmd,
                                output = if (isEnglish) {
                                    "Unknown lab target '$arg'. Run 'ls' to view valid lab:// targets."
                                } else {
                                    "Target lab '$arg' tidak ditemukan. Ketik 'ls' untuk melihat daftar lab:// yang tersedia."
                                },
                                isError = true
                            )
                        )
                    } else {
                        val resp = simulateRequest(resolved.scenarioId, resolved.defaultInput, resolved.defaultSecondary, isPatched)
                        LabSandboxCommandResult(
                            entry = LabTerminalEntry(
                                command = cmd,
                                output = "Opened ${resolved.url} [HTTP ${resp.statusCode} ${resp.statusText}]\n${resp.preview}"
                            ),
                            nextScenarioId = resolved.scenarioId
                        )
                    }
                }
            }

            "curl", "send" -> {
                val testInput = if (arg.isNotBlank() && !isAllowedLabUrl(arg)) arg else target.defaultInput
                val resolvedTarget = if (isAllowedLabUrl(arg)) resolveLabUrl(arg) ?: target else target
                val resp = simulateRequest(resolvedTarget.scenarioId, testInput, resolvedTarget.defaultSecondary, isPatched)
                LabSandboxCommandResult(
                    entry = LabTerminalEntry(
                        command = cmd,
                        output = "${resp.requestLine}\n< HTTP ${resp.statusCode} ${resp.statusText}\n\n${resp.preview}\n\n${resp.serverLog}",
                        isError = resp.statusCode >= 500
                    ),
                    nextScenarioId = resolvedTarget.scenarioId.takeIf { it != currentScenarioId }
                )
            }

            "headers" -> {
                val resp = simulateRequest(currentScenarioId, target.defaultInput, target.defaultSecondary, isPatched)
                LabSandboxCommandResult(entry = LabTerminalEntry(command = cmd, output = resp.headers))
            }

            "log" -> {
                val resp = simulateRequest(currentScenarioId, target.defaultInput, target.defaultSecondary, isPatched)
                LabSandboxCommandResult(entry = LabTerminalEntry(command = cmd, output = resp.serverLog))
            }

            "source" -> {
                val scenario = LabScenarioCatalog.scenarios.firstOrNull { it.id == currentScenarioId }
                val code = if (isPatched && !scenario?.fixedCodeSnippet.isNullOrBlank()) {
                    scenario?.fixedCodeSnippet.orEmpty()
                } else {
                    scenario?.sourceCodeSnippet.orEmpty()
                }
                LabSandboxCommandResult(
                    entry = LabTerminalEntry(
                        command = cmd,
                        output = code.ifBlank { "(no source snippet for this scenario)" }
                    )
                )
            }

            "patch" -> {
                val nextMode = !isPatched
                LabSandboxCommandResult(
                    entry = LabTerminalEntry(
                        command = cmd,
                        output = if (isEnglish) {
                            "System mode switched to: ${if (nextMode) "PATCHED (Fixed)" else "VULNERABLE (Lab)"}"
                        } else {
                            "Mode sistem diubah ke: ${if (nextMode) "DIPERBAIKI (Patch)" else "RENTAN (Lab)"}"
                        }
                    ),
                    togglePatched = true
                )
            }

            "diff" -> {
                val scenario = LabScenarioCatalog.scenarios.firstOrNull { it.id == currentScenarioId }
                val out = buildString {
                    appendLine("--- BEFORE (VULNERABLE / REFERENCE) ---")
                    appendLine(scenario?.sourceCodeSnippet.orEmpty().ifBlank { "(n/a)" })
                    appendLine()
                    appendLine("+++ AFTER (SECURE FIX) +++")
                    append(scenario?.fixedCodeSnippet.orEmpty().ifBlank { "(already hardened)" })
                }
                LabSandboxCommandResult(entry = LabTerminalEntry(command = cmd, output = out))
            }

            else -> LabSandboxCommandResult(
                entry = LabTerminalEntry(
                    command = cmd,
                    output = if (isEnglish) {
                        "Unknown command '$verb'. Type 'help' to see available safe lab commands."
                    } else {
                        "Perintah '$verb' tidak dikenal. Ketik 'help' untuk melihat daftar perintah lab aman."
                    },
                    isError = true
                )
            )
        }
    }
}
