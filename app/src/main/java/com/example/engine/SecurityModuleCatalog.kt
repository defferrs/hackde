package com.example.engine

import com.example.data.model.ModuleSupportStatus
import com.example.data.model.SecurityTestingModule

object SecurityModuleCatalog {
    const val MOD_HEADERS = "http_headers"
    const val MOD_TLS = "tls_config"
    const val MOD_COOKIES = "cookie_security"
    const val MOD_EXPOSURE = "info_exposure_cors"
    const val MOD_SOURCE_STATIC = "source_static_analysis"
    const val MOD_DEPENDENCIES = "dependency_audit"
    const val MOD_ACTIVE_WEB = "active_web_lab"
    const val MOD_NETWORK_DISCOVERY = "network_discovery_lab"

    val modules: List<SecurityTestingModule> = listOf(
        SecurityTestingModule(
            id = MOD_HEADERS,
            nameId = "Header Keamanan HTTP",
            nameEn = "HTTP Security Headers",
            descId = "Memeriksa keberadaan HSTS, CSP, X-Frame-Options, X-Content-Type-Options, Referrer-Policy, Permissions-Policy, dan COOP secara pasif.",
            descEn = "Passively inspects HSTS, CSP, X-Frame-Options, X-Content-Type-Options, Referrer-Policy, Permissions-Policy, and COOP headers.",
            supportedType = "WEBSITE / WEB_APP / API",
            requiredPermissions = "INTERNET",
            status = ModuleSupportStatus.READY,
            limitationsId = "Hanya memeriksa respons endpoint root/yang dimasukkan; halaman di balik login tidak diuji otomatis.",
            limitationsEn = "Inspects only the supplied endpoint response; authenticated pages are not crawled."
        ),
        SecurityTestingModule(
            id = MOD_TLS,
            nameId = "Konfigurasi & Sertifikat TLS/SSL",
            nameEn = "TLS/SSL Certificate & Protocol",
            descId = "Melakukan jabat tangan TLS untuk memeriksa versi protokol, cipher suite, penerbit sertifikat, masa berlaku, dan validitas hostname.",
            descEn = "Performs a TLS handshake to inspect protocol version, cipher suite, certificate issuer, expiry, and hostname validity.",
            supportedType = "WEBSITE / WEB_APP / API / NETWORK_CONFIG",
            requiredPermissions = "INTERNET",
            status = ModuleSupportStatus.READY,
            limitationsId = "Tidak melakukan pengujian serangan kriptografi aktif seperti Downgrade/Heartbleed.",
            limitationsEn = "Does not run active cryptographic downgrade or exploit probes."
        ),
        SecurityTestingModule(
            id = MOD_COOKIES,
            nameId = "Atribut Keamanan Cookie",
            nameEn = "Cookie Security Attributes",
            descId = "Menganalisis header Set-Cookie untuk flag Secure, HttpOnly, dan SameSite.",
            descEn = "Analyzes Set-Cookie headers for Secure, HttpOnly, and SameSite attributes.",
            supportedType = "WEBSITE / WEB_APP",
            requiredPermissions = "INTERNET",
            status = ModuleSupportStatus.READY,
            limitationsId = "Cookie sesi yang hanya dibuat setelah login/JS client-side tidak akan terlihat.",
            limitationsEn = "Session cookies issued only post-login or via client-side JS will not appear."
        ),
        SecurityTestingModule(
            id = MOD_EXPOSURE,
            nameId = "Paparan Informasi & CORS",
            nameEn = "Information Exposure & CORS",
            descId = "Mendeteksi banner server (Server, X-Powered-By, X-AspNet-Version) dan konfigurasi CORS wildcard permisif.",
            descEn = "Detects server version banners (Server, X-Powered-By, X-AspNet-Version) and permissive wildcard CORS headers.",
            supportedType = "WEBSITE / WEB_APP / API",
            requiredPermissions = "INTERNET",
            status = ModuleSupportStatus.READY,
            limitationsId = "Hanya mengamati header HTTP publik yang dikembalikan pada permintaan GET aman.",
            limitationsEn = "Observes only public HTTP headers returned on a single safe GET request."
        ),
        SecurityTestingModule(
            id = MOD_SOURCE_STATIC,
            nameId = "Analisis Statis Kode Sumber",
            nameEn = "Static Source Code Analysis",
            descId = "Memindai kode Kotlin, Java, JS/TS, Python, PHP, Go, C#, C/C++ secara lokal untuk rahasia hardcoded, kripto lemah, SQL mentah, XSS sink, dan flag tidak aman.",
            descEn = "Locally scans Kotlin, Java, JS/TS, Python, PHP, Go, C#, C/C++ for hardcoded secrets, weak crypto, raw SQL concatenation, XSS sinks, and insecure configs.",
            supportedType = "SOURCE_CODE",
            requiredPermissions = "Storage Access Framework (tanpa izin penyimpanan luas)",
            status = ModuleSupportStatus.READY,
            limitationsId = "Analisis berbasis pola statis dapat menghasilkan false positive; selalu tinjau konteks kode secara manual.",
            limitationsEn = "Pattern-based static analysis may yield false positives; always review code context manually."
        ),
        SecurityTestingModule(
            id = MOD_DEPENDENCIES,
            nameId = "Audit Dependensi & Konfigurasi",
            nameEn = "Dependency & Config Audit",
            descId = "Mendeteksi repositori http://, versi liar/tidak terpin, dan flag debug berbahaya pada build.gradle, package.json, atau requirements.txt.",
            descEn = "Detects insecure http:// registries, unpinned wildcards, and risky debug flags in build.gradle, package.json, or requirements.txt.",
            supportedType = "SOURCE_CODE",
            requiredPermissions = "Tidak ada",
            status = ModuleSupportStatus.PARTIAL,
            limitationsId = "Belum terhubung ke feed CVE real-time (OSV/NVD). Tidak mengarang ID CVE.",
            limitationsEn = "Not yet connected to a live CVE feed (OSV/NVD). Never invents CVE identifiers."
        ),
        SecurityTestingModule(
            id = MOD_ACTIVE_WEB,
            nameId = "Uji Keamanan Web Aktif (Non-Destruktif)",
            nameEn = "Active Web Security Testing (Non-Destructive)",
            descId = "Uji CORS origin acak, metode HTTP OPTIONS (TRACE/PUT/DELETE), inspeksi form HTML/anti-CSRF, keamanan API, robots.txt/security.txt, dan indikator refleksi kanari alfanumerik aman.",
            descEn = "Runs arbitrary-origin CORS probes, HTTP OPTIONS method exposure checks, HTML form/anti-CSRF inspection, API hygiene, robots.txt/security.txt review, and harmless alphanumeric canary reflection indicators.",
            supportedType = "WEBSITE / WEB_APP / API",
            requiredPermissions = "INTERNET (Otorisasi Wajib)",
            status = ModuleSupportStatus.READY,
            limitationsId = "Tidak menjalankan payload eksploitasi SQLi/XSS/SSRF/RCE, brute-force, atau akses data pengguna nyata. Pengujian destruktif ditandai tidak didukung.",
            limitationsEn = "Never runs exploit payloads (SQLi/XSS/SSRF/RCE), brute force, or unauthorized data access. Destructive checks are explicitly unsupported."
        ),
        SecurityTestingModule(
            id = MOD_NETWORK_DISCOVERY,
            nameId = "Penemuan Jaringan & Layanan (Otorisasi)",
            nameEn = "Authorized Network & Service Discovery",
            descId = "Inspeksi antarmuka lokal, penemuan host subnet privat RFC1918 (maks /24) atau loopback, dan pemeriksaan eksposur port TCP umum dengan batas laju & timeout aman.",
            descEn = "Inspects local interfaces, discovers hosts across authorized RFC1918 private subnets (max /24) or loopback, and checks common TCP service exposure with rate limits & timeouts.",
            supportedType = "NETWORK_CONFIG",
            requiredPermissions = "INTERNET, ACCESS_NETWORK_STATE",
            status = ModuleSupportStatus.READY,
            limitationsId = "Dibatasi untuk jaringan privat RFC1918/loopback (maks 254 host). Pemindaian internet publik, SYN flood, dan eksploitasi layanan tidak didukung.",
            limitationsEn = "Restricted to private RFC1918/loopback scopes (max 254 hosts). Public internet sweeping, SYN floods, and service exploitation are unsupported."
        )
    )

