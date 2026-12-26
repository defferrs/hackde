package com.example.engine

import java.net.InetAddress
import java.net.URI

sealed interface ScopeValidationResult {
    data class Valid(
        val normalizedUrl: String,
        val host: String,
        val port: Int,
        val resolvedAddresses: List<InetAddress>
    ) : ScopeValidationResult

    data class Blocked(val reasonId: String, val reasonEn: String) : ScopeValidationResult
}

object ScopeValidator {
    fun normalizeHttpsUrl(rawInput: String): String {
        val trimmed = rawInput.trim()
        return when {
            trimmed.startsWith("https://", ignoreCase = true) -> trimmed
            trimmed.startsWith("http://", ignoreCase = true) -> "https://" + trimmed.removePrefix("http://").removePrefix("HTTP://")
            else -> "https://$trimmed"
        }
    }

    fun validateUrlTarget(
        rawUrl: String,
        allowPrivateAddresses: Boolean,
        excludedPathsCsv: String
    ): ScopeValidationResult {
        if (rawUrl.isBlank()) {
            return ScopeValidationResult.Blocked(
                "URL target tidak boleh kosong.",
                "Target URL cannot be empty."
            )
        }
        val trimmed = rawUrl.trim()
        if (trimmed.startsWith("http://", ignoreCase = true)) {
            return ScopeValidationResult.Blocked(
                "Gunakan HTTPS. Pengiriman HTTP polos diblokir oleh kebijakan keamanan jaringan aplikasi.",
                "Use HTTPS. Cleartext HTTP requests are blocked by the app's network security policy."
            )
        }
        val candidate = if (trimmed.startsWith("https://", ignoreCase = true)) trimmed else "https://$trimmed"
        val uri = try {
            URI(candidate)
        } catch (e: Exception) {
            return ScopeValidationResult.Blocked(
                "Format URL tidak valid: ${e.message}",
                "Invalid URL format: ${e.message}"
            )
        }
        val scheme = uri.scheme?.lowercase()
        if (scheme != "https") {
            return ScopeValidationResult.Blocked(
                "Hanya skema https:// yang diizinkan.",
                "Only the https:// scheme is permitted."
            )
        }
        if (!uri.userInfo.isNullOrEmpty()) {
            return ScopeValidationResult.Blocked(
                "URL dengan kredensial tertanam (user:pass@) ditolak demi keamanan.",
                "URLs containing embedded credentials (user:pass@) are rejected for safety."
            )
        }
        val host = uri.host?.lowercase()
            ?: return ScopeValidationResult.Blocked(
                "Hostname tidak ditemukan pada URL target.",
                "Hostname is missing from target URL."
            )
        val port = if (uri.port == -1) 443 else uri.port
        if (port !in setOf(443, 8443, 8080, 3000)) {
            return ScopeValidationResult.Blocked(
                "Port $port di luar daftar port asesmen web defensif yang diizinkan (443, 8443, 8080, 3000).",
                "Port $port is outside the permitted defensive web assessment ports (443, 8443, 8080, 3000)."
            )
        }

        // Check excluded paths
        val path = uri.rawPath.orEmpty().ifEmpty { "/" }
        val excluded = excludedPathsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        if (excluded.any { path.startsWith(it, ignoreCase = true) }) {
            return ScopeValidationResult.Blocked(
                "Path '$path' termasuk dalam daftar pengecualian ruang lingkup.",
                "Path '$path' is listed in your excluded scope paths."
            )
        }

        // Resolve DNS & enforce SSRF / private IP guard
        val addresses = try {
            InetAddress.getAllByName(host).toList()
        } catch (e: Exception) {
            return ScopeValidationResult.Blocked(
                "Resolusi DNS gagal untuk '$host': ${e.message}",
                "DNS resolution failed for '$host': ${e.message}"
            )
        }
        if (addresses.isEmpty()) {
            return ScopeValidationResult.Blocked(
                "Host '$host' tidak menghasilkan alamat IP.",
                "Host '$host' resolved to no IP addresses."
            )
        }

        // Cloud metadata endpoint is ALWAYS blocked
        val blockedMetadata = setOf("169.254.169.254", "metadata.google.internal")
        if (host in blockedMetadata || addresses.any { it.hostAddress == "169.254.169.254" }) {
            return ScopeValidationResult.Blocked(
                "Alamat metadata cloud diblokir secara permanen.",
                "Cloud metadata addresses are permanently blocked."
            )
        }

        if (!allowPrivateAddresses) {
            val privateMatch = addresses.firstOrNull { isPrivateOrReserved(it) }
            if (privateMatch != null || host == "localhost") {
                return ScopeValidationResult.Blocked(
                    "Alamat privat/lokal (${privateMatch?.hostAddress ?: host}) diblokir untuk mencegah SSRF. Aktifkan izin lab privat pada Target jika ini lingkungan lab resmi.",
                    "Private/loopback address (${privateMatch?.hostAddress ?: host}) is blocked to prevent SSRF. Enable private lab access on the Target if this is an authorized lab."
                )
            }
        }

        return ScopeValidationResult.Valid(
            normalizedUrl = uri.toASCIIString(),
            host = host,
            port = port,
            resolvedAddresses = addresses
        )
    }

    fun isPrivateOrReserved(addr: InetAddress): Boolean {
        if (addr.isAnyLocalAddress || addr.isLoopbackAddress || addr.isLinkLocalAddress ||
            addr.isSiteLocalAddress || addr.isMulticastAddress
        ) return true
        val bytes = addr.address
        if (bytes.size == 4) {
            val b0 = bytes[0].toInt() and 0xFF
            val b1 = bytes[1].toInt() and 0xFF
            // 100.64.0.0/10 CGNAT or 0.0.0.0/8 or 192.0.2.0/24 etc.
            if (b0 == 0 || b0 == 127) return true
            if (b0 == 100 && b1 in 64..127) return true
            if (b0 == 169 && b1 == 254) return true
            if (b0 == 10) return true
            if (b0 == 172 && b1 in 16..31) return true
            if (b0 == 192 && b1 == 168) return true
        }
        return false
    }
}
