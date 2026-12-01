package com.interstellar.proxy.data.net

import kotlinx.serialization.Serializable

/** 来自 Scamalytics 公开页的 IP 风险摘要（字段对齐 BettBox 展示，独立解析）。 */
@Serializable
data class IpRisk(
    val ip: String,
    val score: Int,
    val level: IpRiskLevel,
    val hostname: String = "",
    val asn: String = "",
    val isp: String = "",
    val organization: String = "",
    val country: String = "",
    val countryCode: String = "",
    val region: String = "",
    val city: String = "",
    val checks: List<IpRiskCheck> = emptyList(),
) {
    fun check(group: IpRiskGroup, name: String): Boolean? =
        checks.lastOrNull { it.group == group && it.name.equals(name, ignoreCase = true) }?.hit
}

@Serializable
data class IpRiskCheck(
    val group: IpRiskGroup,
    val name: String,
    val hit: Boolean? = null,
)

@Serializable
enum class IpRiskGroup { Datacenter, Blacklist, Proxy }

@Serializable
enum class IpRiskLevel { Low, Medium, High, VeryHigh }
