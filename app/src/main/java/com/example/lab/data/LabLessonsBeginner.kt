package com.example.lab.data

object LabLessonsBeginner {
    val lessons: List<LabLesson> = listOf(
        LabLesson(
            id = "les_beg_intro",
            level = LabLevel.BEGINNER,
            category = LabCategory.SECURITY_CONFIGURATION,
            title = LocalizedText("Pengantar Keamanan Siber", "Introduction to Cybersecurity"),
            estimatedMinutes = 6,
            owaspRef = "Fundamentals",
            learningObjectives = LocalizedText(
                "• Memahami prinsip CIA (Confidentiality, Integrity, Availability).\n• Membedakan pengujian etis (dengan izin) dari akses tanpa izin.",
                "• Understand the CIA triad (Confidentiality, Integrity, Availability).\n• Distinguish authorized ethical assessment from unauthorized access."
            ),
            simpleExplanation = LocalizedText(
                "Bayangkan aplikasi web seperti sebuah gedung kantor. Keamanan siber bertugas menjaga agar dokumen rahasia tidak dibaca orang asing (kerahasiaan), catatan tidak diubah diam-diam (integritas), dan pintu tetap bisa dipakai pengunjung resmi (ketersediaan).",
                "Think of a web app like an office building. Cybersecurity keeps private files away from strangers (confidentiality), stops tampering (integrity), and keeps doors open for legitimate visitors (availability)."
            ),
            technicalExplanation = LocalizedText(
                "Asesmen etis menggunakan metode non-destruktif dan berbasis bukti pada sistem yang memiliki izin tertulis. Setiap temuan harus memisahkan tingkat keparahan (Severity) dari tingkat keyakinan bukti (Confidence).",
                "Ethical assessment applies non-destructive, evidence-based checks to systems with explicit authorization. Every finding separates Severity (impact) from Confidence (strength of evidence)."
            ),
            visualExample = """
                [User] ---> [Authorized Boundary] ---> [App / API / Data]
                  |                                          ^
                  +-- Confidentiality: Who can read? --------+
                  +-- Integrity:       Who can modify? ------+
                  +-- Availability:    Is it reliable? ------+
            """.trimIndent(),
            safeDemonstration = LocalizedText(
                "Gunakan ruang simulasi di Practice Lab untuk mengamati perbedaan perilaku aplikasi yang aman vs. tidak aman tanpa menyentuh server nyata.",
                "Use the Practice Lab sandbox to observe secure vs. insecure application behavior without touching real servers."
            ),
            commonMistakes = LocalizedText(
                "Menganggap satu pemindai otomatis bisa menemukan semua celah, atau menguji sistem milik orang lain tanpa izin tertulis.",
                "Assuming one automated scanner catches every flaw, or testing someone else's system without written permission."
            ),
            defensiveDetection = LocalizedText(
                "Lakukan inventaris aset resmi, tinjau log audit secara rutin, dan periksa konfigurasi dasar sebelum menelusuri logika yang lebih kompleks.",
                "Maintain an authorized asset inventory, review audit logs regularly, and verify baseline configurations before deeper analysis."
            ),
            remediationGuidance = LocalizedText(
                "Terapkan pertahanan berlapis (defense-in-depth): validasi input, autentikasi kuat, enkripsi, dan hak akses paling minimum.",
                "Apply defense-in-depth: input validation, strong authentication, encryption, and least privilege."
            ),
            knowledgeCheck = LabKnowledgeCheck(
                question = LocalizedText(
                    "Prinsip mana yang memastikan data pengguna tidak diubah oleh pihak yang tidak berwenang?",
                    "Which principle ensures user data is not altered by unauthorized parties?"
                ),
                optionsId = listOf("Integritas (Integrity)", "Ketersediaan (Availability)", "Latensi", "Kompresi"),
                optionsEn = listOf("Integrity", "Availability", "Latency", "Compression"),
                correctIndex = 0,
                explanation = LocalizedText(
                    "Integritas menjaga keutuhan dan keaslian data dari modifikasi tidak sah.",
                    "Integrity protects data accuracy and prevents unauthorized modification."
                )
            ),
            relatedScenarioId = "scn_misconfig",
            relatedChallengeId = "chl_beg_misconfig"
        ),
        LabLesson(
            id = "les_beg_web_works",
            level = LabLevel.BEGINNER,
            category = LabCategory.WEB_SECURITY,
            title = LocalizedText("Cara Kerja Situs Web", "How Websites Work"),
            estimatedMinutes = 7,
            learningObjectives = LocalizedText(
                "• Memahami peran browser (klien), server, DNS, dan basis data.\n• Mengetahui di mana keputusan keamanan wajib dijalankan.",
                "• Understand browser (client), server, DNS, and database roles.\n• Know where security decisions must be enforced."
            ),
            simpleExplanation = LocalizedText(
                "Saat Anda membuka sebuah situs, browser menanyakan alamat IP melalui DNS, mengirim permintaan ke server, lalu server mengambil data dari database dan membalasnya sebagai halaman web.",
                "When you open a site, your browser asks DNS for the server address, sends a request, and the server reads data from a database before replying with a page."
            ),
            technicalExplanation = LocalizedText(
                "Semua kode di browser (HTML/JS/CSS) dapat dibaca dan diubah oleh pengguna. Karena itu validasi input, autentikasi, dan kontrol akses wajib ditegakkan di sisi server (server-side trust boundary).",
                "All client-side code (HTML/JS/CSS) can be inspected or altered by the user. Therefore validation, authentication, and authorization must always be enforced on the server side."
            ),
            visualExample = """
                Browser (Untrusted) --HTTP--> [Server (Trust Boundary)] --SQL--> [Database]
            """.trimIndent(),
            safeDemonstration = LocalizedText(
                "Amati di skenario Practice Lab mengapa menyembunyikan tombol admin di browser tidak menghentikan permintaan langsung ke API.",
                "Observe in the Practice Lab why hiding an admin button in the browser does not stop direct API requests."
            ),
            commonMistakes = LocalizedText(
                "Menaruh pengecekan peran (role) atau kunci rahasia hanya di kode frontend/JavaScript.",
                "Placing role checks or secret keys only in frontend/JavaScript code."
            ),
            defensiveDetection = LocalizedText(
                "Tinjau batas kepercayaan (trust boundary): setiap input dari browser, header, atau URL harus dianggap tidak tepercaya.",
                "Review trust boundaries: treat every input from the browser, headers, or URL as untrusted."
            ),
            remediationGuidance = LocalizedText(
                "Selalu verifikasi izin, tipe data, dan aturan bisnis di server sebelum mengakses atau mengubah data.",
                "Always verify permissions, data types, and business rules on the server before reading or modifying data."
            ),
            knowledgeCheck = LabKnowledgeCheck(
                question = LocalizedText(
                    "Di manakah validasi hak akses (otorisasi) wajib ditegakkan?",
                    "Where must authorization checks always be enforced?"
                ),
                optionsId = listOf("Hanya di JavaScript browser", "Di sisi server", "Di nama URL", "Di warna tombol"),
                optionsEn = listOf("Only in browser JavaScript", "On the server side", "In the URL name", "In button colors"),
                correctIndex = 1,
                explanation = LocalizedText(
                    "Sisi klien dapat dimodifikasi pengguna; hanya server yang boleh menjadi penentu akses.",
                    "Client code can be tampered with; only the server can reliably enforce access."
                )
            ),
            relatedScenarioId = "scn_authz",
            relatedChallengeId = "chl_int_authz"
        ),
        LabLesson(
            id = "les_beg_http",
            level = LabLevel.BEGINNER,
            category = LabCategory.WEB_SECURITY,
            title = LocalizedText("Dasar HTTP dan HTTPS", "HTTP and HTTPS Fundamentals"),
            estimatedMinutes = 8,
            cweRefs = listOf("CWE-319", "CWE-295"),
            owaspRef = "A02:2021 Cryptographic Failures",
            learningObjectives = LocalizedText(
                "• Membedakan HTTP polos dan HTTPS (TLS).\n• Mengenal risiko penyadapan serta pentingnya HSTS.",
                "• Distinguish plaintext HTTP from HTTPS (TLS).\n• Recognize eavesdropping risk and the role of HSTS."
            ),
            simpleExplanation = LocalizedText(
                "HTTP seperti mengirim kartu pos terbuka yang bisa dibaca di perjalanan. HTTPS seperti memasukkan surat ke amplop terkunci (enkripsi TLS) sehingga hanya pengirim dan penerima yang dapat membacanya.",
                "HTTP is like a postcard anyone in transit can read. HTTPS puts the message inside a locked envelope (TLS encryption) readable only by sender and recipient."
            ),
            technicalExplanation = LocalizedText(
                "TLS menyediakan kerahasiaan, integritas data, dan verifikasi identitas server melalui sertifikat X.509. Header Strict-Transport-Security (HSTS) mencegah browser turun kembali ke HTTP.",
                "TLS provides confidentiality, integrity, and server identity verification via X.509 certificates. Strict-Transport-Security (HSTS) tells browsers to stay on HTTPS."
            ),
            visualExample = """
                HTTP  : Client ---"password=demo"---> [Plaintext Network] ---> Server
                HTTPS : Client ---[TLS 1.3 Cipher]---> [Encrypted Tunnel] ---> Server
            """.trimIndent(),
            safeDemonstration = LocalizedText(
                "Di aplikasi utama, modul TLS memeriksa versi protokol, masa berlaku sertifikat, dan kecocokan hostname secara pasif.",
                "In the main app, the TLS module passively inspects protocol version, certificate expiry, and hostname match."
            ),
            commonMistakes = LocalizedText(
                "Mematikan verifikasi sertifikat TLS di kode pengembangan lalu terbawa ke produksi.",
                "Disabling TLS certificate verification during development and shipping it to production."
            ),
            defensiveDetection = LocalizedText(
                "Periksa keberadaan header HSTS, pastikan TLS 1.2/1.3 aktif, dan pantau tanggal kedaluwarsa sertifikat.",
                "Check for HSTS header presence, ensure TLS 1.2/1.3 is enabled, and track certificate expiry dates."
            ),
            remediationGuidance = LocalizedText(
                "Alihkan semua HTTP ke HTTPS, aktifkan HSTS, dan selalu gunakan validasi sertifikat bawaan sistem.",
                "Redirect all HTTP to HTTPS, enable HSTS, and always use platform default certificate verification."
            ),
            knowledgeCheck = LabKnowledgeCheck(
                question = LocalizedText(
                    "Apa fungsi utama header Strict-Transport-Security (HSTS)?",
                    "What is the primary purpose of Strict-Transport-Security (HSTS)?"
                ),
                optionsId = listOf("Menambah kecepatan CPU", "Memaksa browser selalu memakai HTTPS", "Menyimpan password", "Menghapus cookie"),
                optionsEn = listOf("Speed up CPU", "Force browsers to always use HTTPS", "Store passwords", "Delete cookies"),
                correctIndex = 1,
                explanation = LocalizedText(
                    "HSTS mencegah downgrade dari HTTPS ke HTTP polos pada kunjungan berikutnya.",
                    "HSTS prevents protocol downgrade from HTTPS to plaintext HTTP."
                )
            ),
            relatedScenarioId = "scn_misconfig",
            relatedChallengeId = "chl_beg_misconfig"
        ),
        LabLesson(
            id = "les_beg_req_res",
            level = LabLevel.BEGINNER,
            category = LabCategory.WEB_SECURITY,
            title = LocalizedText("Request dan Response HTTP", "HTTP Requests and Responses"),
            estimatedMinutes = 7,
            learningObjectives = LocalizedText(
                "• Membaca metode (GET/POST/OPTIONS), header, status code, dan body.\n• Mengenali respons error atau header yang membocorkan detail server.",
                "• Read HTTP methods (GET/POST/OPTIONS), headers, status codes, and bodies.\n• Spot error responses or headers leaking server details."
            ),
            simpleExplanation = LocalizedText(
                "Setiap interaksi web terdiri dari surat permintaan (Request) dari browser dan surat balasan (Response) dari server. Kode status 200 berarti berhasil, 401/403 berarti akses ditolak, dan 500 berarti terjadi kesalahan di server.",
                "Every web interaction is a Request letter from your browser and a Response from the server. 200 means success, 401/403 means denied, and 500 means a server error."
            ),
            technicalExplanation = LocalizedText(
                "Header respons seperti Server, X-Powered-By, Allow, dan Cache-Control memberi petunjuk penting tentang permukaan keamanan tanpa perlu tindakan intrusif.",
                "Response headers such as Server, X-Powered-By, Allow, and Cache-Control reveal critical security posture clues without intrusive actions."
            ),
            visualExample = """
                REQUEST : GET /api/profile HTTP/1.1 | Host: lab.local | Cookie: sid=demo
                RESPONSE: HTTP/1.1 200 OK | Content-Type: application/json | Cache-Control: no-store
            """.trimIndent(),
            safeDemonstration = LocalizedText(
                "Periksa contoh Request/Response sintetis di skenario Information Exposure dalam Practice Lab.",
                "Inspect the synthetic Request/Response inside the Information Exposure scenario in Practice Lab."
            ),
            commonMistakes = LocalizedText(
                "Mengirim data rahasia melalui query string URL (?token=...) yang mudah tercatat di log server.",
                "Sending sensitive values in URL query strings (?token=...) that end up in access logs."
            ),
            defensiveDetection = LocalizedText(
                "Periksa header respons untuk banner versi, metode HTTP tidak perlu via OPTIONS, dan respons 500 yang terlalu rinci.",
                "Inspect response headers for version banners, unnecessary OPTIONS methods, and verbose 500 errors."
            ),
            remediationGuidance = LocalizedText(
                "Sembunyikan banner versi, gunakan kode status yang tepat, dan tampilkan pesan error umum ke pengguna.",
                "Suppress version banners, return accurate status codes, and show generic error messages to users."
            ),
            knowledgeCheck = LabKnowledgeCheck(
                question = LocalizedText(
                    "Status kode HTTP mana yang menandakan kesalahan internal server?",
                    "Which HTTP status code indicates an internal server error?"
                ),
                optionsId = listOf("200 OK", "301 Moved", "404 Not Found", "500 Internal Server Error"),
                optionsEn = listOf("200 OK", "301 Moved", "404 Not Found", "500 Internal Server Error"),
                correctIndex = 3,
                explanation = LocalizedText(
                    "Kode 5xx menandakan server gagal memproses permintaan dan berisiko membocorkan detail debug bila tidak ditangani.",
                    "5xx codes indicate server-side failures that may leak debug details if unhandled."
                )
            ),
            relatedScenarioId = "scn_info_exposure",
            relatedChallengeId = "chl_beg_info"
        ),
        LabLesson(
            id = "les_beg_cookies",
            level = LabLevel.BEGINNER,
            category = LabCategory.AUTHENTICATION,
            title = LocalizedText("Cookie dan Sesi Pengguna", "Cookies and Sessions"),
            estimatedMinutes = 8,
            cweRefs = listOf("CWE-614", "CWE-1004"),
            owaspRef = "A07:2021 Identification and Authentication Failures",
            learningObjectives = LocalizedText(
                "• Memahami bagaimana sesi menjaga status login pengguna.\n• Mengetahui fungsi flag Secure, HttpOnly, dan SameSite.",
                "• Understand how sessions maintain signed-in state.\n• Know the purpose of Secure, HttpOnly, and SameSite flags."
            ),
            simpleExplanation = LocalizedText(
                "Cookie sesi seperti gelang tiket di taman bermain. Setelah Anda login sekali, gelang tersebut ditunjukkan agar tidak perlu login di setiap halaman. Flag keamanan memastikan gelang itu tidak bisa dicuri atau dipalsukan.",
                "A session cookie is like a wristband at a park. Once signed in, you show it instead of re-entering your password on every page. Security flags prevent theft or misuse."
            ),
            technicalExplanation = LocalizedText(
                "Secure memastikan cookie hanya dikirim via HTTPS; HttpOnly memblokir akses JavaScript (document.cookie); SameSite=Lax/Strict membantu mengurangi risiko CSRF.",
                "Secure restricts cookies to HTTPS; HttpOnly blocks JS access (document.cookie); SameSite=Lax/Strict reduces cross-site request forgery risk."
            ),
            visualExample = """
                Set-Cookie: session=SYNTHETIC_DEMO; Path=/; Secure; HttpOnly; SameSite=Lax
            """.trimIndent(),
            safeDemonstration = LocalizedText(
                "Bandingkan header Set-Cookie aman dan tanpa flag pada skenario Security Misconfiguration di Practice Lab.",
                "Compare hardened vs. flagless Set-Cookie headers inside the Practice Lab scenarios."
            ),
            commonMistakes = LocalizedText(
                "Menyimpan token sesi di localStorage tanpa perlindungan XSS atau lupa flag Secure/HttpOnly.",
                "Storing session tokens in localStorage without XSS defense or omitting Secure/HttpOnly flags."
            ),
            defensiveDetection = LocalizedText(
                "Periksa setiap header Set-Cookie untuk memastikan ketiga flag keamanan terpasang pada cookie sesi.",
                "Inspect every Set-Cookie header to confirm Secure, HttpOnly, and SameSite are applied to session cookies."
            ),
            remediationGuidance = LocalizedText(
                "Tambahkan Secure; HttpOnly; SameSite=Lax, rotasi ID sesi saat login, dan batasi masa berlaku sesi.",
                "Set Secure; HttpOnly; SameSite=Lax, rotate session IDs on login, and set short idle timeouts."
            ),
            knowledgeCheck = LabKnowledgeCheck(
                question = LocalizedText(
                    "Flag cookie mana yang mencegah JavaScript membaca cookie sesi?",
                    "Which cookie flag prevents JavaScript from reading a session cookie?"
                ),
                optionsId = listOf("HttpOnly", "Max-Age", "Path", "Domain"),
                optionsEn = listOf("HttpOnly", "Max-Age", "Path", "Domain"),
                correctIndex = 0,
                explanation = LocalizedText(
                    "HttpOnly membuat cookie hanya dikirim oleh browser lewat HTTP(S) dan tidak dapat diakses document.cookie.",
                    "HttpOnly ensures the cookie is sent only over HTTP(S) and hidden from document.cookie."
                )
            ),
            relatedScenarioId = "scn_csrf",
            relatedChallengeId = "chl_int_csrf"
        ),
        LabLesson(
            id = "les_beg_auth",
            level = LabLevel.BEGINNER,
            category = LabCategory.AUTHENTICATION,
            title = LocalizedText("Autentikasi dan Otorisasi", "Authentication and Authorization"),
            estimatedMinutes = 8,
            cweRefs = listOf("CWE-287", "CWE-862"),
            owaspRef = "A01/A07:2021",
            learningObjectives = LocalizedText(
                "• Membedakan 'siapa Anda' (Autentikasi) vs. 'apa yang boleh Anda lakukan' (Otorisasi).\n• Mengenali kelemahan login dan reset password dasar.",
                "• Differentiate 'who you are' (Authentication) from 'what you may do' (Authorization).\n• Recognize common login and reset flaws."
            ),
            simpleExplanation = LocalizedText(
                "Autentikasi adalah menunjukkan KTP di lobi. Otorisasi adalah kartu akses yang menentukan lantai mana saja yang boleh Anda masuki setelah di dalam.",
                "Authentication is checking your ID at the lobby. Authorization is the keycard deciding which floors you are allowed to enter."
            ),
            technicalExplanation = LocalizedText(
                "Banyak kerentanan serius terjadi ketika server memverifikasi autentikasi tetapi lupa memverifikasi otorisasi per objek atau per peran (Broken Access Control).",
                "Many severe flaws happen when servers verify authentication but forget to check per-object or per-role authorization (Broken Access Control)."
            ),
            visualExample = """
                1. Authentication -> Verify identity (Google Sign-In / Password + MFA)
                2. Authorization  -> Verify policy: does user.uid == resource.ownerId?
            """.trimIndent(),
            safeDemonstration = LocalizedText(
                "Coba skenario Authentication Weaknesses dan Authorization Weaknesses di Practice Lab untuk melihat pola kesalahannya.",
                "Try the Authentication and Authorization Weaknesses scenarios in Practice Lab."
            ),
            commonMistakes = LocalizedText(
                "Memakai token reset password pendek yang bisa ditebak atau tidak membatasi percobaan gagal.",
                "Using short predictable reset tokens or omitting rate limiting on failed attempts."
            ),
            defensiveDetection = LocalizedText(
                "Uji akses menggunakan dua akun sintetis berbeda (User A dan User B) di lingkungan staging.",
                "Verify access rules using two separate synthetic accounts (User A and User B) in staging."
            ),
            remediationGuidance = LocalizedText(
                "Gunakan MFA, pembatasan laju (rate limiting), token kriptografis acak panjang, dan default-deny authorization.",
                "Use MFA, rate limiting, long cryptographic random tokens, and default-deny authorization."
            ),
            knowledgeCheck = LabKnowledgeCheck(
                question = LocalizedText(
                    "Proses menentukan apakah seorang pengguna yang sudah login boleh menghapus dokumen tertentu disebut...",
                    "Deciding whether an already signed-in user may delete a specific document is called..."
                ),
                optionsId = listOf("Autentikasi", "Otorisasi", "Enkripsi DNS", "Caching"),
                optionsEn = listOf("Authentication", "Authorization", "DNS Encryption", "Caching"),
                correctIndex = 1,
                explanation = LocalizedText(
                    "Otorisasi memeriksa hak akses pengguna terhadap tindakan atau objek tertentu.",
                    "Authorization checks a user's permission for a specific action or resource."
                )
            ),
            relatedScenarioId = "scn_auth_weak",
            relatedChallengeId = "chl_beg_auth"
        ),
        LabLesson(
            id = "les_beg_misconfig",
            level = LabLevel.BEGINNER,
            category = LabCategory.SECURITY_CONFIGURATION,
            title = LocalizedText("Kesalahan Konfigurasi Umum", "Common Security Misconfigurations"),
            estimatedMinutes = 7,
            cweRefs = listOf("CWE-16", "CWE-200"),
            owaspRef = "A05:2021 Security Misconfiguration",
            learningObjectives = LocalizedText(
                "• Mengenali pengaturan default berbahaya seperti mode debug aktif atau header yang hilang.\n• Mengetahui cara meninjau konfigurasi dengan aman.",
                "• Spot risky defaults like active debug mode or missing headers.\n• Learn how to review configuration safely."
            ),
            simpleExplanation = LocalizedText(
                "Seperti membeli brankas tetapi membiarkan kode bawaan 0000. Aplikasi bisa memiliki kode bagus, tetapi tetap rentan jika pengaturan server dibiarkan terbuka atau menampilkan pesan debug.",
                "Like buying a safe and leaving the factory PIN as 0000. Good code can still be exposed if server settings leave debug mode on or omit security headers."
            ),
            technicalExplanation = LocalizedText(
                "Contoh umum meliputi: CORS terlalu permisif, header keamanan tidak ada, endpoint diagnostik publik, stack trace aktif di produksi, dan izin file terlalu luas.",
                "Common examples include overly permissive CORS, missing security headers, exposed diagnostic endpoints, verbose stack traces in production, and broad permissions."
            ),
            visualExample = """
                Insecure: debug=true, ACAO: *, Server: Apache/2.4.1 (OpenSSL)
                Hardened: debug=false, strict CORS allowlist, HSTS + CSP + nosniff
            """.trimIndent(),
            safeDemonstration = LocalizedText(
                "Buka skenario Security Misconfiguration untuk menilai header respons dan kebijakan CORS secara langsung.",
                "Open the Security Misconfiguration scenario to inspect response headers and CORS policy."
            ),
            commonMistakes = LocalizedText(
                "Menyalin konfigurasi lingkungan development langsung ke produksi.",
                "Copying development server settings straight into production."
            ),
            defensiveDetection = LocalizedText(
                "Lakukan pemeriksaan header HTTP, periksa status error, dan audit file konfigurasi sebelum rilis.",
                "Audit HTTP headers, error output, and deployment config files before each release."
            ),
            remediationGuidance = LocalizedText(
                "Gunakan checklist hardening produksi, matikan mode debug, dan aktifkan header keamanan standar.",
                "Use a production hardening checklist, disable debug mode, and enable standard security headers."
            ),
            knowledgeCheck = LabKnowledgeCheck(
                question = LocalizedText(
                    "Manakah contoh kesalahan konfigurasi keamanan (A05)?",
                    "Which is an example of security misconfiguration (A05)?"
                ),
                optionsId = listOf("Menampilkan stack trace lengkap di produksi", "Menggunakan TLS 1.3", "Memakai parameterized query", "Memasang HSTS"),
                optionsEn = listOf("Exposing full stack traces in production", "Using TLS 1.3", "Using parameterized queries", "Enabling HSTS"),
                correctIndex = 0,
                explanation = LocalizedText(
                    "Stack trace produksi membocorkan struktur internal dan informasi debug kepada pihak luar.",
                    "Production stack traces disclose internal structure and debug details."
                )
            ),
            relatedScenarioId = "scn_misconfig",
            relatedChallengeId = "chl_beg_misconfig"
        ),
        LabLesson(
            id = "les_beg_owasp",
            level = LabLevel.BEGINNER,
            category = LabCategory.WEB_SECURITY,
            title = LocalizedText("Pengantar OWASP Top 10", "Introduction to OWASP Top 10"),
            estimatedMinutes = 8,
            owaspRef = "OWASP Top 10 (2021)",
            learningObjectives = LocalizedText(
                "• Memahami fungsi daftar OWASP Top 10 sebagai peta risiko aplikasi web.\n• Menghubungkan kategori OWASP dengan modul asesmen di Ethical Security.",
                "• Understand OWASP Top 10 as a web risk awareness map.\n• Connect OWASP categories to assessment modules in Ethical Security."
            ),
            simpleExplanation = LocalizedText(
                "OWASP Top 10 adalah daftar 10 kategori risiko aplikasi web paling umum yang disusun komunitas keamanan dunia agar pemula dan tim pengembang tahu mana yang harus diprioritaskan.",
                "OWASP Top 10 is a community-maintained awareness list of the 10 most common web app security risk categories to help teams prioritize defense."
            ),
            technicalExplanation = LocalizedText(
                "Kategori utamanya meliputi A01 Broken Access Control, A02 Cryptographic Failures, A03 Injection, A05 Security Misconfiguration, A06 Vulnerable Components, A07 Authentication Failures, dan A10 SSRF.",
                "Key categories include A01 Broken Access Control, A02 Cryptographic Failures, A03 Injection, A05 Security Misconfiguration, A06 Vulnerable Components, A07 Authentication Failures, and A10 SSRF."
            ),
            visualExample = """
                A01 Access Control  | A02 Crypto Failures | A03 Injection
                A05 Misconfig       | A06 Outdated Deps   | A07 Auth Failures
                A10 SSRF            | (Plus CWE IDs for exact weakness classification)
            """.trimIndent(),
            safeDemonstration = LocalizedText(
                "Lihat bagaimana setiap temuan di layar Kerentanan aplikasi utama dikaitkan dengan CWE dan referensi OWASP.",
                "Notice how findings in the main Vulnerabilities screen reference CWE IDs and OWASP categories."
            ),
            commonMistakes = LocalizedText(
                "Menganggap OWASP Top 10 sebagai satu-satunya standar lengkap — ia adalah panduan prioritas, bukan daftar semua bug.",
                "Treating OWASP Top 10 as an exhaustive list — it is a prioritization guide, not every possible bug."
            ),
            defensiveDetection = LocalizedText(
                "Gunakan daftar OWASP untuk merencanakan tinjauan desain, pengujian header/API, dan analisis kode sumber.",
                "Use OWASP categories to guide design reviews, API/header checks, and source code reviews."
            ),
            remediationGuidance = LocalizedText(
                "Integrasikan pelatihan keamanan, tinjauan kode, dan pemeriksaan otomatis dasar ke siklus pengembangan.",
                "Embed security training, code reviews, and baseline automated checks into your development lifecycle."
            ),
            knowledgeCheck = LabKnowledgeCheck(
                question = LocalizedText(
                    "Kategori OWASP 2021 manakah yang mencakup SQL Injection dan XSS?",
                    "Which OWASP 2021 category includes SQL Injection and XSS?"
                ),
                optionsId = listOf("A03:2021 Injection", "A05:2021 Security Misconfiguration", "A09:2021 Logging", "A06:2021 Components"),
                optionsEn = listOf("A03:2021 Injection", "A05:2021 Security Misconfiguration", "A09:2021 Logging", "A06:2021 Components"),
                correctIndex = 0,
                explanation = LocalizedText(
                    "A03:2021 Injection mencakup kelemahan saat input tidak tepercaya diproses sebagai kode atau perintah query.",
                    "A03:2021 Injection covers flaws where untrusted input is interpreted as code or query commands."
                )
            ),
            relatedScenarioId = "scn_sqli",
            relatedChallengeId = "chl_int_sqli"
        )
    )
}
