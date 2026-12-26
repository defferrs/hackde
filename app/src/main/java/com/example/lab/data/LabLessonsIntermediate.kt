package com.example.lab.data

object LabLessonsIntermediate {
    val lessons: List<LabLesson> = listOf(
        LabLesson(
            id = "les_int_sqli",
            level = LabLevel.INTERMEDIATE,
            category = LabCategory.WEB_SECURITY,
            title = LocalizedText("Konsep SQL Injection", "SQL Injection Concepts"),
            estimatedMinutes = 10,
            cweRefs = listOf("CWE-89"),
            owaspRef = "A03:2021 Injection",
            learningObjectives = LocalizedText(
                "• Memahami mengapa penggabungan string SQL berbahaya.\n• Mengetahui cara mencegahnya dengan parameterized query.",
                "• Understand why SQL string concatenation is dangerous.\n• Learn how parameterized queries prevent it."
            ),
            simpleExplanation = LocalizedText(
                "SQL Injection terjadi saat aplikasi mencampur teks yang diketik pengguna langsung ke dalam kalimat perintah database, sehingga input pengguna dapat mengubah arti perintah tersebut.",
                "SQL Injection happens when an app glues user text directly into a database command, allowing input to alter the command's meaning."
            ),
            technicalExplanation = LocalizedText(
                "Saat query dibangun dengan konkatenasi (mis. \"WHERE user='\" + input + \"'\"), batas antara kode SQL dan data hilang. Prepared statements memisahkan struktur perintah dari nilai parameter.",
                "String concatenation removes the boundary between SQL syntax and data values. Prepared statements bind input strictly as data."
            ),
            visualExample = """
                Unsafe: "SELECT id FROM accounts WHERE email = '" + email + "'"
                Safe  : "SELECT id FROM accounts WHERE email = ?"  (bind: [email])
            """.trimIndent(),
            safeDemonstration = LocalizedText(
                "Selidiki kode sumber dan log simulasi sintetis di skenario SQL Injection Practice Lab (tanpa payload destruktif).",
                "Investigate the synthetic source snippet and query trace in the Practice Lab SQL Injection scenario."
            ),
            commonMistakes = LocalizedText(
                "Hanya memfilter kata kunci tertentu (blocklist) alih-alih memakai parameterized query.",
                "Relying on keyword blocklists instead of parameterized queries."
            ),
            defensiveDetection = LocalizedText(
                "Tinjau kode untuk konkatenasi string SQL, gunakan static analysis, dan amati error database (SQLSTATE) yang tidak ditangani.",
                "Review source code for SQL concatenation, run static analysis, and watch for unhandled SQLSTATE error leaks."
            ),
            remediationGuidance = LocalizedText(
                "Gunakan prepared statements/ORM terparameterisasi, validasi tipe data, dan akun database berhak minimum.",
                "Use prepared statements or parameterized ORMs, validate input types, and apply least-privilege DB accounts."
            ),
            knowledgeCheck = LabKnowledgeCheck(
                question = LocalizedText(
                    "Mitigasi utama terbaik untuk mencegah SQL Injection adalah...",
                    "The strongest primary defense against SQL Injection is..."
                ),
                optionsId = listOf("Menyembunyikan kotak input", "Parameterized query / prepared statement", "Mengganti warna form", "Memakai HTTP polos"),
                optionsEn = listOf("Hiding the input box", "Parameterized queries / prepared statements", "Changing form color", "Using plaintext HTTP"),
                correctIndex = 1,
                explanation = LocalizedText(
                    "Prepared statements memastikan input pengguna selalu diperlakukan sebagai data, bukan sintaks SQL.",
                    "Prepared statements ensure user input is strictly treated as data, never SQL syntax."
                )
            ),
            relatedScenarioId = "scn_sqli",
            relatedChallengeId = "chl_int_sqli"
        ),
        LabLesson(
            id = "les_int_xss",
            level = LabLevel.INTERMEDIATE,
            category = LabCategory.WEB_SECURITY,
            title = LocalizedText("Konsep Cross-Site Scripting (XSS)", "Cross-Site Scripting (XSS) Concepts"),
            estimatedMinutes = 9,
            cweRefs = listOf("CWE-79"),
            owaspRef = "A03:2021 Injection",
            learningObjectives = LocalizedText(
                "• Membedakan XSS Reflected, Stored, dan DOM-based secara konsep.\n• Memahami pentingnya output encoding dan CSP.",
                "• Understand Reflected, Stored, and DOM-based XSS conceptually.\n• Learn the role of output encoding and CSP."
            ),
            simpleExplanation = LocalizedText(
                "XSS terjadi ketika halaman web menampilkan teks dari pengguna apa adanya ke dalam HTML tanpa membungkusnya sebagai teks biasa, sehingga browser bisa keliru menganggapnya sebagai instruksi skrip.",
                "XSS occurs when a page renders user text directly into HTML as markup instead of plain text, letting the browser confuse data with script instructions."
            ),
            technicalExplanation = LocalizedText(
                "Sink DOM berbahaya seperti innerHTML, document.write, atau dangerouslySetInnerHTML harus diganti dengan textContent atau template engine auto-escaping. Content-Security-Policy (CSP) memberi lapisan pertahanan tambahan.",
                "Unsafe sinks like innerHTML, document.write, or dangerouslySetInnerHTML should be replaced with textContent or auto-escaping templates. CSP provides defense-in-depth."
            ),
            visualExample = """
                Unsafe: preview.innerHTML = userComment;
                Safe  : preview.textContent = userComment;  // Treated strictly as text
            """.trimIndent(),
            safeDemonstration = LocalizedText(
                "Uji analisis manual Anda pada skenario XSS sintetis di Practice Lab dengan memeriksa bagaimana teks komentar dirender.",
                "Practice manual detection in the synthetic XSS scenario by inspecting how comment text is rendered."
            ),
            commonMistakes = LocalizedText(
                "Menganggap refleksi teks biasa pasti XSS — output encoding yang benar membuat refleksi tetap aman.",
                "Assuming any reflected string is automatically XSS — proper output encoding keeps plain reflection safe."
            ),
            defensiveDetection = LocalizedText(
                "Periksa kode untuk sink HTML mentah, cek indikator refleksi kanari alfanumerik aman, dan tinjau header CSP.",
                "Audit code for raw HTML sinks, check benign alphanumeric canary reflection indicators, and inspect CSP headers."
            ),
            remediationGuidance = LocalizedText(
                "Lakukan context-aware output encoding, gunakan binding aman, set HttpOnly pada cookie, dan terapkan CSP ketat.",
                "Apply context-aware output encoding, use safe text bindings, set HttpOnly cookies, and enforce strict CSP."
            ),
            knowledgeCheck = LabKnowledgeCheck(
                question = LocalizedText(
                    "Properti DOM manakah yang aman untuk menampilkan teks pengguna tanpa mengeksekusi HTML?",
                    "Which DOM property safely displays user text without parsing HTML?"
                ),
                optionsId = listOf("innerHTML", "outerHTML", "textContent", "document.write"),
                optionsEn = listOf("innerHTML", "outerHTML", "textContent", "document.write"),
                correctIndex = 2,
                explanation = LocalizedText(
                    "textContent memasukkan data sebagai teks murni sehingga tag HTML tidak diparsing sebagai kode.",
                    "textContent inserts data as literal text so HTML markup is never parsed."
                )
            ),
            relatedScenarioId = "scn_xss",
            relatedChallengeId = "chl_int_xss"
        ),
        LabLesson(
            id = "les_int_csrf",
            level = LabLevel.INTERMEDIATE,
            category = LabCategory.WEB_SECURITY,
            title = LocalizedText("Cross-Site Request Forgery (CSRF)", "Cross-Site Request Forgery (CSRF)"),
            estimatedMinutes = 8,
            cweRefs = listOf("CWE-352"),
            owaspRef = "A01:2021 Broken Access Control",
            learningObjectives = LocalizedText(
                "• Memahami bagaimana situs lain bisa memicu permintaan atas nama sesi yang sedang aktif.\n• Mengenali perlindungan anti-CSRF token dan SameSite.",
                "• Understand how another site can trigger requests using an active session.\n• Recognize anti-CSRF tokens and SameSite cookie defenses."
            ),
            simpleExplanation = LocalizedText(
                "Jika browser otomatis melampirkan cookie login setiap kali ada permintaan ke bank Anda, situs lain bisa mencoba mengirim formulir tersembunyi tanpa sepengetahuan Anda. Token anti-CSRF menjadi 'kode sandi sekali pakai' dari halaman asli.",
                "Because browsers attach cookies automatically, another site might trigger a hidden form submission. An anti-CSRF token acts like a secret stamp proving the form came from the real app."
            ),
            technicalExplanation = LocalizedText(
                "Endpoint pengubah status (POST/PUT/DELETE) yang mengandalkan cookie sesi harus memvalidasi synchronizer token acak di server serta menerapkan SameSite=Lax/Strict dan pemeriksaan header Origin.",
                "State-changing endpoints using cookies must validate server-generated synchronizer tokens, enforce SameSite=Lax/Strict, and verify Origin headers."
            ),
            visualExample = """
                <form method="POST" action="/profile/email">
                  <input type="hidden" name="_csrf" value="[SERVER_VERIFIED_TOKEN]" />
                </form>
            """.trimIndent(),
            safeDemonstration = LocalizedText(
                "Inspeksi formulir HTML sintetis di skenario CSRF pada Practice Lab untuk mencari apakah token perlindungan ada.",
                "Inspect the synthetic HTML form in the Practice Lab CSRF scenario to check for protection tokens."
            ),
            commonMistakes = LocalizedText(
                "Melakukan aksi perubahan data menggunakan permintaan GET atau tidak memvalidasi token di server.",
                "Performing state-changing actions via GET requests or skipping server-side token checks."
            ),
            defensiveDetection = LocalizedText(
                "Periksa apakah form POST memiliki hidden anti-CSRF token dan apakah cookie sesi memakai SameSite.",
                "Check whether POST forms include hidden anti-CSRF fields and whether session cookies set SameSite."
            ),
            remediationGuidance = LocalizedText(
                "Tambahkan anti-CSRF token tervalidasi server, gunakan SameSite=Lax/Strict, dan verifikasi header Origin/Referer.",
                "Add server-validated anti-CSRF tokens, set SameSite=Lax/Strict, and check Origin/Referer headers."
            ),
            knowledgeCheck = LabKnowledgeCheck(
                question = LocalizedText(
                    "Kombinasi pertahanan paling kuat terhadap CSRF adalah...",
                    "The strongest combined defense against CSRF is..."
                ),
                optionsId = listOf("Menambah ukuran font", "Anti-CSRF token + SameSite cookie", "Menggunakan metode GET untuk hapus data", "Menghapus HTTPS"),
                optionsEn = listOf("Increasing font size", "Anti-CSRF tokens + SameSite cookies", "Using GET for deletes", "Disabling HTTPS"),
                correctIndex = 1,
                explanation = LocalizedText(
                    "Token unik tervalidasi server bersama SameSite cookie memastikan permintaan berasal dari antarmuka sah.",
                    "Server-verified tokens paired with SameSite cookies confirm requests originate from the legitimate app."
                )
            ),
            relatedScenarioId = "scn_csrf",
            relatedChallengeId = "chl_int_csrf"
        ),
        LabLesson(
            id = "les_int_idor",
            level = LabLevel.INTERMEDIATE,
            category = LabCategory.ACCESS_CONTROL,
            title = LocalizedText("Insecure Direct Object Reference (IDOR)", "Insecure Direct Object Reference (IDOR)"),
            estimatedMinutes = 9,
            cweRefs = listOf("CWE-639"),
            owaspRef = "A01:2021 Broken Access Control",
            learningObjectives = LocalizedText(
                "• Memahami mengapa ID berurutan tanpa pemeriksaan kepemilikan berbahaya.\n• Merancang verifikasi otorisasi per objek di server.",
                "• Understand why predictable IDs without ownership checks are risky.\n• Design server-side per-object ownership verification."
            ),
            simpleExplanation = LocalizedText(
                "IDOR seperti nomor loker gym 101 dan 102. Jika petugas hanya mengecek Anda anggota gym tetapi tidak memeriksa apakah kunci Anda cocok dengan nomor loker yang diminta, Anda bisa membuka loker orang lain.",
                "IDOR is like gym locker numbers. If staff check that you are a member but never verify the locker belongs to you, changing the number opens someone else's locker."
            ),
            technicalExplanation = LocalizedText(
                "IDOR terjadi saat endpoint seperti GET /api/invoices/{id} langsung mengambil baris dari database berdasarkan ID dari klien tanpa klausa kepemilikan (WHERE id = ? AND owner_id = currentUser.uid).",
                "IDOR happens when GET /api/invoices/{id} fetches records using a client-supplied ID without enforcing ownership (WHERE id = ? AND owner_id = currentUser.uid)."
            ),
            visualExample = """
                Unsafe: SELECT * FROM invoices WHERE id = :id
                Safe  : SELECT * FROM invoices WHERE id = :id AND owner_id = :authUid
            """.trimIndent(),
            safeDemonstration = LocalizedText(
                "Analisis respons API sintetis antara akun demo Alice dan Bob di skenario IDOR Practice Lab.",
                "Analyze the synthetic API responses for demo accounts Alice and Bob in the Practice Lab IDOR scenario."
            ),
            commonMistakes = LocalizedText(
                "Mengira mengganti angka menjadi UUID saja sudah cukup tanpa pengecekan kepemilikan di server.",
                "Thinking UUIDs alone fix IDOR without enforcing server-side ownership checks."
            ),
            defensiveDetection = LocalizedText(
                "Uji endpoint API dengan dua akun uji terisolasi dan pastikan permintaan lintas pemilik mengembalikan 403 atau 404.",
                "Test API endpoints with two isolated synthetic accounts and verify cross-owner requests return 403 or 404."
            ),
            remediationGuidance = LocalizedText(
                "Selalu periksa kepemilikan atau peran pada setiap query server dan terapkan keamanan berbasis aturan (mis. Firestore rules).",
                "Enforce ownership/role predicates on every server query and security rules layer."
            ),
            knowledgeCheck = LabKnowledgeCheck(
                question = LocalizedText(
                    "Apa cara paling tepat mencegah IDOR pada endpoint /api/invoices/{id}?",
                    "What is the proper fix for IDOR on /api/invoices/{id}?"
                ),
                optionsId = listOf("Menyembunyikan URL di menu", "Memverifikasi bahwa pemilik invoice == pengguna terautentikasi", "Menghapus autentikasi", "Mengganti port"),
                optionsEn = listOf("Hide the URL from menus", "Verify invoice owner matches the authenticated user", "Remove authentication", "Change ports"),
                correctIndex = 1,
                explanation = LocalizedText(
                    "Otorisasi kepemilikan di server adalah kontrol utama untuk mencegah akses lintas pengguna.",
                    "Server-side ownership verification is the primary control preventing cross-user access."
                )
            ),
            relatedScenarioId = "scn_idor",
            relatedChallengeId = "chl_int_idor"
        ),
        LabLesson(
            id = "les_int_ssrf",
            level = LabLevel.INTERMEDIATE,
            category = LabCategory.API_SECURITY,
            title = LocalizedText("Server-Side Request Forgery (SSRF)", "Server-Side Request Forgery (SSRF)"),
            estimatedMinutes = 9,
            cweRefs = listOf("CWE-918"),
            owaspRef = "A10:2021 Server-Side Request Forgery",
            learningObjectives = LocalizedText(
                "• Memahami bagaimana server bisa disalahgunakan untuk memanggil alamat internal.\n• Mengetahui strategi allowlist dan pemblokiran metadata cloud.",
                "• Understand how servers can be tricked into calling internal addresses.\n• Learn allowlist and cloud metadata blocking defenses."
            ),
            simpleExplanation = LocalizedText(
                "SSRF terjadi saat server menyediakan fitur mengambil URL dari pengguna (mis. pratinjau tautan), lalu pengguna memasukkan alamat internal yang seharusnya tidak boleh diakses dari luar.",
                "SSRF happens when a server fetches a user-supplied URL (such as a link preview) and allows requests to internal addresses that outsiders should not reach."
            ),
            technicalExplanation = LocalizedText(
                "Pencegahan SSRF membutuhkan validasi skema (https saja), allowlist domain, resolusi DNS sebelum koneksi, serta pemblokiran rentang IP privat/loopback/metadata cloud (169.254.169.254).",
                "Preventing SSRF requires scheme validation (https only), domain allowlists, pre-connect DNS resolution, and blocking private/loopback/metadata IPs (169.254.169.254)."
            ),
            visualExample = """
                Scope Guard -> Allow only https:// + trusted domain -> Resolve DNS -> Block 169.254.169.254 & RFC1918
            """.trimIndent(),
            safeDemonstration = LocalizedText(
                "Lihat implementasi nyata ScopeValidator di aplikasi Ethical Security yang secara permanen memblokir 169.254.169.254.",
                "Study how ScopeValidator in Ethical Security permanently blocks 169.254.169.254."
            ),
            commonMistakes = LocalizedText(
                "Hanya memblokir string 'localhost' tanpa memeriksa hasil resolusi DNS atau redirect HTTP.",
                "Blocking only the literal string 'localhost' without inspecting resolved DNS IPs or redirects."
            ),
            defensiveDetection = LocalizedText(
                "Tinjau fitur webhook, fetcher URL, atau impor berkas jarak jauh pada kode sumber.",
                "Audit webhook, URL preview, and remote import features in source code."
            ),
            remediationGuidance = LocalizedText(
                "Terapkan allowlist domain ketat, nonaktifkan redirect otomatis, dan blokir seluruh alamat privat/link-local.",
                "Enforce strict domain allowlists, disable automatic redirects, and block private/link-local ranges."
            ),
            knowledgeCheck = LabKnowledgeCheck(
                question = LocalizedText(
                    "Alamat IP manakah yang wajib diblokir permanen pada fitur pengambil URL server?",
                    "Which IP address must always be blocked on server-side URL fetchers?"
                ),
                optionsId = listOf("169.254.169.254 (metadata cloud)", "93.184.216.34", "1.1.1.1", "8.8.8.8"),
                optionsEn = listOf("169.254.169.254 (cloud metadata)", "93.184.216.34", "1.1.1.1", "8.8.8.8"),
                correctIndex = 0,
                explanation = LocalizedText(
                    "169.254.169.254 adalah endpoint metadata cloud yang sering menyimpan kredensial sementara instance.",
                    "169.254.169.254 is the cloud metadata endpoint that can expose temporary instance credentials."
                )
            ),
            relatedScenarioId = "scn_api_insecure",
            relatedChallengeId = "chl_int_api"
        ),
        LabLesson(
            id = "les_int_api",
            level = LabLevel.INTERMEDIATE,
            category = LabCategory.API_SECURITY,
            title = LocalizedText("Keamanan API (REST/JSON)", "API Security Fundamentals"),
            estimatedMinutes = 9,
            cweRefs = listOf("CWE-200", "CWE-524"),
            owaspRef = "OWASP API Security Top 10",
            learningObjectives = LocalizedText(
                "• Mengenali paparan data berlebih (excessive data exposure) dan kurangnya Cache-Control.\n• Menerapkan autentikasi dan skema respons ketat.",
                "• Identify excessive data exposure and missing Cache-Control.\n• Apply strict auth and minimal response schemas."
            ),
            simpleExplanation = LocalizedText(
                "API sering mengembalikan lebih banyak kolom data daripada yang ditampilkan di layar. Mengirim field internal seperti passwordHash atau token internal sangat berbahaya.",
                "APIs often return more fields than the UI displays. Sending internal fields like password hashes or flags creates unnecessary risk."
            ),
            technicalExplanation = LocalizedText(
                "Pastikan API mengembalikan DTO minimal, menyertakan Cache-Control: no-store untuk data privat, mengirim WWW-Authenticate pada 401, dan menerapkan otorisasi per objek.",
                "Return minimal DTOs, emit Cache-Control: no-store on private data, include WWW-Authenticate on 401, and enforce object-level authorization."
            ),
            visualExample = """
                Unsafe JSON: { "id": 12, "name": "Demo", "passwordHash": "...", "role": "user" }
                Safe JSON  : { "id": 12, "name": "Demo" }  + Cache-Control: no-store
            """.trimIndent(),
            safeDemonstration = LocalizedText(
                "Tinjau respons API sintetis pada skenario Insecure API Behavior di Practice Lab.",
                "Review the synthetic API response in the Practice Lab Insecure API Behavior scenario."
            ),
            commonMistakes = LocalizedText(
                "Mengembalikan objek entity database langsung ke respons JSON tanpa DTO penyaring.",
                "Serializing raw database entity objects directly into JSON responses without a DTO projection."
            ),
            defensiveDetection = LocalizedText(
                "Periksa body JSON untuk field sensitif yang tidak diperlukan UI dan cek header Cache-Control.",
                "Inspect JSON bodies for unneeded sensitive fields and verify Cache-Control headers."
            ),
            remediationGuidance = LocalizedText(
                "Gunakan DTO eksplisit, validasi input ketat, rate limiting, dan header caching defensif.",
                "Use explicit DTO projections, strict input validation, rate limiting, and defensive cache headers."
            ),
            knowledgeCheck = LabKnowledgeCheck(
                question = LocalizedText(
                    "Header mana yang tepat untuk respons API JSON berisi data pribadi pengguna?",
                    "Which header is recommended for JSON API responses containing private user data?"
                ),
                optionsId = listOf("Cache-Control: no-store", "Cache-Control: public, max-age=86400", "X-Debug: true", "Allow: TRACE"),
                optionsEn = listOf("Cache-Control: no-store", "Cache-Control: public, max-age=86400", "X-Debug: true", "Allow: TRACE"),
                correctIndex = 0,
                explanation = LocalizedText(
                    "no-store mencegah browser atau proxy perantara menyimpan salinan data sensitif.",
                    "no-store prevents browsers and shared proxies from caching sensitive responses."
                )
            ),
            relatedScenarioId = "scn_api_insecure",
            relatedChallengeId = "chl_int_api"
        ),
        LabLesson(
            id = "les_int_access",
            level = LabLevel.INTERMEDIATE,
            category = LabCategory.ACCESS_CONTROL,
            title = LocalizedText("Kelemahan Kontrol Akses", "Access Control Weaknesses"),
            estimatedMinutes = 9,
            cweRefs = listOf("CWE-285", "CWE-863"),
            owaspRef = "A01:2021 Broken Access Control",
            learningObjectives = LocalizedText(
                "• Membedakan eskalasi hak akses horizontal dan vertikal.\n• Menilai kebijakan default-deny.",
                "• Distinguish horizontal vs. vertical privilege escalation.\n• Evaluate default-deny policies."
            ),
            simpleExplanation = LocalizedText(
                "Horizontal berarti mengakses data pengguna lain di level yang sama. Vertikal berarti pengguna biasa mendapatkan kemampuan admin karena server mempercayai nilai role dari klien.",
                "Horizontal means reading another peer's data. Vertical means a regular user gains admin capabilities because the server trusts a client-supplied role field."
            ),
            technicalExplanation = LocalizedText(
                "Jangan pernah membaca field role, isAdmin, atau userId dari payload klien untuk keputusan izin; ambil identitas selalu dari token terverifikasi di server.",
                "Never trust client-supplied role, isAdmin, or userId fields for authorization decisions; always derive identity from verified server-side tokens."
            ),
            visualExample = """
                Unsafe: if (request.body.role == "ADMIN") allowDelete()
                Safe  : if (verifiedToken.claims.role == "ADMIN") allowDelete()
            """.trimIndent(),
            safeDemonstration = LocalizedText(
                "Pecahkan skenario Authorization Weaknesses di Practice Lab untuk melihat bukti eskalasi vertikal sintetis.",
                "Solve the Authorization Weaknesses scenario to inspect synthetic vertical escalation evidence."
            ),
            commonMistakes = LocalizedText(
                "Membiarkan pengguna mengubah field sensitif (mass assignment) seperti isAdmin saat update profil.",
                "Allowing mass assignment of sensitive fields like isAdmin during profile updates."
            ),
            defensiveDetection = LocalizedText(
                "Periksa aturan whitelist kolom update dan pastikan endpoint admin memeriksa klaim token di server.",
                "Audit update field allowlists and ensure admin endpoints verify server-side token claims."
            ),
            remediationGuidance = LocalizedText(
                "Terapkan default-deny, whitelist field update eksplisit, dan validasi peran terpusat di middleware/rules.",
                "Enforce default-deny, allowlist mutable fields, and centralize role checks in server middleware/rules."
            ),
            knowledgeCheck = LabKnowledgeCheck(
                question = LocalizedText(
                    "Pengguna biasa yang dapat menjalankan fungsi admin karena server mempercayai field isAdmin dari JSON disebut...",
                    "A regular user accessing admin functions because the server trusts isAdmin in JSON is..."
                ),
                optionsId = listOf("Eskalasi hak akses vertikal", "HSTS", "DNS caching", "Rate limiting"),
                optionsEn = listOf("Vertical privilege escalation", "HSTS", "DNS caching", "Rate limiting"),
                correctIndex = 0,
                explanation = LocalizedText(
                    "Naik dari peran biasa ke peran lebih tinggi (admin) merupakan eskalasi vertikal.",
                    "Moving from a regular user role to a higher privilege role is vertical escalation."
                )
            ),
            relatedScenarioId = "scn_authz",
            relatedChallengeId = "chl_int_authz"
        ),
        LabLesson(
            id = "les_int_headers",
            level = LabLevel.INTERMEDIATE,
            category = LabCategory.SECURITY_CONFIGURATION,
            title = LocalizedText("Header Keamanan HTTP & CORS", "Security Headers & CORS"),
            estimatedMinutes = 8,
            cweRefs = listOf("CWE-693", "CWE-942", "CWE-1021"),
            owaspRef = "A05:2021 Security Misconfiguration",
            learningObjectives = LocalizedText(
                "• Memahami fungsi CSP, X-Frame-Options, X-Content-Type-Options, Referrer-Policy, dan Permissions-Policy.\n• Mengenali bahaya refleksi CORS origin sembarangan.",
                "• Understand CSP, X-Frame-Options, XCTO, Referrer-Policy, and Permissions-Policy.\n• Spot arbitrary CORS origin reflection risks."
            ),
            simpleExplanation = LocalizedText(
                "Header keamanan adalah 'instruksi penjaga' yang dikirim server kepada browser agar browser tahu apa yang boleh dan tidak boleh dilakukan terhadap halaman tersebut.",
                "Security headers act like guardrail instructions telling the browser what scripts, framing, and cross-origin reads to allow."
            ),
            technicalExplanation = LocalizedText(
                "Mengembalikan header Access-Control-Allow-Origin dengan memantulkan Origin acak disertai Access-Control-Allow-Credentials: true merusak kebijakan Same-Origin Policy browser.",
                "Echoing arbitrary request Origins alongside Access-Control-Allow-Credentials: true breaks browser Same-Origin Policy isolation."
            ),
            visualExample = """
                Unsafe: ACAO: https://evil.invalid  +  ACAC: true
                Safe  : Allowlist exact trusted HTTPS origins + Vary: Origin
            """.trimIndent(),
            safeDemonstration = LocalizedText(
                "Bandingkan hasil modul Header & Active Web Testing pada aplikasi utama dengan skenario Security Misconfiguration di lab.",
                "Compare the main app's Header & Active Web Testing checks against the lab misconfiguration scenario."
            ),
            commonMistakes = LocalizedText(
                "Memakai Access-Control-Allow-Origin: * untuk API yang membutuhkan kredensial atau memantulkan origin tanpa validasi.",
                "Using wildcard CORS or reflecting unvalidated origins on credentialed endpoints."
            ),
            defensiveDetection = LocalizedText(
                "Kirim probe Origin sintetis aman (non-destruktif) dan periksa daftar header keamanan standar.",
                "Run a harmless synthetic Origin reflection check and verify standard security headers."
            ),
            remediationGuidance = LocalizedText(
                "Terapkan CSP bertahap, frame-ancestors 'none', nosniff, HSTS, dan allowlist CORS eksplisit.",
                "Deploy CSP progressively, frame-ancestors 'none', nosniff, HSTS, and an explicit CORS allowlist."
            ),
            knowledgeCheck = LabKnowledgeCheck(
                question = LocalizedText(
                    "Header mana yang melindungi pengguna dari clickjacking (penyematan iframe tersembunyi)?",
                    "Which header protects users against clickjacking (hidden iframe embedding)?"
                ),
                optionsId = listOf("X-Frame-Options / CSP frame-ancestors", "Accept-Language", "Content-Length", "ETag"),
                optionsEn = listOf("X-Frame-Options / CSP frame-ancestors", "Accept-Language", "Content-Length", "ETag"),
                correctIndex = 0,
                explanation = LocalizedText(
                    "X-Frame-Options DENY atau CSP frame-ancestors 'none' melarang situs lain menyematkan halaman dalam iframe.",
                    "X-Frame-Options DENY or CSP frame-ancestors 'none' prevents untrusted framing."
                )
            ),
            relatedScenarioId = "scn_misconfig",
            relatedChallengeId = "chl_beg_misconfig"
        ),
        LabLesson(
            id = "les_int_deps",
            level = LabLevel.INTERMEDIATE,
            category = LabCategory.SOURCE_CODE_SECURITY,
            title = LocalizedText("Kerentanan Dependensi", "Dependency Vulnerabilities"),
            estimatedMinutes = 8,
            cweRefs = listOf("CWE-1104"),
            owaspRef = "A06:2021 Vulnerable and Outdated Components",
            learningObjectives = LocalizedText(
                "• Memahami risiko pustaka pihak ketiga yang usang atau tidak dipin.\n• Mengetahui cara memverifikasi CVE dari sumber resmi (NVD/OSV).",
                "• Understand risks of outdated or unpinned third-party libraries.\n• Know to verify CVEs strictly via official databases (NVD/OSV)."
            ),
            simpleExplanation = LocalizedText(
                "Aplikasi modern memakai puluhan pustaka siap pakai seperti bahan bangunan. Jika satu pustaka memiliki cacat keamanan yang sudah diketahui, aplikasi Anda ikut berisiko.",
                "Modern apps rely on third-party libraries like building materials. If one library has a known defect, the whole app inherits the risk."
            ),
            technicalExplanation = LocalizedText(
                "Hindari versi liar (* atau latest), repositori http://, dan selalu cek advisori resmi (OSV/NVD). Jangan pernah mengarang nomor CVE.",
                "Avoid floating versions (* or latest), plaintext http:// registries, and always verify against live OSV/NVD advisories. Never invent CVE IDs."
            ),
            visualExample = """
                Unsafe: "library-x": "latest"   (from http://registry.insecure)
                Safe  : "library-x": "2.4.1"    (verified lockfile + https://)
            """.trimIndent(),
            safeDemonstration = LocalizedText(
                "Gunakan layar Remediasi & Penganalisis Kode untuk memindai manifest Gradle/package.json lokal.",
                "Use the Remediation & Code Analyzer screen to scan Gradle/package.json manifests locally."
            ),
            commonMistakes = LocalizedText(
                "Memercayai nomor CVE buatan AI tanpa memverifikasi di database resmi.",
                "Trusting AI-generated CVE numbers without verifying them in an official database."
            ),
            defensiveDetection = LocalizedText(
                "Pantau SBOM, lockfile, dan hasil audit dependensi berkala.",
                "Maintain an SBOM, committed lockfiles, and scheduled dependency audits."
            ),
            remediationGuidance = LocalizedText(
                "Pin versi eksplisit, hapus dependensi tidak terpakai, dan lakukan pembaruan rutin.",
                "Pin explicit versions, remove unused libraries, and patch routinely."
            ),
            knowledgeCheck = LabKnowledgeCheck(
                question = LocalizedText(
                    "Mengapa versi dependensi 'latest' atau '*' tidak disarankan di produksi?",
                    "Why are floating versions like 'latest' or '*' discouraged in production?"
                ),
                optionsId = listOf("Build tidak deterministik dan berisiko menarik rilis rentan", "Membuat UI gelap", "Melarang HTTPS", "Menghapus komentar kode"),
                optionsEn = listOf("Non-reproducible builds may pull compromised/vulnerable releases", "Makes UI dark", "Blocks HTTPS", "Deletes code comments"),
                correctIndex = 0,
                explanation = LocalizedText(
                    "Versi yang tidak dipin dapat berubah tanpa tinjauan dan memicu kerentanan rantai pasok.",
                    "Unpinned dependencies can silently pull vulnerable or compromised versions."
                )
            ),
            relatedScenarioId = "scn_insecure_code",
            relatedChallengeId = "chl_adv_code"
        )
    )
}
