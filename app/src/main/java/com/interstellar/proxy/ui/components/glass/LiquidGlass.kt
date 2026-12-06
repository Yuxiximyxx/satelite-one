package com.interstellar.proxy.ui.components.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.min

/**
 * 页面层 [LayerBackdrop]，由 MainActivity 写入。
 * 悬浮玻璃层（状态卡、顶栏钮）采样此缓冲；底栏是录制层兄弟，不吃进缓冲。
 */
val LocalLayerBackdrop = compositionLocalOf<LayerBackdrop?> { null }

/** 与底栏同一套 LIQUID 叠纱。 */
private fun liquidTint(dark: Boolean): Color = if (dark) {
    Color(0xFF121212).copy(alpha = 0.32f)
} else {
    Color(0xFFFAFAFA).copy(alpha = 0.32f)
}

/**
 * 液态玻璃表面（Kyant LIQUID 档，与 [com.interstellar.proxy.ui.components.dock.FloatingGlassBar] 同配方）。
 * 无 backdrop 时降级为浅描边半透明实色，避免崩溃，但不冒充液态。
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val backdrop = LocalLayerBackdrop.current
    val scheme = MiuixTheme.colorScheme
    val dark = scheme.surfaceContainer.luminance() < 0.5f
    val tint = liquidTint(dark)
    val shadowColor = if (dark) Color.Black.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.12f)
    val rim = if (dark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.55f)

    val glassMod = if (backdrop != null) {
        Modifier
            .shadow(elevation = 8.dp, shape = shape, clip = false, ambientColor = shadowColor, spotColor = shadowColor)
            .drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = {
                    colorControls(saturation = 1.5f)
                    blur(8.dp.toPx())
                    lens(
                        refractionHeight = min(24.dp.toPx(), size.minDimension / 2f),
                        refractionAmount = min(24.dp.toPx(), size.minDimension),
                        chromaticAberration = true,
                    )
                },
                highlight = { Highlight(alpha = 0.85f) },
                shadow = { null },
                onDrawSurface = { drawRect(tint) },
            )
            .clip(shape)
            .border(1.dp, rim, shape)
    } else {
        // 无 backdrop（例如预览）时用实色+描边表达离地，不冒充液态玻璃
        Modifier
            .shadow(elevation = 6.dp, shape = shape, clip = false, ambientColor = shadowColor, spotColor = shadowColor)
            .clip(shape)
            .background(scheme.surfaceContainer, shape)
            .border(1.dp, rim.copy(alpha = rim.alpha * 0.7f), shape)
    }

    Box(
        modifier = modifier
            .then(glassMod)
            .then(
                if (onClick != null) {
                    Modifier
                        .clickable(onClick = onClick)
                        .semantics { role = Role.Button }
                } else {
                    Modifier
                },
            ),
        content = content,
    )
}

/**
 * 顶栏悬浮玻璃圆钮（规范 §9.2 / §10.4）：触控 ≥48dp，图标 ≥24dp。
 */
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

/**
 * 首页状态大卡外壳：16dp 边距内通栏由调用方控制；卡内边距 16dp。
 */
@Composable
fun LiquidGlassStatusCard(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    LiquidGlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
    ) {
        Box(Modifier.padding(16.dp), content = content)
    }
}
