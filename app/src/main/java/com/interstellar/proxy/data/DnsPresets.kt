package com.interstellar.proxy.data

import com.interstellar.proxy.data.model.DnsOverrideEntry

/**
 * 公共 DNS 域名 → IP 引导覆写（hosts 语义），便于污染环境下解析 DoH/DoT 域名。
 * 只写入 [DnsOverridesStore]，不改 DNS 栈。
 */
object DnsPresets {
    data class Preset(val id: String, val titleResHint: String, val entries: List<Pair<String, String>>)

    val all = listOf(
        Preset(
            "ali",
            "阿里 DNS",
            listOf(
                "dns.alidns.com" to "223.5.5.5",
                "dns.alidns.com" to "223.6.6.6",
            ),
        ),
        Preset(
            "dnspod",
            "腾讯 DNSPod",
            listOf("doh.pub" to "1.12.12.12", "dot.pub" to "1.12.12.12"),
        ),
        Preset(
            "cloudflare",
            "Cloudflare",
            listOf(
                "cloudflare-dns.com" to "1.1.1.1",
                "one.one.one.one" to "1.1.1.1",
                "1dot1dot1dot1.cloudflare-dns.com" to "1.0.0.1",
            ),
        ),
        Preset(
            "google",
            "Google",
            listOf("dns.google" to "8.8.8.8", "dns.google" to "8.8.4.4"),
        ),
    )

    /** 合并同域名多 IP：同一 domains 字段用逗号，每个 IP 一条；已存在同 domain+ip 则跳过。 */
    fun apply(preset: Preset): Int {
        var added = 0
        // 按 IP 分组：每个 IP 一条，domains 可含多个同名（实际一对一更清晰）
        val existing = DnsOverridesStore.entries.map { it.domains.trim().lowercase() to it.ip.trim() }.toSet()
        for ((domain, ip) in preset.entries) {
            val key = domain.lowercase() to ip
            if (key in existing) continue
            DnsOverridesStore.upsert(
                DnsOverrideEntry(
                    id = DnsOverridesStore.newId(),
                    enabled = true,
                    domains = domain,
                    ip = ip,
                ),
            )
            added++
        }
        return added
    }
}