    fun defaultAutonomousModules(): List<String> = listOf(
        MOD_HEADERS, MOD_TLS, MOD_COOKIES, MOD_EXPOSURE, MOD_ACTIVE_WEB
    )

    fun plannedChecksSummary(selectedModules: List<String>, isEnglish: Boolean): List<String> {
        val checks = mutableListOf<String>()
        if (MOD_HEADERS in selectedModules) {
            checks += if (isEnglish) "HTTP Security Headers (HSTS, CSP, X-Frame-Options, XCTO, Referrer, Permissions)" else "Header Keamanan HTTP (HSTS, CSP, X-Frame-Options, XCTO, Referrer, Permissions)"
        }
        if (MOD_TLS in selectedModules) {
            checks += if (isEnglish) "TLS handshake, protocol version, cipher, certificate expiry & SAN" else "Jabat tangan TLS, versi protokol, cipher, kedaluwarsa & SAN sertifikat"
        }
        if (MOD_COOKIES in selectedModules) {
            checks += if (isEnglish) "Set-Cookie Secure, HttpOnly, and SameSite flags" else "Flag Secure, HttpOnly, dan SameSite pada Set-Cookie"
        }
        if (MOD_EXPOSURE in selectedModules) {
            checks += if (isEnglish) "Server/framework version banners & wildcard CORS" else "Banner versi server/framework & CORS wildcard"
        }
        if (MOD_ACTIVE_WEB in selectedModules) {
            checks += if (isEnglish) "CORS arbitrary-origin probe, HTTP OPTIONS (TRACE/PUT/DELETE)" else "Probe CORS origin acak & metode HTTP OPTIONS (TRACE/PUT/DELETE)"
            checks += if (isEnglish) "HTML form anti-CSRF token & verbose error/mixed-content check" else "Pemeriksaan token anti-CSRF form HTML & error verbose/mixed-content"
            checks += if (isEnglish) "API Content-Type, Cache-Control & robots.txt / security.txt check" else "Pemeriksaan Content-Type/Cache-Control API & robots.txt / security.txt"
            checks += if (isEnglish) "Harmless alphanumeric canary reflection check (?es_check=escanary7391)" else "Uji refleksi kanari alfanumerik aman (?es_check=escanary7391)"
        }
        if (MOD_NETWORK_DISCOVERY in selectedModules) {
            checks += if (isEnglish) "Authorized RFC1918/loopback TCP reachability & common service exposure" else "Keterjangkauan TCP & eksposur port layanan umum (jaringan privat/loopback)"
        }
        return checks
    }
}
