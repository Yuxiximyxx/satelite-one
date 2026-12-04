package com.interstellar.proxy.data.subscription

import android.util.Base64
import com.interstellar.proxy.data.model.NodeType
import com.interstellar.proxy.data.model.ProxyNode
import java.net.URLEncoder

/**
 * 把 [ProxyNode] 编成常见分享链接（ss/vmess/vless/trojan/hy2/tuic/…）。
 * 仅用于只读详情复制；不改解析器语义。编不出时返回 null。
 */
object NodeShareLink {

    fun encode(node: ProxyNode): String? = runCatching {
        when (node.type) {
            NodeType.SHADOWSOCKS -> encodeSs(node)
            NodeType.VMESS -> encodeVmess(node)
            NodeType.VLESS -> encodeVless(node)
            NodeType.TROJAN -> encodeTrojan(node)
            NodeType.HYSTERIA2 -> encodeHy2(node)
            NodeType.TUIC -> encodeTuic(node)
            NodeType.ANYTLS -> encodeAnytls(node)
            NodeType.SOCKS -> encodeSocks(node)
            NodeType.HTTP -> encodeHttp(node)
            NodeType.WIREGUARD, NodeType.SSH, NodeType.UNKNOWN -> null
        }
    }.getOrNull()

    private fun enc(s: String): String =
        URLEncoder.encode(s, "UTF-8").replace("+", "%20")

    private fun b64(s: String): String =
        Base64.encodeToString(s.toByteArray(Charsets.UTF_8), Base64.NO_WRAP or Base64.NO_PADDING)

    private fun fragment(name: String) = if (name.isBlank()) "" else "#${enc(name)}"

    private fun encodeSs(n: ProxyNode): String? {
        val method = n.method ?: return null
        val password = n.password ?: return null
        val user = b64("$method:$password")
        val q = buildList {
            n.plugin?.let { p ->
                val opts = n.pluginOpts?.entries?.joinToString(";") { (k, v) -> "$k=$v" }.orEmpty()
                val pluginName = if (p == "obfs-local") "obfs" else p
                add("plugin=${enc(if (opts.isBlank()) pluginName else "$pluginName;$opts")}")
            }
        }.joinToString("&").let { if (it.isEmpty()) "" else "?$it" }
        return "ss://$user@${n.server}:${n.port}$q${fragment(n.name)}"
    }

    private fun encodeVmess(n: ProxyNode): String? {
        val uuid = n.uuid ?: return null
        val net = n.network.ifBlank { "tcp" }
        val path = n.wsPath ?: n.grpcServiceName ?: n.httpPath ?: ""
        val host = n.headers?.get("Host") ?: n.httpHost?.firstOrNull() ?: ""
        val json = buildString {
            append("{")
            append("\"v\":\"2\",")
            append("\"ps\":").append(jsonStr(n.name)).append(',')
            append("\"add\":").append(jsonStr(n.server)).append(',')
            append("\"port\":").append(jsonStr("${n.port}")).append(',')
            append("\"id\":").append(jsonStr(uuid)).append(',')
            append("\"aid\":").append(jsonStr("${n.alterId ?: 0}")).append(',')
            append("\"scy\":").append(jsonStr(n.security ?: "auto")).append(',')
            append("\"net\":").append(jsonStr(net)).append(',')
            append("\"type\":\"none\",")
            append("\"host\":").append(jsonStr(host)).append(',')
            append("\"path\":").append(jsonStr(path)).append(',')
            append("\"tls\":").append(jsonStr(if (n.tls) "tls" else "")).append(',')
            append("\"sni\":").append(jsonStr(n.sni.orEmpty())).append(',')
            append("\"fp\":").append(jsonStr(n.fingerprint.orEmpty())).append(',')
            append("\"alpn\":").append(jsonStr(n.alpn?.joinToString(",").orEmpty()))
            append("}")
        }
        return "vmess://${b64(json)}"
    }

    private fun jsonStr(s: String): String =
        "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\""

