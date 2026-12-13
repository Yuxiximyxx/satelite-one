package com.interstellar.proxy.ui.components.glass

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastFirstOrNull
import androidx.compose.ui.util.lerp
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import kotlin.math.min
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh

/**
 * 页面层 [LayerBackdrop]，由 MainActivity 写入，供**录制层之外**的兄弟悬浮层采样（底栏）。
 *
 * 首页状态卡 / 顶栏钮在 HorizontalPager → layerBackdrop 录制子树内，禁止对同一缓冲
 * drawBackdrop（0.5.15 MagicOS 自引用闪退）。此处走规范 §6.2 **非采样玻璃质感**。
 */
val LocalLayerBackdrop = compositionLocalOf<LayerBackdrop?> { null }

/**
 * LIQUID 档叠纱（与魔方 GlassUi.liquidGlassTint 同值：深 #121212
 * α0.32 / 浅 #FAFAFA α0.32）。弹窗面板面积大，叠纱比底栏外壳
 * （α0.48）薄一档，背后内容透出更明显。
 */
@Composable
fun liquidGlassTint(): Color {
    val dark = MiuixTheme.colorScheme.surfaceContainer.luminance() < 0.5f
    return if (dark) {
        Color(0xFF121212).copy(alpha = 0.32f)
    } else {
        Color(0xFFFAFAFA).copy(alpha = 0.32f)
    }
}

/**
 * 真液态玻璃效果链（规范 §5 弹窗材质 / §6.1，与魔方 GlassUi.
 * liquidGlass 逐参数一致）：采样 [backdrop] 背后内容，饱和 1.5 +
 * 模糊 8dp + 透镜折射 24/24 带色散 + 高光 0.85（省电关色散、
 * 高光降 0.45，§6.9）。只能用在录制子树**之外**的宿主浮层
 * （底栏 / 弹窗宿主），录制子树内自引用会闪退（0.5.15 实证）。
 * [tint] 画在采样纹理之上、内容之下。
 */
fun Modifier.liquidGlass(
    backdrop: LayerBackdrop,
    shape: Shape,
    tint: Color,
): Modifier {
    val powerSave = GlassDegrade.powerSave
    return drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            colorControls(saturation = 1.5f)
            blur(8.dp.toPx())
            lens(
                refractionHeight = min(24.dp.toPx(), size.minDimension / 2f),
                refractionAmount = min(24.dp.toPx(), size.minDimension),
                chromaticAberration = !powerSave,
            )
        },
        highlight = { Highlight(alpha = if (powerSave) 0.45f else 0.85f) },
        shadow = { null },
        onDrawSurface = { drawRect(tint) },
    )
}

/**
 * 非采样玻璃件填充色（搜索胶囊/筛选胶囊/迷你条同口径）：
 * 玻璃开时磨砂半透，玻璃关时（0.8.4 全局开关）实色表面色回退。
 */
@Composable
fun glassFrostColor(): Color {
    val scheme = MiuixTheme.colorScheme
    if (!GlassDegrade.glassEnabled) return scheme.surfaceContainer
    val dark = scheme.surfaceContainer.luminance() < 0.5f
    return if (dark) {
        Color(0xFF2A2A2C).copy(alpha = 0.78f)
    } else {
        Color(0xFFF2F2F7).copy(alpha = 0.82f)
    }
}

/**
 * 拖拽形变状态：与 MagicCube GlassUi 的 DragDeformState 逐参数一致
 * （移植自 Marea / Kyant catalog 的 InteractiveHighlight 口径）——
 * 按下时 pressProgress 以 spring(0.5, 300) 涨到 1，拖动时记录指针
 * 相对按下点的偏移（位置直接 snap 跟手），松手后偏移以同一弹簧
 * 回到按下点、pressProgress 落回 0，形变随之回弹。只管动画值，
 * 手势与图层数学在 [LiquidGlassSurface]。
 */
private class DragDeformState(private val animationScope: CoroutineScope) {
    private val pressSpec = spring<Float>(0.5f, 300f, 0.001f)
    private val positionSpec = spring(0.5f, 300f, Offset.VisibilityThreshold)
    private val pressAnim = Animatable(0f, 0.001f)
    private val positionAnim =
        Animatable(Offset.Zero, Offset.VectorConverter, Offset.VisibilityThreshold)
    private var startPosition = Offset.Zero

    val pressProgress: Float get() = pressAnim.value
    val offset: Offset get() = positionAnim.value - startPosition

    fun press(position: Offset) {
        startPosition = position
        animationScope.launch {
            launch { pressAnim.animateTo(1f, pressSpec) }
            launch { positionAnim.snapTo(startPosition) }
        }
    }

    fun dragTo(position: Offset) {
        animationScope.launch { positionAnim.snapTo(position) }
    }

    fun release() {
        animationScope.launch {
            launch { pressAnim.animateTo(0f, pressSpec) }
            launch { positionAnim.animateTo(startPosition, positionSpec) }
        }
    }
}

