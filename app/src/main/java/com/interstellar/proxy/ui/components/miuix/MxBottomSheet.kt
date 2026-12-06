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
 * SuperBottomSheet 模态盖住整页（含悬浮底栏）。系统导航由
 * `defaultWindowInsetsPadding` 处理。弹窗作用域内
 * [LocalDockBottomInset]=0，避免内容误用页面滚动留白。
 *
 * 不要整窗外边距上抬（0.5.18 会露出底栏+首页残影）；也不要在
 * 内容里按栏高垫黑条（0.5.15～0.5.16）。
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
