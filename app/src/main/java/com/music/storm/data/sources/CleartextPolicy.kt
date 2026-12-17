package com.music.storm.data.sources

import android.security.NetworkSecurityPolicy
import com.music.storm.BuildConfig
import com.music.storm.data.sources.module.ModuleSandboxPolicy
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * Whether Storm will send plain HTTP to [url]'s host, for user-configured
 * addresses (addons, WebDAV, local servers).
 *
 * Dev builds allow any host; prod builds allow loopback, private-network
 * addresses (RFC 1918, 100.64/10, IPv6 unique-local) and `.local` names,
 * never link-local or public hosts.
 */
internal fun cleartextPermitted(url: String): Boolean {
    val host = url.trim().toHttpUrlOrNull()?.host ?: return true
    val platform = runCatching { NetworkSecurityPolicy.getInstance().isCleartextTrafficPermitted(host) }
        .getOrDefault(true)
    if (!platform) return false
    return BuildConfig.FLAVOR == "dev" || isLocalNetworkHost(host)
}

internal fun isLocalNetworkHost(host: String): Boolean {
    val h = host.lowercase().trimEnd('.')
    if (h.endsWith(".local") && ModuleSandboxPolicy.ipLiteral(h) == null) return true
    return ModuleSandboxPolicy.isLocalOrPrivateHost(h) && !ModuleSandboxPolicy.isLinkLocal(h)
}
