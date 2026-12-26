package com.example.engine

import com.example.data.model.AuthorizedTarget
import com.example.data.model.EvidenceOrigin
import com.example.data.model.FindingClassification
import com.example.data.model.ModuleSupportStatus
import com.example.data.model.SecurityFinding
import com.example.data.model.SeverityLevel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket
import java.text.SimpleDateFormat
import java.util.Collections
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.atomic.AtomicInteger

data class LocalNetworkInterfaceInfo(
    val interfaceName: String,
    val ipv4Address: String,
    val prefixLength: Int,
    val suggestedSubnet: String,
    val isPrivate: Boolean
)

data class OpenServiceInfo(
    val port: Int,
    val serviceName: String,
    val latencyMs: Long,
    val riskLevel: SeverityLevel,
    val note: String
)

data class DiscoveredHostResult(
    val ipAddress: String,
    val hostname: String,
    val reachable: Boolean,
    val openServices: List<OpenServiceInfo>
)

data class NetworkDiscoveryResult(
    val executionState: ModuleSupportStatus,
    val normalizedScope: String,
    val discoveredHosts: List<DiscoveredHostResult>,
    val findings: List<SecurityFinding>,
    val completedChecks: Int,
    val errorCount: Int,
    val limitations: String,
    val observationsSummary: String,
    val elapsedMs: Long
)

data class ServicePortSpec(
    val port: Int,
    val serviceName: String,
    val riskLevel: SeverityLevel,
    val exposureNote: String,
    val remediation: String
)

/**
 * Authorized, non-destructive Network Discovery Engine.
 *
 * - Reads local network interfaces via standard Java APIs.
 * - Strictly enforces RFC1918 private or loopback scopes (max /24 = 254 hosts).
 * - Permanently blocks cloud metadata (169.254.169.254), multicast, 0.0.0.0, and public internet sweeps.
 * - Uses bounded concurrency, timeouts, rate limiting, and cooperative coroutine cancellation.
 * - Only performs standard TCP connect availability checks (no exploit traffic, no SYN floods).
 */
class NetworkDiscoveryEngine {

    companion object {
        val ESSENTIAL_PORTS = listOf(22, 80, 443, 8080, 8443)
        val SERVICE_PORTS = listOf(21, 22, 23, 25, 53, 80, 110, 143, 443, 445, 3306, 3389, 5432, 6379, 8080, 8443, 27017)

        private val WATCHLIST: Map<Int, ServicePortSpec> = listOf(
            ServicePortSpec(21, "FTP", SeverityLevel.HIGH, "Plaintext FTP service exposed; credentials and data travel unencrypted.", "Replace FTP with SFTP/FTPS or restrict access to a management VPN."),
            ServicePortSpec(22, "SSH", SeverityLevel.INFO, "SSH remote administration port reachable.", "Use key-based authentication, disable root login, and restrict source IPs."),
            ServicePortSpec(23, "Telnet", SeverityLevel.CRITICAL, "Insecure plaintext Telnet service exposed.", "Disable Telnet immediately and migrate to SSH."),
            ServicePortSpec(25, "SMTP", SeverityLevel.LOW, "SMTP mail port reachable; verify relay restrictions.", "Disable open relaying and require TLS + authentication."),
            ServicePortSpec(53, "DNS", SeverityLevel.INFO, "DNS service port reachable.", "Restrict recursive queries to trusted internal clients."),
            ServicePortSpec(80, "HTTP", SeverityLevel.LOW, "Plaintext HTTP service exposed.", "Redirect HTTP traffic to HTTPS with HSTS enabled."),
            ServicePortSpec(110, "POP3", SeverityLevel.MEDIUM, "Plaintext POP3 mail port reachable.", "Use POP3S (995) with TLS encryption."),
            ServicePortSpec(143, "IMAP", SeverityLevel.MEDIUM, "Plaintext IMAP mail port reachable.", "Use IMAPS (993) with TLS encryption."),
            ServicePortSpec(443, "HTTPS", SeverityLevel.INFO, "Encrypted HTTPS service reachable.", "Ensure TLS 1.2/1.3 and valid certificates are enforced."),
            ServicePortSpec(445, "SMB", SeverityLevel.HIGH, "SMB file-sharing port reachable across network.", "Restrict port 445 to segmented internal LAN/VPN; never expose broadly."),
            ServicePortSpec(3306, "MySQL/MariaDB", SeverityLevel.HIGH, "Database service port reachable directly on the network.", "Bind database to localhost or private subnet behind strict firewall rules."),
            ServicePortSpec(3389, "RDP", SeverityLevel.HIGH, "Remote Desktop (RDP) port reachable.", "Require VPN/bastion, Network Level Authentication (NLA), and MFA."),
            ServicePortSpec(5432, "PostgreSQL", SeverityLevel.HIGH, "PostgreSQL database port reachable directly.", "Bind to internal interface and enforce pg_hba.conf + TLS."),
            ServicePortSpec(6379, "Redis", SeverityLevel.CRITICAL, "Redis cache/database port reachable; often lacks auth by default.", "Bind Redis to localhost, require strong authentication/ACL, and isolate behind firewall."),
            ServicePortSpec(8080, "HTTP-Alt", SeverityLevel.LOW, "Alternate HTTP/proxy/admin port reachable.", "Confirm TLS protection and restrict dev/admin dashboards."),
            ServicePortSpec(8443, "HTTPS-Alt", SeverityLevel.INFO, "Alternate HTTPS service/admin port reachable.", "Verify authentication and certificate validity."),
            ServicePortSpec(27017, "MongoDB", SeverityLevel.CRITICAL, "MongoDB port reachable directly on the network.", "Enable authentication, bind to internal networks only, and firewall port 27017.")
        ).associateBy { it.port }

        fun specForPort(port: Int): ServicePortSpec =
            WATCHLIST[port] ?: ServicePortSpec(
                port = port,
                serviceName = "TCP/$port",
                riskLevel = SeverityLevel.INFO,
                exposureNote = "Authorized TCP listener reachable on port $port.",
                remediation = "Verify whether this custom service should be reachable on the network and enforce firewall restrictions."
            )
    }

