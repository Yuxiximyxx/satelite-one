package com.interstellar.proxy.ui.components.miuix

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.interstellar.proxy.ui.components.dock.DOCK_BOTTOM_GAP
import com.interstellar.proxy.ui.components.dock.DOCK_HEIGHT
import com.interstellar.proxy.ui.components.dock.LocalDockBottomInset
import top.yukonga.miuix.kmp.extra.SuperBottomSheet

/**
 * 对 miuix [SuperBottomSheet] 的薄封装。
 *
 * 规范 §6 / §9.2：有底栏时底部弹窗须抬到栏上，自身底部留白 ≥ 68+16+16 + 导航 inset；
 * 不许改页面沉浸去迁就弹窗。子页无底栏时仅保留导航 inset + 16。
 */
@Composable
fun MxBottomSheet(
    show: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable () -> Unit,
) {
    val navBottom = WindowInsets.navigationBars
        .asPaddingValues()
        .calculateBottomPadding()
    val dockInset = LocalDockBottomInset.current
    // 有底栏：栏高 + 距底 + 16（栏与弹窗间隙）+ 导航；否则导航 + 16
    val sheetBottomPad = if (dockInset > 0.dp) {
        DOCK_HEIGHT + DOCK_BOTTOM_GAP + 16.dp + navBottom
    } else {
        navBottom + 16.dp
    }
    SuperBottomSheet(
        show = show,
        modifier = modifier,
        title = title,
        onDismissRequest = onDismissRequest,
    ) {
        Box(Modifier.padding(bottom = sheetBottomPad)) {
            content()
        }
    }
}
