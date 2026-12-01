package com.interstellar.proxy.data

import org.junit.Test

class StatusCopyTemplatesTest {

    @Test
    fun `replaces known placeholders case-insensitively`() {
        val values = mapOf(
            "app" to "星际穿越",
            "status" to "已连接",
            "node" to "Tokyo-01",
            "ip" to "43.255.191.166",
            "kernel" to "sing-box",
            "up" to "12 KB/s",
            "down" to "34 KB/s",
            "subscription" to "Home",
        )
        val rendered = StatusCopyTemplates.render(
            "{app} · {STATUS} · {node} · {ip} · {kernel} · {up}/{down} · {subscription}",
            values,
        )
        check(rendered == "星际穿越 · 已连接 · Tokyo-01 · 43.255.191.166 · sing-box · 12 KB/s/34 KB/s · Home")
    }

    @Test
    fun `blank template falls back to default`() {
        val values = mapOf("status" to "已连接")
        check(StatusCopyTemplates.titleOrDefault("", values, "星河漫漫·穿越光年") == "星河漫漫·穿越光年")
        check(StatusCopyTemplates.bodyOrDefault("  ", values, "已连接") == "已连接")
        check(StatusCopyTemplates.bodyOrDefault("{status} · ok", values, "fallback") == "已连接 · ok")
    }
}
