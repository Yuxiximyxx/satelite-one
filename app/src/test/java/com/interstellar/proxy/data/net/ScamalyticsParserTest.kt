package com.interstellar.proxy.data.net

import org.junit.Test

class ScamalyticsParserTest {

    @Test
    fun `parses public page fixture for sample IP`() {
        val html = javaClass.getResourceAsStream("scamalytics_43_255_191_166.html")
            ?.bufferedReader(Charsets.UTF_8)
            ?.readText()
            ?: error("missing fixture")
        val risk = ScamalyticsParser.parse("43.255.191.166", html) ?: error("parse returned null")
        check(risk.ip == "43.255.191.166")
        check(risk.score == 0)
        check(risk.level == IpRiskLevel.Low)
        check(risk.country == "Hong Kong")
        check(risk.countryCode == "HK")
        check(risk.region == "Kowloon")
        check(risk.city == "Hong Kong")
        check(risk.asn == "AS51847")
        check(risk.isp == "Nearoute Limited")
        check(risk.check(IpRiskGroup.Blacklist, "Firehol") == true)
        check(risk.check(IpRiskGroup.Blacklist, "IP2ProxyLite") == false)
        check(risk.check(IpRiskGroup.Blacklist, "IPsum") == false)
        check(risk.check(IpRiskGroup.Blacklist, "Spamhaus") == false)
        check(risk.check(IpRiskGroup.Blacklist, "X4Bnet Spambot") == false)
        check(risk.check(IpRiskGroup.Proxy, "Anonymizing VPN") == true)
        check(risk.check(IpRiskGroup.Proxy, "Tor Exit Node") == false)
        check(risk.check(IpRiskGroup.Proxy, "Server") == false)
        check(risk.check(IpRiskGroup.Datacenter, "Residential Proxy") == true)
        check(risk.check(IpRiskGroup.Datacenter, "Datacenter") == false)
    }

    @Test
    fun `gunzips raw response bytes`() {
        val html = javaClass.getResourceAsStream("scamalytics_43_255_191_166.html")
            ?.readBytes()
            ?: error("missing fixture")
        val gzipped = java.io.ByteArrayOutputStream().use { out ->
            java.util.zip.GZIPOutputStream(out).use { it.write(html) }
            out.toByteArray()
        }
        check(gzipped[0] == 0x1f.toByte() && gzipped[1] == 0x8b.toByte())
        val risk = ScamalyticsParser.parseBytes("43.255.191.166", gzipped) ?: error("gzip parse failed")
        check(risk.score == 0)
        check(risk.asn == "AS51847")
    }
}
