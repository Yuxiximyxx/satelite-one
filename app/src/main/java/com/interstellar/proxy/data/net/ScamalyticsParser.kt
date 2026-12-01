package com.interstellar.proxy.data.net

import java.util.zip.GZIPInputStream

/**
 * 解析 Scamalytics 公开 HTML 页（https://scamalytics.com/ip/{ip}）。
 * 字段划分对齐公开页表格：Operator / Location / Datacenter /
 * External Blacklists / Proxies / Residential Proxy。
 * 不使用任何 API key。
 */
object ScamalyticsParser {

    private val commentReg = Regex("<!--[\\s\\S]*?-->")
    private val scoreReg = Regex("""Fraud Score:\s*(\d+)""")
    private val jsonScoreReg = Regex(""""score"\s*:\s*"(\d+)"""")
    private val jsonRiskReg = Regex(""""risk"\s*:\s*"([^"]+)"""")
    private val panelRiskReg = Regex("""class="panel_title[^"]*"[^>]*>([^<]+)<""")
    private val rowReg = Regex(
        """<th\s+class="title[^"]*"[^>]*>([\s\S]*?)</th>|<th>([\s\S]*?)</th>\s*<td[^>]*>([\s\S]*?)</td>""",
        setOf(RegexOption.IGNORE_CASE),
    )
    private val tagReg = Regex("<[^>]+>")
    private val spaceReg = Regex("\\s+")

    private val entities = mapOf(
        "&amp;" to "&",
        "&nbsp;" to " ",
        "&lt;" to "<",
        "&gt;" to ">",
        "&quot;" to "\"",
        "&#39;" to "'",
        "&rsquo;" to "’",
    )

    fun parseBytes(ip: String, data: ByteArray): IpRisk? {
        val decoded = if (data.size > 2 && data[0] == 0x1f.toByte() && data[1] == 0x8b.toByte()) {
            GZIPInputStream(data.inputStream()).use { it.readBytes() }
        } else {
            data
        }
        return parse(ip, decoded.toString(Charsets.UTF_8))
    }

    fun parse(ip: String, html: String): IpRisk? {
        val body = commentReg.replace(html, "")
        val score = (scoreReg.find(body)?.groupValues?.get(1)
            ?: jsonScoreReg.find(body)?.groupValues?.get(1))
            ?.toIntOrNull() ?: return null
        val riskText = jsonRiskReg.find(body)?.groupValues?.get(1)
            ?: panelRiskReg.find(body)?.groupValues?.get(1)
            ?: ""
        val info = linkedMapOf<String, String>()
        val checks = mutableListOf<IpRiskCheck>()
        var section = ""
        for (match in rowReg.findAll(body)) {
            val title = match.groupValues.getOrNull(1)?.takeIf { it.isNotEmpty() }
            if (title != null) {
                section = textOf(title).lowercase()
                continue
            }
            val name = textOf(match.groupValues.getOrNull(2).orEmpty())
            val value = textOf(match.groupValues.getOrNull(3).orEmpty())
            if (name.isEmpty() || value.isEmpty()) continue
            val group = when {
                section == "datacenter" -> IpRiskGroup.Datacenter
                section == "external blacklists" -> IpRiskGroup.Blacklist
                section == "proxies" -> IpRiskGroup.Proxy
                section == "residential proxy" && name.equals("Residential Proxy", ignoreCase = true) ->
                    IpRiskGroup.Datacenter
                section == "residential proxy" && name.equals("Datacenter", ignoreCase = true) ->
                    IpRiskGroup.Datacenter
                else -> null
            }
            if (group == null) {
                if (!value.equals("n/a", ignoreCase = true)) info.putIfAbsent(name, value)
                continue
            }
            checks += IpRiskCheck(
                group = group,
                name = name,
                hit = when (value.lowercase()) {
                    "yes" -> true
                    "no" -> false
                    else -> null
                },
            )
        }
        val isServer = checks.any {
            it.group == IpRiskGroup.Proxy && it.name.equals("Server", ignoreCase = true) && it.hit == true
        }
        val asnRaw = info["ASN"].orEmpty()
        val asn = when {
            asnRaw.isEmpty() -> ""
            asnRaw.startsWith("AS", ignoreCase = true) -> asnRaw
            else -> "AS$asnRaw"
        }
        val normalizedChecks = checks.map { check ->
            if (isServer && check.name.equals("Datacenter", ignoreCase = true) && check.hit == null) {
                check.copy(hit = true)
            } else {
                check
            }
        }
        return IpRisk(
            ip = ip,
            score = score.coerceIn(0, 100),
            level = levelOf(riskText, score),
            hostname = info["Hostname"].orEmpty(),
            asn = asn,
            isp = info["ISP Name"].orEmpty(),
            organization = info["Organization Name"].orEmpty(),
            country = info["Country Name"].orEmpty(),
            countryCode = info["Country Code"].orEmpty().uppercase(),
            region = info["State / Province"].orEmpty(),
            city = info["City"].orEmpty(),
            checks = normalizedChecks,
        )
    }

    private fun levelOf(text: String, score: Int): IpRiskLevel {
        val value = text.lowercase()
        return when {
            value.contains("very high") -> IpRiskLevel.VeryHigh
            value.contains("high") -> IpRiskLevel.High
            value.contains("medium") -> IpRiskLevel.Medium
            value.contains("low") -> IpRiskLevel.Low
            score >= 90 -> IpRiskLevel.VeryHigh
            score >= 60 -> IpRiskLevel.High
            score >= 30 -> IpRiskLevel.Medium
            else -> IpRiskLevel.Low
        }
    }

    private fun textOf(html: String): String {
        var result = tagReg.replace(html, " ")
        for ((entity, ch) in entities) {
            result = result.replace(entity, ch)
        }
        return spaceReg.replace(result, " ").trim()
    }
}
