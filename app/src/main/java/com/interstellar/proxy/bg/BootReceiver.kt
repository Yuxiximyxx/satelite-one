package com.interstellar.proxy.bg

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.util.Log
import com.interstellar.proxy.data.ConfigStore
import com.interstellar.proxy.data.Settings

/**
 * 开机（或应用更新替换）后，若用户开启了 [Settings.startOnBoot]
 * 且上次会话标记为运行中（[Settings.tileActive]），则走与快捷开关相同的
 * [BoxService.start] 路径。不改内核起停顺序；VPN 未授权时静默跳过。
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_LOCKED_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }
        if (!Settings.startOnBoot) return
        if (!Settings.tileActive) return
        if (VpnService.prepare(context) != null) {
            Log.i(TAG, "boot auto-start skipped: VPN not prepared")
            return
        }
        if (ConfigStore.readActiveConfig() == null) {
            Log.i(TAG, "boot auto-start skipped: no active config")
            return
        }
        runCatching {
            BoxService.start()
            Log.i(TAG, "boot auto-start requested")
        }.onFailure {
            Log.w(TAG, "boot auto-start failed", it)
        }
    }

    companion object {
        private const val TAG = "BootReceiver"
    }
}