    private fun utcTimestamp(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date())
    }

    fun getLocalNetworkInterfaces(): List<LocalNetworkInterfaceInfo> {
        val result = mutableListOf<LocalNetworkInterfaceInfo>()
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces() ?: return emptyList()
            for (nif in Collections.list(interfaces)) {
                if (!nif.isUp || nif.isLoopback) continue
                for (ifAddr in nif.interfaceAddresses) {
                    val addr = ifAddr.address
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress ?: continue
                        val prefix = ifAddr.networkPrefixLength.toInt().coerceIn(8, 32)
                        val isPriv = ScopeValidator.isRfc1918OrLoopback(addr)
                        val parts = ip.split(".")
                        val suggested = if (parts.size == 4) {
                            "${parts[0]}.${parts[1]}.${parts[2]}.0/24"
                        } else {
                            "$ip/32"
                        }
                        result += LocalNetworkInterfaceInfo(
                            interfaceName = nif.name ?: "iface",
                            ipv4Address = ip,
                            prefixLength = prefix,
                            suggestedSubnet = suggested,
                            isPrivate = isPriv
                        )
                    }
                }
            }
        } catch (_: Exception) {
            // Permission or platform edge cases safely return empty list
        }
        return result.distinctBy { "${it.interfaceName}:${it.ipv4Address}" }
    }

    suspend fun runAuthorizedDiscovery(
        scopeInput: String,
        portsToCheck: List<Int>,
        assessmentId: String,
        target: AuthorizedTarget,
        timeoutMs: Int = 350,
        rateLimitMs: Long = 10L,
        maxConcurrency: Int = 12,
        onProgress: suspend (
            stage: String,
            scannedHosts: Int,
            totalHosts: Int,
            discoveredSoFar: List<DiscoveredHostResult>,
            findingsCount: Int
        ) -> Unit
    ): NetworkDiscoveryResult = withContext(Dispatchers.IO) {
        val startMs = System.currentTimeMillis()
        val ts = utcTimestamp()
        val safePorts = portsToCheck.filter { it in 1..65535 }.distinct().take(64)
            .ifEmpty { ESSENTIAL_PORTS }

        val scope = ScopeValidator.validateNetworkScope(scopeInput)
        if (scope is NetworkScopeValidationResult.Blocked) {
            return@withContext NetworkDiscoveryResult(
                executionState = ModuleSupportStatus.FAILED,
                normalizedScope = scopeInput.trim(),
                discoveredHosts = emptyList(),
                findings = emptyList(),
                completedChecks = 0,
                errorCount = 1,
                limitations = scope.reasonEn,
                observationsSummary = "BLOCKED by ScopeValidator: ${scope.reasonEn}",
                elapsedMs = System.currentTimeMillis() - startMs
            )
        }
        val valid = scope as NetworkScopeValidationResult.Valid
        val hosts = valid.hosts
        val semaphore = Semaphore(maxConcurrency.coerceIn(1, 24))
        val scannedCounter = AtomicInteger(0)
        val errorsCounter = AtomicInteger(0)
        val findings = Collections.synchronizedList(mutableListOf<SecurityFinding>())
        val discovered = Collections.synchronizedList(mutableListOf<DiscoveredHostResult>())
        val safeTimeout = timeoutMs.coerceIn(100, 3000)

        onProgress("Starting authorized TCP discovery for ${valid.subnetLabel}", 0, hosts.size, emptyList(), 0)

        val observations = StringBuilder().apply {
            appendLine("Scope: ${valid.normalizedScope} (${hosts.size} host(s))")
            appendLine("Ports: ${safePorts.joinToString(", ")}")
            appendLine("Timeout: ${safeTimeout}ms | Concurrency: ${maxConcurrency.coerceIn(1, 24)} | RateLimit: ${rateLimitMs}ms")
            appendLine("Timestamp (UTC): $ts")
        }

        try {
            coroutineScope {
                hosts.map { ip ->
                    async {
                        semaphore.withPermit {
                            coroutineContext.ensureActive()
                            if (rateLimitMs > 0) delay(rateLimitMs.coerceIn(0L, 500L))

                            val openServices = mutableListOf<OpenServiceInfo>()
                            var reachable = false
                            for (port in safePorts) {
                                coroutineContext.ensureActive()
                                val latency = tcpConnectProbe(ip, port, safeTimeout)
                                if (latency >= 0L) {
                                    reachable = true
                                    val spec = specForPort(port)
                                    openServices += OpenServiceInfo(
                                        port = port,
                                        serviceName = spec.serviceName,
                                        latencyMs = latency,
                                        riskLevel = spec.riskLevel,
                                        note = spec.exposureNote
                                    )
                                }
                            }

                            if (!reachable && hosts.size <= 32) {
                                try {
                                    reachable = InetAddress.getByName(ip).isReachable(safeTimeout)
                                } catch (_: Exception) {
                                    errorsCounter.incrementAndGet()
                                }
                            }

                            if (reachable || openServices.isNotEmpty()) {
                                val hostname = try {
                                    InetAddress.getByName(ip).canonicalHostName.takeIf { it != ip }.orEmpty()
                                } catch (_: Exception) {
                                    ""
                                }
                                val hostResult = DiscoveredHostResult(
                                    ipAddress = ip,
                                    hostname = hostname,
                                    reachable = true,
                                    openServices = openServices.sortedBy { it.port }
                                )
                                discovered += hostResult

                                // Create findings only for meaningful exposed services
                                for (svc in hostResult.openServices) {
                                    if (svc.riskLevel in setOf(SeverityLevel.CRITICAL, SeverityLevel.HIGH, SeverityLevel.MEDIUM, SeverityLevel.LOW)) {
                                        val spec = specForPort(svc.port)
                                        findings += SecurityFinding(
                                            assessmentId = assessmentId,
                                            targetId = target.id,
                                            targetName = target.name,
                                            title = "Exposed ${svc.serviceName} Service (TCP/${svc.port}) on $ip",
                                            description = spec.exposureNote,
                                            affectedComponent = "$ip:${svc.port}",
                                            severity = svc.riskLevel.name,
                                            confidence = 92L,
                                            cvssScore = when (svc.riskLevel) {
                                                SeverityLevel.CRITICAL -> 8.6
                                                SeverityLevel.HIGH -> 7.0
                                                SeverityLevel.MEDIUM -> 5.0
                                                else -> 3.1
                                            },
                                            classification = FindingClassification.CONFIRMED.name,
                                            evidenceOrigin = EvidenceOrigin.TECHNICAL_OBSERVATION.name,
                                            cweId = "CWE-284",
                                            owaspRef = "A05:2021 Security Misconfiguration",
                                            vulnerabilityCategory = "Network Service Exposure",
                                            detectionMethod = "Authorized Non-Destructive TCP Connect Probe",
                                            evidenceCollected = "Timestamp: $ts\nHost: $ip${if (hostname.isNotBlank()) " ($hostname)" else ""}\nTCP/${svc.port} (${svc.serviceName}) accepted a standard TCP connection.\nMeasured handshake latency: ${svc.latencyMs} ms",
                                            reproductionPrereqs = "Authorized network access to ${valid.normalizedScope}.",
                                            safeVerificationSteps = "1. From an authorized host on the same subnet, verify listener status:\n   nc -vz -w 2 $ip ${svc.port}\n2. Confirm business necessity and firewall segmentation.",
                                            expectedBehavior = "Only explicitly required and encrypted services are reachable across the authorized network.",
                                            observedBehavior = "TCP/${svc.port} (${svc.serviceName}) open (${svc.latencyMs} ms).",
                                            technicalExplanation = "TCP connect discovery verifies port reachability without sending application exploit payloads.",
                                            potentialImpact = "Unnecessarily exposed plaintext or database services enlarge lateral movement and attack surface.",
                                            remediationAdvice = spec.remediation,
                                            moduleName = "Network Discovery"
                                        )
                                    }
                                }
                            }

                            val doneCount = scannedCounter.incrementAndGet()
                            onProgress(
                                "Scanned $doneCount/${hosts.size} host(s) — ${discovered.size} active",
                                doneCount,
                                hosts.size,
                                discovered.toList().sortedBy { it.ipAddress },
                                findings.size
                            )
                        }
                    }
                }.awaitAll()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            errorsCounter.incrementAndGet()
            observations.appendLine("Discovery error: ${e.javaClass.simpleName}: ${e.message}")
        }

        val sortedHosts = discovered.toList().sortedBy { it.ipAddress }
        observations.appendLine("Active hosts discovered: ${sortedHosts.size}/${hosts.size}")
        sortedHosts.forEach { h ->
            val svcText = if (h.openServices.isEmpty()) "ICMP/reachable (no checked ports open)"
            else h.openServices.joinToString(", ") { "${it.port}/${it.serviceName} (${it.latencyMs}ms)" }
            observations.appendLine("  • ${h.ipAddress}: $svcText")
        }

        val errCount = errorsCounter.get()
        val state = when {
            sortedHosts.isEmpty() && errCount > hosts.size / 2 -> ModuleSupportStatus.FAILED
            errCount > 0 -> ModuleSupportStatus.PARTIAL
            else -> ModuleSupportStatus.COMPLETED
        }

        val limitations = listOf(
            "Only standard TCP connect checks were performed on private RFC1918/loopback targets (max /24).",
            "UNSUPPORTED (Safety Policy): Public internet sweeps, raw SYN stealth scans, UDP flooding, banner exploits, and brute-force logins are not performed.",
            "Firewalls or host power-save policies may drop probes, causing active devices not to appear."
        ).joinToString("\n• ", prefix = "• ")

        NetworkDiscoveryResult(
            executionState = state,
            normalizedScope = valid.normalizedScope,
            discoveredHosts = sortedHosts,
            findings = findings.toList(),
            completedChecks = scannedCounter.get(),
            errorCount = errCount,
            limitations = limitations,
            observationsSummary = observations.toString(),
            elapsedMs = System.currentTimeMillis() - startMs
        )
    }

    /**
     * Returns handshake latency in ms if TCP port accepted connection, or -1L otherwise.
     */
    internal fun tcpConnectProbe(host: String, port: Int, timeoutMs: Int): Long {
        val t0 = System.nanoTime()
        return try {
            Socket().use { sock ->
                sock.connect(InetSocketAddress(host, port), timeoutMs)
            }
            ((System.nanoTime() - t0) / 1_000_000L).coerceAtLeast(0L)
        } catch (_: Exception) {
            -1L
        }
    }
}
