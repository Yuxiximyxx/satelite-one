package com.interstellar.proxy.data

import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/**
 * 极简 WebDAV：PUT 上传 / GET 下载备份 JSON。
 * 密码只用于 Authorization，不写日志。
 */
object WebDavClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private fun authHeader(user: String, password: String): String? =
        if (user.isBlank() && password.isBlank()) null
        else Credentials.basic(user, password)

    private fun normalizeUrl(base: String, fileName: String): String {
        val root = base.trim().trimEnd('/')
        require(root.startsWith("http://") || root.startsWith("https://")) { "url" }
        return "$root/$fileName"
    }

    fun upload(baseUrl: String, user: String, password: String, fileName: String, body: String) {
        val url = normalizeUrl(baseUrl, fileName)
        val req = Request.Builder().url(url)
            .put(body.toRequestBody("application/json; charset=utf-8".toMediaType()))
        authHeader(user, password)?.let { req.header("Authorization", it) }
        client.newCall(req.build()).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
        }
    }

    fun download(baseUrl: String, user: String, password: String, fileName: String): String {
        val url = normalizeUrl(baseUrl, fileName)
        val req = Request.Builder().url(url).get()
        authHeader(user, password)?.let { req.header("Authorization", it) }
        client.newCall(req.build()).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            return resp.body?.string().orEmpty()
        }
    }
}
