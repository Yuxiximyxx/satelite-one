package com.interstellar.proxy.constant

object Action {
    const val SERVICE_CLOSE = "com.interstellar.proxy.SERVICE_CLOSE"
    const val SERVICE_STOPPED = "com.interstellar.proxy.SERVICE_STOPPED"
    /** 通知 / 小部件：切换到下一节点（主选择器池顺序）。 */
    const val SWITCH_NEXT_NODE = "com.interstellar.proxy.SWITCH_NEXT_NODE"
    /** 小部件：开关连接（有配置且已授权 VPN 时启动，否则打开应用）。 */
    const val WIDGET_TOGGLE = "com.interstellar.proxy.WIDGET_TOGGLE"
}