    private fun queryOf(vararg pairs: Pair<String, String?>): String {
        val q = pairs.mapNotNull { (k, v) ->
            val vv = v?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            "$k=${enc(vv)}"
        }.joinToString("&")
        return if (q.isEmpty()) "" else "?$q"
    }

    private fun encodeVless(n: ProxyNode): String? {
        val uuid = n.uuid ?: return null
        val security = when {
            n.reality != null -> "reality"
            n.tls -> "tls"
            else -> "none"
        }
        val q = queryOf(
            "type" to n.network,
            "security" to security,
            "flow" to n.flow,
            "sni" to n.sni,
            "fp" to n.fingerprint,
            "alpn" to n.alpn?.joinToString(","),
            "pbk" to n.reality?.publicKey,
            "sid" to n.reality?.shortId,
            "path" to (n.wsPath ?: n.httpPath),
            "host" to n.headers?.get("Host"),
            "serviceName" to n.grpcServiceName,
            "allowInsecure" to n.insecure?.let { if (it) "1" else null },
        )
        return "vless://$uuid@${n.server}:${n.port}$q${fragment(n.name)}"
    }

    private fun encodeTrojan(n: ProxyNode): String? {
        val password = n.password ?: return null
        val q = queryOf(
            "type" to n.network.takeIf { it != "tcp" },
            "sni" to n.sni,
            "fp" to n.fingerprint,
            "alpn" to n.alpn?.joinToString(","),
            "path" to n.wsPath,
            "host" to n.headers?.get("Host"),
            "serviceName" to n.grpcServiceName,
            "allowInsecure" to n.insecure?.let { if (it) "1" else null },
        )
        return "trojan://${enc(password)}@${n.server}:${n.port}$q${fragment(n.name)}"
    }

    private fun encodeHy2(n: ProxyNode): String? {
        val password = n.password ?: ""
        val q = queryOf(
            "sni" to n.sni,
            "insecure" to n.insecure?.let { if (it) "1" else null },
            "obfs-password" to n.hy2ObfsPassword,
            "up" to n.upMbps?.toString(),
            "down" to n.downMbps?.toString(),
            "alpn" to n.alpn?.joinToString(","),
        )
        val user = if (password.isBlank()) "" else "${enc(password)}@"
        return "hysteria2://$user${n.server}:${n.port}$q${fragment(n.name)}"
    }

    private fun encodeTuic(n: ProxyNode): String? {
        val uuid = n.uuid ?: return null
        val pass = n.password.orEmpty()
        val user = if (pass.isBlank()) uuid else "$uuid:${enc(pass)}"
        val q = queryOf(
            "sni" to n.sni,
            "alpn" to n.alpn?.joinToString(","),
            "congestion_control" to n.congestionControl,
            "udp_relay_mode" to n.udpRelayMode,
            "reduce_rtt" to n.reduceRtt?.let { if (it) "1" else null },
            "allow_insecure" to n.insecure?.let { if (it) "1" else null },
        )
        return "tuic://$user@${n.server}:${n.port}$q${fragment(n.name)}"
    }

    private fun encodeAnytls(n: ProxyNode): String? {
        val password = n.password ?: return null
        val q = queryOf("sni" to n.sni, "insecure" to n.insecure?.let { if (it) "1" else null })
        return "anytls://${enc(password)}@${n.server}:${n.port}$q${fragment(n.name)}"
    }

    private fun encodeSocks(n: ProxyNode): String {
        val userinfo = when {
            !n.username.isNullOrBlank() && !n.password.isNullOrBlank() ->
                "${enc(n.username)}:${enc(n.password)}@"
            !n.username.isNullOrBlank() -> "${enc(n.username)}@"
            else -> ""
        }
        return "socks://$userinfo${n.server}:${n.port}${fragment(n.name)}"
    }

    private fun encodeHttp(n: ProxyNode): String {
        val userinfo = when {
            !n.username.isNullOrBlank() && !n.password.isNullOrBlank() ->
                "${enc(n.username)}:${enc(n.password)}@"
            !n.username.isNullOrBlank() -> "${enc(n.username)}@"
            else -> ""
        }
        return "http://$userinfo${n.server}:${n.port}${fragment(n.name)}"
    }
}
