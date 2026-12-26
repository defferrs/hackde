package com.example.lab.data

/**
 * Self-contained, deterministic, synthetic training scenarios.
 * All data is harmless fiction. NO external network requests, NO real credentials,
 * NO destructive payloads, NO access to production assessments.
 */
object LabScenarioCatalog {
    val scenarios: List<LabScenario> = listOf(
        LabScenario(
            id = "scn_sqli",
            title = LocalizedText("Portal Login Kampus (Sintetis)", "Synthetic Campus Login Portal"),
            category = LabCategory.WEB_SECURITY,
            difficulty = LabLevel.INTERMEDIATE,
            hasVulnerability = true,
            expectedVulnType = "SQL Injection",
            expectedVulnKeywords = listOf("sql", "sqli", "injection", "cwe-89", "query"),
            expectedComponent = "/api/v1/login (UserRepository.findByEmail)",
            expectedComponentKeywords = listOf("login", "userrepository", "findbyemail", "email", "sql"),
            insecureReasonKeywords = listOf("concat", "gabung", "string", "parameter", "prepared", "tidak divalidasi", "raw", "syntax", "sintaks"),
            evidenceKeywords = listOf("select", "where", "sqlstate", "email", "' +", "+ email", "query"),
            remediationKeywords = listOf("prepared", "parameter", "bind", "orm", "placeholder", "?"),
            cweId = "CWE-89",
            owaspRef = "A03:2021 Injection",
            scenarioDescription = LocalizedText(
                "Anda meninjau layanan login simulasi untuk aplikasi perpustakaan kampus sintetis. Periksa kode query dan log error database di bawah ini.",
                "You are reviewing a simulated login service for a synthetic campus library app. Inspect the query snippet and database error log below."
            ),
            guidedWalkthrough = LocalizedText(
                "1. Lihat bagaimana variabel 'email' dimasukkan ke dalam string SQL.\n2. Perhatikan log error SQLSTATE yang muncul saat karakter apostrof tunggal dimasukkan di lab.\n3. Tentukan bagaimana cara memisahkan sintaks SQL dari data input.",
                "1. Observe how the 'email' variable is placed inside the SQL string.\n2. Notice the SQLSTATE syntax error logged when a single apostrophe is tested in the lab.\n3. Determine how to separate SQL syntax from input data."
            ),
            investigationObjectives = LocalizedText(
                "Identifikasi apakah terdapat kerentanan, jenisnya, komponen terdampak, alasan tidak aman, bukti pendukung, dan perbaikannya.",
                "Identify whether a vulnerability exists, its type, affected component, why it is insecure, supporting evidence, and remediation."
            ),
            simulatedEnvironmentLabel = "TRAINING / SIMULATED — lab://campus-library.local",
            simulatedBehavior = "POST /api/v1/login\nInput: {\"email\": \"alice'demo\"}\nResult: HTTP 500 Internal Server Error\nLog: SQLSTATE[42000]: Syntax error near 'demo'' at line 1",
            simulatedEvidence = "Request (synthetic): POST /api/v1/login { email: \"alice'demo\" }\nResponse: HTTP 500\nSimulated DB Log: You have an error in your SQL syntax near 'demo''",
            sourceCodeSnippet = """
                fun findByEmail(email: String): Account? {
                    val sql = "SELECT id, name FROM accounts WHERE email = '" + email + "'"
                    return db.rawQuery(sql)
                }
            """.trimIndent(),
            fixedCodeSnippet = """
                fun findByEmail(email: String): Account? {
                    val sql = "SELECT id, name FROM accounts WHERE email = ?"
                    return db.query(sql, arrayOf(email)) // Parameterized binding
                }
            """.trimIndent(),
            rootCause = LocalizedText(
                "Input pengguna digabungkan langsung ke string perintah SQL menggunakan operator '+'.",
                "User input is concatenated directly into the SQL command string using '+'."
            ),
            whyInsecure = LocalizedText(
                "Database tidak dapat membedakan sintaks perintah SQL dari nilai data sehingga karakter khusus dari pengguna dapat mengubah struktur query.",
                "The database cannot distinguish SQL syntax from data values, letting special characters alter query logic."
            ),
            howToRecognize = LocalizedText(
                "Cari konkatenasi string pada query SQL dan pesan error sintaks SQLSTATE pada respons/log aplikasi.",
                "Look for string concatenation inside SQL queries and unhandled SQLSTATE syntax error traces."
            ),
            safeVerificationInLab = LocalizedText(
                "Bandingkan query asli dengan versi parameterized pada lingkungan staging terisolasi; karakter apostrof tidak lagi memicu error sintaks.",
                "Compare the raw query with the parameterized version in staging; apostrophes are treated purely as literal data."
            ),
            recommendedRemediation = LocalizedText(
                "Ganti seluruh raw query dengan prepared statements / parameterized queries dan matikan tampilan error SQL di produksi.",
                "Replace raw queries with prepared statements/parameterized queries and suppress SQL error details in production."
            ),
            howToVerifyRemediation = LocalizedText(
                "Jalankan unit test dengan input karakter khusus (mis. O'Brien) dan pastikan tidak ada error sintaks serta hasil pencarian akurat.",
                "Run unit tests using special characters (e.g., O'Brien) and confirm zero syntax errors and accurate lookups."
            ),
            references = listOf("CWE-89", "OWASP A03:2021 Injection", "OWASP SQL Injection Prevention Cheat Sheet"),
            hints = listOf(
                LabHint(1, LocalizedText("Petunjuk 1: Konsep", "Hint 1: Concept"), LocalizedText("Perhatikan cara aplikasi berbicara dengan database ketika memproses input pengguna.", "Think about how the app talks to the database when handling user input.")),
                LabHint(2, LocalizedText("Petunjuk 2: Bukti", "Hint 2: Evidence"), LocalizedText("Lihat baris 'val sql = ...' dan pesan error SQLSTATE pada log simulasi.", "Check the 'val sql = ...' line and the SQLSTATE syntax error in the simulated log.")),
                LabHint(3, LocalizedText("Petunjuk 3: Langkah Berikutnya", "Hint 3: Next Step"), LocalizedText("Apakah input 'email' dipisahkan sebagai parameter atau disambung langsung sebagai teks SQL?", "Is 'email' bound as a separate parameter or glued directly into the SQL text?")),
                LabHint(4, LocalizedText("Petunjuk 4: Arah Perbaikan", "Hint 4: Direction"), LocalizedText("Ini mengarah ke kategori Injection (CWE-89). Pertimbangkan penggunaan placeholder '?' (prepared statement).", "This points to an Injection flaw (CWE-89). Consider '?' placeholders (prepared statements)."))
            ),
            relatedLessonId = "les_int_sqli"
        ),
        LabScenario(
            id = "scn_xss",
            title = LocalizedText("Kolom Komentar Forum Belajar (Sintetis)", "Synthetic Forum Comment Preview"),
            category = LabCategory.WEB_SECURITY,
            difficulty = LabLevel.INTERMEDIATE,
            hasVulnerability = true,
            expectedVulnType = "Cross-Site Scripting (XSS)",
            expectedVulnKeywords = listOf("xss", "cross-site", "script", "cwe-79", "html injection"),
            expectedComponent = "/search?q= (renderComment / innerHTML)",
            expectedComponentKeywords = listOf("search", "innerhtml", "render", "comment", "preview", "q"),
            insecureReasonKeywords = listOf("innerhtml", "encoding", "escape", "mentah", "raw", "html", "script", "csp"),
            evidenceKeywords = listOf("innerhtml", "reflected", "unescaped", "<b>", "escanary", "text/html", "preview"),
            remediationKeywords = listOf("textcontent", "encode", "escape", "csp", "sanitize", "auto-escape"),
            cweId = "CWE-79",
            owaspRef = "A03:2021 Injection",
            scenarioDescription = LocalizedText(
                "Halaman pencarian forum belajar menampilkan kata kunci yang diketik pengguna ke dalam area pratinjau HTML.",
                "A study forum search page reflects the user's search term inside an HTML preview box."
            ),
            guidedWalkthrough = LocalizedText(
                "1. Lihat header Content-Type dan contoh refleksi markup jinak.\n2. Periksa fungsi JavaScript renderPreview().\n3. Cari mengapa tag markup dibaca browser alih-alih ditampilkan sebagai teks biasa.",
                "1. Check the Content-Type header and benign markup reflection.\n2. Inspect the renderPreview() JS function.\n3. Explain why markup is parsed instead of rendered as literal text."
            ),
            investigationObjectives = LocalizedText(
                "Tentukan apakah sink rendering ini rentan terhadap XSS, komponen apa yang terdampak, bukti, dan perbaikan amannya.",
                "Determine whether this rendering sink is vulnerable to XSS, the component, evidence, and safe fix."
            ),
            simulatedEnvironmentLabel = "TRAINING / SIMULATED — lab://forum.local/search",
            simulatedBehavior = "GET /search?q=escanary7391\nHTTP 200 OK | Content-Type: text/html\nBody snippet: <div id=\"preview\">Results for: escanary7391</div>\nNo Content-Security-Policy header present.",
            simulatedEvidence = "Simulated response reflects query parameter 'q' without HTML encoding and assigns it via innerHTML. CSP header absent.",
            sourceCodeSnippet = """
                function renderPreview(query) {
                    const box = document.getElementById("preview");
                    box.innerHTML = "Results for: " + query;
                }
            """.trimIndent(),
            fixedCodeSnippet = """
                function renderPreview(query) {
                    const box = document.getElementById("preview");
                    box.textContent = "Results for: " + query; // Literal text only
                }
            """.trimIndent(),
            rootCause = LocalizedText(
                "Data tidak tepercaya dimasukkan ke DOM melalui sink innerHTML tanpa encoding.",
                "Untrusted data is inserted into the DOM via innerHTML without output encoding."
            ),
            whyInsecure = LocalizedText(
                "Browser mem-parsing string sebagai HTML/skrip aktif alih-alih teks murni, membuka risiko eksekusi skrip di sesi pengguna.",
                "The browser parses the string as active HTML/markup instead of plain text, enabling script execution."
            ),
            howToRecognize = LocalizedText(
                "Cari innerHTML, outerHTML, document.write, dan indikator refleksi parameter tanpa encoding serta tidak adanya CSP.",
                "Watch for innerHTML, outerHTML, document.write, unencoded reflection, and missing CSP headers."
            ),
            safeVerificationInLab = LocalizedText(
                "Ubah ke textContent dan pastikan karakter markup ditampilkan persis sebagai teks biasa.",
                "Switch to textContent and verify markup characters render visibly as literal text."
            ),
            recommendedRemediation = LocalizedText(
                "Gunakan textContent atau template auto-escaping, terapkan context-aware output encoding, dan aktifkan CSP ketat.",
                "Use textContent or auto-escaping templates, apply output encoding, and enforce strict CSP."
            ),
            howToVerifyRemediation = LocalizedText(
                "Periksa ulang kode agar bebas sink HTML mentah dan verifikasi header Content-Security-Policy aktif.",
                "Re-review code to eliminate raw HTML sinks and verify Content-Security-Policy is emitted."
            ),
            references = listOf("CWE-79", "OWASP A03:2021 Injection", "OWASP XSS Prevention Cheat Sheet"),
            hints = listOf(
                LabHint(1, LocalizedText("Petunjuk 1: Konsep", "Hint 1: Concept"), LocalizedText("Perhatikan perbedaan menampilkan data sebagai teks biasa vs. HTML mentah di browser.", "Think about displaying input as plain text vs. raw HTML in the browser.")),
                LabHint(2, LocalizedText("Petunjuk 2: Bukti", "Hint 2: Evidence"), LocalizedText("Fokus pada baris 'box.innerHTML = ...' di fungsi renderPreview.", "Focus on the 'box.innerHTML = ...' line inside renderPreview.")),
                LabHint(3, LocalizedText("Petunjuk 3: Langkah Berikutnya", "Hint 3: Next Step"), LocalizedText("Periksa juga apakah server mengirim header Content-Security-Policy (CSP).", "Also check whether the server sends a Content-Security-Policy (CSP) header.")),
                LabHint(4, LocalizedText("Petunjuk 4: Arah Perbaikan", "Hint 4: Direction"), LocalizedText("Ini mengarah ke XSS (CWE-79). Properti DOM 'textContent' jauh lebih aman.", "This indicates XSS (CWE-79). The DOM property 'textContent' is safe for plain text."))
            ),
            relatedLessonId = "les_int_xss"
        ),
        LabScenario(
            id = "scn_csrf",
            title = LocalizedText("Form Ubah Email Profil (Sintetis)", "Synthetic Profile Email Form"),
            category = LabCategory.WEB_SECURITY,
            difficulty = LabLevel.INTERMEDIATE,
            hasVulnerability = true,
            expectedVulnType = "Cross-Site Request Forgery (CSRF)",
            expectedVulnKeywords = listOf("csrf", "xsrf", "cwe-352", "forgery", "token"),
            expectedComponent = "POST /profile/email (Set-Cookie session)",
            expectedComponentKeywords = listOf("profile", "email", "form", "post", "cookie"),
            insecureReasonKeywords = listOf("token", "samesite", "origin", "otomatis", "cross-site", "cookie"),
            evidenceKeywords = listOf("csrf", "samesite", "post", "form", "cookie", "set-cookie", "hidden"),
            remediationKeywords = listOf("token", "samesite", "origin", "referer", "synchronizer"),
            cweId = "CWE-352",
            owaspRef = "A01:2021 Broken Access Control",
            scenarioDescription = LocalizedText(
                "Aplikasi latihan memperbolehkan pengguna mengubah email melalui form HTML POST dengan cookie sesi tanpa flag SameSite.",
                "A training app updates user email via an HTML POST form authenticated only by a session cookie without SameSite."
            ),
            guidedWalkthrough = LocalizedText(
                "1. Periksa header Set-Cookie pada respons login.\n2. Tinjau isi <form method='POST'> untuk mencari input hidden anti-CSRF.\n3. Nilai risiko pengiriman lintas situs.",
                "1. Check the Set-Cookie header.\n2. Inspect the <form method='POST'> for any hidden anti-CSRF token.\n3. Assess cross-site submission risk."
            ),
            investigationObjectives = LocalizedText(
                "Tentukan jenis kerentanan, bukti dari form dan cookie, serta dua lapis perbaikan yang direkomendasikan.",
                "Identify the flaw type, evidence from form/cookie, and two recommended layers of defense."
            ),
            simulatedEnvironmentLabel = "TRAINING / SIMULATED — lab://profile.local/settings",
            simulatedBehavior = "Set-Cookie: sid=SYNTHETIC_SESSION_01; Path=/; HttpOnly\n(Notice: Secure and SameSite flags are omitted)\nPOST /profile/email relies solely on cookie 'sid'.",
            simulatedEvidence = "Form POST /profile/email has no hidden CSRF token field and session cookie omits SameSite.",
            sourceCodeSnippet = """
                <form method="POST" action="/profile/email">
                    <input type="email" name="new_email" required />
                    <button type="submit">Update Email</button>
                </form>
            """.trimIndent(),
            fixedCodeSnippet = """
                <form method="POST" action="/profile/email">
                    <input type="hidden" name="_csrf_token" value="SYNTHETIC_SERVER_TOKEN" />
                    <input type="email" name="new_email" required />
                    <button type="submit">Update Email</button>
                </form>
                // Server header: Set-Cookie: sid=...; Secure; HttpOnly; SameSite=Lax
            """.trimIndent(),
            rootCause = LocalizedText(
                "Permintaan pengubah data hanya mengandalkan cookie sesi yang dikirim otomatis oleh browser tanpa token CSRF maupun SameSite.",
                "State-changing requests rely solely on ambient session cookies without CSRF tokens or SameSite."
            ),
            whyInsecure = LocalizedText(
                "Situs eksternal dapat memicu browser pengguna mengirim POST otomatis ke /profile/email menggunakan sesi aktif.",
                "A third-party page can cause the user's browser to submit an unintended POST request using their active session."
            ),
            howToRecognize = LocalizedText(
                "Cari form POST tanpa field hidden anti-CSRF serta header Set-Cookie tanpa SameSite.",
                "Look for POST forms lacking anti-CSRF inputs and Set-Cookie headers omitting SameSite."
            ),
            safeVerificationInLab = LocalizedText(
                "Periksa apakah server menolak permintaan POST sintetis yang tidak menyertakan token _csrf_token valid.",
                "Verify the server rejects synthetic POST requests lacking a valid _csrf_token."
            ),
            recommendedRemediation = LocalizedText(
                "Terapkan synchronizer anti-CSRF token yang diverifikasi server, set SameSite=Lax/Strict, dan validasi header Origin.",
                "Add server-verified anti-CSRF tokens, set SameSite=Lax/Strict, and validate Origin headers."
            ),
            howToVerifyRemediation = LocalizedText(
                "Uji penolakan (HTTP 403) ketika token CSRF kosong atau berasal dari Origin berbeda.",
                "Confirm HTTP 403 rejection when the CSRF token is missing or Origin mismatches."
            ),
            references = listOf("CWE-352", "OWASP CSRF Prevention Cheat Sheet"),
            hints = listOf(
                LabHint(1, LocalizedText("Petunjuk 1: Konsep", "Hint 1: Concept"), LocalizedText("Pikirkan bagaimana browser memperlakukan cookie saat sebuah formulir dikirim.", "Think about how browsers handle cookies when submitting a form.")),
                LabHint(2, LocalizedText("Petunjuk 2: Bukti", "Hint 2: Evidence"), LocalizedText("Lihat isi tag <form> dan perhatikan flag apa yang hilang pada Set-Cookie.", "Inspect the <form> tag and notice which flags are missing on Set-Cookie.")),
                LabHint(3, LocalizedText("Petunjuk 3: Langkah Berikutnya", "Hint 3: Next Step"), LocalizedText("Ada tidak token rahasia acak per sesi/form yang diverifikasi server?", "Is there any unpredictable hidden token verified by the server?")),
                LabHint(4, LocalizedText("Petunjuk 4: Arah Perbaikan", "Hint 4: Direction"), LocalizedText("Ini mengarah ke CSRF (CWE-352). Gunakan token anti-CSRF dan SameSite cookie.", "This points to CSRF (CWE-352). Use anti-CSRF tokens and SameSite cookies."))
            ),
            relatedLessonId = "les_int_csrf"
        ),
        LabScenario(
            id = "scn_idor",
            title = LocalizedText("API Faktur Toko Demo (Sintetis)", "Synthetic Store Invoice API"),
            category = LabCategory.ACCESS_CONTROL,
            difficulty = LabLevel.INTERMEDIATE,
            hasVulnerability = true,
            expectedVulnType = "IDOR / Broken Object Level Authorization",
            expectedVulnKeywords = listOf("idor", "bola", "cwe-639", "direct object", "ownership", "kepemilikan", "access control"),
            expectedComponent = "GET /api/invoices/{id} (getInvoice)",
            expectedComponentKeywords = listOf("invoice", "api", "getinvoice", "id"),
            insecureReasonKeywords = listOf("owner", "pemilik", "userid", "authorization", "otorisasi", "tidak memeriksa", "check"),
            evidenceKeywords = listOf("1042", "1043", "bob", "alice", "200 ok", "ownerid", "where id"),
            remediationKeywords = listOf("owner", "pemilik", "auth", "uid", "403", "404", "where"),
            cweId = "CWE-639",
            owaspRef = "A01:2021 Broken Access Control",
            scenarioDescription = LocalizedText(
                "Akun sintetis Alice (uid: u_alice) memiliki faktur 1042. Log menunjukkan Alice menerima HTTP 200 saat meminta faktur 1043 milik Bob (uid: u_bob).",
                "Synthetic account Alice (uid: u_alice) owns invoice 1042. The trace shows HTTP 200 when requesting invoice 1043 owned by Bob (uid: u_bob)."
            ),
            guidedWalkthrough = LocalizedText(
                "1. Bandingkan ownerId pada respons JSON dengan pengguna yang sedang login.\n2. Periksa query database pada fungsi getInvoice().\n3. Tentukan pengecekan apa yang hilang.",
                "1. Compare ownerId in the JSON response against the signed-in user.\n2. Inspect the query in getInvoice().\n3. Identify the missing check."
            ),
            investigationObjectives = LocalizedText(
                "Identifikasi jenis kerentanan kontrol akses, endpoint terdampak, bukti lintas akun, dan perbaikan server.",
                "Identify the access control flaw, affected endpoint, cross-account evidence, and server fix."
            ),
            simulatedEnvironmentLabel = "TRAINING / SIMULATED — lab://shop.local/api/invoices",
            simulatedBehavior = "Auth User: u_alice (synthetic)\nGET /api/invoices/1042 -> 200 { id: 1042, ownerId: \"u_alice\", total: \"Rp150.000\" }\nGET /api/invoices/1043 -> 200 { id: 1043, ownerId: \"u_bob\",   total: \"Rp420.000\" }",
            simulatedEvidence = "Simulated response for invoice 1043 returns Bob's synthetic record to authenticated user u_alice with HTTP 200.",
            sourceCodeSnippet = """
                fun getInvoice(id: String, currentUid: String): Invoice? {
                    // Notice currentUid is never checked!
                    return db.find("SELECT * FROM invoices WHERE id = ?", id)
                }
            """.trimIndent(),
            fixedCodeSnippet = """
                fun getInvoice(id: String, currentUid: String): Invoice? {
                    return db.find(
                        "SELECT * FROM invoices WHERE id = ? AND owner_id = ?",
                        id, currentUid
                    )
                }
            """.trimIndent(),
            rootCause = LocalizedText(
                "Server mencari faktur berdasarkan ID saja tanpa memeriksa kepemilikan (owner_id == currentUid).",
                "The server fetches records solely by ID without verifying ownership (owner_id == currentUid)."
            ),
            whyInsecure = LocalizedText(
                "Setiap pengguna terautentikasi dapat membaca data milik pengguna lain hanya dengan mengganti ID di URL.",
                "Any authenticated user can read other users' records simply by altering the object ID."
            ),
            howToRecognize = LocalizedText(
                "Bandingkan akses dua akun uji terpisah: jika akun A bisa membaca objek akun B dengan HTTP 200, terdapat IDOR.",
                "Test with two synthetic accounts: if Account A receives HTTP 200 for Account B's object, IDOR exists."
            ),
            safeVerificationInLab = LocalizedText(
                "Pastikan permintaan u_alice terhadap /api/invoices/1043 mengembalikan HTTP 403/404 setelah perbaikan.",
                "Confirm u_alice requesting /api/invoices/1043 returns HTTP 403/404 after the fix."
            ),
            recommendedRemediation = LocalizedText(
                "Selalu tambahkan filter kepemilikan di query server dan aturan akses database.",
                "Always enforce ownership predicates in server queries and database security rules."
            ),
            howToVerifyRemediation = LocalizedText(
                "Tambahkan tes otomatis untuk akses lintas pemilik yang wajib ditolak.",
                "Add automated negative tests asserting cross-owner access is denied."
            ),
            references = listOf("CWE-639", "OWASP API1:2023 BOLA", "OWASP A01:2021"),
            hints = listOf(
                LabHint(1, LocalizedText("Petunjuk 1: Konsep", "Hint 1: Concept"), LocalizedText("Periksa hubungan antara pengguna yang login dan pemilik data yang dikembalikan.", "Compare the signed-in user with the owner of the returned record.")),
                LabHint(2, LocalizedText("Petunjuk 2: Bukti", "Hint 2: Evidence"), LocalizedText("Lihat field ownerId pada faktur 1043 yang diterima oleh u_alice.", "Check ownerId on invoice 1043 returned to u_alice.")),
                LabHint(3, LocalizedText("Petunjuk 3: Langkah Berikutnya", "Hint 3: Next Step"), LocalizedText("Parameter currentUid diterima di fungsi getInvoice tetapi apakah dipakai?", "currentUid is passed into getInvoice, but is it ever checked?")),
                LabHint(4, LocalizedText("Petunjuk 4: Arah Perbaikan", "Hint 4: Direction"), LocalizedText("Ini adalah IDOR (CWE-639). Tambahkan syarat owner_id = currentUid pada query.", "This is IDOR (CWE-639). Add owner_id = currentUid to the query."))
            ),
            relatedLessonId = "les_int_idor"
        ),
        LabScenario(
            id = "scn_auth_weak",
            title = LocalizedText("Layanan Reset Password Lemah (Sintetis)", "Synthetic Weak Password Reset"),
            category = LabCategory.AUTHENTICATION,
            difficulty = LabLevel.BEGINNER,
            hasVulnerability = true,
            expectedVulnType = "Authentication Weakness (Predictable Reset Token)",
            expectedVulnKeywords = listOf("auth", "autentikasi", "token", "reset", "cwe-640", "cwe-287", "rate limit", "enumerasi"),
            expectedComponent = "/api/auth/reset (createResetCode)",
            expectedComponentKeywords = listOf("reset", "auth", "createresetcode", "code", "token"),
            insecureReasonKeywords = listOf("pendek", "4 digit", "random", "tebak", "predictable", "rate limit", "expiry", "kedaluwarsa"),
            evidenceKeywords = listOf("1000", "9999", "4-digit", "no rate limit", "email not found", "random"),
            remediationKeywords = listOf("csprng", "uuid", "secure random", "rate limit", "expire", "ttl", "single-use", "seragam"),
            cweId = "CWE-640",
            owaspRef = "A07:2021 Identification and Authentication Failures",
            scenarioDescription = LocalizedText(
                "Fitur lupa password di aplikasi simulasi membuat kode reset 4 digit tanpa batas percobaan dan menampilkan pesan berbeda untuk email yang tidak terdaftar.",
                "A simulated forgot-password flow generates a 4-digit reset code with no rate limiting and distinct messages for unknown emails."
            ),
            guidedWalkthrough = LocalizedText(
                "1. Hitung berapa kemungkinan kombinasi kode 4 digit.\n2. Perhatikan tidak adanya rate limiting dan TTL.\n3. Cek pesan error yang memungkinkan enumerasi akun.",
                "1. Estimate how small a 4-digit code space is.\n2. Note missing rate limits and expiry.\n3. Check error messages enabling user enumeration."
            ),
            investigationObjectives = LocalizedText(
                "Nilai kelemahan desain autentikasi pada kode reset, bukti yang relevan, dan perbaikan lengkapnya.",
                "Evaluate the authentication design weaknesses, evidence, and complete remediation."
            ),
            simulatedEnvironmentLabel = "TRAINING / SIMULATED — lab://auth.local/reset",
            simulatedBehavior = "POST /api/auth/reset {email: \"unknown@lab.local\"} -> 404 \"Email not found\"\nPOST /api/auth/reset {email: \"demo@lab.local\"} -> 200 \"4-digit code sent (valid 24h, unlimited tries)\"",
            simulatedEvidence = "Simulated handler uses Random.nextInt(1000, 9999), 24h expiry, no rate limit, and distinct 404/200 messages.",
            sourceCodeSnippet = """
                fun createResetCode(email: String): String {
                    val code = kotlin.random.Random.nextInt(1000, 9999).toString()
                    store.save(email, code, ttlHours = 24, maxAttempts = Int.MAX_VALUE)
                    return code
                }
            """.trimIndent(),
            fixedCodeSnippet = """
                fun createResetToken(email: String): String {
                    val bytes = ByteArray(32).also { java.security.SecureRandom().nextBytes(it) }
                    val token = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
                    store.saveHash(email, sha256(token), ttlMinutes = 15, singleUse = true)
                    return token
                }
            """.trimIndent(),
            rootCause = LocalizedText(
                "Kode reset memiliki entropi rendah, tidak pakai SecureRandom, tidak dibatasi percobaan, dan membocorkan keberadaan email.",
                "Low-entropy non-cryptographic code, missing throttling/TTL limits, and account enumeration responses."
            ),
            whyInsecure = LocalizedText(
                "Kombinasi ruang kode kecil tanpa pembatasan laju membuat pemulihan akun mudah ditebak.",
                "A small predictable code space without throttling enables trivial account reset guessing."
            ),
            howToRecognize = LocalizedText(
                "Periksa generator token acak, panjang/TTL token, rate limit, dan keseragaman pesan respons.",
                "Check RNG source, token entropy/TTL, attempt limits, and response uniformity."
            ),
            safeVerificationInLab = LocalizedText(
                "Tinjau kode perbaikan yang menggunakan 32-byte SecureRandom, hash, TTL 15 menit, dan sekali pakai.",
                "Verify the fixed code uses 32-byte SecureRandom, hashed storage, 15-min TTL, and single-use."
            ),
            recommendedRemediation = LocalizedText(
                "Gunakan CSPRNG token 256-bit, simpan hash, TTL 15 menit, sekali pakai, rate limiting, dan pesan respons seragam.",
                "Use 256-bit CSPRNG tokens, store hashes, 15-min TTL, single-use, rate limiting, and uniform messages."
            ),
            howToVerifyRemediation = LocalizedText(
                "Pastikan email terdaftar dan tidak terdaftar membalas pesan identik serta token tidak bisa dipakai dua kali.",
                "Confirm identical responses for known/unknown emails and reject reused tokens."
            ),
            references = listOf("CWE-640", "CWE-287", "OWASP Forgot Password Cheat Sheet"),
            hints = listOf(
                LabHint(1, LocalizedText("Petunjuk 1: Konsep", "Hint 1: Concept"), LocalizedText("Tinjau kekuatan kode reset dan apakah percobaan salah dibatasi.", "Consider reset token strength and whether failed attempts are throttled.")),
                LabHint(2, LocalizedText("Petunjuk 2: Bukti", "Hint 2: Evidence"), LocalizedText("Lihat kotlin.random.Random.nextInt(1000, 9999) dan Int.MAX_VALUE.", "Look at Random.nextInt(1000, 9999) and Int.MAX_VALUE.")),
                LabHint(3, LocalizedText("Petunjuk 3: Langkah Berikutnya", "Hint 3: Next Step"), LocalizedText("Bandingkan respons 404 vs. 200 saat memeriksa email.", "Compare the 404 vs. 200 responses for email lookup.")),
                LabHint(4, LocalizedText("Petunjuk 4: Arah Perbaikan", "Hint 4: Direction"), LocalizedText("Ini kelemahan autentikasi (CWE-640). Gunakan SecureRandom 32 byte + TTL singkat.", "Authentication weakness (CWE-640). Switch to 32-byte SecureRandom + short TTL."))
            ),
            relatedLessonId = "les_adv_auth_design"
        ),
        LabScenario(
            id = "scn_authz",
            title = LocalizedText("Pembaruan Peran Pengguna (Sintetis)", "Synthetic User Role Assignment"),
            category = LabCategory.ACCESS_CONTROL,
            difficulty = LabLevel.INTERMEDIATE,
            hasVulnerability = true,
            expectedVulnType = "Authorization Weakness (Privilege Escalation / Mass Assignment)",
            expectedVulnKeywords = listOf("authorization", "otorisasi", "privilege", "eskalasi", "mass assignment", "role", "cwe-863", "cwe-915"),
            expectedComponent = "PATCH /api/profile (updateProfile)",
            expectedComponentKeywords = listOf("profile", "updateprofile", "role", "isadmin", "patch"),
            insecureReasonKeywords = listOf("client", "klien", "trust", "percaya", "role", "isadmin", "allowlist", "whitelist"),
            evidenceKeywords = listOf("isadmin", "role", "admin", "patch", "body", "200"),
            remediationKeywords = listOf("allowlist", "whitelist", "dto", "server", "ignore", "token", "claim"),
            cweId = "CWE-863",
            owaspRef = "A01:2021 Broken Access Control",
            scenarioDescription = LocalizedText(
                "Endpoint update profil langsung menyalin seluruh JSON body ke objek pengguna di database termasuk field role/isAdmin.",
                "A profile update endpoint merges the entire JSON request body directly into the database user object, including role/isAdmin."
            ),
            guidedWalkthrough = LocalizedText(
                "1. Lihat field apa saja yang dikirim klien.\n2. Perhatikan fungsi updateProfile menyalin semua field tanpa filter.\n3. Rancang whitelist field yang boleh diubah pengguna.",
                "1. Review the fields sent by the client.\n2. Note updateProfile copies every key without filtering.\n3. Design an explicit allowlist of mutable fields."
            ),
            investigationObjectives = LocalizedText(
                "Identifikasi celah eskalasi hak akses, bukti pada kode/API, dan cara memperbaikinya dengan allowlist.",
                "Identify the privilege escalation flaw, evidence, and allowlist-based fix."
            ),
            simulatedEnvironmentLabel = "TRAINING / SIMULATED — lab://app.local/api/profile",
            simulatedBehavior = "PATCH /api/profile { \"displayName\": \"Demo\", \"role\": \"ADMIN\" }\nResponse: HTTP 200 { \"displayName\": \"Demo\", \"role\": \"ADMIN\" }",
            simulatedEvidence = "Server accepted client-supplied 'role: ADMIN' field and persisted it without authorization checks.",
            sourceCodeSnippet = """
                fun updateProfile(uid: String, jsonBody: Map<String, Any>) {
                    userCollection.doc(uid).update(jsonBody) // Dangerous mass assignment
                }
            """.trimIndent(),
            fixedCodeSnippet = """
                fun updateProfile(uid: String, displayName: String) {
                    val safeUpdate = mapOf("displayName" to displayName.take(80))
                    userCollection.doc(uid).update(safeUpdate) // Explicit allowlist
                }
            """.trimIndent(),
            rootCause = LocalizedText(
                "Tidak ada pembatasan kolom (allowlist) pada operasi update profil pengguna.",
                "No field allowlist restricts which properties a user may update."
            ),
            whyInsecure = LocalizedText(
                "Pengguna biasa dapat menaikkan hak aksesnya sendiri menjadi ADMIN (eskalasi vertikal).",
                "Regular users can elevate their own role to ADMIN (vertical privilege escalation)."
            ),
            howToRecognize = LocalizedText(
                "Cari fungsi update yang langsung meneruskan Map/JSON body mentah ke database.",
                "Look for update handlers passing raw request Maps/JSON directly into database writes."
            ),
            safeVerificationInLab = LocalizedText(
                "Pastikan hanya 'displayName' yang berubah dan field sensitif seperti 'role' diabaikan atau ditolak.",
                "Verify only 'displayName' changes and sensitive keys like 'role' are rejected."
            ),
            recommendedRemediation = LocalizedText(
                "Gunakan DTO khusus dengan allowlist kolom eksplisit serta validasi izin di security rules.",
                "Use explicit DTOs/allowlists and enforce immutable role fields inside security rules."
            ),
            howToVerifyRemediation = LocalizedText(
                "Uji pengiriman field 'role: ADMIN' pada akun uji biasa dan pastikan ditolak/diabaikan.",
                "Test sending 'role: ADMIN' from a standard synthetic user and confirm denial."
            ),
            references = listOf("CWE-863", "CWE-915", "OWASP API3:2023"),
            hints = listOf(
                LabHint(1, LocalizedText("Petunjuk 1: Konsep", "Hint 1: Concept"), LocalizedText("Bolehkan pengguna menentukan sendiri hak akses atau peran (role) miliknya?", "Should users ever be allowed to assign their own role?")),
                LabHint(2, LocalizedText("Petunjuk 2: Bukti", "Hint 2: Evidence"), LocalizedText("Lihat payload PATCH dan baris '.update(jsonBody)'.", "Check the PATCH payload and the '.update(jsonBody)' call.")),
                LabHint(3, LocalizedText("Petunjuk 3: Langkah Berikutnya", "Hint 3: Next Step"), LocalizedText("Kolom apa saja yang seharusnya diizinkan untuk diubah oleh pengguna biasa?", "Which fields should a regular user actually be allowed to edit?")),
                LabHint(4, LocalizedText("Petunjuk 4: Arah Perbaikan", "Hint 4: Direction"), LocalizedText("Gunakan explicit allowlist/DTO dan kunci field 'role' di server/Firestore rules.", "Use an explicit field allowlist/DTO and lock 'role' in server/Firestore rules."))
            ),
            relatedLessonId = "les_int_access"
        ),
        LabScenario(
            id = "scn_misconfig",
            title = LocalizedText("Header & CORS Server Web (Sintetis)", "Synthetic Web Server Headers & CORS"),
            category = LabCategory.SECURITY_CONFIGURATION,
            difficulty = LabLevel.BEGINNER,
            hasVulnerability = true,
            expectedVulnType = "Security Misconfiguration (CORS & Missing Headers)",
            expectedVulnKeywords = listOf("misconfig", "konfigurasi", "cors", "header", "hsts", "csp", "cwe-942", "cwe-16"),
            expectedComponent = "HTTP Response Headers (lab://portal.local)",
            expectedComponentKeywords = listOf("header", "cors", "portal", "http", "server"),
            insecureReasonKeywords = listOf("wildcard", "origin", "credentials", "hsts", "csp", "frame", "missing", "tidak ada"),
            evidenceKeywords = listOf("access-control-allow-origin", "acao", "credentials", "strict-transport-security", "csp", "x-powered-by"),
            remediationKeywords = listOf("allowlist", "hsts", "csp", "nosniff", "frame-ancestors", "vary", "hapus banner"),
            cweId = "CWE-942",
            owaspRef = "A05:2021 Security Misconfiguration",
            scenarioDescription = LocalizedText(
                "Sebuah portal web simulasi memantulkan header Origin acak dengan credentials aktif serta tidak menyertakan header keamanan dasar.",
                "A simulated web portal echoes arbitrary Origins with credentials enabled and omits baseline security headers."
            ),
            guidedWalkthrough = LocalizedText(
                "1. Tinjau setiap header respons HTTP.\n2. Periksa kombinasi Access-Control-Allow-Origin dan Access-Control-Allow-Credentials.\n3. Catat header keamanan utama yang hilang.",
                "1. Read each HTTP response header.\n2. Examine the ACAO + ACAC combination.\n3. List missing baseline security headers."
            ),
            investigationObjectives = LocalizedText(
                "Sebutkan kesalahan konfigurasi utama, bukti header yang diamati, dan daftar perbaikan hardening.",
                "List the primary misconfigurations, header evidence, and hardening fixes."
            ),
            simulatedEnvironmentLabel = "TRAINING / SIMULATED — lab://portal.local",
            simulatedBehavior = "GET / (Origin: https://probe.invalid)\nHTTP/1.1 200 OK\nAccess-Control-Allow-Origin: https://probe.invalid\nAccess-Control-Allow-Credentials: true\nX-Powered-By: DemoStack/1.0\n(No HSTS, CSP, X-Content-Type-Options, or X-Frame-Options)",
            simulatedEvidence = "Server echoed untrusted Origin alongside ACAC: true, disclosed X-Powered-By, and omitted HSTS/CSP/XCTO/XFO.",
            sourceCodeSnippet = """
                // Misconfigured middleware
                res.setHeader("Access-Control-Allow-Origin", req.headers.origin)
                res.setHeader("Access-Control-Allow-Credentials", "true")
            """.trimIndent(),
            fixedCodeSnippet = """
                val allowlist = setOf("https://portal.example.org")
                if (req.origin in allowlist) {
                    res.setHeader("Access-Control-Allow-Origin", req.origin)
                    res.setHeader("Vary", "Origin")
                    res.setHeader("Access-Control-Allow-Credentials", "true")
                }
                res.setHeader("Strict-Transport-Security", "max-age=31536000; includeSubDomains")
                res.setHeader("X-Content-Type-Options", "nosniff")
                res.setHeader("Content-Security-Policy", "default-src 'self'; frame-ancestors 'none'")
            """.trimIndent(),
            rootCause = LocalizedText(
                "Middleware memantulkan Origin tanpa allowlist dan server belum dikonfigurasi header pertahanan standar.",
                "Middleware reflects Origin without allowlisting and omits standard defensive headers."
            ),
            whyInsecure = LocalizedText(
                "Situs eksternal dapat membaca respons berautentikasi lintas origin dan browser kehilangan perlindungan HSTS/CSP/anti-clickjacking.",
                "Untrusted origins can read credentialed responses and browsers lose HSTS/CSP/clickjacking protection."
            ),
            howToRecognize = LocalizedText(
                "Periksa respons terhadap probe Origin sintetis dan cek daftar header keamanan.",
                "Check responses to a harmless synthetic Origin probe and inspect defensive headers."
            ),
            safeVerificationInLab = LocalizedText(
                "Pastikan Origin tidak tepercaya tidak lagi dipantulkan dan HSTS/CSP/nosniff muncul di respons.",
                "Confirm untrusted Origins are not echoed and HSTS/CSP/nosniff appear."
            ),
            recommendedRemediation = LocalizedText(
                "Gunakan allowlist CORS ketat + Vary: Origin, sembunyikan X-Powered-By, dan aktifkan HSTS/CSP/nosniff/XFO.",
                "Enforce an exact CORS allowlist + Vary: Origin, remove X-Powered-By, and enable HSTS/CSP/nosniff/XFO."
            ),
            howToVerifyRemediation = LocalizedText(
                "Lakukan pemeriksaan ulang header menggunakan modul Header & Active Web Testing pada aplikasi utama.",
                "Re-run header verification using the main app's Header & Active Web Testing modules."
            ),
            references = listOf("CWE-942", "CWE-16", "OWASP A05:2021"),
            hints = listOf(
                LabHint(1, LocalizedText("Petunjuk 1: Konsep", "Hint 1: Concept"), LocalizedText("Perhatikan kebijakan lintas situs (CORS) dan header perlindungan browser.", "Look closely at cross-origin (CORS) policy and browser defense headers.")),
                LabHint(2, LocalizedText("Petunjuk 2: Bukti", "Hint 2: Evidence"), LocalizedText("Bandingkan Origin permintaan dengan Access-Control-Allow-Origin pada balasan.", "Compare the request Origin to the echoed Access-Control-Allow-Origin header.")),
                LabHint(3, LocalizedText("Petunjuk 3: Langkah Berikutnya", "Hint 3: Next Step"), LocalizedText("Catat juga header apa yang hilang (HSTS, CSP, XCTO, XFO).", "Also list which defensive headers are missing (HSTS, CSP, XCTO, XFO).")),
                LabHint(4, LocalizedText("Petunjuk 4: Arah Perbaikan", "Hint 4: Direction"), LocalizedText("Ini Security Misconfiguration (CWE-942). Gunakan allowlist CORS ketat dan aktifkan header standar.", "Security Misconfiguration (CWE-942). Apply a strict CORS allowlist and standard headers."))
            ),
            relatedLessonId = "les_int_headers"
        ),
        LabScenario(
            id = "scn_api_insecure",
            title = LocalizedText("API Data Pelanggan Berlebih (Sintetis)", "Synthetic Excessive API Exposure"),
            category = LabCategory.API_SECURITY,
            difficulty = LabLevel.INTERMEDIATE,
            hasVulnerability = true,
            expectedVulnType = "Insecure API Behavior (Excessive Data Exposure)",
            expectedVulnKeywords = listOf("api", "excessive", "exposure", "paparan", "data", "cache", "cwe-200", "cwe-524"),
            expectedComponent = "GET /api/v1/member (memberEndpoint)",
            expectedComponentKeywords = listOf("member", "api", "endpoint", "json"),
            insecureReasonKeywords = listOf("passwordhash", "internal", "dto", "cache", "no-store", "berlebih", "sensitive"),
            evidenceKeywords = listOf("passwordhash", "recoverycode", "internalnote", "cache-control", "public", "json"),
            remediationKeywords = listOf("dto", "projection", "no-store", "hapus", "remove", "filter", "minimal"),
            cweId = "CWE-200",
            owaspRef = "OWASP API3:2023 Excessive Data Exposure",
            scenarioDescription = LocalizedText(
                "Halaman profil hanya menampilkan nama anggota, tetapi API JSON mengembalikan seluruh kolom database termasuk hash password sintetis dan Cache-Control: public.",
                "The profile screen only needs display name, yet the JSON API returns full database records including a synthetic password hash and Cache-Control: public."
            ),
            guidedWalkthrough = LocalizedText(
                "1. Bandingkan data yang dibutuhkan UI vs. JSON yang dikembalikan.\n2. Periksa header Cache-Control.\n3. Rancang respons DTO minimal.",
                "1. Compare what the UI needs vs. the JSON returned.\n2. Inspect the Cache-Control header.\n3. Design a minimal DTO response."
            ),
            investigationObjectives = LocalizedText(
                "Tentukan masalah API ini, kolom sensitif yang bocor, dan rekomendasi perbaikannya.",
                "Identify the API issue, exposed sensitive fields, and remediation."
            ),
            simulatedEnvironmentLabel = "TRAINING / SIMULATED — lab://api.local/v1/member",
            simulatedBehavior = "HTTP/1.1 200 OK\nContent-Type: application/json\nCache-Control: public, max-age=3600\n{\"id\":\"m1\",\"name\":\"Rina Demo\",\"passwordHash\":\"\$2b\$demo\",\"internalNote\":\"tier-audit\"}",
            simulatedEvidence = "JSON payload includes synthetic 'passwordHash' and 'internalNote' with 'Cache-Control: public'.",
            sourceCodeSnippet = """
                fun getMember(uid: String): Response {
                    return Response.json(db.rawMemberEntity(uid))
                }
            """.trimIndent(),
            fixedCodeSnippet = """
                data class MemberPublicDto(val id: String, val name: String)
                fun getMember(uid: String): Response {
                    val m = db.rawMemberEntity(uid)
                    return Response.json(MemberPublicDto(m.id, m.name))
                        .header("Cache-Control", "no-store")
                }
            """.trimIndent(),
            rootCause = LocalizedText(
                "API menserialisasi entity database mentah langsung ke klien dan mengizinkan caching publik.",
                "The API serializes raw database entities directly to clients and permits public caching."
            ),
            whyInsecure = LocalizedText(
                "Siapa pun yang melihat respons atau cache proxy bersama dapat memperoleh atribut internal dan hash sensitif.",
                "Proxy caches or API callers receive internal notes and sensitive authentication fields."
            ),
            howToRecognize = LocalizedText(
                "Periksa JSON respons API untuk field rahasia/internal yang tidak dipakai UI dan cek header Cache-Control.",
                "Audit JSON payloads for unneeded internal fields and inspect Cache-Control headers."
            ),
            safeVerificationInLab = LocalizedText(
                "Pastikan hanya 'id' dan 'name' yang muncul pada DTO dan header bernilai 'no-store'.",
                "Verify only 'id' and 'name' appear in JSON and Cache-Control is 'no-store'."
            ),
            recommendedRemediation = LocalizedText(
                "Gunakan DTO projection minimal dan emit header Cache-Control: no-store pada data privat.",
                "Use minimal DTO projections and emit Cache-Control: no-store on private responses."
            ),
            howToVerifyRemediation = LocalizedText(
                "Tambahkan tes kontrak API yang menolak kemunculan field passwordHash pada respons.",
                "Add API contract tests asserting sensitive fields are never serialized."
            ),
            references = listOf("CWE-200", "CWE-524", "OWASP API Security Top 10"),
            hints = listOf(
                LabHint(1, LocalizedText("Petunjuk 1: Konsep", "Hint 1: Concept"), LocalizedText("Periksa apakah API mengirim terlalu banyak data dibanding kebutuhan tampilan.", "Check if the API returns more fields than the UI needs.")),
                LabHint(2, LocalizedText("Petunjuk 2: Bukti", "Hint 2: Evidence"), LocalizedText("Lihat field JSON 'passwordHash' dan header 'Cache-Control: public'.", "Look at 'passwordHash' in JSON and 'Cache-Control: public'.")),
                LabHint(3, LocalizedText("Petunjuk 3: Langkah Berikutnya", "Hint 3: Next Step"), LocalizedText("Bagaimana membatasi kolom apa saja yang dikirim ke klien?", "How do you restrict which columns are serialized to clients?")),
                LabHint(4, LocalizedText("Petunjuk 4: Arah Perbaikan", "Hint 4: Direction"), LocalizedText("Buat DTO khusus (id, name) dan set 'Cache-Control: no-store'.", "Return a minimal DTO (id, name) and set 'Cache-Control: no-store'."))
            ),
            relatedLessonId = "les_int_api"
        ),
        LabScenario(
            id = "scn_info_exposure",
            title = LocalizedText("Kebocoran Stack Trace & robots.txt (Sintetis)", "Synthetic Stack Trace & robots.txt Leak"),
            category = LabCategory.SECURITY_CONFIGURATION,
            difficulty = LabLevel.BEGINNER,
            hasVulnerability = true,
            expectedVulnType = "Information Exposure",
            expectedVulnKeywords = listOf("info", "exposure", "paparan", "stack trace", "cwe-200", "cwe-209", "robots", "debug"),
            expectedComponent = "HTTP 500 error handler & /robots.txt",
            expectedComponentKeywords = listOf("500", "error", "robots", "stack", "debug", "handler"),
            insecureReasonKeywords = listOf("debug", "stack trace", "path", "internal", "versi", "version", "bocor", "leak"),
            evidenceKeywords = listOf("traceback", "stack", "robots.txt", "/internal-admin", "500", "debug=true"),
            remediationKeywords = listOf("generic", "umum", "debug=false", "matikan debug", "server-side log", "autentikasi"),
            cweId = "CWE-209",
            owaspRef = "A05:2021 Security Misconfiguration",
            scenarioDescription = LocalizedText(
                "Saat terjadi kesalahan di lab simulasi, server menampilkan stack trace lengkap berisi path file internal dan robots.txt mencantumkan rute admin rahasia.",
                "On error, the simulated server prints a full stack trace with internal file paths while robots.txt lists hidden admin paths."
            ),
            guidedWalkthrough = LocalizedText(
                "1. Periksa respons HTTP 500 yang diterima.\n2. Tinjau isi file /robots.txt.\n3. Bedakan logging aman di server vs. menampilkan detail ke publik.",
                "1. Inspect the HTTP 500 response body.\n2. Read /robots.txt.\n3. Separate server-side logging from public error output."
            ),
            investigationObjectives = LocalizedText(
                "Identifikasi jenis paparan informasi, bukti teknis, dan rekomendasi perbaikan.",
                "Identify the information exposure type, technical evidence, and fix."
            ),
            simulatedEnvironmentLabel = "TRAINING / SIMULATED — lab://app.local/robots.txt",
            simulatedBehavior = "GET /robots.txt -> 200\n  Disallow: /internal-admin-backup/\nGET /report?id=bad -> 500\n  Traceback (most recent call last): File \"/srv/demo/app.py\", line 42",
            simulatedEvidence = "Public 500 response exposes internal path '/srv/demo/app.py' and robots.txt discloses '/internal-admin-backup/'.",
            sourceCodeSnippet = """
                app.config["DEBUG"] = True
                # Returns full traceback directly to HTTP client
            """.trimIndent(),
            fixedCodeSnippet = """
                app.config["DEBUG"] = False
                # Log stack trace server-side only; return generic JSON {"error": "Internal error"}
            """.trimIndent(),
            rootCause = LocalizedText(
                "Mode debug aktif di produksi dan mengandalkan robots.txt untuk menyembunyikan rute internal.",
                "Debug mode is enabled in production and internal routes are listed in public robots.txt."
            ),
            whyInsecure = LocalizedText(
                "Memudahkan pengintaian struktur internal, nama file, versi pustaka, dan endpoint admin.",
                "Helps reconnaissance of internal paths, framework stack, and admin endpoints."
            ),
            howToRecognize = LocalizedText(
                "Cari stack trace, nama file sistem, banner versi, atau Disallow sensitif di robots.txt.",
                "Look for stack traces, system paths, version banners, or sensitive Disallow lines in robots.txt."
            ),
            safeVerificationInLab = LocalizedText(
                "Ubah DEBUG ke False dan pastikan error 500 hanya mengirim pesan umum.",
                "Set DEBUG to False and verify 500 responses return only a generic message."
            ),
            recommendedRemediation = LocalizedText(
                "Matikan mode debug, kirim pesan error generik ke klien, dan lindungi semua rute internal dengan autentikasi.",
                "Disable debug mode, return generic errors, and protect internal routes with authentication."
            ),
            howToVerifyRemediation = LocalizedText(
                "Picu error terkendali di staging dan pastikan respons publik bebas path internal.",
                "Trigger a controlled error in staging and confirm zero internal paths appear."
            ),
            references = listOf("CWE-209", "CWE-200", "OWASP A05:2021"),
            hints = listOf(
                LabHint(1, LocalizedText("Petunjuk 1: Konsep", "Hint 1: Concept"), LocalizedText("Apakah pengguna publik seharusnya melihat path file server dan rute admin?", "Should public visitors see server file paths or admin route hints?")),
                LabHint(2, LocalizedText("Petunjuk 2: Bukti", "Hint 2: Evidence"), LocalizedText("Periksa Traceback pada respons 500 dan baris Disallow di robots.txt.", "Check the Traceback in the 500 response and Disallow in robots.txt.")),
                LabHint(3, LocalizedText("Petunjuk 3: Langkah Berikutnya", "Hint 3: Next Step"), LocalizedText("Di mana seharusnya stack trace dicatat?", "Where should detailed stack traces be logged instead?")),
                LabHint(4, LocalizedText("Petunjuk 4: Arah Perbaikan", "Hint 4: Direction"), LocalizedText("Ini Information Exposure (CWE-209). Matikan DEBUG=True dan kirim pesan error umum.", "Information Exposure (CWE-209). Disable DEBUG=True and return generic errors."))
            ),
            relatedLessonId = "les_beg_misconfig"
        ),
        LabScenario(
            id = "scn_insecure_code",
            title = LocalizedText("Konfigurasi & Hash Lemah di Kode (Sintetis)", "Synthetic Insecure Source Code Patterns"),
            category = LabCategory.SOURCE_CODE_SECURITY,
            difficulty = LabLevel.ADVANCED,
            hasVulnerability = true,
            expectedVulnType = "Insecure Source Code (Hardcoded Secret & Weak Hash)",
            expectedVulnKeywords = listOf("secret", "hardcoded", "md5", "hash", "crypto", "kripto", "cwe-798", "cwe-328"),
            expectedComponent = "AuthConfig.kt (hashPassword / apiKey)",
            expectedComponentKeywords = listOf("authconfig", "hashpassword", "apikey", "md5", "code"),
            insecureReasonKeywords = listOf("hardcoded", "md5", "collision", "rahasia", "secret", "argon2", "bcrypt", "env"),
            evidenceKeywords = listOf("apikey", "md5", "messagedigest", "demo_secret", "authconfig"),
            remediationKeywords = listOf("env", "secret manager", "buildconfig", "argon2", "bcrypt", "scrypt", "sha-256"),
            cweId = "CWE-798",
            owaspRef = "A02/A07:2021",
            scenarioDescription = LocalizedText(
                "Saat meninjau file AuthConfig.kt sintetis, Anda menemukan konstanta mirip kredensial dan hashing password memakai MD5.",
                "Reviewing synthetic AuthConfig.kt reveals a hardcoded credential constant and MD5 password hashing."
            ),
            guidedWalkthrough = LocalizedText(
                "1. Pindai nilai literal rahasia yang ditulis langsung.\n2. Periksa algoritma hash pada hashPassword().\n3. Rancang perbaikan aman untuk keduanya.",
                "1. Spot the literal credential in code.\n2. Inspect the hash algorithm in hashPassword().\n3. Propose fixes for both issues."
            ),
            investigationObjectives = LocalizedText(
                "Identifikasi minimal satu masalah utama (rahasia hardcoded atau MD5), buktinya, dan pengganti yang aman.",
                "Identify the core flaws (hardcoded secret / MD5), evidence, and safe replacements."
            ),
            simulatedEnvironmentLabel = "TRAINING / SIMULATED — lab://repo/AuthConfig.kt",
            simulatedBehavior = "Static code review exercise (completely offline; no real credentials used).",
            simulatedEvidence = "Line 2 defines literal apiKey string; Line 5 uses MessageDigest.getInstance(\"MD5\") for passwords.",
            sourceCodeSnippet = """
                object AuthConfig {
                    const val apiKey = "SYNTHETIC_DEMO_KEY_NOT_REAL_1234"
                    fun hashPassword(pw: String): ByteArray =
                        java.security.MessageDigest.getInstance("MD5").digest(pw.toByteArray())
                }
            """.trimIndent(),
            fixedCodeSnippet = """
                object AuthConfig {
                    val apiKey: String = System.getenv("SERVICE_API_KEY").orEmpty()
                    // Use Argon2id / bcrypt / scrypt via vetted password hashing library
                }
            """.trimIndent(),
            rootCause = LocalizedText(
                "Kunci ditanam permanen di repositori kode dan password di-hash dengan algoritma MD5 yang cepat serta tidak aman.",
                "Secrets are committed directly into source code and passwords use weak, unsalted MD5."
            ),
            whyInsecure = LocalizedText(
                "Siapa pun yang membaca repositori/APK dapat mengekstrak kunci, dan hash MD5 dapat dipecahkan sangat cepat.",
                "Repository/APK viewers can extract keys and crack unsalted MD5 hashes rapidly."
            ),
            howToRecognize = LocalizedText(
                "Gunakan static analyzer lokal untuk mencari literal secret/key dan penggunaan MD5/SHA-1.",
                "Use local static analyzers to flag literal secrets and MD5/SHA-1 calls."
            ),
            safeVerificationInLab = LocalizedText(
                "Jalankan ulang penganalisis statis lokal pada kode perbaikan untuk memastikan peringatan hilang.",
                "Re-run the local static analyzer on the fixed snippet to confirm warnings clear."
            ),
            recommendedRemediation = LocalizedText(
                "Gunakan secret manager/environment variable dan ganti MD5 dengan Argon2id atau bcrypt.",
                "Use secret managers/environment variables and replace MD5 with Argon2id or bcrypt."
            ),
            howToVerifyRemediation = LocalizedText(
                "Pastikan pre-commit secret scan bersih dan tes autentikasi menggunakan library password hash modern.",
                "Confirm secret scanners pass and password hashing uses a modern adaptive algorithm."
            ),
            references = listOf("CWE-798", "CWE-328", "OWASP Password Storage Cheat Sheet"),
            hints = listOf(
                LabHint(1, LocalizedText("Petunjuk 1: Konsep", "Hint 1: Concept"), LocalizedText("Periksa dua praktik berisiko: penyimpanan kunci dan algoritma hash.", "Check two risky habits: secret storage and hashing algorithm choice.")),
                LabHint(2, LocalizedText("Petunjuk 2: Bukti", "Hint 2: Evidence"), LocalizedText("Fokus pada baris const val apiKey dan MessageDigest.getInstance(\"MD5\").", "Focus on const val apiKey and MessageDigest.getInstance(\"MD5\").")),
                LabHint(3, LocalizedText("Petunjuk 3: Langkah Berikutnya", "Hint 3: Next Step"), LocalizedText("Apakah MD5 cocok untuk kata sandi?", "Is MD5 safe for storing passwords?")),
                LabHint(4, LocalizedText("Petunjuk 4: Arah Perbaikan", "Hint 4: Direction"), LocalizedText("Pindahkan rahasia ke environment/secret manager dan gunakan Argon2id/bcrypt.", "Move secrets to env/secret manager and switch to Argon2id/bcrypt."))
            ),
            relatedLessonId = "les_adv_code_review"
        ),
        LabScenario(
            id = "scn_clean_control",
            title = LocalizedText("Endpoint Profil Terkeraskan (Uji Kontrol)", "Hardened Profile Endpoint (Control)"),
            category = LabCategory.SECURITY_CONFIGURATION,
            difficulty = LabLevel.ADVANCED,
            hasVulnerability = false,
            expectedVulnType = "No Vulnerability Found",
            expectedVulnKeywords = listOf("none", "tidak ada", "aman", "safe", "secure", "clean", "bersih"),
            expectedComponent = "GET /api/v2/profile",
            expectedComponentKeywords = listOf("profile", "v2", "api", "endpoint"),
            insecureReasonKeywords = listOf("secure", "aman", "parameter", "owner", "no-store", "hsts", "csp", "terverifikasi"),
            evidenceKeywords = listOf("hsts", "csp", "no-store", "nosniff", "owner_id", "prepared", "samesite"),
            remediationKeywords = listOf("pertahankan", "maintain", "monitor", "audit", "aman", "no action", "tidak perlu"),
            cweId = "N/A",
            owaspRef = "Verified Baseline",
            scenarioDescription = LocalizedText(
                "Penting bagi peneliti etis untuk tidak selalu menganggap setiap sistem rentan. Periksa endpoint berikut secara objektif!",
                "Ethical researchers must recognize secure implementations too. Inspect the endpoint below objectively!"
            ),
            guidedWalkthrough = LocalizedText(
                "1. Cek query kepemilikan.\n2. Periksa header respons HTTP dan atribut Set-Cookie.\n3. Putuskan secara jujur apakah ada kerentanan nyata.",
                "1. Check the ownership query.\n2. Review HTTP response headers and Set-Cookie flags.\n3. Decide honestly whether a real vulnerability exists."
            ),
            investigationObjectives = LocalizedText(
                "Nilai apakah endpoint ini memiliki kerentanan atau sudah aman sesuai praktik terbaik, lalu dukung dengan bukti.",
                "Assess whether this endpoint is vulnerable or properly hardened, backed by evidence."
            ),
            simulatedEnvironmentLabel = "TRAINING / SIMULATED — lab://hardened.local/api/v2/profile",
            simulatedBehavior = "HTTP/1.1 200 OK (TLS 1.3)\nStrict-Transport-Security: max-age=31536000; includeSubDomains\nContent-Security-Policy: default-src 'self'; frame-ancestors 'none'\nX-Content-Type-Options: nosniff\nCache-Control: no-store\nSet-Cookie: sid=DEMO; Secure; HttpOnly; SameSite=Strict\nBody: {\"id\":\"u1\",\"displayName\":\"Budi Demo\"}",
            simulatedEvidence = "All defensive headers present, minimal DTO returned, cookie secured, parameterized query enforces owner_id == verifiedUid.",
            sourceCodeSnippet = """
                fun getProfile(id: String, verifiedUid: String): ProfileDto? {
                    return db.queryOne(
                        "SELECT id, display_name FROM profiles WHERE id = ? AND owner_id = ?",
                        arrayOf(id, verifiedUid)
                    )
                }
            """.trimIndent(),
            fixedCodeSnippet = """
                // Already follows defensive best practices — maintain via regression testing!
            """.trimIndent(),
            rootCause = LocalizedText(
                "Tidak ditemukan kerentanan pada bukti simulasi ini.",
                "No vulnerability was found in this simulated evidence."
            ),
            whyInsecure = LocalizedText(
                "Endpoint menerapkan query berparameter, filter kepemilikan, DTO minimal, cookie aman, dan header lengkap.",
                "The endpoint uses parameterized queries, ownership checks, minimal DTO, hardened cookies, and full headers."
            ),
            howToRecognize = LocalizedText(
                "Tandai 'Tidak ada kerentanan' jika bukti teknis menunjukkan kontrol keamanan sudah terpasang lengkap.",
                "Report 'No vulnerability' when technical evidence confirms core controls are properly enforced."
            ),
            safeVerificationInLab = LocalizedText(
                "Pastikan tes regresi keamanan rutin tetap berjalan untuk mendeteksi perubahan di masa depan.",
                "Keep automated regression tests running to catch future configuration drift."
            ),
            recommendedRemediation = LocalizedText(
                "Tidak perlu perbaikan darurat. Pertahankan kontrol melalui tinjauan kode dan monitoring berkala.",
                "No urgent fix required. Maintain controls through code reviews and periodic audits."
            ),
            howToVerifyRemediation = LocalizedText(
                "Jalankan asesmen berkala guna memastikan tidak terjadi regresi.",
                "Re-run periodic assessments to confirm no regressions appear."
            ),
            references = listOf("OWASP ASVS", "Defense-in-Depth Baseline"),
            hints = listOf(
                LabHint(1, LocalizedText("Petunjuk 1: Konsep", "Hint 1: Concept"), LocalizedText("Jangan berasumsi setiap latihan selalu memiliki celah — periksa buktinya dengan jujur.", "Do not assume every exercise is vulnerable — judge the evidence objectively.")),
                LabHint(2, LocalizedText("Petunjuk 2: Bukti", "Hint 2: Evidence"), LocalizedText("Cek query SQL, owner_id, DTO JSON, cookie flags, dan header HSTS/CSP.", "Check the SQL query, owner_id, JSON DTO, cookie flags, and HSTS/CSP headers.")),
                LabHint(3, LocalizedText("Petunjuk 3: Langkah Berikutnya", "Hint 3: Next Step"), LocalizedText("Apakah ada satu saja kontrol keamanan utama yang terlewat?", "Is any core security control missing here?")),
                LabHint(4, LocalizedText("Petunjuk 4: Arah Perbaikan", "Hint 4: Direction"), LocalizedText("Ini adalah skenario kontrol yang sudah diperkeras (tidak ada kerentanan).", "This is a hardened control scenario (no vulnerability present)."))
            ),
            relatedLessonId = "les_adv_methodology"
        )
    )

    fun scenarioById(id: String): LabScenario? = scenarios.firstOrNull { it.id == id }
}
