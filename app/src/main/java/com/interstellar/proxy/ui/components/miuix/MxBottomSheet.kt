package com.interstellar.proxy.ui.components.miuix

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.interstellar.proxy.ui.components.dock.LocalDockBottomInset
import top.yukonga.miuix.kmp.extra.SuperBottomSheet

/**
 * 对 miuix [SuperBottomSheet] 的薄封装。
 *
 * SuperBottomSheet 是盖住整页（含悬浮底栏）的模态层：默认
 * `defaultWindowInsetsPadding` 已处理系统导航 inset，**不要再**
 * 往内容里垫「栏高 + 距底 + 16 + 导航」——那只会在弹窗底色上
 * 撑出一条大黑边（0.5.15～0.5.16「更多 IP 信息」）。
 *
 * 规范 §9.2「抬到栏上」针对的是弹窗与底栏同时可见时的外缘空隙；
 * 本组件当前形态是盖住底栏，因此只保留系统 inset，并把
 * [LocalDockBottomInset] 置 0，避免弹窗内容误用页面滚动留白。
 */
@Composable
fun MxBottomSheet(
    show: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalDockBottomInset provides 0.dp) {
        SuperBottomSheet(
            show = show,
            modifier = modifier,
            title = title,
            onDismissRequest = onDismissRequest,
            content = content,
        )
    }
}
