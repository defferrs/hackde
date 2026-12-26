package com.example.lab.data

object LabLessonsAdvanced {
    val lessons: List<LabLesson> = listOf(
        LabLesson(
            id = "les_adv_arch",
            level = LabLevel.ADVANCED,
            category = LabCategory.SECURITY_CONFIGURATION,
            title = LocalizedText("Analisis Arsitektur Aman", "Secure Architecture Analysis"),
            estimatedMinutes = 11,
            learningObjectives = LocalizedText(
                "• Memetakan batas kepercayaan (trust boundaries) dan alur data sensitif.\n• Menilai isolasi antar layanan dan prinsip least privilege.",
                "• Map trust boundaries and sensitive data flows.\n• Evaluate service isolation and least privilege."
            ),
            simpleExplanation = LocalizedText(
                "Analisis arsitektur seperti meninjau denah bangunan sebelum terjadi masalah: di mana pintu terkunci, mana ruang publik, dan seberapa jauh dampak jika satu ruangan terbuka.",
                "Architecture analysis reviews the building blueprint before incidents happen: where locks sit, what is public, and how contained the blast radius is."
            ),
            technicalExplanation = LocalizedText(
                "Lakukan pemodelan ancaman (STRIDE): identifikasi titik masuk, validasi identitas antar mikroservis, enkripsi saat transit/istirahat, dan mekanisme audit.",
                "Apply threat modeling (STRIDE): examine entry points, service-to-service identity, encryption in transit/at rest, and tamper-evident audit logging."
            ),
            visualExample = """
                [Client] --HTTPS+AppCheck--> [Auth/Gateway] --Verified Claims--> [Isolated DB/Rules]
            """.trimIndent(),
            safeDemonstration = LocalizedText(
                "Tinjau pemisahan koleksi produksi dan koleksi simulasi training pada arsitektur Security Lab ini.",
                "Review how this Security Lab strictly separates training records from production assessment records."
            ),
            commonMistakes = LocalizedText(
                "Menaruh API key rahasia di klien atau menggabungkan data pengujian ke database produksi.",
                "Embedding secret API keys in clients or mixing test/training data into production stores."
            ),
            defensiveDetection = LocalizedText(
                "Gambar diagram alur data (DFD) dan periksa setiap transisi batas kepercayaan.",
                "Draw data-flow diagrams (DFD) and review every trust boundary crossing."
            ),
            remediationGuidance = LocalizedText(
                "Isolasi lingkungan, terapkan zero-trust antar komponen, dan audit arsitektur secara berkala.",
                "Isolate environments, apply zero-trust across components, and review architecture iteratively."
            ),
            knowledgeCheck = LabKnowledgeCheck(
                question = LocalizedText(
                    "Apa manfaat utama memisahkan batas kepercayaan (trust boundary) dalam arsitektur?",
                    "What is the primary benefit of explicit trust boundaries?"
                ),
                optionsId = listOf("Menempatkan kontrol keamanan tepat di transisi data & membatasi dampak", "Menghapus kebutuhan autentikasi", "Memperbesar ukuran APK", "Menyembunyikan log"),
                optionsEn = listOf("Places security controls at data transitions and limits blast radius", "Removes auth needs", "Increases APK size", "Hides logs"),
                correctIndex = 0,
                explanation = LocalizedText(
                    "Batas kepercayaan menentukan titik di mana verifikasi wajib dilakukan dan mencegah penyebaran kompromi.",
                    "Trust boundaries pinpoint mandatory verification gates and contain compromise."
                )
            ),
            relatedScenarioId = "scn_clean_control",
            relatedChallengeId = "chl_adv_arch"
        ),
        LabLesson(
            id = "les_adv_access",
            level = LabLevel.ADVANCED,
            category = LabCategory.ACCESS_CONTROL,
            title = LocalizedText("Analisis Kontrol Akses Lanjutan", "Advanced Access Control Analysis"),
            estimatedMinutes = 11,
            cweRefs = listOf("CWE-863", "CWE-639"),
            owaspRef = "A01:2021 Broken Access Control",
            learningObjectives = LocalizedText(
                "• Mengevaluasi RBAC, ABAC, dan aturan keamanan berbasis kepemilikan.\n• Menghindari bypass melalui rute alternatif atau batch API.",
                "• Evaluate RBAC, ABAC, and ownership-based security rules.\n• Avoid bypasses via alternate routes or batch APIs."
            ),
            simpleExplanation = LocalizedText(
                "Aplikasi besar sering memiliki banyak pintu menuju data yang sama (mobile API, web, ekspor, batch). Semua pintu harus memakai kunci kebijakan akses yang konsisten.",
                "Large apps often have multiple doors to the same data (mobile, web, export, batch). Every door must enforce the same access policy."
            ),
            technicalExplanation = LocalizedText(
                "Celah lanjutan muncul saat endpoint utama sudah aman, tetapi endpoint ekspor, pencarian, atau update parsial lupa menerapkan filter kepemilikan/tenant.",
                "Advanced flaws occur when primary endpoints check ownership, while export, search, or batch-update endpoints omit tenant/owner filters."
            ),
            visualExample = """
                GET /v1/docs/42      -> Owner check OK
                GET /v1/export?id=42 -> MUST run the exact same owner policy!
            """.trimIndent(),
            safeDemonstration = LocalizedText(
                "Bandingkan skenario IDOR dan Authorization Weaknesses di Practice Lab untuk melatih verifikasi konsistensi.",
                "Compare the IDOR and Authorization Weaknesses scenarios to practice policy consistency checks."
            ),
            commonMistakes = LocalizedText(
                "Menulis aturan izin duplikat di banyak controller sehingga salah satunya terlewat.",
                "Duplicating permission logic across controllers so one route drifts out of sync."
            ),
            defensiveDetection = LocalizedText(
                "Uji seluruh jalur baca/tulis/ekspor/hapus dengan matriks peran dan akun sintetis.",
                "Verify read/write/export/delete routes using a role-by-endpoint matrix with synthetic accounts."
            ),
            remediationGuidance = LocalizedText(
                "Pusatkan kebijakan otorisasi (policy engine/Firestore rules) dan uji negatif otomatis.",
                "Centralize authorization policies and enforce automated negative tests."
            ),
            knowledgeCheck = LabKnowledgeCheck(
                question = LocalizedText(
                    "Pendekatan terbaik mencegah ketidakkonsistenan aturan akses di banyak endpoint adalah...",
                    "The best way to prevent inconsistent access rules across endpoints is..."
                ),
                optionsId = listOf("Menulis logika otorisasi terpusat dengan default-deny", "Mengandalkan dokumentasi PDF", "Memakai ID berurutan", "Menonaktifkan log"),
                optionsEn = listOf("Centralized default-deny authorization policy", "Relying on PDF docs", "Using sequential IDs", "Disabling logs"),
                correctIndex = 0,
                explanation = LocalizedText(
                    "Kebijakan terpusat mencegah endpoint baru atau alternatif melewatkan pengecekan izin.",
                    "Centralized policies stop new or alternate routes from skipping checks."
                )
            ),
            relatedScenarioId = "scn_authz",
            relatedChallengeId = "chl_int_authz"
        ),
        LabLesson(
            id = "les_adv_code_review",
            level = LabLevel.ADVANCED,
            category = LabCategory.SOURCE_CODE_SECURITY,
            title = LocalizedText("Tinjauan Keamanan Kode Sumber", "Source Code Security Review"),
            estimatedMinutes = 12,
            cweRefs = listOf("CWE-798", "CWE-328", "CWE-89"),
            learningObjectives = LocalizedText(
                "• Mengenali rahasia hardcoded, hash lemah, SQL mentah, dan bypass TLS dalam kode.\n• Membedakan pola false positive dari celah nyata.",
                "• Spot hardcoded secrets, weak hashes, raw SQL, and TLS bypasses.\n• Separate pattern false positives from real defects."
            ),
            simpleExplanation = LocalizedText(
                "Meninjau kode seperti membaca resep sebelum memasak: kita memeriksa apakah ada bahan berbahaya (kunci rahasia tertulis langsung, algoritma lama MD5) sebelum aplikasi dijalankan.",
                "Reviewing code is like inspecting a recipe before cooking: spotting risky ingredients (hardcoded keys, MD5) before deployment."
            ),
            technicalExplanation = LocalizedText(
                "Gabungkan analisis statis otomatis (sinks/sources) dengan tinjauan konteks manual. Selalu ikuti alur data (taint flow) dari input pengguna menuju fungsi sensitif.",
                "Combine automated static pattern checks with manual context review. Trace data flow from untrusted sources to sensitive sinks."
            ),
            visualExample = """
                Untrusted Source (query/body) -> Validation/Encoding? -> Sensitive Sink (SQL/DOM/File)
            """.trimIndent(),
            safeDemonstration = LocalizedText(
                "Pecahkan skenario Insecure Source Code Patterns di Practice Lab lalu bandingkan kode rentan dan kode perbaikannya.",
                "Complete the Insecure Source Code Patterns scenario and compare vulnerable vs. fixed snippets."
            ),
            commonMistakes = LocalizedText(
                "Menyimpulkan semua hasil grep/regex sebagai bug terkonfirmasi tanpa membaca konteks pemanggilannya.",
                "Reporting every regex match as confirmed without inspecting call context."
            ),
            defensiveDetection = LocalizedText(
                "Gunakan penganalisis statis lokal, pre-commit secret scanning, dan peer code review.",
                "Use local static analyzers, secret scanning, and peer security code reviews."
            ),
            remediationGuidance = LocalizedText(
                "Pindahkan rahasia ke environment/secret manager, ganti MD5/SHA-1 ke Argon2/SHA-256, dan parameterisasi query.",
                "Move secrets to secret managers, replace MD5/SHA-1 with Argon2/SHA-256, and parameterize queries."
            ),
            knowledgeCheck = LabKnowledgeCheck(
                question = LocalizedText(
                    "Algoritma mana yang tepat untuk menyimpan hash kata sandi modern?",
                    "Which algorithm is suitable for modern password hashing?"
                ),
                optionsId = listOf("MD5", "SHA-1", "Argon2id / bcrypt", "Base64"),
                optionsEn = listOf("MD5", "SHA-1", "Argon2id / bcrypt", "Base64"),
                correctIndex = 2,
                explanation = LocalizedText(
                    "Argon2id dan bcrypt dirancang lambat dan tahan serangan brute-force dibanding MD5/SHA-1.",
                    "Argon2id and bcrypt are memory/time-hardened password hashing functions."
                )
            ),
            relatedScenarioId = "scn_insecure_code",
            relatedChallengeId = "chl_adv_code"
        ),
        LabLesson(
            id = "les_adv_auth_design",
            level = LabLevel.ADVANCED,
            category = LabCategory.AUTHENTICATION,
            title = LocalizedText("Kelemahan Desain Autentikasi", "Authentication Design Weaknesses"),
            estimatedMinutes = 10,
            cweRefs = listOf("CWE-287", "CWE-640"),
            owaspRef = "A07:2021 Identification and Authentication Failures",
            learningObjectives = LocalizedText(
                "• Mengevaluasi alur reset password, enumerasi akun, dan rate limiting.\n• Memahami keunggulan federated identity (Google Sign-In / OIDC).",
                "• Evaluate password reset flows, user enumeration, and rate limiting.\n• Understand federated identity (Google Sign-In / OIDC)."
            ),
            simpleExplanation = LocalizedText(
                "Sistem login yang kuat bukan hanya soal password panjang, tetapi juga bagaimana sistem menangani lupa password, percobaan gagal berulang, dan pesan error yang tidak membocorkan daftar akun.",
                "Strong auth goes beyond long passwords: it secures password resets, throttles repeated failures, and avoids leaking whether an account exists."
            ),
            technicalExplanation = LocalizedText(
                "Token reset harus acak secara kriptografis (CSPRNG), sekali pakai, kedaluwarsa cepat, dan disimpan dalam bentuk hash. Terapkan respons seragam untuk mencegah enumerasi akun.",
                "Reset tokens must use CSPRNG, be single-use, short-lived, and stored hashed. Return uniform responses to prevent user enumeration."
            ),
            visualExample = """
                Bad Reset : 4-digit code, never expires, reveals "email not found"
                Safe Reset: 256-bit CSPRNG token (hashed), 15m TTL, single-use, uniform message
            """.trimIndent(),
            safeDemonstration = LocalizedText(
                "Tinjau alur reset password sintetis pada skenario Authentication Weaknesses di Practice Lab.",
                "Inspect the synthetic reset flow in the Practice Lab Authentication Weaknesses scenario."
            ),
            commonMistakes = LocalizedText(
                "Mengirim pesan berbeda saat email ada vs. tidak ada atau lupa memberi TTL pendek pada OTP.",
                "Returning distinct messages for existing vs. unknown emails or skipping short OTP TTLs."
            ),
            defensiveDetection = LocalizedText(
                "Audit alur login, reset, MFA, dan mekanisme lockout/rate limit.",
                "Audit sign-in, password reset, MFA, and throttling/lockout controls."
            ),
            remediationGuidance = LocalizedText(
                "Gunakan OAuth/OIDC tepercaya (mis. Google Sign-In via Credential Manager), MFA, dan CSPRNG tokens.",
                "Use trusted OIDC/OAuth (like Google Sign-In via Credential Manager), MFA, and CSPRNG tokens."
            ),
            knowledgeCheck = LabKnowledgeCheck(
                question = LocalizedText(
                    "Sifat token reset password yang paling aman adalah...",
                    "The safest property for a password reset token is..."
                ),
                optionsId = listOf("4 angka berurutan", "Acak kriptografis, sekali pakai, masa berlaku singkat", "Dapat dipakai berulang kali", "Tercatat di URL publik"),
                optionsEn = listOf("4 sequential digits", "CSPRNG random, single-use, short TTL", "Reusable forever", "Stored in public logs"),
                correctIndex = 1,
                explanation = LocalizedText(
                    "Entropi tinggi, masa berlaku pendek, dan sifat sekali pakai mencegah penebakan atau replay.",
                    "High entropy, short expiry, and single-use prevent guessing and replay."
                )
            ),
            relatedScenarioId = "scn_auth_weak",
            relatedChallengeId = "chl_beg_auth"
        ),
        LabLesson(
            id = "les_adv_session",
            level = LabLevel.ADVANCED,
            category = LabCategory.AUTHENTICATION,
            title = LocalizedText("Manajemen Sesi yang Aman", "Secure Session Management"),
            estimatedMinutes = 9,
            cweRefs = listOf("CWE-384", "CWE-613"),
            learningObjectives = LocalizedText(
                "• Memahami pencegahan session fixation dan pencabutan sesi.\n• Merancang batas waktu sesi dan rotasi token.",
                "• Understand session fixation defense and revocation.\n• Design idle timeouts and token rotation."
            ),
            simpleExplanation = LocalizedText(
                "Saat pengguna logout atau mengganti password, semua gelang sesi lama harus segera dibatalkan agar tidak bisa dipakai kembali.",
                "When someone signs out or changes their password, old session wristbands must be revoked immediately so they cannot be reused."
            ),
            technicalExplanation = LocalizedText(
                "Selalu regenerasi ID sesi setelah login (anti session fixation), terapkan idle & absolute timeout, dan sediakan pencabutan sesi di server.",
                "Regenerate session IDs on login (prevent fixation), enforce idle and absolute timeouts, and support server-side revocation."
            ),
            visualExample = """
                Pre-Login SID -> [Auth Success] -> Issue NEW SID (invalidate old SID)
            """.trimIndent(),
            safeDemonstration = LocalizedText(
                "Evaluasi perilaku sesi dan atribut cookie pada skenario CSRF dan Authentication di Practice Lab.",
                "Review cookie/session attributes inside the CSRF and Authentication Practice Lab scenarios."
            ),
            commonMistakes = LocalizedText(
                "Hanya menghapus cookie di browser saat logout tanpa membatalkan sesi di server.",
                "Clearing client cookies on logout without revoking the session server-side."
            ),
            defensiveDetection = LocalizedText(
                "Periksa rotasi token setelah autentikasi dan verifikasi logout benar-benar mematikan token.",
                "Check that tokens rotate upon authentication and become invalid after logout."
            ),
            remediationGuidance = LocalizedText(
                "Rotasi ID sesi saat login/elevasi hak, batasi TTL, dan cabut token lama saat ganti password.",
                "Rotate session IDs on auth/elevation, bound lifetimes, and revoke old tokens on password change."
            ),
            knowledgeCheck = LabKnowledgeCheck(
                question = LocalizedText(
                    "Menerbitkan ID sesi baru segera setelah login berhasil mencegah serangan...",
                    "Issuing a fresh session ID immediately after login prevents..."
                ),
                optionsId = listOf("Session Fixation", "Mixed Content", "DNS Spoofing", "Port Scanning"),
                optionsEn = listOf("Session Fixation", "Mixed Content", "DNS Spoofing", "Port Scanning"),
                correctIndex = 0,
                explanation = LocalizedText(
                    "Regenerasi ID sesi membatalkan ID lama yang mungkin sudah diketahui pihak lain sebelum login.",
                    "Regeneration invalidates any pre-authentication session identifier."
                )
            ),
            relatedScenarioId = "scn_auth_weak",
            relatedChallengeId = "chl_beg_auth"
        ),
        LabLesson(
            id = "les_adv_network",
            level = LabLevel.ADVANCED,
            category = LabCategory.NETWORK_SECURITY,
            title = LocalizedText("Eksposur Layanan Jaringan", "Network Service Exposure"),
            estimatedMinutes = 10,
            cweRefs = listOf("CWE-284"),
            owaspRef = "A05:2021 Security Misconfiguration",
            learningObjectives = LocalizedText(
                "• Memahami risiko layanan plaintext (Telnet/FTP) dan database terbuka (Redis/MySQL/MongoDB).\n• Melakukan segmentasi dan pengurangan permukaan serang.",
                "• Recognize risks of plaintext services (Telnet/FTP) and exposed DBs (Redis/MySQL/MongoDB).\n• Apply segmentation and attack surface reduction."
            ),
            simpleExplanation = LocalizedText(
                "Setiap port terbuka seperti pintu atau jendela tambahan pada rumah. Database dan panel admin seharusnya hanya terbuka di ruang dalam, bukan menghadap jalan raya.",
                "Every open port is an extra door or window. Databases and admin panels belong inside private rooms, never facing the open street."
            ),
            technicalExplanation = LocalizedText(
                "Dalam asesmen jaringan berizin, periksa layanan yang tidak semestinya terbuka seperti TCP/23 (Telnet), TCP/21 (FTP), TCP/6379 (Redis), TCP/3306 (MySQL), dan TCP/27017 (MongoDB).",
                "In authorized network assessments, flag unnecessarily exposed plaintext or DB listeners such as Telnet (23), FTP (21), Redis (6379), MySQL (3306), and MongoDB (27017)."
            ),
            visualExample = """
                Internet -> [Firewall: Allow 443 only] -> [App] -> [Private DB: 5432 bound to internal IP]
            """.trimIndent(),
            safeDemonstration = LocalizedText(
                "Setelah belajar di sini, gunakan modul Network Discovery resmi hanya pada jaringan privat RFC1918 atau loopback milik Anda.",
                "After this lesson, run the authorized Network Discovery screen strictly on your own RFC1918 private subnet or loopback."
            ),
            commonMistakes = LocalizedText(
                "Mengikat layanan database ke 0.0.0.0 sehingga dapat dijangkau seluruh subnet.",
                "Binding database listeners to 0.0.0.0 so the entire subnet can reach them."
            ),
            defensiveDetection = LocalizedText(
                "Inventaris port terbuka secara berkala pada subnet resmi dan bandingkan dengan baseline yang disetujui.",
                "Periodically inventory open ports on authorized subnets against an approved baseline."
            ),
            remediationGuidance = LocalizedText(
                "Matikan layanan plaintext, bind DB ke localhost/subnet privat, dan terapkan aturan firewall default-deny.",
                "Disable plaintext protocols, bind DBs internally, and enforce default-deny firewall rules."
            ),
            knowledgeCheck = LabKnowledgeCheck(
                question = LocalizedText(
                    "Layanan manakah yang paling berisiko jika terekspos langsung tanpa autentikasi di jaringan?",
                    "Which service carries severe risk if exposed directly on a network without auth?"
                ),
                optionsId = listOf("Redis (TCP/6379) & Telnet (TCP/23)", "HTTPS (TCP/443)", "SFTP terenkripsi", "Tidak ada"),
                optionsEn = listOf("Redis (TCP/6379) & Telnet (TCP/23)", "HTTPS (TCP/443)", "Encrypted SFTP", "None"),
                correctIndex = 0,
                explanation = LocalizedText(
                    "Redis sering tidak aktif autentikasi bawaannya dan Telnet mengirim semua data tanpa enkripsi.",
                    "Redis frequently defaults without auth and Telnet transmits everything in plaintext."
                )
            ),
            relatedScenarioId = "scn_misconfig",
            relatedChallengeId = "chl_adv_network"
        ),
        LabLesson(
            id = "les_adv_chaining",
            level = LabLevel.ADVANCED,
            category = LabCategory.WEB_SECURITY,
            title = LocalizedText("Konsep Vulnerability Chaining", "Vulnerability Chaining Concepts"),
            estimatedMinutes = 10,
            learningObjectives = LocalizedText(
                "• Memahami bagaimana beberapa kelemahan kecil dapat saling memperkuat.\n• Memprioritaskan remediasi berdasarkan jalur risiko nyata.",
                "• Understand how small weaknesses combine to amplify risk.\n• Prioritize fixes along real risk paths."
            ),
            simpleExplanation = LocalizedText(
                "Terkadang satu temuan tingkat rendah tampak sepele sendiri. Namun jika digabung dengan kelemahan lain (mis. informasi debug + kontrol akses lemah), dampak keseluruhannya menjadi jauh lebih besar.",
                "One low-severity clue can look minor alone, yet combined with a second flaw (e.g., debug leak + weak access check), total risk grows significantly."
            ),
            technicalExplanation = LocalizedText(
                "Contoh rantai defensif: kebocoran path internal di robots.txt -> endpoint API tanpa otorisasi -> respons JSON membocorkan data berlebih. Memutus satu mata rantai utama (otorisasi) meruntuhkan risiko utama.",
                "Defensive chain example: internal path hint in robots.txt -> missing authz on API -> excessive JSON exposure. Fixing the core link (authorization) breaks the chain."
            ),
            visualExample = """
                [Info Leak (LOW)] ---> [Missing AuthZ (HIGH)] ---> [Sensitive Data Exposure]
                Fix root link (AuthZ) + harden secondary links (least exposure).
            """.trimIndent(),
            safeDemonstration = LocalizedText(
                "Bandingkan temuan terpisah di layar Kerentanan aplikasi utama dan pikirkan apakah dua temuan saling terkait.",
                "Review separate findings and reason about whether they interact to enlarge impact."
            ),
            commonMistakes = LocalizedText(
                "Mengabaikan semua temuan Low/Info tanpa melihat apakah mereka memperburuk temuan lain.",
                "Ignoring every Low/Info clue without evaluating how it interacts with other weaknesses."
            ),
            defensiveDetection = LocalizedText(
                "Kelompokkan temuan berdasarkan komponen terdampak dan evaluasi skenario dampak gabungan.",
                "Group findings by affected component and assess combined risk scenarios."
            ),
            remediationGuidance = LocalizedText(
                "Perbaiki kontrol utama terlebih dahulu, lalu tutup celah pendukung sebagai pertahanan berlapis.",
                "Remediate primary broken controls first, then close secondary exposures as defense-in-depth."
            ),
            knowledgeCheck = LabKnowledgeCheck(
                question = LocalizedText(
                    "Apa strategi terbaik menghadapi potensi rantai kerentanan?",
                    "What is the best defensive strategy against vulnerability chaining?"
                ),
                optionsId = listOf("Perbaiki kontrol akar paling kritis lalu terapkan defense-in-depth", "Tutup hanya pesan error", "Abaikan temuan", "Hapus log"),
                optionsEn = listOf("Fix the root critical control first, then add defense-in-depth", "Hide error messages only", "Ignore findings", "Delete logs"),
                correctIndex = 0,
                explanation = LocalizedText(
                    "Menutup akar masalah memutus rantai risiko dan pertahanan berlapis mencegah kegagalan tunggal.",
                    "Fixing the root cause breaks the chain while defense-in-depth removes single points of failure."
                )
            ),
            relatedScenarioId = "scn_info_exposure",
            relatedChallengeId = "chl_adv_arch"
        ),
        LabLesson(
            id = "les_adv_remediation",
            level = LabLevel.ADVANCED,
            category = LabCategory.SOURCE_CODE_SECURITY,
            title = LocalizedText("Strategi Remediasi yang Aman", "Secure Remediation Strategies"),
            estimatedMinutes = 9,
            learningObjectives = LocalizedText(
                "• Merancang perbaikan yang tuntas, minimal efek samping, dan mudah diverifikasi.\n• Menerapkan backup dan prosedur rollback.",
                "• Design thorough, low-risk, verifiable fixes.\n• Apply backups and rollback plans."
            ),
            simpleExplanation = LocalizedText(
                "Memperbaiki celah keamanan seperti memperbaiki pipa air utama: kita harus memastikan tidak ada kebocoran lain, membuat cadangan sebelum mengubah, dan menguji ulang setelah selesai.",
                "Fixing a flaw is like repairing a main water pipe: keep a backup first, avoid unintended leaks, and re-test thoroughly afterward."
            ),
            technicalExplanation = LocalizedText(
                "Setiap patch harus memiliki: akar masalah yang jelas, diff minimal, analisis efek samping, langkah verifikasi non-destruktif, serta kemampuan rollback cepat.",
                "Every patch should document root cause, minimal diff, side-effect analysis, non-destructive verification steps, and fast rollback readiness."
            ),
            visualExample = """
                Verify Flaw -> Backup Original -> Minimal Patch -> Re-test -> Mark VERIFIED
            """.trimIndent(),
            safeDemonstration = LocalizedText(
                "Gunakan layar Solution & Verification di Practice Lab untuk membandingkan kode rentan vs. perbaikan berdampingan.",
                "Use the Solution & Verification panel in Practice Lab to compare vulnerable and fixed code side by side."
            ),
            commonMistakes = LocalizedText(
                "Menandai temuan sebagai FIXED tanpa menjalankan ulang verifikasi teknis.",
                "Marking a finding FIXED without re-running technical verification."
            ),
            defensiveDetection = LocalizedText(
                "Tambahkan tes regresi keamanan agar bug yang sama tidak muncul kembali (regression).",
                "Add security regression tests so fixed defects do not re-appear."
            ),
            remediationGuidance = LocalizedText(
                "Simpan backup kode, tinjau perubahan bersama tim, verifikasi ulang bukti, lalu dokumentasikan di laporan.",
                "Back up originals, peer-review diffs, re-verify evidence, and record outcomes in reports."
            ),
            knowledgeCheck = LabKnowledgeCheck(
                question = LocalizedText(
                    "Langkah wajib sebelum menandai sebuah temuan keamanan sebagai FIXED adalah...",
                    "What step is required before marking a security finding as FIXED?"
                ),
                optionsId = listOf("Menjalankan ulang verifikasi non-destruktif pada hasil perbaikan", "Menghapus laporan", "Menonaktifkan alert", "Menunggu 1 tahun"),
                optionsEn = listOf("Re-running non-destructive verification on the fix", "Deleting the report", "Disabling alerts", "Waiting 1 year"),
                correctIndex = 0,
                explanation = LocalizedText(
                    "Verifikasi ulang membuktikan bahwa perbaikan benar-benar menutup akar masalah tanpa efek samping.",
                    "Re-verification proves the fix actually resolves the root cause."
                )
            ),
            relatedScenarioId = "scn_clean_control",
            relatedChallengeId = "chl_adv_code"
        ),
        LabLesson(
            id = "les_adv_methodology",
            level = LabLevel.ADVANCED,
            category = LabCategory.SECURITY_CONFIGURATION,
            title = LocalizedText("Metodologi Asesmen Keamanan", "Security Assessment Methodology"),
            estimatedMinutes = 10,
            learningObjectives = LocalizedText(
                "• Memahami siklus asesmen etis: Ruang lingkup -> Observasi -> Verifikasi -> Pelaporan -> Remediasi.\n• Menghindari klaim berlebihan tanpa bukti.",
                "• Understand the ethical assessment lifecycle: Scope -> Observe -> Verify -> Report -> Remediate.\n• Avoid overclaiming without evidence."
            ),
            simpleExplanation = LocalizedText(
                "Asesmen yang profesional mengikuti tahapan jelas agar aman, terukur, dan bisa dipertanggungjawabkan — tidak asal menebak atau mengandalkan klaim tanpa bukti.",
                "Professional assessment follows a repeatable workflow so every claim is safe, measurable, and backed by evidence."
            ),
            technicalExplanation = LocalizedText(
                "Selalu bedakan temuan CONFIRMED (bukti teknis jelas), POTENTIAL (perlu verifikasi konteks), NEEDS_REVIEW, dan LIMITATIONS (cakupan yang tidak diuji).",
                "Always separate CONFIRMED findings (clear technical evidence), POTENTIAL indicators, NEEDS_REVIEW items, and explicit assessment limitations."
            ),
            visualExample = """
                1. Written Scope -> 2. Safe Checks -> 3. Evidence Verification -> 4. Honest Report -> 5. Re-test Fix
            """.trimIndent(),
            safeDemonstration = LocalizedText(
                "Gunakan mode Manual Vulnerability Detection di Practice Lab untuk melatih penyusunan bukti yang dapat dipercaya.",
                "Use Manual Vulnerability Detection Mode in Practice Lab to practice evidence-backed reporting."
            ),
            commonMistakes = LocalizedText(
                "Menganggap prediksi AI sebagai bukti terkonfirmasi atau tidak menuliskan keterbatasan asesmen.",
                "Treating AI predictions as confirmed proof or omitting assessment limitations."
            ),
            defensiveDetection = LocalizedText(
                "Evaluasi setiap klaim dengan pertanyaan: bukti teknis apa yang mendukung ini dan bagaimana cara memverifikasinya secara aman?",
                "Challenge every claim: what technical evidence supports this and how can it be safely verified?"
            ),
            remediationGuidance = LocalizedText(
                "Dokumentasikan prasyarat, bukti tersanitasi, dampak, rekomendasi, dan keterbatasan secara jujur.",
                "Document prerequisites, sanitized evidence, impact, remediation, and limitations honestly."
            ),
            knowledgeCheck = LabKnowledgeCheck(
                question = LocalizedText(
                    "Bila AI memprediksi potensi celah tetapi tidak ada bukti teknis pendukung, status paling jujur adalah...",
                    "When AI predicts a weakness without technical proof, the most honest status is..."
                ),
                optionsId = listOf("CONFIRMED", "POTENTIAL / NEEDS_REVIEW (bukan bukti mandiri)", "CRITICAL terbukti", "FIXED"),
                optionsEn = listOf("CONFIRMED", "POTENTIAL / NEEDS_REVIEW (not independent proof)", "Verified CRITICAL", "FIXED"),
                correctIndex = 1,
                explanation = LocalizedText(
                    "Prediksi AI tidak boleh diperlakukan sebagai bukti terkonfirmasi tanpa observasi teknis yang dapat direproduksi.",
                    "AI predictions must never be treated as confirmed evidence without reproducible technical observation."
                )
            ),
            relatedScenarioId = "scn_clean_control",
            relatedChallengeId = "chl_adv_arch"
        )
    )
}
