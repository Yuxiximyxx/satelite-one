package com.interstellar.proxy.ui.components.miuix

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Scaffold

/**
 * 根级 miuix [Scaffold]，用来挂 [MiuixPopupHost]，让 [MxDialog] 能弹出。
 *
 * 内容槽内先画 [content]，再画 [extras]（对话框必须放 extras，
 * 不要放进 LazyColumn）。[containerColor] 默认透明，不覆盖
 * Interstellar 背景与页面自己的底色。
 */
@Composable
fun MxAppScaffold(
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Transparent,
    extras: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    Scaffold(
        modifier = modifier,
        containerColor = containerColor,
        contentWindowInsets = WindowInsets(0.dp),
    ) { _ ->
        content()
        extras()
    }
}
