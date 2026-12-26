package com.example.lab.data

object LabChallengeCatalog {
    val challenges: List<LabChallenge> = listOf(
        LabChallenge(
            id = "chl_beg_misconfig",
            title = LocalizedText("Audit Header & CORS Portal", "Portal Header & CORS Audit"),
            category = LabCategory.SECURITY_CONFIGURATION,
            difficulty = LabLevel.BEGINNER,
            scenarioId = "scn_misconfig",
            lessonId = "les_int_headers",
            learningObjective = LocalizedText(
                "Mengenali refleksi Origin CORS yang tidak aman serta header pertahanan yang hilang.",
                "Spot unsafe CORS origin reflection and missing defensive headers."
            ),
            timeEstimateMinutes = 8,
            scoringCriteria = LocalizedText(
                "Deteksi kerentanan (20), Jenis (20), Komponen (15), Alasan (15), Bukti (15), Remediasi (15).",
                "Existence (20), Type (20), Component (15), Reasoning (15), Evidence (15), Remediation (15)."
            ),
            completionRequirements = LocalizedText(
                "Kirim investigasi manual di Practice Lab dengan skor minimal 70/100.",
                "Submit a manual investigation in Practice Lab scoring at least 70/100."
            )
        ),
        LabChallenge(
            id = "chl_beg_info",
            title = LocalizedText("Deteksi Kebocoran Error & robots.txt", "Error Trace & robots.txt Leak Check"),
            category = LabCategory.SECURITY_CONFIGURATION,
            difficulty = LabLevel.BEGINNER,
            scenarioId = "scn_info_exposure",
            lessonId = "les_beg_misconfig",
            learningObjective = LocalizedText(
                "Mengidentifikasi kebocoran debug produksi dan path internal di robots.txt.",
                "Identify production debug leaks and internal path hints in robots.txt."
            ),
            timeEstimateMinutes = 7,
            scoringCriteria = LocalizedText("6 kriteria terstruktur (skor lulus 70/100).", "6 structured criteria (passing score 70/100)."),
            completionRequirements = LocalizedText("Tuntaskan investigasi dengan bukti teknis spesifik.", "Complete the investigation with specific technical evidence.")
        ),
        LabChallenge(
            id = "chl_beg_auth",
            title = LocalizedText("Tinjau Alur Reset Password", "Password Reset Flow Review"),
            category = LabCategory.AUTHENTICATION,
            difficulty = LabLevel.BEGINNER,
            scenarioId = "scn_auth_weak",
            lessonId = "les_adv_auth_design",
            learningObjective = LocalizedText(
                "Menilai entropi token reset, rate limiting, dan enumerasi akun.",
                "Evaluate reset token entropy, rate limiting, and account enumeration."
            ),
            timeEstimateMinutes = 10,
            scoringCriteria = LocalizedText("6 kriteria terstruktur (skor lulus 70/100).", "6 structured criteria (passing score 70/100)."),
            completionRequirements = LocalizedText("Berikan alasan risiko dan usulkan CSPRNG + TTL pendek.", "Explain the risk and propose CSPRNG + short TTL.")
        ),
        LabChallenge(
            id = "chl_int_sqli",
            title = LocalizedText("Investigasi Query Login", "Login Query Investigation"),
            category = LabCategory.WEB_SECURITY,
            difficulty = LabLevel.INTERMEDIATE,
            scenarioId = "scn_sqli",
            lessonId = "les_int_sqli",
            learningObjective = LocalizedText(
                "Menemukan risiko SQL Injection pada kode login sintetis dan mengusulkan prepared statement.",
                "Identify SQL Injection risk in synthetic login code and propose prepared statements."
            ),
            timeEstimateMinutes = 10,
            scoringCriteria = LocalizedText("6 kriteria terstruktur (skor lulus 70/100).", "6 structured criteria (passing score 70/100)."),
            completionRequirements = LocalizedText("Skor minimal 70/100 tanpa mengandalkan solusi penuh terlebih dahulu.", "Score at least 70/100 before revealing the full solution.")
        ),
        LabChallenge(
            id = "chl_int_xss",
            title = LocalizedText("Tinjauan Sink HTML Pratinjau", "Preview HTML Sink Review"),
            category = LabCategory.WEB_SECURITY,
            difficulty = LabLevel.INTERMEDIATE,
            scenarioId = "scn_xss",
            lessonId = "les_int_xss",
            learningObjective = LocalizedText(
                "Mengenali sink DOM berbahaya (innerHTML) dan mengusulkan output encoding aman.",
                "Detect unsafe DOM sinks (innerHTML) and propose safe output encoding."
            ),
            timeEstimateMinutes = 9,
            scoringCriteria = LocalizedText("6 kriteria terstruktur (skor lulus 70/100).", "6 structured criteria (passing score 70/100)."),
            completionRequirements = LocalizedText("Tentukan perbaikan DOM aman dan sertakan bukti relevan.", "Specify a safe DOM fix and supporting evidence.")
        ),
        LabChallenge(
            id = "chl_int_csrf",
            title = LocalizedText("Verifikasi Proteksi Form Profil", "Profile Form CSRF Check"),
            category = LabCategory.WEB_SECURITY,
            difficulty = LabLevel.INTERMEDIATE,
            scenarioId = "scn_csrf",
            lessonId = "les_int_csrf",
            learningObjective = LocalizedText(
                "Mengevaluasi token anti-CSRF dan atribut SameSite pada cookie sesi.",
                "Evaluate anti-CSRF tokens and SameSite session cookie flags."
            ),
            timeEstimateMinutes = 9,
            scoringCriteria = LocalizedText("6 kriteria terstruktur (skor lulus 70/100).", "6 structured criteria (passing score 70/100)."),
            completionRequirements = LocalizedText("Jelaskan dampak lintas situs dan dua lapis remediasi.", "Explain cross-site impact and two defense layers.")
        ),
        LabChallenge(
            id = "chl_int_idor",
            title = LocalizedText("Deteksi IDOR API Faktur", "Invoice API IDOR Detection"),
            category = LabCategory.ACCESS_CONTROL,
            difficulty = LabLevel.INTERMEDIATE,
            scenarioId = "scn_idor",
            lessonId = "les_int_idor",
            learningObjective = LocalizedText(
                "Membuktikan akses lintas akun pada endpoint /api/invoices/{id} sintetis.",
                "Identify cross-account access on synthetic /api/invoices/{id}."
            ),
            timeEstimateMinutes = 10,
            scoringCriteria = LocalizedText("6 kriteria terstruktur (skor lulus 70/100).", "6 structured criteria (passing score 70/100)."),
            completionRequirements = LocalizedText("Rujuk bukti ownerId dan tambahkan filter kepemilikan di remediasi.", "Cite ownerId evidence and propose ownership filtering.")
        ),
        LabChallenge(
            id = "chl_int_authz",
            title = LocalizedText("Eskalasi Peran pada Update Profil", "Profile Update Role Escalation"),
            category = LabCategory.ACCESS_CONTROL,
            difficulty = LabLevel.INTERMEDIATE,
            scenarioId = "scn_authz",
            lessonId = "les_int_access",
            learningObjective = LocalizedText(
                "Menemukan celah mass assignment / eskalasi vertikal pada PATCH profil.",
                "Identify mass assignment / vertical escalation on profile PATCH."
            ),
            timeEstimateMinutes = 10,
            scoringCriteria = LocalizedText("6 kriteria terstruktur (skor lulus 70/100).", "6 structured criteria (passing score 70/100)."),
            completionRequirements = LocalizedText("Skor minimal 70/100 dengan rekomendasi allowlist/DTO.", "Score 70+/100 with allowlist/DTO remediation.")
        ),
        LabChallenge(
            id = "chl_int_api",
            title = LocalizedText("Audit Paparan Data API", "API Excessive Exposure Audit"),
            category = LabCategory.API_SECURITY,
            difficulty = LabLevel.INTERMEDIATE,
            scenarioId = "scn_api_insecure",
            lessonId = "les_int_api",
            learningObjective = LocalizedText(
                "Menemukan kebocoran atribut internal JSON dan header caching tidak aman.",
                "Spot internal JSON attribute leaks and unsafe caching headers."
            ),
            timeEstimateMinutes = 9,
            scoringCriteria = LocalizedText("6 kriteria terstruktur (skor lulus 70/100).", "6 structured criteria (passing score 70/100)."),
            completionRequirements = LocalizedText("Rekomendasikan DTO minimal dan Cache-Control: no-store.", "Recommend minimal DTO and Cache-Control: no-store.")
        ),
        LabChallenge(
            id = "chl_adv_code",
            title = LocalizedText("Tinjauan Kode Rahasia & Kripto", "Secrets & Crypto Code Review"),
            category = LabCategory.SOURCE_CODE_SECURITY,
            difficulty = LabLevel.ADVANCED,
            scenarioId = "scn_insecure_code",
            lessonId = "les_adv_code_review",
            learningObjective = LocalizedText(
                "Menemukan rahasia hardcoded dan MD5 pada potongan kode Kotlin sintetis.",
                "Identify hardcoded secrets and MD5 in synthetic Kotlin source code."
            ),
            timeEstimateMinutes = 12,
            scoringCriteria = LocalizedText("6 kriteria terstruktur (skor lulus 70/100).", "6 structured criteria (passing score 70/100)."),
            completionRequirements = LocalizedText("Skor minimal 70/100 dengan rekomendasi pengganti modern.", "Score 70+/100 with modern replacement advice.")
        ),
        LabChallenge(
            id = "chl_adv_network",
            title = LocalizedText("Analisis Risiko Layanan Jaringan", "Network Service Exposure Analysis"),
            category = LabCategory.NETWORK_SECURITY,
            difficulty = LabLevel.ADVANCED,
            scenarioId = "scn_misconfig",
            lessonId = "les_adv_network",
            learningObjective = LocalizedText(
                "Mengevaluasi risiko eksposur layanan dan kebijakan konfigurasi perimeter secara defensif.",
                "Assess service exposure risk and perimeter hardening defensively."
            ),
            timeEstimateMinutes = 10,
            scoringCriteria = LocalizedText("6 kriteria terstruktur (skor lulus 70/100).", "6 structured criteria (passing score 70/100)."),
            completionRequirements = LocalizedText("Selesaikan investigasi konfigurasi aman pada skenario terisolasi.", "Complete the isolated configuration investigation.")
        ),
        LabChallenge(
            id = "chl_adv_arch",
            title = LocalizedText("Verifikasi Baseline Aman (False-Positive Test)", "Hardened Baseline Verification"),
            category = LabCategory.SECURITY_CONFIGURATION,
            difficulty = LabLevel.ADVANCED,
            scenarioId = "scn_clean_control",
            lessonId = "les_adv_methodology",
            learningObjective = LocalizedText(
                "Membuktikan kemampuan membedakan sistem yang sudah diperkeras dari celah nyata tanpa klaim palsu.",
                "Demonstrate ability to recognize hardened systems without false claims."
            ),
            timeEstimateMinutes = 10,
            scoringCriteria = LocalizedText("6 kriteria terstruktur termasuk kejujuran tidak ada kerentanan.", "6 structured criteria including accurately reporting no vulnerability."),
            completionRequirements = LocalizedText("Berikan penilaian berbasis bukti tanpa asumsi yang tidak didukung.", "Submit an evidence-backed assessment with no unsupported assumptions.")
        )
    )

    fun challengeById(id: String): LabChallenge? = challenges.firstOrNull { it.id == id }
}
