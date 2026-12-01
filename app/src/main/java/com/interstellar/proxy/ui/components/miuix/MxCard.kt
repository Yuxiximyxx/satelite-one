package com.interstellar.proxy.ui.components.miuix

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.utils.PressFeedbackType

/**
 * 对应旧 [com.interstellar.proxy.ui.components.GlassCard] 的签名，
 * 底层换成 miuix [Card]。[border] 是 [com.interstellar.proxy.ui.components.IosCard]
 * 的可选描边，默认空，不影响 GlassCard 调用点。
 *
 * 迁移 IosCard 时把 [contentPadding] 设为 0.dp（行组件自带内边距）。
 *
 * 无 [onClick] 时走静态 Card 重载，避免 interactive 重载把子控件点击吃掉。
 */
@Composable
fun MxCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    contentPadding: Dp = 14.dp,
    onClick: (() -> Unit)? = null,
    border: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val bordered = if (border != null) {
        modifier.border(2.dp, border, RoundedCornerShape(cornerRadius))
    } else {
        modifier
    }
    val margin = PaddingValues(contentPadding)
    if (onClick != null) {
        Card(
            modifier = bordered,
            cornerRadius = cornerRadius,
            insideMargin = margin,
            onClick = onClick,
            pressFeedbackType = PressFeedbackType.Sink,
            content = content,
        )
    } else {
        Card(
            modifier = bordered,
            cornerRadius = cornerRadius,
            insideMargin = margin,
            content = content,
        )
    }
}
