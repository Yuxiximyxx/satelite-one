package com.interstellar.proxy.data

import com.interstellar.proxy.data.model.DnsOverrideEntry
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * 本地备份（不含节点凭据 / 订阅原文）。
 * 订阅只保留 name + url；规则与 DNS 覆写可整表替换。
 */
object SettingsBackup {

    const val FORMAT = "satelite-one-backup"
    const val VERSION = 1

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    @Serializable
    data class SubscriptionRef(
        val name: String,
        val url: String,
    )

    @Serializable
    data class Payload(
        val format: String = FORMAT,
        val version: Int = VERSION,
        val exportedAt: Long = 0L,
        val subscriptions: List<SubscriptionRef> = emptyList(),
        val mixEnabled: Boolean = false,
        val useRawConfigEnabled: Boolean = false,
        val mixSubscriptionUrls: List<String> = emptyList(),
        val simpleRules: List<SimpleRouteRule> = emptyList(),
        val dnsOverrides: List<DnsOverrideEntry> = emptyList(),
        val themeMode: String = "system",
        val accentId: String = "miuix",
        val heroStyle: String = "smiley",
        val appLanguage: String = "system",
        val dynamicNotification: Boolean = true,
        val notificationTitleTemplate: String = "",
        val notificationBodyTemplate: String = "",
        val tileLabelTemplate: String = "",
        val tileSubtitleTemplate: String = "",
        val autoUpdateEnabled: Boolean = false,
        val autoUpdateIntervalHours: Int = 6,
    )

    fun export(): Payload {
        val subs = SubscriptionRepository.subscriptions
        val idToUrl = subs.mapNotNull { s -> s.url?.takeIf { it.isNotBlank() }?.let { s.id to it } }.toMap()
        return Payload(
            exportedAt = System.currentTimeMillis(),
            subscriptions = subs.mapNotNull { s ->
                val url = s.url?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                SubscriptionRef(name = s.name, url = url)
            },
            mixEnabled = Settings.mixEnabled,
            useRawConfigEnabled = Settings.useRawConfigEnabled,
            mixSubscriptionUrls = Settings.mixSubscriptionIds.mapNotNull { idToUrl[it] }.distinct(),
            simpleRules = SimpleRulesStore.rules.toList(),
            dnsOverrides = DnsOverridesStore.entries.toList(),
            // 0.8.4 起外观/语言跟随系统、主题色固定 MIUIX 蓝；
            // 三字段保留仅为旧备份可解码，导出恒默认值、导入忽略
            themeMode = "system",
            accentId = "miuix",
            heroStyle = Settings.heroStyle,
            appLanguage = "system",
            dynamicNotification = Settings.dynamicNotification,
            notificationTitleTemplate = Settings.notificationTitleTemplate,
            notificationBodyTemplate = Settings.notificationBodyTemplate,
            tileLabelTemplate = Settings.tileLabelTemplate,
            tileSubtitleTemplate = Settings.tileSubtitleTemplate,
            autoUpdateEnabled = Settings.autoUpdateEnabled,
            autoUpdateIntervalHours = Settings.autoUpdateIntervalHours,
        )
    }

    fun encode(payload: Payload): String = json.encodeToString(payload)

    fun decode(text: String): Payload {
        val payload = json.decodeFromString<Payload>(text)
        require(payload.format == FORMAT) { "format" }
        require(payload.version in 1..VERSION) { "version" }
        return payload
    }
}
