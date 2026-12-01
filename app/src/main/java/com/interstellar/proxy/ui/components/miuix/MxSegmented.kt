package com.interstellar.proxy.ui.components.miuix

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.TabRowWithContour

/**
 * 对应旧 [com.interstellar.proxy.ui.components.SegmentedControl] 的签名，
 * 底层换成 miuix [TabRowWithContour]（轮廓分段更接近原胶囊分段控件）。
 *
 * [TabRowWithContour] 内部会先套 [Modifier.fillMaxWidth]，若直接把
 * 调用方 modifier 传进去，在 Row 里会先占满整行，把旁边的标题挤成竖排。
 * 这里先用外层 [Box] 吃掉调用方的宽度约束，再让控件在有界宽度内铺满。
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
    Box(modifier = modifier) {
        TabRowWithContour(
            tabs = items,
            selectedTabIndex = index,
            onTabSelected = onSelect,
            modifier = Modifier.fillMaxWidth(),
            height = controlHeight,
        )
    }
}
