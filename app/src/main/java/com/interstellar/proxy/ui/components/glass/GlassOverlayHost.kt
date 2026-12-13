package com.interstellar.proxy.ui.components.glass

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.LayerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.util.concurrent.atomic.AtomicLong

/**
 * 弹窗宿主（规范 §5 弹窗玻璃材质，0.8.1 改）：全部对话框 /
 * 底部弹窗 / ?说明弹窗不再走独立 Dialog 窗口（窗口采不到宿主
 * 画面，只能实色灰，0.8.0 反例），改由 AppRoot 宿主层原地浮出
 * 渲染——与悬浮底栏同级、位于内容录制子树之外，面板走真液态
 * 玻璃 [liquidGlass] 采样背后内容层（魔方 GlassConfirmDialog
 * 同款口径）。采样源只含内容层，不含底栏等玻璃层，防自引用。
 *
 * 调用点（MxDialog / MxBottomSheet / MxHelpIcon）通过
 * [RegisterGlassOverlay] 把面板内容登记进来；内容 lambda 在宿主
 * 组合里执行，捕获的页面状态照常驱动重组。多个弹窗按登记顺序
 * 叠放（后登记者在上），各自带压暗幕，点幕 / 返回关最上层。
 */
enum class GlassOverlayKind { Dialog, BottomSheet }

class GlassOverlayEntry(
    val id: Long,
    val kind: GlassOverlayKind,
) {
    var onDismiss by mutableStateOf<() -> Unit>({})
    var content by mutableStateOf<@Composable () -> Unit>({})
}

class GlassOverlayState {
    val entries = mutableStateListOf<GlassOverlayEntry>()
    private val nextId = AtomicLong(1L)

    fun register(kind: GlassOverlayKind): GlassOverlayEntry {
        val entry = GlassOverlayEntry(nextId.getAndIncrement(), kind)
        entries += entry
        return entry
    }

    fun unregister(entry: GlassOverlayEntry) {
        entries.remove(entry)
    }
}

val LocalGlassOverlayState = compositionLocalOf<GlassOverlayState?> { null }

/**
 * 登记一个宿主弹窗。[show] 为 false 时不登记；无宿主供给时
 * （理论上不会发生，全部页面都在 AppRoot 内）不渲染，避免
 * 回退到实色 Dialog 冒充玻璃。
 */
@Composable
fun RegisterGlassOverlay(
    show: Boolean,
    kind: GlassOverlayKind,
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit,
) {
    val state = LocalGlassOverlayState.current ?: return
    if (!show) return
    val entry = remember(state, kind) { state.register(kind) }
    SideEffect {
        entry.onDismiss = onDismissRequest
        entry.content = content
    }
    DisposableEffect(state, entry) {
        onDispose { state.unregister(entry) }
    }
}

/**
 * 宿主渲染层：AppRoot 最外层、录制子树之外调用。[backdrop]
 * 为内容层录制供给；为 null 时面板回退实色（仅降级兜底，
 * 正常路径恒有供给）。
 */
@Composable
fun GlassOverlayHost(
    state: GlassOverlayState,
    backdrop: LayerBackdrop?,
    modifier: Modifier = Modifier,
) {
    if (state.entries.isEmpty()) return
    val top = state.entries.last()
    BackHandler { top.onDismiss() }
    Box(modifier = modifier.fillMaxSize()) {
        state.entries.forEach { entry ->
            key(entry.id) {
                GlassOverlayPanel(entry, backdrop)
            }
        }
    }
}

@Composable
private fun GlassOverlayPanel(
    entry: GlassOverlayEntry,
    backdrop: LayerBackdrop?,
) {
    val scheme = MiuixTheme.colorScheme
    val navBottom = WindowInsets.navigationBars
        .asPaddingValues().calculateBottomPadding()
    // 进场淡入 + 微缩放（减弱动态只淡入，§6.9）；退场随登记
    // 移除即消失，不做退场动画，避免内容 lambda 失效后空转。
    val progress = remember(entry.id) { Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(entry.id) {
        progress.animateTo(1f, tween(220))
    }
    // 圆角/投影/描边与魔方 GlassConfirmDialog 同值（28dp、
    // 投影10 深0.22/浅0.10、描边深白0.10/浅黑0.07）；压暗幕
    // 两边同为黑0.36（深浅模式一致），0.8.2 对齐统一。
    val shape = RoundedCornerShape(28.dp)
    val dark = scheme.surfaceContainer.luminance() < 0.5f
    Box(modifier = Modifier.fillMaxSize()) {
        // 压暗幕：点幕关闭；其下玻璃层（底栏/胶囊）被压暗、
        // 不参与采样（采样源只有内容层）。压暗幕不做动画、
        // 直接出现/消失（规范 §5，2026-12-13 小乐定，以星际
        // 为准）；进场淡入只作用于面板本身，不带压暗幕。
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.36f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = entry.onDismiss,
                ),
        )
        val panelModifier = when (entry.kind) {
            GlassOverlayKind.Dialog -> Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 24.dp)
                // 面板封顶屏高约 75%（规范 §5，0.8.3），标题
                // 固定、正文内滚、按钮固定由 MxDialog/MxHelpIcon
                // 内部结构承接；此处是宿主层兜底守卫
                .heightIn(
                    max = LocalConfiguration.current.screenHeightDp.dp * 0.75f,
                )
            GlassOverlayKind.BottomSheet -> Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .imePadding()
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 24.dp,
                    // 抬出底栏：悬浮形态导航 inset + 栏高68 + 距底16
                    // + 间隙16；贴底通栏形态导航 inset + 条目高64 + 间隙16
                    bottom = navBottom + if (GlassDegrade.floatingDock) 100.dp else 80.dp,
                )
                // 面板封顶屏高约 75%（0.8.2），底锚不顶状态栏；
                // 内容超高由 MxBottomSheet 内滚承接
                .heightIn(
                    max = LocalConfiguration.current.screenHeightDp.dp * 0.75f,
                )
        }
        Box(
            modifier = panelModifier
                .graphicsLayer {
                    alpha = progress.value
                    if (!GlassDegrade.reduceMotion) {
                        val scale = 0.92f + 0.08f * progress.value
                        scaleX = scale
                        scaleY = scale
                    }
                }
                .shadow(
                    elevation = 10.dp,
                    shape = shape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = if (dark) 0.22f else 0.10f),
                    spotColor = Color.Black.copy(alpha = if (dark) 0.22f else 0.10f),
                )
                .then(
                    // 玻璃关时实色回退（0.8.4 全局开关），不采样
                    if (backdrop != null && GlassDegrade.glassEnabled) {
                        Modifier.liquidGlass(backdrop, shape, liquidGlassTint())
                    } else {
                        Modifier.background(scheme.surfaceContainer, shape)
                    },
                )
                .clip(shape)
                .border(
                    1.dp,
                    if (dark) Color.White.copy(alpha = 0.10f)
                    else Color.Black.copy(alpha = 0.07f),
                    shape,
                ),
        ) {
            entry.content()
        }
    }
}
