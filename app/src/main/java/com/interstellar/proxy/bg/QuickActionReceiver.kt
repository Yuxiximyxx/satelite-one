package com.interstellar.proxy.bg

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.util.Log
import com.interstellar.proxy.MainActivity
import com.interstellar.proxy.constant.Action
import com.interstellar.proxy.core.ClashApiClient
import com.interstellar.proxy.core.CoreKind
import com.interstellar.proxy.core.MihomoCore
import com.interstellar.proxy.data.ConfigStore
import com.interstellar.proxy.data.Settings
import com.interstellar.proxy.data.SubscriptionRepository
import com.interstellar.proxy.data.config.ConfigBuilder
import com.interstellar.proxy.utils.CommandTarget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * 通知「下一节点」与桌面小部件开关。启动走 [BoxService.start]，不改内核起停顺序。
 */
class QuickActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            Action.SWITCH_NEXT_NODE -> {
                val pending = goAsync()
                scope.launch {
                    try {
                        switchNextNode()
                    } catch (e: Exception) {
                        Log.w(TAG, "switch next failed: ${e.message}")
                    } finally {
                        ProxyStatusWidgetProvider.requestUpdate(context.applicationContext)
                        pending.finish()
                    }
                }
            }
            Action.WIDGET_TOGGLE -> {
                val pending = goAsync()
                scope.launch {
                    try {
                        toggleProxy(context.applicationContext)
                    } finally {
                        ProxyStatusWidgetProvider.requestUpdate(context.applicationContext)
                        pending.finish()
                    }
                }
            }
        }
    }

    private suspend fun switchNextNode() {
        val pool = SubscriptionRepository.activeNodes()
            .map { it.name }
            .filter { it.isNotBlank() && it != ConfigBuilder.AUTO_TAG && it != ConfigBuilder.SMART_TAG }
            .distinct()
        if (pool.isEmpty()) return
        val current = Settings.selectedOutboundTag
        val idx = pool.indexOf(current).let { if (it < 0) 0 else (it + 1) % pool.size }
        val next = pool[idx]
        Settings.selectedOutboundTag = next
        val groupTag = ConfigBuilder.GROUP_TAG
        if (!Settings.tileActive) {
            SubscriptionRepository.regenerateActiveConfig()
            return
        }
        when (Settings.coreKind) {
            CoreKind.MIHOMO -> {
                val api = ClashApiClient(MihomoCore.API_PORT, Settings.apiSecret)
                val ok = runCatching { api.select(groupTag, next) }.getOrDefault(false)
                if (!ok) {
                    runCatching { api.select("PROXY", next) }
                }
            }
            CoreKind.SINGBOX -> {
                runCatching { CommandTarget.standaloneClient().selectOutbound(groupTag, next) }
            }
            CoreKind.XRAY -> {
                SubscriptionRepository.regenerateActiveConfig()
                runCatching { com.interstellar.proxy.core.XrayCore.Holder.instance?.restartFromConfigStore() }
            }
        }
    }

    private fun toggleProxy(context: Context) {
        if (Settings.tileActive) {
            BoxService.stop()
            Settings.tileActive = false
            return
        }
        if (VpnService.prepare(context) != null || ConfigStore.readActiveConfig() == null) {
            context.startActivity(
                Intent(context, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            return
        }
        BoxService.start()
        Settings.tileActive = true
    }

    companion object {
        private const val TAG = "QuickAction"
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}
