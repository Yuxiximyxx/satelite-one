package com.interstellar.proxy.data

import android.content.Context
import com.interstellar.proxy.R
import io.nekohasekai.libbox.Libbox

/** 通知与快捷开关文案模板：占位符替换，空模板回退为现有默认行为。 */
object StatusCopyTemplates {

    val PLACEHOLDERS = listOf("app", "status", "node", "ip", "kernel", "up", "down", "subscription")

    @Volatile
    var lastUpPerSecond: Long = 0

    @Volatile
    var lastDownPerSecond: Long = 0

    fun render(template: String, values: Map<String, String>): String {
        var out = template
        for (key in PLACEHOLDERS) {
            out = out.replace("{$key}", values[key].orEmpty(), ignoreCase = true)
        }
        return out
    }

    fun formatRate(bytesPerSecond: Long): String = Libbox.formatBytes(bytesPerSecond) + "/s"

    fun snapshot(
        context: Context,
        statusText: String,
        upPerSecond: Long? = null,
        downPerSecond: Long? = null,
    ): Map<String, String> {
        val tag = Settings.selectedOutboundTag
        val node = if (tag == "smart") Settings.smartActiveTag.ifBlank { tag } else tag
        return mapOf(
            "app" to context.getString(R.string.app_name),
            "status" to statusText,
            "node" to node,
            "ip" to Settings.lastExitIp,
            "kernel" to Settings.coreKind.displayName,
            "up" to formatRate(upPerSecond ?: lastUpPerSecond),
            "down" to formatRate(downPerSecond ?: lastDownPerSecond),
            "subscription" to (SubscriptionRepository.activeSubscription()?.name.orEmpty()),
        )
    }

    fun titleOrDefault(template: String, values: Map<String, String>, fallback: String): String =
        if (template.isBlank()) fallback else render(template, values)

    fun bodyOrDefault(template: String, values: Map<String, String>, fallback: String): String =
        if (template.isBlank()) fallback else render(template, values)
}
