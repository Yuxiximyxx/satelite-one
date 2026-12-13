package com.interstellar.proxy.ui.components.glass

import android.content.Context
import android.os.PowerManager
import android.provider.Settings as AndroidSettings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

/**
 * 玻璃与底栏形态状态（规范 §6.9 降级 + §4.1 界面开关）：
 * 省电模式关色散/高光降档，减弱动态（ANIMATOR_DURATION_SCALE=0）
 * 停形变与自动横滚动画，宿主 ON_RESUME 时 [refresh] 重读；
 * 「玻璃质感」「悬浮底栏」两开关（0.8.4 补齐，与魔方同口径）
 * 落盘 Settings、Compose state 驱动即时重组：玻璃关时全部玻璃
 * 层实色回退，悬浮底栏关时底栏贴底通栏（双态）。
 */
object GlassDegrade {
    var powerSave by mutableStateOf(false)
        private set
    var reduceMotion by mutableStateOf(false)
        private set

    /** 玻璃质感（全局）：关掉后全部玻璃层实色不透明、无模糊。 */
    var glassEnabled by mutableStateOf(
        com.interstellar.proxy.data.Settings.glassEnabled,
    )
        private set

    /** 悬浮底栏：关掉后底栏贴底通栏、不悬浮。 */
    var floatingDock by mutableStateOf(
        com.interstellar.proxy.data.Settings.floatingDockEnabled,
    )
        private set

    fun updateGlassEnabled(enabled: Boolean) {
        glassEnabled = enabled
        com.interstellar.proxy.data.Settings.glassEnabled = enabled
    }

    fun updateFloatingDock(enabled: Boolean) {
        floatingDock = enabled
        com.interstellar.proxy.data.Settings.floatingDockEnabled = enabled
    }

