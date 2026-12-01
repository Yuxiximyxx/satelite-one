package com.interstellar.proxy.data.net

import com.interstellar.proxy.InterstellarApplication
import com.interstellar.proxy.data.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.net.InetSocketAddress
import java.net.Proxy
import java.util.concurrent.TimeUnit

/** 查询并缓存 Scamalytics 公开页的 IP 风险信息。 */
object IpRiskRepository {

    private const val MIXED_PORT = 2080
    private const val TIMEOUT_SECONDS = 10L
    private const val BROWSER_UA =
        "Mozilla/5.0 (Linux; Android 15; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val directClient: OkHttpClient by lazy { buildClient(proxy = null) }
    private val proxiedHttpClient: OkHttpClient by lazy {
        buildClient(Proxy(Proxy.Type.HTTP, InetSocketAddress("127.0.0.1", MIXED_PORT)))
    }
    private val proxiedSocksClient: OkHttpClient by lazy {
        buildClient(Proxy(Proxy.Type.SOCKS, InetSocketAddress("127.0.0.1", MIXED_PORT)))
    }

    private fun buildClient(proxy: Proxy?): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .followRedirects(true)
        if (proxy != null) builder.proxy(proxy)
        return builder.build()
    }

    private fun cacheFile(ip: String): File {
        val safe = ip.replace(Regex("[^0-9a-fA-F.:]"), "_")
        return File(InterstellarApplication.application.cacheDir, "ip-risk/$safe.json")
    }

    fun readCache(ip: String): IpRisk? {
        val file = cacheFile(ip)
        if (!file.isFile) return null
        return runCatching { json.decodeFromString<IpRisk>(file.readText()) }.getOrNull()
    }

    private fun writeCache(risk: IpRisk) {
        runCatching {
            val file = cacheFile(risk.ip)
            file.parentFile?.mkdirs()
            file.writeText(json.encodeToString(IpRisk.serializer(), risk))
        }
    }

    sealed class Outcome {
        data class Success(val risk: IpRisk, val fromCache: Boolean) : Outcome()
        data class Failure(val message: String) : Outcome()
    }

    suspend fun query(ip: String, force: Boolean = false): Outcome = withContext(Dispatchers.IO) {
        val trimmed = ip.trim()
        if (trimmed.isEmpty()) return@withContext Outcome.Failure("empty ip")
        if (!force) {
            readCache(trimmed)?.let { return@withContext Outcome.Success(it, fromCache = true) }
        }
        val encoded = java.net.URLEncoder.encode(trimmed, Charsets.UTF_8.name()).replace("+", "%20")
        val requestUrl = "https://scamalytics.com/ip/$encoded"
        val request = Request.Builder()
            .url(requestUrl)
            .header("User-Agent", BROWSER_UA)
            .header("Accept", "text/html,application/xhtml+xml")
            .header("Accept-Language", "en-US,en;q=0.9")
            .get()
            .build()
        val clients = buildList {
            if (coreRunning()) add(proxiedClient())
            add(directClient)
        }
        var lastError = "query failed"
        for (client in clients) {
            val result = runCatching {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) error("HTTP ${response.code}")
                    val body = response.body?.bytes() ?: error("empty body")
                    ScamalyticsParser.parseBytes(trimmed, body) ?: error("parse failed")
                }
            }
            result.getOrNull()?.let { risk ->
                writeCache(risk)
                return@withContext Outcome.Success(risk, fromCache = false)
            }
            lastError = result.exceptionOrNull()?.message ?: lastError
        }
        // 强制刷新失败时，若有旧缓存则退回缓存
        if (force) {
            readCache(trimmed)?.let { return@withContext Outcome.Success(it, fromCache = true) }
        }
        Outcome.Failure(lastError)
    }

    private fun proxiedClient(): OkHttpClient =
        if (Settings.coreKind == com.interstellar.proxy.core.CoreKind.XRAY) {
            proxiedSocksClient
        } else {
            proxiedHttpClient
        }

    private fun coreRunning(): Boolean = when (Settings.coreKind) {
        com.interstellar.proxy.core.CoreKind.SINGBOX ->
            File(InterstellarApplication.application.filesDir, "command.sock").exists()
        com.interstellar.proxy.core.CoreKind.MIHOMO ->
            com.interstellar.proxy.core.MihomoCore.Holder.instance != null
        com.interstellar.proxy.core.CoreKind.XRAY ->
            com.interstellar.proxy.core.XrayCore.Holder.instance != null
    }
}
