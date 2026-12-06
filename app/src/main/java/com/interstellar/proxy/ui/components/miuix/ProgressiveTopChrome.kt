package com.interstellar.proxy.ui.components.miuix

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 衰减尾长度：模糊带在标题区以下再延伸这么多，下缘强度归零且不可辨（§6.6）。 */
private val TOP_BLUR_TAIL = 28.dp

/** 两段渐变的衔接强度：上段在标题带内 1→此值（陡降），尾段此值→0（缓收）。 */
private const val TOP_BLUR_JUNCTION = 0.18f

/**
 * 可滚动页顶栏渐进模糊（规范 §6.6 / §1）。
 *
 * 状态栏沉浸：模糊层盖住状态栏区域；标题文字在状态栏 inset 之下。
 * 内容可滚到状态栏下，根布局不要提前 statusBarsPadding。
 *
 * - [content] 接收带 [hazeSource] 的 Modifier，应包住可滚实色内容；
 * - 顶栏区对下层做垂直渐变模糊 + 表面色 tint，不是玻璃层；
 * - 渐变分两段（上陡下缓）：上段罩住状态栏 + 标题区，在带内由 1
 *   陡降到 [TOP_BLUR_JUNCTION]；下段是标题区以下 [TOP_BLUR_TAIL]
 *   的衰减尾，低强度缓收到 0——带下缘落在尾的末端、强度已归零，
 *   横过雷达图这类内容时看不出分界线。旧版单段线性 1→0 压缩在
 *   标题带内、收尾正落在副标题下方，衰减太陡且 tint 0.62 太重，
 *   下缘横切内容形成明显分界（0.5.20 真机反馈），故改此结构；
 * - tint 0.40（旧 0.62 的乳白洗感会让带缘显形），blurRadius 24dp 不变；
 * - 顶栏动作钮仍由调用方放在 [topBar] 里（独立非采样磨砂钮），
 *   画在模糊带之上保持锐利、不进模糊源。
 */
@Composable
fun ProgressiveTopChrome(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit,
    content: @Composable (contentModifier: Modifier) -> Unit,
) {
    val hazeState = rememberHazeState()
    val scheme = MiuixTheme.colorScheme
    val tint = scheme.surface.copy(alpha = 0.40f)
    val style = HazeStyle(
        backgroundColor = scheme.surface.copy(alpha = 0f),
        tints = listOf(HazeTint(tint)),
        blurRadius = 24.dp,
    )
    val density = LocalDensity.current
    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    // 顶栏实测高度（状态栏 + 标题区）：首帧用近似值种子，实测后即刻校正
    var chromeHeightPx by remember {
        mutableIntStateOf(with(density) { (statusBarHeight + 64.dp).roundToPx() })
    }
    Box(modifier = modifier.fillMaxSize()) {
        content(
            Modifier
                .fillMaxSize()
                .hazeSource(hazeState),
        )
        // 模糊带（两段）在下，顶栏内容画在其上保持锐利
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .zIndex(2f),
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(with(density) { chromeHeightPx.toDp() })
                    .hazeEffect(state = hazeState, style = style) {
                        progressive = HazeProgressive.verticalGradient(
                            startIntensity = 1f,
                            endIntensity = TOP_BLUR_JUNCTION,
                        )
                    },
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(TOP_BLUR_TAIL)
                    .hazeEffect(state = hazeState, style = style) {
                        progressive = HazeProgressive.verticalGradient(
                            startIntensity = TOP_BLUR_JUNCTION,
                            endIntensity = 0f,
                        )
                    },
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .zIndex(3f)
                .onSizeChanged { chromeHeightPx = it.height },
        ) {
            // 状态栏高度算进模糊带，标题本身再落在 inset 下
            Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
            topBar()
        }
    }
}

/** 可滚内容顶部留白：状态栏 + 标题区，让首屏不被顶栏挡住，仍可滚入模糊下。 */
@Composable
fun chromeContentTopClearance(titleBlock: Dp = 72.dp): Dp =
    WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + titleBlock
