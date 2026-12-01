package com.interstellar.proxy.ui.components.miuix

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem

/** 对应旧 DockItem 的数据。 */
data class MxDockItem(
    val label: String,
    val icon: ImageVector,
    val iconSelected: ImageVector,
)

/**
 * 对应旧 GlassDock：底部 2–5 项导航。底层换成 miuix [NavigationBar]。
 * 系统栏留白仍由外层处理，这里关闭 defaultWindowInsetsPadding。
 */
@Composable
fun MxDock(
    items: List<MxDockItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavigationBar(
        modifier = modifier,
        defaultWindowInsetsPadding = false,
        showDivider = true,
    ) {
        items.forEachIndexed { index, item ->
            val isSelected = index == selected
            NavigationBarItem(
                selected = isSelected,
                onClick = { onSelect(index) },
                icon = if (isSelected) item.iconSelected else item.icon,
                label = item.label,
            )
        }
    }
}
