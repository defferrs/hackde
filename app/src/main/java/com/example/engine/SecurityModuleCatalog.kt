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
            status = ModuleSupportStatus.IMPLEMENTED,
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
            status = ModuleSupportStatus.IMPLEMENTED,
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
            status = ModuleSupportStatus.IMPLEMENTED,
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
            status = ModuleSupportStatus.IMPLEMENTED,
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
            status = ModuleSupportStatus.IMPLEMENTED,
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
            nameId = "Uji Aktif OWASP (SQLi/XSS/CSRF/SSRF/IDOR)",
            nameEn = "Active Web Probes (SQLi/XSS/CSRF/SSRF/IDOR)",
            descId = "Membutuhkan backend pekerja terisolasi & lingkungan lab khusus untuk pengujian payload terkendali.",
            descEn = "Requires an isolated backend worker and dedicated staging lab environment for controlled verification.",
            supportedType = "WEB_APP (Lab Khusus)",
            requiredPermissions = "Backend Worker Terisolasi",
            status = ModuleSupportStatus.PLANNED_LAB_ONLY,
            limitationsId = "TIDAK DIJALANKAN dari perangkat Android demi keamanan dan pencegahan pengujian intrusif.",
            limitationsEn = "NOT executed from the Android client for safety and non-destructive compliance."
        ),
        SecurityTestingModule(
            id = MOD_NETWORK_DISCOVERY,
            nameId = "Penemuan Host & Layanan Jaringan",
            nameEn = "Network Host & Service Discovery",
            descId = "Pemindaian rentang CIDR/jaringan penuh membutuhkan agen jaringan resmi terotorisasi.",
            descEn = "Full CIDR host discovery and service fingerprinting require an authorized network assessment agent.",
            supportedType = "NETWORK_CONFIG (Lab Khusus)",
            requiredPermissions = "Agen Jaringan Resmi",
            status = ModuleSupportStatus.PLANNED_LAB_ONLY,
            limitationsId = "Belum diimplementasikan di perangkat mobile; tidak pernah dilaporkan sebagai selesai.",
            limitationsEn = "Not implemented on mobile; never reported as completed."
        )
    )

    fun defaultAutonomousModules(): List<String> = listOf(
        MOD_HEADERS, MOD_TLS, MOD_COOKIES, MOD_EXPOSURE
    )
}