/**
 * 非采样玻璃质感（§6.2）：磨砂填充 + 高光描边 + 与实色拉开反差。
 * 有折射的真 Kyant 液态只留给录制层外的底栏；本表面计入玻璃层上限，但不冒充液态。
 *
 * 可点击时走规范 §6.5 原地拖拽形变（与 MagicCube GlassUi 玻璃钮
 * 同一口径，0.5.29 起）：手指在钮上按住拖动，钮原地按拖动方向 /
 * 速度方向性拉伸、松手弹簧回弹，占位尺寸不变；点击在手势里手动
 * 判定（总位移超过 touchSlop 视为拖拽、不触发点击）。旧版均匀
 * 缩放 0.88 的按压反馈太弱，小乐真机反馈「没感觉出来」，勿回退。
 * 不可点击的静态玻璃卡不加任何按压反馈（§6.5）。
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
    // 磨砂填充：略透、与页面底色拉开；玻璃关时实色表面色回退
    // （0.8.4 全局开关，全部玻璃层同口径）
    val glassOn = GlassDegrade.glassEnabled
    val frost = glassFrostColor()
    val shadowColor = if (dark) Color.Black.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.14f)
    val highlightTop = if (dark) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.92f)
    val highlightBottom = if (dark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.08f)

    val surfaceMod = Modifier
        .shadow(
            elevation = 10.dp,
            shape = shape,
            clip = false,
            ambientColor = shadowColor,
            spotColor = shadowColor,
        )
        .clip(shape)
        .background(frost, shape)
        // 高光描边：上亮下弱，拉开反差（玻璃关时不画高光）
        .drawBehind {
            if (!glassOn) return@drawBehind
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
            color = when {
                !glassOn && dark -> Color.White.copy(alpha = 0.10f)
                !glassOn -> Color.Black.copy(alpha = 0.07f)
                dark -> Color.White.copy(alpha = 0.12f)
                else -> Color.White.copy(alpha = 0.65f)
            },
            shape = shape,
        )

    if (onClick == null) {
        Box(
            modifier = modifier.then(surfaceMod),
            content = content,
        )
        return
    }

    // ── 可点击：§6.5 原地拖拽形变（MagicCube GlassUi 同款数学）──
    // 钮的布局占位不动：按下进度先把钮整体放大（1 + 4dp/高 × 进度），
    // 拖动偏移经 tanh 阻尼换算成微位移（导数 0.05、封顶钮尺寸，
    // 肉眼是「被手指黏住」而非跟着跑），再按偏移方向做方向性拉伸：
    // 沿拖动轴的那一维额外放大，另一维不动；松手弹簧回弹。
    // 磨砂层与内容层共用同一图层变换，整体一起形变。
    val animationScope = rememberCoroutineScope()
    val deform = remember(animationScope) { DragDeformState(animationScope) }
    val currentOnClick by rememberUpdatedState(onClick)
    // 减弱动态（§6.9）/ 玻璃关：形变层恒等，按下不放大拉伸、点击照常
    val reduceMotion = GlassDegrade.reduceMotion || !glassOn
    val deformLayer: GraphicsLayerScope.() -> Unit = {
        if (!reduceMotion) {
        val width = size.width
        val height = size.height
        val progress = deform.pressProgress
        val scale = lerp(1f, 1f + 4.dp.toPx() / height, progress)
        val maxOffset = size.minDimension
        val initialDerivative = 0.05f
        val offset = deform.offset
        translationX = maxOffset * tanh(initialDerivative * offset.x / maxOffset)
        translationY = maxOffset * tanh(initialDerivative * offset.y / maxOffset)
        val maxDragScale = 4.dp.toPx() / height
        val offsetAngle = atan2(offset.y, offset.x)
        scaleX = scale +
            maxDragScale * abs(cos(offsetAngle) * offset.x / size.maxDimension) *
            (width / height).coerceAtMost(1f)
        scaleY = scale +
            maxDragScale * abs(sin(offsetAngle) * offset.y / size.maxDimension) *
            (height / width).coerceAtMost(1f)
        }
    }
    Box(
        modifier = modifier
            .graphicsLayer(deformLayer)
            .then(surfaceMod)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                onClick { currentOnClick(); true }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    deform.press(down.position)
                    var dragged = false
                    var lastChange: PointerInputChange? = null
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.fastFirstOrNull { it.id == down.id }
                        if (change == null) break
                        lastChange = change
                        if (!change.pressed) break
                        change.consume()
                        deform.dragTo(change.position)
                        if ((change.position - down.position).getDistance() >
                            viewConfiguration.touchSlop
                        ) {
                            dragged = true
                        }
                    }
                    deform.release()
                    if (lastChange?.changedToUpIgnoreConsumed() == true && !dragged) {
                        currentOnClick()
                    }
                }
            },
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
