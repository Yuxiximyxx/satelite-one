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
 * 全应用内容卡圆角（规范 §2「表面一致性」）：同页同值、跨页同值，
 * 只许在此一处定义；手工表面（节点行、井、容器）也引用本令牌，
 * 不许逐卡自调。胶囊与圆形件的 50% 圆角不在此列。
 */
val MxCardRadius: Dp = 16.dp

/** 卡内小件圆角：内缩 4dp 时的同心值 max(0,16-4)=12（§2 同心公式，禁等比缩放）。 */
val MxInnerRadius: Dp = 12.dp

/**
 * 对应旧 [com.interstellar.proxy.ui.components.GlassCard] 的签名，
 * 底层换成 miuix [Card]。[border] 是 [com.interstellar.proxy.ui.components.IosCard]
 * 的可选描边，默认空，不影响 GlassCard 调用点。
 *
 * 迁移 IosCard 时把 [contentPadding] 设为 0.dp（行组件自带内边距）。
 *
 * 无 [onClick] 时走静态 Card 重载，避免 interactive 重载把子控件点击吃掉。
 *
 * 表面色口径（规范 §2「表面色统一」）：miuix [Card] 的填充即主题
 * `surfaceContainer`；凡手工表面（井、胶囊容器、轨道、节点行等）
 * 一律用同一令牌 `MiuixTheme.colorScheme.surfaceContainer`，
 * 不许再用旧色板的 bgDeep / panel / panelSolid 逐卡手调。
 */
@Composable
fun MxCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = MxCardRadius,
    contentPadding: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    border: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val bordered = if (border != null) {
        modifier.border(1.dp, border, RoundedCornerShape(cornerRadius))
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