    fun refresh(context: Context) {
        powerSave = runCatching {
            (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)
                ?.isPowerSaveMode == true
        }.getOrDefault(false)
        reduceMotion = runCatching {
            AndroidSettings.Global.getFloat(
                context.contentResolver,
                AndroidSettings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }
}

/**
 * 悬浮玻璃 Toast（规范 §6.1 第 8 项 / §6.10）：全局单例状态，
 * 宿主层 [GlassToastHost] 渲染在内容录制子树之外（AppRoot 最外层），
 * 非采样磨砂胶囊（与顶栏钮同口径 §6.2，不冒充采样液态）。
 * 短提示 2.5 秒、长提示 4 秒自动消失，新消息顶掉旧的（序号防误关）。
 */
object GlassToast {
    data class Msg(val text: String, val long: Boolean, val seq: Int)

    var current by mutableStateOf<Msg?>(null)
        private set
    private var seq = 0

    fun show(text: String, long: Boolean = false) {
        seq += 1
        current = Msg(text, long, seq)
    }

    fun dismiss(seq: Int) {
        if (current?.seq == seq) current = null
    }
}

@Composable
fun GlassToastHost(bottomPadding: Dp, modifier: Modifier = Modifier) {
    val msg = GlassToast.current
    LaunchedEffect(msg?.seq) {
        val m = msg ?: return@LaunchedEffect
        delay(if (m.long) 4000L else 2500L)
        GlassToast.dismiss(m.seq)
    }
    AnimatedVisibility(
        visible = msg != null,
        enter = if (GlassDegrade.reduceMotion) fadeIn() else fadeIn() + scaleIn(initialScale = 0.92f),
        exit = if (GlassDegrade.reduceMotion) fadeOut() else fadeOut() + scaleOut(targetScale = 0.92f),
        modifier = modifier
            .padding(horizontal = 24.dp)
            .padding(bottom = bottomPadding),
    ) {
        val m = msg ?: return@AnimatedVisibility
        LiquidGlassSurface(shape = RoundedCornerShape(50)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .padding(horizontal = 16.dp, vertical = 9.dp),
            ) {
                androidx.compose.material3.Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = m.text,
                    color = MiuixTheme.colorScheme.onSurface,
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** 未选中玻璃件细描边（§6.10 纯黑/纯白底轮廓口径）。 */
@Composable
fun glassOutlineColor(): Color {
    val dark = MiuixTheme.colorScheme.surfaceContainer.luminance() < 0.5f
    return if (dark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f)
}

/**
 * 悬浮筛选胶囊行（规范 §6.10）：高 36dp 全圆角、横向内边距 14dp、
 * 间距 8dp；选中主色填充白字，未选中磨砂玻璃 + 1dp 细描边。
 * 选中变化自动横滚到完整可见（靠边留 16dp），手指横滑中/刚松手
 * 800ms 内不抢；减弱动态直达。行 scrollState 按 labels 集重置。
 * 本件在页面录制子树内时为非采样磨砂（§6.2），不采内容采样。
 */
@Composable
fun FloatingFilterChips(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    // 多选形态（节点页订阅胶囊 Mix 模式）：非 null 时以集合判选中，
    // selectedIndex 仍作自动横滚锚点（首个选中项）
    selectedIndices: Set<Int>? = null,
) {
    val scheme = MiuixTheme.colorScheme
    val dark = scheme.surfaceContainer.luminance() < 0.5f
    val rowState = remember(labels) { ScrollState(0) }
    val bounds = remember(labels) { mutableStateMapOf<Int, Pair<Int, Int>>() }
    var lastUserScrollAt by remember(labels) { mutableLongStateOf(0L) }
    var programmatic by remember(labels) { mutableStateOf(false) }
    val density = LocalDensity.current

    LaunchedEffect(rowState) {
        snapshotFlow { rowState.isScrollInProgress }.collect { scrolling ->
            if (scrolling && !programmatic) {
                lastUserScrollAt = System.currentTimeMillis()
            }
        }
    }
    LaunchedEffect(selectedIndex, bounds[selectedIndex]) {
        val (left, width) = bounds[selectedIndex] ?: return@LaunchedEffect
        if (System.currentTimeMillis() - lastUserScrollAt < 800L) return@LaunchedEffect
        val margin = with(density) { 16.dp.roundToPx() }
        val viewport = rowState.viewportSize
        if (viewport <= 0) return@LaunchedEffect
        val cur = rowState.value
        val target = when {
            left - margin < cur -> (left - margin).coerceAtLeast(0)
            left + width + margin > cur + viewport -> left + width + margin - viewport
            else -> cur
        }
        if (target != cur) {
            programmatic = true
            try {
                if (GlassDegrade.reduceMotion) rowState.scrollTo(target)
                else rowState.animateScrollTo(target)
            } finally {
                programmatic = false
            }
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rowState)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        labels.forEachIndexed { idx, label ->
            val selected = selectedIndices?.contains(idx) ?: (idx == selectedIndex)
            val shape = RoundedCornerShape(18.dp)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .height(36.dp)
                    .onGloballyPositioned {
                        bounds[idx] = it.positionInParent().x.roundToInt() to it.size.width
                    }
                    .shadow(
                        elevation = 6.dp,
                        shape = shape,
                        clip = false,
                        ambientColor = Color.Black.copy(alpha = if (dark) 0.22f else 0.10f),
                        spotColor = Color.Black.copy(alpha = if (dark) 0.22f else 0.10f),
                    )
                    .clip(shape)
                    .background(
                        if (selected) scheme.primary
                        else glassFrostColor(),
                        shape,
                    )
                    .then(
                        if (selected) Modifier
                        else Modifier.border(1.dp, glassOutlineColor(), shape),
                    )
                    .clickable { onSelect(idx) }
                    .padding(horizontal = 14.dp),
            ) {
                Text(
                    text = label,
                    fontSize = 14.sp,
                    fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                    color = if (selected) Color.White else scheme.onSurface,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * 回到顶部玻璃钮（规范 §6.1 第 10 项）：44dp 玻璃圆钮，图标主题
 * 前景色（LiquidGlassIconButton 已按 onSurface），钮体细描边。
 * 位置由调用方 modifier 对齐（右下、胶囊行/底栏上方 12dp）。
 */
@Composable
fun BackToTopButton(
    visible: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = if (GlassDegrade.reduceMotion) fadeIn() else fadeIn() + scaleIn(initialScale = 0.8f),
        exit = if (GlassDegrade.reduceMotion) fadeOut() else fadeOut() + scaleOut(targetScale = 0.8f),
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .shadow(
                    elevation = 6.dp,
                    shape = CircleShape,
                    clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.18f),
                    spotColor = Color.Black.copy(alpha = 0.18f),
                )
                .border(1.dp, glassOutlineColor(), CircleShape),
        ) {
            LiquidGlassIconButton(
                icon = Icons.Filled.KeyboardArrowUp,
                contentDescription = "回到顶部",
                onClick = onClick,
                size = 44.dp,
                iconSize = 22.dp,
            )
        }
    }
}

/**
 * LazyColumn 回到顶部（§6.1 第 10 项）：首个可见项超过约 12 项
 * （≈1.5 屏）浮现；减弱动态直达。位置由调用方 modifier 对齐。
 */
@Composable
fun BackToTopForLazy(
    state: androidx.compose.foundation.lazy.LazyListState,
    modifier: Modifier = Modifier,
) {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val visible = state.firstVisibleItemIndex > 12
    BackToTopButton(
        visible = visible,
        onClick = {
            scope.launch {
                if (GlassDegrade.reduceMotion) state.scrollToItem(0)
                else state.animateScrollToItem(0)
            }
        },
        modifier = modifier,
    )
}

