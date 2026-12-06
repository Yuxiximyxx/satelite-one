package com.interstellar.proxy.ui.components.miuix

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.interstellar.proxy.ui.components.dock.DOCK_BOTTOM_GAP
import com.interstellar.proxy.ui.components.dock.DOCK_HEIGHT
import com.interstellar.proxy.ui.components.dock.LocalDockBottomInset
import top.yukonga.miuix.kmp.extra.SuperBottomSheet

/**
 * 对 miuix [SuperBottomSheet] 的薄封装。
 *
 * 规范 §5 / §6.1：底部弹窗须抬到悬浮底栏之上（下缘距栏 ≥16dp，即本体上移
 * ≥ 68+16+16，系统导航由 defaultWindowInsetsPadding 处理）。
 *
 * 正确做法：用 [Modifier.padding] 把**整块弹窗**上抬，背后内容（含底栏）从空隙透出；
 * 禁止再在内容里垫栏高——那样只会在弹窗底色上画出大黑条（0.5.15～0.5.16）。
 * 弹窗作用域内 [LocalDockBottomInset]=0，避免内容误用页面滚动留白。
 */
@Composable
fun MxBottomSheet(
    show: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable () -> Unit,
) {
    // 读取页面级 inset：有底栏页 ≈ 导航+112，子页 ≈ 导航+24
    val pageDockInset = LocalDockBottomInset.current
    val liftAboveDock = if (pageDockInset >= DOCK_HEIGHT) {
        // 栏高 + 距底 + 与栏间隙 16；导航 inset 交给 SuperBottomSheet
        DOCK_HEIGHT + DOCK_BOTTOM_GAP + 16.dp
    } else {
        0.dp
    }
    CompositionLocalProvider(LocalDockBottomInset provides 0.dp) {
        SuperBottomSheet(
            show = show,
            modifier = modifier.padding(bottom = liftAboveDock),
            title = title,
            onDismissRequest = onDismissRequest,
            content = content,
        )
    }
}
