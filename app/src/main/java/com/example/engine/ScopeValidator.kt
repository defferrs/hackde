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

sealed interface NetworkScopeValidationResult {
    data class Valid(
        val normalizedScope: String,
        val hosts: List<String>,
        val isSubnet: Boolean,
        val subnetLabel: String
    ) : NetworkScopeValidationResult

    data class Blocked(val reasonId: String, val reasonEn: String) : NetworkScopeValidationResult
}

object ScopeValidator {
    private val blockedMetadataHosts = setOf("169.254.169.254", "metadata.google.internal")
    private const val MAX_AUTHORIZED_HOSTS = 254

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
        excludedPathsCsv: String,
        allowLoopbackHttpForTest: Boolean = false
    ): ScopeValidationResult {
        if (rawUrl.isBlank()) {
            return ScopeValidationResult.Blocked(
                "URL target tidak boleh kosong.",
                "Target URL cannot be empty."
            )
        }
        val trimmed = rawUrl.trim()
        val isHttp = trimmed.startsWith("http://", ignoreCase = true)
        if (isHttp && !allowLoopbackHttpForTest) {
            return ScopeValidationResult.Blocked(
                "Gunakan HTTPS. Pengiriman HTTP polos diblokir oleh kebijakan keamanan jaringan aplikasi.",
                "Use HTTPS. Cleartext HTTP requests are blocked by the app's network security policy."
            )
        }
        val candidate = if (trimmed.startsWith("https://", ignoreCase = true) || isHttp) trimmed else "https://$trimmed"
        val uri = try {
            URI(candidate)
        } catch (e: Exception) {
            return ScopeValidationResult.Blocked(
                "Format URL tidak valid: ${e.message}",
                "Invalid URL format: ${e.message}"
            )
        }
        val scheme = uri.scheme?.lowercase()
        val schemeAllowed = scheme == "https" || (allowLoopbackHttpForTest && scheme == "http")
        if (!schemeAllowed) {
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
        val port = if (uri.port == -1) (if (scheme == "http") 80 else 443) else uri.port
        val isLoopbackHost = host == "localhost" || host == "127.0.0.1"
        if (scheme == "http" && (!allowLoopbackHttpForTest || !isLoopbackHost)) {
            return ScopeValidationResult.Blocked(
                "Gunakan HTTPS. Pengiriman HTTP polos diblokir oleh kebijakan keamanan jaringan aplikasi.",
                "Use HTTPS. Cleartext HTTP requests are blocked by the app's network security policy."
            )
        }
        if (!allowLoopbackHttpForTest && port !in setOf(443, 8443, 8080, 3000)) {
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
        if (host in blockedMetadataHosts || addresses.any { it.hostAddress == "169.254.169.254" }) {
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

    /**
     * Strictly validates authorized network discovery targets.
     * - Permanently blocks cloud metadata (169.254.169.254), multicast, and 0.0.0.0.
     * - Allows single authorized private/loopback IPv4 host or localhost.
     * - Allows private RFC1918 IPv4 CIDR subnets from /24 to /32 (hard-capped at 254 hosts).
     * - Blocks arbitrary public internet CIDR sweeps and subnets larger than /24.
     */
    fun validateNetworkScope(rawScope: String): NetworkScopeValidationResult {
        val trimmed = rawScope.trim().lowercase()
        if (trimmed.isEmpty()) {
            return NetworkScopeValidationResult.Blocked(
                "Cakupan jaringan tidak boleh kosong.",
                "Network scope cannot be empty."
            )
        }
        if (trimmed in blockedMetadataHosts || trimmed.startsWith("169.254.")) {
            return NetworkScopeValidationResult.Blocked(
                "Alamat metadata cloud dan link-local 169.254.x.x diblokir secara permanen.",
                "Cloud metadata and link-local 169.254.x.x addresses are permanently blocked."
            )
        }

        if (trimmed == "localhost") {
            return NetworkScopeValidationResult.Valid(
                normalizedScope = "127.0.0.1",
                hosts = listOf("127.0.0.1"),
                isSubnet = false,
                subnetLabel = "Loopback Host (127.0.0.1)"
            )
        }

        if (trimmed.contains("/")) {
            val parts = trimmed.split("/")
            if (parts.size != 2) {
                return NetworkScopeValidationResult.Blocked(
                    "Format CIDR tidak valid. Contoh: 192.168.1.0/24",
                    "Invalid CIDR format. Example: 192.168.1.0/24"
                )
            }
            val ipLong = parseIpv4ToLong(parts[0])
                ?: return NetworkScopeValidationResult.Blocked(
                    "Alamat IPv4 pada CIDR tidak valid.",
                    "Invalid IPv4 address in CIDR."
                )
            val prefix = parts[1].toIntOrNull()
                ?: return NetworkScopeValidationResult.Blocked(
                    "Prefix CIDR tidak valid.",
                    "Invalid CIDR prefix length."
                )
            if (prefix !in 24..32) {
                return NetworkScopeValidationResult.Blocked(
                    "Subnet /$prefix terlalu luas. Untuk keselamatan dan batas laju, maksimal /24 (254 host).",
                    "Subnet /$prefix is too large. For safety and rate limits, the maximum permitted size is /24 (254 hosts)."
                )
            }

            val mask = if (prefix == 0) 0L else (0xFFFFFFFFL shl (32 - prefix)) and 0xFFFFFFFFL
            val network = ipLong and mask
            val broadcast = network or (mask.inv() and 0xFFFFFFFFL)
            val startIp = longToIpv4(network)
            val endIp = longToIpv4(broadcast)

            val startAddr = InetAddress.getByName(startIp)
            val endAddr = InetAddress.getByName(endIp)
            if (isBlockedSpecialAddress(startAddr) || isBlockedSpecialAddress(endAddr)) {
                return NetworkScopeValidationResult.Blocked(
                    "Rentang mencakup alamat terlarang (metadata cloud/multicast/0.0.0.0).",
                    "Range contains forbidden addresses (cloud metadata/multicast/0.0.0.0)."
                )
            }
            if (!isRfc1918OrLoopback(startAddr) || !isRfc1918OrLoopback(endAddr)) {
                return NetworkScopeValidationResult.Blocked(
                    "Pemindaian subnet dibatasi ketat untuk jaringan privat resmi (RFC1918: 10.x, 172.16-31.x, 192.168.x) atau loopback.",
                    "Subnet discovery is strictly restricted to authorized private networks (RFC1918: 10.x, 172.16-31.x, 192.168.x) or loopback."
                )
            }

            val hosts = if (prefix == 32) {
                listOf(longToIpv4(network))
            } else {
                val firstHost = network + 1
                val lastHost = broadcast - 1
                val list = mutableListOf<String>()
                var cur = firstHost
                while (cur <= lastHost && list.size < MAX_AUTHORIZED_HOSTS) {
                    val ip = longToIpv4(cur)
                    if (ip != "169.254.169.254") list += ip
                    cur++
                }
                list
            }
            return NetworkScopeValidationResult.Valid(
                normalizedScope = "${longToIpv4(network)}/$prefix",
                hosts = hosts,
                isSubnet = prefix < 32,
                subnetLabel = "${longToIpv4(network)}/$prefix (${hosts.size} hosts)"
            )
        }

        // Single IPv4 validation
        val singleLong = parseIpv4ToLong(trimmed)
            ?: return NetworkScopeValidationResult.Blocked(
                "Masukkan alamat IPv4 tunggal, 'localhost', atau subnet privat CIDR (/24–/32).",
                "Enter a single IPv4 address, 'localhost', or a private CIDR subnet (/24–/32)."
            )
        val ip = longToIpv4(singleLong)
        val addr = InetAddress.getByName(ip)
        if (isBlockedSpecialAddress(addr)) {
            return NetworkScopeValidationResult.Blocked(
                "Alamat '$ip' diblokir secara permanen demi keamanan.",
                "Address '$ip' is permanently blocked for safety."
            )
        }
        if (!isRfc1918OrLoopback(addr)) {
            return NetworkScopeValidationResult.Blocked(
                "Penemuan port TCP dibatasi untuk host jaringan privat (RFC1918) atau loopback resmi.",
                "TCP port discovery is restricted to authorized private (RFC1918) or loopback hosts."
            )
        }
        return NetworkScopeValidationResult.Valid(
            normalizedScope = ip,
            hosts = listOf(ip),
            isSubnet = false,
            subnetLabel = "Single Host ($ip)"
        )
    }

    private fun parseIpv4ToLong(ip: String): Long? {
        val octets = ip.split(".")
        if (octets.size != 4) return null
        var result = 0L
        for (o in octets) {
            if (o.isEmpty() || !o.all { it.isDigit() }) return null
            val n = o.toIntOrNull() ?: return null
            if (n !in 0..255) return null
            result = (result shl 8) or n.toLong()
        }
        return result
    }

    private fun longToIpv4(value: Long): String =
        "${(value shr 24) and 0xFF}.${(value shr 16) and 0xFF}.${(value shr 8) and 0xFF}.${value and 0xFF}"

    private fun isBlockedSpecialAddress(addr: InetAddress): Boolean {
        if (addr.isAnyLocalAddress || addr.isMulticastAddress || addr.isLinkLocalAddress) return true
        val bytes = addr.address
        if (bytes.size == 4) {
            val b0 = bytes[0].toInt() and 0xFF
            val b1 = bytes[1].toInt() and 0xFF
            if (b0 == 0) return true
            if (b0 == 169 && b1 == 254) return true
            if (b0 >= 224) return true
        }
        return false
    }

    fun isRfc1918OrLoopback(addr: InetAddress): Boolean {
        if (addr.isLoopbackAddress) return true
        val bytes = addr.address
        if (bytes.size == 4) {
            val b0 = bytes[0].toInt() and 0xFF
            val b1 = bytes[1].toInt() and 0xFF
            if (b0 == 127) return true
            if (b0 == 10) return true
            if (b0 == 172 && b1 in 16..31) return true
            if (b0 == 192 && b1 == 168) return true
        }
        return false
    }

    fun isPrivateOrReserved(addr: InetAddress): Boolean {
        if (addr.isAnyLocalAddress || addr.isLoopbackAddress || addr.isLinkLocalAddress ||
            addr.isSiteLocalAddress || addr.isMulticastAddress
        ) return true
        val bytes = addr.address
        if (bytes.size == 4) {
            val b0 = bytes[0].toInt() and 0xFF
            val b1 = bytes[1].toInt() and 0xFF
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
