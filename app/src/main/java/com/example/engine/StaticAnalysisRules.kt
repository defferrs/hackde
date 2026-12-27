package com.example.engine

import com.example.data.model.SeverityLevel

internal data class StaticAnalysisRule(
    val title: String,
    val regex: Regex,
    val severity: SeverityLevel,
    val confidence: Long,
    val cwe: String,
    val owasp: String,
    val explanation: String,
    val impact: String,
    val remediation: String
)

internal object StaticAnalysisRules {
    val all: List<StaticAnalysisRule> = listOf(
        // --- Secrets & Cryptography ---
        StaticAnalysisRule(
            "Possible Hardcoded Secret or API Key",
            Regex("""(?i)(api[_-]?key|secret[_-]?key|client[_-]?secret|password|auth[_-]?token|private[_-]?key)\s*[:=]\s*["'][A-Za-z0-9+/=_\-]{12,}["']"""),
            SeverityLevel.HIGH, 82L, "CWE-798", "A07:2021 Identification and Authentication Failures",
            "A literal credential-like string appears hardcoded in source code.",
            "Secrets committed to source repositories can be extracted and abused.",
            "Move secrets to environment variables, secret managers, or BuildConfig injection."
        ),
        StaticAnalysisRule(
            "Weak Cryptographic Hash (MD5 / SHA-1)",
            Regex("""(?i)(MessageDigest\.getInstance\(\s*["'](MD5|SHA-?1)["']|hashlib\.(md5|sha1)\(|(?<!\.)\b(md5|sha1)\s*\()"""),
            SeverityLevel.MEDIUM, 90L, "CWE-328", "A02:2021 Cryptographic Failures",
            "MD5 and SHA-1 are collision-prone and unsuitable for passwords or integrity signatures.",
            "Attackers may forge colliding inputs or crack password hashes rapidly.",
            "Use SHA-256/SHA-3 for digests and Argon2id/bcrypt/scrypt for password hashing."
        ),

        // --- RCE / OS Command Injection ---
        StaticAnalysisRule(
            "OS Command Execution (Runtime.exec / ProcessBuilder)",
            Regex("""(Runtime\.getRuntime\(\)\.exec\s*\(|(?<!\.)\bProcessBuilder\s*\()"""),
            SeverityLevel.CRITICAL, 85L, "CWE-78", "A03:2021 Injection",
            "Spawns an operating system process via Runtime.exec or ProcessBuilder.",
            "If any argument incorporates untrusted input, attackers may achieve Remote Code Execution (RCE).",
            "Avoid invoking OS shells with dynamic input; pass strict allowlisted arguments as separate tokens or use native library APIs."
        ),
        StaticAnalysisRule(
            "Python Command Execution (subprocess shell=True / os.system)",
            Regex("""(subprocess\.(run|Popen|call|check_output|check_call)\([^)]*shell\s*=\s*True|os\.(system|popen)\s*\()"""),
            SeverityLevel.CRITICAL, 90L, "CWE-78", "A03:2021 Injection",
            "Invokes a system shell through subprocess(..., shell=True), os.system(), or os.popen().",
            "Untrusted input passed into a shell command enables OS command injection / RCE.",
            "Use subprocess.run([...], shell=False) with a list of validated, allowlisted arguments."
        ),
        StaticAnalysisRule(
            "PHP / Node Shell Command Execution",
            Regex("""((?<!\.)\b(shell_exec|passthru|proc_open)\s*\(|(?<!\.)\b(exec|system)\s*\([^)]*\$|child_process\.(exec|execSync)\s*\()"""),
            SeverityLevel.CRITICAL, 88L, "CWE-78", "A03:2021 Injection",
            "Direct OS command execution call detected (PHP exec/shell_exec/passthru/system/proc_open or Node child_process.exec).",
            "Unsanitized parameters can execute arbitrary server commands (RCE).",
            "Avoid shell wrappers; use execFile/spawn with shell=false and strict input allowlists, or escapeshellarg() only when unavoidable."
        ),
        StaticAnalysisRule(
            "Unsafe Deserialization (Potential RCE Vector)",
            Regex("""(ObjectInputStream\s*\(|\.readObject\s*\(|pickle\.(load|loads)\s*\(|yaml\.load\s*\((?![^)]*SafeLoader)|(?<!\.)\bunserialize\s*\()"""),
            SeverityLevel.HIGH, 82L, "CWE-502", "A08:2021 Software and Data Integrity Failures",
            "Deserializing untrusted objects with native binary/YAML serializers can trigger code execution.",
            "Crafted serialized payloads may execute arbitrary gadgets or commands on the server.",
            "Use safe data formats like JSON, yaml.safe_load(), or explicit schema allowlists."
        ),

        // --- SSRF ---
        StaticAnalysisRule(
            "Potential SSRF (Outbound Request From Dynamic Input)",
            Regex("""(?i)(?:\bfetch|\baxios\.(?:get|post|put|delete)|\brequests\.(?:get|post|put|delete)|urllib\.request\.urlopen|file_get_contents|\b(?:new\s+)?URL)\s*\([^)]*(?:req\.|request\.|params|query|body|input|\${'$'}_(?:GET|POST|REQUEST)|\$\{[^}]+\}|\+\s*[A-Za-z_][A-Za-z0-9_]*|\$\s*[A-Za-z_][A-Za-z0-9_]*url|\buser[_-]?url|\btarget[_-]?url|\bwebhook)"""),
            SeverityLevel.HIGH, 78L, "CWE-918", "A10:2021 Server-Side Request Forgery (SSRF)",
            "Outbound HTTP request or URL constructor appears to consume dynamic/user-controlled input directly.",
            "Attackers may redirect server requests to internal services, loopback ports, or cloud metadata endpoints.",
            "Validate scheme (https only), enforce an explicit host allowlist, block private/link-local IPs after DNS resolution, and disable redirects."
        ),
        StaticAnalysisRule(
            "Potential SSRF (Dynamic cURL URL Option)",
            Regex("""(?i)curl_setopt\s*\([^,]+,\s*CURLOPT_URL\s*,\s*\$"""),
            SeverityLevel.HIGH, 76L, "CWE-918", "A10:2021 Server-Side Request Forgery (SSRF)",
            "PHP cURL sets CURLOPT_URL from a dynamic variable.",
            "If variable originates from user input without strict validation, it may trigger SSRF.",
            "Restrict allowed schemes and hosts using an explicit allowlist and block internal/metadata IP ranges."
        ),

        // --- SQL Injection ---
        StaticAnalysisRule(
            "Raw SQL String Concatenation Indicator",
            Regex("""(?i)(SELECT|INSERT|UPDATE|DELETE)\s+.+[\+\$]\{?.+"""),
            SeverityLevel.HIGH, 72L, "CWE-89", "A03:2021 Injection",
            "Dynamic string concatenation inside a SQL-like statement may indicate SQL injection risk.",
            "Untrusted user input could alter query structure if not parameterized.",
            "Use parameterized queries / prepared statements instead of string concatenation."
        ),
        StaticAnalysisRule(
            "ORM Raw Query Injection Risk",
            Regex("""(?i)(?:\b(?:rawQuery|createNativeQuery|queryRawUnsafe|executeRawUnsafe|whereRaw|orderByRaw)\s*\(|objects\.raw\s*\(|sequelize\.query\s*\(|knex\.raw\s*\(|DB::raw\s*\(|cursor\.execute\s*\([^)]*(?:f["']|\+|\.format\(|\$\{))"""),
            SeverityLevel.HIGH, 84L, "CWE-89", "A03:2021 Injection",
            "ORM raw SQL helper detected (rawQuery, createNativeQuery, queryRawUnsafe, objects.raw, sequelize.query, DB::raw, whereRaw, cursor.execute).",
            "Bypassing ORM parameterization with dynamic strings allows SQL injection (SQLi).",
            "Prefer typed ORM query builders or bind parameters separately instead of interpolating input into raw SQL."
        ),

        // --- XSS (Unescaped Rendering & DOM Sinks) ---
        StaticAnalysisRule(
            "Unsafe Dynamic Evaluation / HTML Injection Sink",
            Regex("""(?i)(\beval\s*\(|innerHTML\s*=|outerHTML\s*=|dangerouslySetInnerHTML|document\.writeln?\s*\()"""),
            SeverityLevel.HIGH, 80L, "CWE-79", "A03:2021 Injection",
            "Direct DOM HTML injection or eval() can execute untrusted scripts.",
            "Cross-site scripting (XSS) if untrusted data reaches this sink.",
            "Use safe text bindings/escaping (textContent, Compose Text) and avoid eval()."
        ),
        StaticAnalysisRule(
            "Unescaped Template / Framework Rendering (XSS Risk)",
            Regex("""(\bv-html\s*=|bypassSecurityTrustHtml\s*\(|\bmark_safe\s*\(|\bMarkup\s*\(|\|\s*safe\b|\{!!\s*.+\s*!!\})"""),
            SeverityLevel.HIGH, 84L, "CWE-79", "A03:2021 Injection",
            "Framework auto-escaping appears bypassed (v-html, bypassSecurityTrustHtml, mark_safe, Markup, |safe, {!! ... !!}).",
            "Rendering untrusted data without escaping enables Cross-Site Scripting (XSS).",
            "Use default auto-escaped bindings or sanitize strictly with a proven HTML sanitizer like DOMPurify when rich HTML is required."
        ),
        StaticAnalysisRule(
            "Unescaped Server Response Output (PHP / Express)",
            Regex("""(?i)(?:\becho\s+[^;]*\${'$'}_(?:GET|POST|REQUEST|COOKIE)\b|res\.(?:send|write)\s*\([^)]*(?:\$\{|\+))"""),
            SeverityLevel.HIGH, 80L, "CWE-79", "A03:2021 Injection",
            "Server response writes request input or concatenated strings directly without HTML escaping.",
            "Reflected XSS if user input is returned in an HTML response context.",
            "Encode output (htmlspecialchars in PHP or a templating engine with auto-escaping in Node/Express) and set proper Content-Type."
        ),

        // --- Transport, Config & Dependency Hygiene ---
        StaticAnalysisRule(
            "Disabled TLS Certificate Verification",
            Regex("""(?i)(TrustAllCerts|X509TrustManager|ALLOW_ALL_HOSTNAME_VERIFIER|rejectUnauthorized\s*:\s*false|verify\s*=\s*False)"""),
            SeverityLevel.CRITICAL, 88L, "CWE-295", "A02:2021 Cryptographic Failures",
            "TLS certificate or hostname verification appears disabled.",
            "Enables trivial man-in-the-middle interception of encrypted traffic.",
            "Remove custom trust-all handlers and use the platform's default certificate validation."
        ),
        StaticAnalysisRule(
            "Insecure Cleartext HTTP URL or Registry",
            Regex("""http://(?!localhost|127\.0\.0\.1|schemas\.android\.com|www\.w3\.org)[a-zA-Z0-9.\-]+"""),
            SeverityLevel.LOW, 75L, "CWE-319", "A02:2021 Cryptographic Failures",
            "Plaintext http:// endpoint or dependency repository detected.",
            "Traffic could be intercepted or tampered with in transit.",
            "Upgrade URLs and package registries to https://."
        ),
        StaticAnalysisRule(
            "Android Hardening Flag (Cleartext / Backup)",
            Regex("""android:(usesCleartextTraffic|allowBackup)\s*=\s*["']true["']"""),
            SeverityLevel.MEDIUM, 85L, "CWE-312", "A05:2021 Security Misconfiguration",
            "Android manifest enables cleartext network traffic or full app data backup.",
            "Sensitive local data or network traffic may be exposed.",
            "Set android:usesCleartextTraffic=\"false\" and android:allowBackup=\"false\" unless explicitly needed."
        ),
        StaticAnalysisRule(
            "WebView JavaScript Interface / File Access Risk",
            Regex("""(setJavaScriptEnabled\s*\(\s*true\s*\)|setAllowFileAccess\s*\(\s*true\s*\))"""),
            SeverityLevel.MEDIUM, 72L, "CWE-749", "A05:2021 Security Misconfiguration",
            "WebView enables JavaScript or local file access; ensure untrusted URLs cannot load.",
            "Could enable script execution or local file reading inside the app sandbox.",
            "Disable file access and restrict allowed navigation origins strictly."
        ),
        StaticAnalysisRule(
            "Potential Dynamic / Unpinned Dependency Version",
            Regex("""(?i)(".*"|\'.*\')\s*:\s*["'](\*|latest|>=)"""),
            SeverityLevel.LOW, 74L, "CWE-1104", "A06:2021 Vulnerable and Outdated Components",
            "Wildcard or floating dependency version detected in manifest.",
            "Non-reproducible builds may silently pull breaking or compromised releases.",
            "Pin explicit verified dependency versions and commit lockfiles."
        )
    )
}
