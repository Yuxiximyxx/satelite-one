package com.interstellar.proxy.ui.components.glass

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.LayerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 页面层 [LayerBackdrop]，由 MainActivity 写入，供**录制层之外**的兄弟悬浮层采样（底栏）。
 *
 * 首页状态卡 / 顶栏钮在 HorizontalPager → layerBackdrop 录制子树内，禁止对同一缓冲
 * drawBackdrop（0.5.15 MagicOS 自引用闪退）。此处走规范 §6.2 **非采样玻璃质感**。
 */
val LocalLayerBackdrop = compositionLocalOf<LayerBackdrop?> { null }

/**
 * 非采样玻璃质感（§6.2）：磨砂填充 + 高光描边 + 与实色拉开反差。
 * 有折射的真 Kyant 液态只留给录制层外的底栏；本表面计入玻璃层上限，但不冒充液态。
 * 按压缩放 0.88（spring ζ≈0.55 / k500 量级）。
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val scheme = MiuixTheme.colorScheme
    val dark = scheme.surfaceContainer.luminance() < 0.5f
    // 磨砂填充：略透、与页面底色拉开
    val frost = if (dark) {
        Color(0xFF2A2A2C).copy(alpha = 0.78f)
    } else {
        Color(0xFFF2F2F7).copy(alpha = 0.82f)
    }
    val shadowColor = if (dark) Color.Black.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.14f)
    val highlightTop = if (dark) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.92f)
    val highlightBottom = if (dark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.08f)

    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null) 0.88f else 1f,
        animationSpec = spring(
            dampingRatio = 0.55f,
            stiffness = 500f,
            visibilityThreshold = Spring.DefaultDisplacementThreshold,
        ),
        label = "frostPress",
    )

    val surfaceMod = Modifier
        .scale(scale)
        .shadow(
            elevation = 10.dp,
            shape = shape,
            clip = false,
            ambientColor = shadowColor,
            spotColor = shadowColor,
        )
        .clip(shape)
        .background(frost, shape)
        // 高光描边：上亮下弱，拉开反差
        .drawBehind {
            val stroke = 1.5.dp.toPx()
            val brush = Brush.verticalGradient(
                0f to highlightTop,
                0.45f to highlightTop.copy(alpha = 0f),
                0.55f to highlightBottom.copy(alpha = 0f),
                1f to highlightBottom,
            )
            // 描边圆角必须与 shape 一致：圆钮用半短边，卡片用真实圆角（默认 16dp），
            // 禁止用 minDimension/2 把卡片画成胶囊弧（0.5.18 状态卡异样弧线）。
            val radius = when (shape) {
                CircleShape -> size.minDimension / 2f
                is RoundedCornerShape -> {
                    // 取左上角半径；百分比形状按短边换算
                    val topStart = shape.topStart
                    val resolved = topStart.toPx(size, this)
                    if (resolved <= 0f || resolved.isNaN()) 16.dp.toPx() else resolved
                }
                else -> 16.dp.toPx()
            }
            drawRoundRect(
                brush = brush,
                topLeft = Offset(stroke / 2f, stroke / 2f),
                size = Size(size.width - stroke, size.height - stroke),
                cornerRadius = CornerRadius(radius, radius),
                style = Stroke(width = stroke),
            )
        }
        .border(
            width = 0.5.dp,
            color = if (dark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.65f),
            shape = shape,
        )

    Box(
        modifier = modifier
            .then(surfaceMod)
            .then(
                if (onClick != null) {
                    Modifier
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            onClick = onClick,
                        )
                        .semantics { role = Role.Button }
                } else {
                    Modifier
                },
            ),
        content = content,
    )
}

/** 顶栏悬浮圆钮（§6 / §7）：触控 48、图标 24；非采样磨砂。 */
@Composable
fun LiquidGlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    iconSize: Dp = 24.dp,
) {
    val scheme = MiuixTheme.colorScheme
    LiquidGlassSurface(
        modifier = modifier.size(size),
        shape = CircleShape,
        onClick = onClick,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = scheme.onSurface,
            modifier = Modifier
                .align(Alignment.Center)
                .size(iconSize)
                .semantics { this.contentDescription = contentDescription },
        )
    }
}

/** 首页状态大卡 / 关于页头部玻璃面板：非采样磨砂，卡内 16dp。 */
@Composable
fun LiquidGlassStatusCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    content: @Composable BoxScope.() -> Unit,
) {
    LiquidGlassSurface(
        modifier = modifier,
        shape = shape,
    ) {
        Box(Modifier.padding(16.dp), content = content)
    }
}
