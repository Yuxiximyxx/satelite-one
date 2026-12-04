package com.interstellar.proxy.data

import android.net.Uri
import com.interstellar.proxy.data.subscription.UriParser

/**
 * 识别剪贴板 / Deep Link 里可导入的订阅内容。
 * 只做入口分流，解析仍走现有 [UriParser] / [com.interstellar.proxy.ui.AppViewModel.addSubscriptionFromUrl]
 * / [com.interstellar.proxy.ui.AppViewModel.addSubscriptionFromText]。
 */
object ImportOffer {

    sealed class Candidate {
        data class Url(val url: String) : Candidate()
        data class Text(val text: String) : Candidate()
    }

    /** 从 clash:// / clashmeta:// / satelite://install-config?url= 抽出订阅 URL。 */
    fun extractInstallConfigUrl(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase() ?: return null
        if (scheme !in setOf("clash", "clashmeta", "satelite")) return null
        val host = uri.host.orEmpty().lowercase()
        val path = uri.path.orEmpty().lowercase()
        val looksLikeInstall =
            host == "install-config" ||
                path.contains("install-config") ||
                uri.schemeSpecificPart.lowercase().contains("install-config")
        if (!looksLikeInstall && uri.getQueryParameter("url").isNullOrBlank()) return null
        return uri.getQueryParameter("url")?.trim()?.takeIf { it.isNotEmpty() }
    }

    fun detect(raw: String): Candidate? {
        val text = raw.trim()
        if (text.isEmpty()) return null
        extractInstallConfigUrl(text)?.let { return Candidate.Url(it) }
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.size == 1) {
            val line = lines[0]
            if (line.startsWith("http://", ignoreCase = true) ||
                line.startsWith("https://", ignoreCase = true)
            ) {
                return Candidate.Url(line)
            }
        }
        if (lines.any { UriParser.parseUriLine(it) != null }) {
            return Candidate.Text(text)
        }
        return null
    }
}
