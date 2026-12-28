package com.music.storm.data

import okhttp3.ConnectionPool
import okhttp3.Dns
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.net.InetAddress
import java.net.UnknownHostException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Supported encrypted DNS-over-HTTPS (RFC 8484) resolvers.
 *
 * Each provider includes hardcoded bootstrap IPs so resolving the DoH server
 * itself never relies on the ISP's port-53 DNS, and speaks HTTP/2 (required
 * by Quad9 and supported by every provider listed).
 */
enum class DnsProvider(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val primaryIps: String,
    val dotHostname: String,
    val dohUrl: String,
    val bootstrapIps: List<String>,
) {
    SYSTEM(
        id = "system",
        displayName = "System Default",
        subtitle = "Use your phone's network or Android Private DNS",
        primaryIps = "Automatic",
        dotHostname = "",
        dohUrl = "",
        bootstrapIps = emptyList(),
    ),
    CLOUDFLARE(
        id = "cloudflare",
        displayName = "Cloudflare DNS",
        subtitle = "Fast global routing & strong privacy defaults",
        primaryIps = "1.1.1.1 · 1.0.0.1",
        dotHostname = "1dot1dot1dot1.cloudflare-dns.com",
        dohUrl = "https://cloudflare-dns.com/dns-query",
        bootstrapIps = listOf("1.1.1.1", "1.0.0.1"),
    ),
    GOOGLE(
        id = "google",
        displayName = "Google Public DNS",
        subtitle = "Reliable fallback with wide CDN compatibility",
        primaryIps = "8.8.8.8 · 8.8.4.4",
        dotHostname = "dns.google",
        dohUrl = "https://dns.google/dns-query",
        bootstrapIps = listOf("8.8.8.8", "8.8.4.4"),
    ),
    QUAD9(
        id = "quad9",
        displayName = "Quad9",
        subtitle = "Zero-log nonprofit resolver with threat blocking",
        primaryIps = "9.9.9.9 · 149.112.112.112",
        dotHostname = "dns.quad9.net",
        dohUrl = "https://dns.quad9.net/dns-query",
        bootstrapIps = listOf("9.9.9.9", "149.112.112.112"),
    ),
    ADGUARD(
        id = "adguard",
        displayName = "AdGuard DNS",
        subtitle = "Encrypted DoH resolver with ad & tracker filtering",
        primaryIps = "94.140.14.14 · 94.140.15.15",
        dotHostname = "dns.adguard-dns.com",
        dohUrl = "https://dns.adguard-dns.com/dns-query",
        bootstrapIps = listOf("94.140.14.14", "94.140.15.15"),
    ),
    UNCENSORED(
        id = "uncensored",
        displayName = "UncensoredDNS",
        subtitle = "Independent unfiltered Danish anycast resolver",
        primaryIps = "91.239.100.100 · 89.233.43.71",
        dotHostname = "anycast.censurfridns.dk",
        dohUrl = "https://anycast.censurfridns.dk/dns-query",
        bootstrapIps = listOf("91.239.100.100", "89.233.43.71"),
    );

    companion object {
        fun fromId(id: String?): DnsProvider =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: SYSTEM
    }
}

data class DnsTestResult(
    val provider: DnsProvider,
    val success: Boolean,
    val latencyMs: Long,
    val resolvedIp: String? = null,
    val error: String? = null,
)

/**
 * RFC 8484 DNS-over-HTTPS (DoH) resolver plugged into [YouTubeAddressFamily.dns]
 * and therefore every request made through [Http.client] / [Http.transportClient].
 */
object StormDnsResolver : Dns {

    private val DNS_MESSAGE_MEDIA_TYPE = "application/dns-message".toMediaType()
    private const val MIN_TTL_MS = 30_000L
    private const val MAX_TTL_MS = 600_000L

    private data class CacheEntry(
        val addresses: List<InetAddress>,
        val expiresAtMs: Long,
    )

    @Volatile
    var activeProvider: DnsProvider = DnsProvider.SYSTEM
        private set

    private val cache = ConcurrentHashMap<String, CacheEntry>()

    // Map DoH hostnames -> bootstrap IPs so DoH transport never hits ISP port-53 DNS.
    private val bootstrapMap: Map<String, List<InetAddress>> by lazy {
        buildMap {
            DnsProvider.entries.forEach { p ->
                if (p.dohUrl.isNotBlank() && p.bootstrapIps.isNotEmpty()) {
                    val host = runCatching { java.net.URI(p.dohUrl).host?.lowercase() }.getOrNull()
                    if (!host.isNullOrBlank()) {
                        val ips = p.bootstrapIps.mapNotNull { ip ->
                            runCatching { InetAddress.getByName(ip) }.getOrNull()
                        }
                        if (ips.isNotEmpty()) put(host, ips)
                    }
                }
            }
        }
    }

