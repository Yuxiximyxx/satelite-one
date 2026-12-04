package com.interstellar.proxy.bg

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.interstellar.proxy.MainActivity
import com.interstellar.proxy.R
import com.interstellar.proxy.constant.Action
import com.interstellar.proxy.data.Settings

class ProxyStatusWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { updateOne(context, appWidgetManager, it) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == AppWidgetManager.ACTION_APPWIDGET_UPDATE ||
            intent.action == Action.SERVICE_STOPPED ||
            intent.action == ACTION_REFRESH
        ) {
            requestUpdate(context)
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.interstellar.proxy.WIDGET_REFRESH"

        fun requestUpdate(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, ProxyStatusWidgetProvider::class.java))
            if (ids.isEmpty()) return
            ids.forEach { updateOne(context, mgr, it) }
        }

        private fun flags(): Int =
            PendingIntent.FLAG_UPDATE_CURRENT or
                (if (android.os.Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0)

        private fun updateOne(context: Context, mgr: AppWidgetManager, id: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_proxy_status)
            val active = Settings.tileActive
            val node = Settings.selectedOutboundTag.ifBlank { "—" }
            views.setTextViewText(
                R.id.widget_status,
                context.getString(if (active) R.string.widget_status_online else R.string.widget_status_offline),
            )
            views.setTextViewText(R.id.widget_node, context.getString(R.string.widget_node_fmt, node))
            views.setTextViewText(
                R.id.widget_toggle,
                context.getString(if (active) R.string.widget_disconnect else R.string.widget_connect),
            )

            val openApp = PendingIntent.getActivity(
                context, 1,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT),
                flags(),
            )
            views.setOnClickPendingIntent(R.id.widget_root, openApp)
            views.setOnClickPendingIntent(
                R.id.widget_toggle,
                PendingIntent.getBroadcast(
                    context, 2,
                    Intent(context, QuickActionReceiver::class.java).setAction(Action.WIDGET_TOGGLE),
                    flags(),
                ),
            )
            views.setOnClickPendingIntent(
                R.id.widget_next,
                PendingIntent.getBroadcast(
                    context, 3,
                    Intent(context, QuickActionReceiver::class.java).setAction(Action.SWITCH_NEXT_NODE),
                    flags(),
                ),
            )
            mgr.updateAppWidget(id, views)
        }
    }
}
