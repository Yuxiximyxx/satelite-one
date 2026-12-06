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
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 页面层 [LayerBackdrop]，由 MainActivity 写入，供**录制层之外**的兄弟悬浮层采样
 * （底栏 [com.interstellar.proxy.ui.components.dock.FloatingGlassBar]）。
 *
 * 重要：首页状态卡 / 顶栏钮落在 HorizontalPager → layerBackdrop **录制子树内**。
 * 若在子树内对同一 LayerBackdrop 再 [com.kyant.backdrop.drawBackdrop]，会形成自引用采样，
 * 在 MagicOS（Honor Magic7 Pro）上启动即原生闪退（0.5.15 / 12c5259 实测）。
 * 因此本文件的内容区「玻璃」只做离地实色/半透明表达，**禁止** drawBackdrop。
 */
val LocalLayerBackdrop = compositionLocalOf<LayerBackdrop?> { null }

/**
 * 内容区悬浮表面：阴影 + 描边 + 半透明实色离地（规范 §10.2 实色路径）。
 * 真 Kyant 液态只留给录制层外的底栏；不在此采样 [LocalLayerBackdrop]。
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
    // 贴近 LIQUID 叠纱观感的半透明表层，但不走 backdrop（避免自引用崩溃）
    val fill = if (dark) {
        Color(0xFF121212).copy(alpha = 0.72f)
    } else {
        Color(0xFFFAFAFA).copy(alpha = 0.88f)
    }
    val shadowColor = if (dark) Color.Black.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.12f)
    val rim = if (dark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.55f)

    val surfaceMod = Modifier
        .shadow(
            elevation = 8.dp,
            shape = shape,
            clip = false,
            ambientColor = shadowColor,
            spotColor = shadowColor,
        )
        .clip(shape)
        .background(fill, shape)
        .border(1.dp, rim, shape)

    Box(
        modifier = modifier
            .then(surfaceMod)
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
 * 顶栏悬浮圆钮（规范 §9.2 / §10.4）：触控 ≥48dp，图标 ≥24dp。
 * 不采样页面 LayerBackdrop（见文件头崩溃说明）。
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
 * 首页状态大卡外壳：通栏由调用方控制；卡内边距 16dp。
 * 不采样页面 LayerBackdrop（见文件头崩溃说明）。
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
