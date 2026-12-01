package com.interstellar.proxy.ui.components.miuix

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.TabRowWithContour

/**
 * 对应旧 [com.interstellar.proxy.ui.components.SegmentedControl] 的签名，
 * 底层换成 miuix [TabRowWithContour]（轮廓分段更接近原胶囊分段控件）。
 */
@Composable
fun MxSegmented(
    items: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    controlHeight: Dp = 36.dp,
) {
    val index = selected.coerceIn(0, (items.size - 1).coerceAtLeast(0))
    TabRowWithContour(
        tabs = items,
        selectedTabIndex = index,
        onTabSelected = onSelect,
        modifier = modifier,
        height = controlHeight,
    )
}
