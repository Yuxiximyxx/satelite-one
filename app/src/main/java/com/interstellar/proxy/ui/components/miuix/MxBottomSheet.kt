package com.interstellar.proxy.ui.components.miuix

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import top.yukonga.miuix.kmp.extra.SuperBottomSheet

/**
 * 对 miuix [SuperBottomSheet] 的薄封装，用来替换 Material3 ModalBottomSheet。
 *
 * 与 [MxDialog] 一样，必须处于根上 [MxAppScaffold] / MiuixPopupHost
 * 作用域内，不要放进 LazyColumn item。
 */
@Composable
fun MxBottomSheet(
    show: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable () -> Unit,
) {
    SuperBottomSheet(
        show = show,
        modifier = modifier,
        title = title,
        onDismissRequest = onDismissRequest,
        content = content,
    )
}