    private val dohClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .callTimeout(8, TimeUnit.SECONDS)
            .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
            .connectionPool(ConnectionPool(4, 3, TimeUnit.MINUTES))
            .dns { hostname ->
                bootstrapMap[hostname.lowercase()] ?: Dns.SYSTEM.lookup(hostname)
            }
            .build()
    }

    fun setProvider(provider: DnsProvider, evictConnections: Boolean = true) {
        val changed = activeProvider != provider
        activeProvider = provider
        cache.clear()
        if (changed && evictConnections) {
            runCatching { Http.evictConnections() }
        }
    }

    fun flushCache() {
        cache.clear()
        runCatching { Http.evictConnections() }
    }

    override fun lookup(hostname: String): List<InetAddress> {
        val provider = activeProvider
        if (provider == DnsProvider.SYSTEM || isLocalOrNumericHost(hostname)) {
            return Dns.SYSTEM.lookup(hostname)
        }
        val key = "${provider.id}:${hostname.lowercase()}"
        val now = System.currentTimeMillis()
        cache[key]?.let { entry ->
            if (entry.expiresAtMs > now && entry.addresses.isNotEmpty()) {
                return entry.addresses
            }
        }
        val resolved = runCatching { queryProvider(provider, hostname) }.getOrNull()
        if (resolved != null && resolved.addresses.isNotEmpty()) {
            cache[key] = CacheEntry(
                addresses = resolved.addresses,
                expiresAtMs = now + resolved.ttlMs.coerceIn(MIN_TTL_MS, MAX_TTL_MS),
            )
            return resolved.addresses
        }
        // Safe fallback if captive portal / offline blocks DoH
        return Dns.SYSTEM.lookup(hostname)
    }

    /**
     * Live end-to-end test of [provider] against `music.youtube.com` (bypassing cache)
     * so Settings can display real measured latency and resolved IP.
     */
    fun testProvider(provider: DnsProvider, host: String = "music.youtube.com"): DnsTestResult {
        val start = System.nanoTime()
        return try {
            val ips = if (provider == DnsProvider.SYSTEM) {
                Dns.SYSTEM.lookup(host)
            } else {
                queryProvider(provider, host).addresses
            }
            val elapsedMs = ((System.nanoTime() - start) / 1_000_000L).coerceAtLeast(1L)
            if (ips.isEmpty()) {
                DnsTestResult(provider, false, elapsedMs, error = "No records returned")
            } else {
                DnsTestResult(provider, true, elapsedMs, resolvedIp = ips.first().hostAddress)
            }
        } catch (e: Exception) {
            val elapsedMs = ((System.nanoTime() - start) / 1_000_000L).coerceAtLeast(1L)
            DnsTestResult(provider, false, elapsedMs, error = e.message ?: "Lookup failed")
        }
    }

    private data class QueryAnswer(val addresses: List<InetAddress>, val ttlMs: Long)

    private fun queryProvider(provider: DnsProvider, hostname: String): QueryAnswer {
        // Resolve IPv4 (A = 1) first — fast, reliable, and compatible with YouTubeAddressFamily.
        val ipv4 = executeDohWireQuery(provider.dohUrl, hostname, recordType = 1)
        if (ipv4.addresses.isNotEmpty()) return ipv4
        // If host is IPv6-only, query AAAA = 28.
        val ipv6 = executeDohWireQuery(provider.dohUrl, hostname, recordType = 28)
        if (ipv6.addresses.isNotEmpty()) return ipv6
        throw UnknownHostException("DoH (${provider.displayName}) returned no records for $hostname")
    }

    private fun executeDohWireQuery(dohUrl: String, hostname: String, recordType: Int): QueryAnswer {
        val wireQuery = encodeDnsQuery(hostname, recordType)
        val request = Request.Builder()
            .url(dohUrl)
            .header("Accept", "application/dns-message")
            .post(wireQuery.toRequestBody(DNS_MESSAGE_MEDIA_TYPE))
            .build()
        dohClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw UnknownHostException("DoH HTTP ${response.code} for $hostname")
            }
            val bytes = response.body?.bytes()
                ?: throw UnknownHostException("Empty DoH body for $hostname")
            return decodeDnsResponse(hostname, bytes)
        }
    }

    private fun isLocalOrNumericHost(host: String): Boolean {
        val h = host.trim().lowercase()
        if (h.isEmpty() || h == "localhost" || h.endsWith(".local") || h.endsWith(".lan") || !h.contains('.')) {
            return true
        }
        // IPv6 literal
        if (h.contains(':')) return true
        // IPv4 literal
        val parts = h.split('.')
        if (parts.size == 4 && parts.all { it.toIntOrNull() in 0..255 }) return true
        return false
    }

    /** Encodes a minimal RFC 1035 DNS query packet with RD=1. */
    private fun encodeDnsQuery(hostname: String, qtype: Int): ByteArray {
        val baos = ByteArrayOutputStream(64)
        val out = DataOutputStream(baos)
        out.writeShort(0) // ID = 0 (recommended by RFC 8484 for HTTP caching)
        out.writeShort(0x0100) // Flags: standard query, Recursion Desired (RD=1)
        out.writeShort(1) // QDCOUNT = 1
        out.writeShort(0) // ANCOUNT = 0
        out.writeShort(0) // NSCOUNT = 0
        out.writeShort(0) // ARCOUNT = 0
        val labels = hostname.trimEnd('.').split('.')
        for (label in labels) {
            val bytes = label.toByteArray(Charsets.US_ASCII)
            out.writeByte(bytes.size and 0x3F)
            out.write(bytes)
        }
        out.writeByte(0) // root terminator
        out.writeShort(qtype) // QTYPE: 1 = A, 28 = AAAA
        out.writeShort(1) // QCLASS: IN
        out.flush()
        return baos.toByteArray()
    }

    /** Decodes A (type 1) and AAAA (type 28) answers + minimum TTL from an RFC 1035 response. */
    private fun decodeDnsResponse(hostname: String, data: ByteArray): QueryAnswer {
        if (data.size < 12) return QueryAnswer(emptyList(), MIN_TTL_MS)
        val rcode = data[3].toInt() and 0x0F
        if (rcode != 0) return QueryAnswer(emptyList(), MIN_TTL_MS)
        val qdCount = readU16(data, 4)
        val anCount = readU16(data, 6)
        var offset = 12

        // Skip questions
        repeat(qdCount) {
            offset = skipDnsName(data, offset)
            if (offset < 0 || offset + 4 > data.size) return QueryAnswer(emptyList(), MIN_TTL_MS)
            offset += 4 // QTYPE + QCLASS
        }

        val addresses = ArrayList<InetAddress>(anCount.coerceAtMost(8))
        var minTtlSec = Long.MAX_VALUE

        repeat(anCount) {
            offset = skipDnsName(data, offset)
            if (offset < 0 || offset + 10 > data.size) return@repeat
            val type = readU16(data, offset)
            val clazz = readU16(data, offset + 2)
            val ttl = readU32(data, offset + 4)
            val rdLength = readU16(data, offset + 8)
            offset += 10
            if (offset + rdLength > data.size) return@repeat
            if (clazz == 1 && ((type == 1 && rdLength == 4) || (type == 28 && rdLength == 16))) {
                val addrBytes = data.copyOfRange(offset, offset + rdLength)
                runCatching { InetAddress.getByAddress(hostname, addrBytes) }
                    .getOrNull()
                    ?.let {
                        addresses.add(it)
                        if (ttl < minTtlSec) minTtlSec = ttl
                    }
            }
            offset += rdLength
        }

        val ttlMs = if (minTtlSec == Long.MAX_VALUE) MIN_TTL_MS else (minTtlSec * 1000L)
        return QueryAnswer(addresses, ttlMs)
    }

    private fun skipDnsName(data: ByteArray, start: Int): Int {
        var pos = start
        var jumps = 0
        while (pos < data.size && jumps < 64) {
            val len = data[pos].toInt() and 0xFF
            if (len == 0) return pos + 1
            if ((len and 0xC0) == 0xC0) {
                // Compression pointer (2 bytes) ends the inline name
                return if (pos + 2 <= data.size) pos + 2 else -1
            }
            pos += 1 + len
            jumps++
        }
        return -1
    }

    private fun readU16(data: ByteArray, offset: Int): Int =
        ((data[offset].toInt() and 0xFF) shl 8) or (data[offset + 1].toInt() and 0xFF)

    private fun readU32(data: ByteArray, offset: Int): Long =
        ((data[offset].toLong() and 0xFF) shl 24) or
            ((data[offset + 1].toLong() and 0xFF) shl 16) or
            ((data[offset + 2].toLong() and 0xFF) shl 8) or
            (data[offset + 3].toLong() and 0xFF)
}
