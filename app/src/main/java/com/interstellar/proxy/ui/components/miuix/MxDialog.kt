package com.interstellar.proxy.ui.components.miuix

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import top.yukonga.miuix.kmp.extra.SuperDialog

/**
 * 对应旧页面里的 `androidx.compose.ui.window.Dialog`，底层换成 miuix [SuperDialog]。
 *
 * **必须**放在 miuix [top.yukonga.miuix.kmp.basic.Scaffold] 的内容槽 / extras
 * 里（即 [MiuixPopupHost] 作用域内），不要作为页面 Composable 的兄弟节点，
 * 也不要放进 LazyColumn item，否则点击没有反应（LibraryPlus 65533 的教训）。
 * 根上已用 [MxAppScaffold] 挂好 PopupHost，且默认 `renderInRootScaffold = true`。
 */
@Composable
fun MxDialog(
    show: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    summary: String? = null,
    content: @Composable () -> Unit,
) {
    SuperDialog(
        show = show,
        modifier = modifier,
        title = title,
        summary = summary,
        onDismissRequest = onDismissRequest,
        content = content,
    )
}
