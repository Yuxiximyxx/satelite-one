package com.interstellar.proxy.ui.components.miuix

import androidx.compose.foundation.background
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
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

/**
 * 顶栏渐进模糊（规范 §6.6，0.5.32 从零重写）。
 *
 * Grok 时代的旧实现（ProgressiveTopChrome：恒定满强度 + 实测带高 +
 * tint 的 haze 结构，0.5.22 / 0.5.28 两次修补）整套已删。旧版的病根：
 * 带子与滚动无关、时刻满强度压在顶部，静止时状态卡的头部（状态行 /
 * 节点名一带）就被罩在带里发虚重影——没滚动，带子先糊了自家内容。
 *
 * 新结构只有三件东西：
 *
 * - 模糊带本体：单个 [hazeEffect] 层，一条 verticalGradient 在带内
 *   1→0 走完；带高 = 状态栏 + 标题区（标题列实测），带外为零、
 *   无衰减尾；blurRadius 24dp、表面色 tint 0.32——这是 §6.6 的
 *   满强度形态，只在真正滚动时才完整出现；
 * - 滚动驱动：内容层挂一个 [NestedScrollConnection]，只累计子层
 *   实际消费的纵向滚动量（onPostScroll 的 consumed 含子层自身
 *   消费的部分），回滚自动扣回、钳制 ≥ 0。任何页面 / 列表都不用
 *   把自己的滚动状态往外传，首页与各子页共用这一套。带的整体
 *   alpha = 累计滚动 / 标题区高度（钳制 0..1）：静止在顶部时
 *   alpha = 0 且 hazeEffect 根本不挂——头部内容结构性全锐利；
 *   内容滚到顶栏之下时渐显，滚回顶部完全消失；
 * - 顶栏内容（标题 + 动作钮）画在带之上、不进模糊源，永远锐利。
 *
 * 采样红线照旧：模糊源只有内容层，顶栏玻璃钮与带本身不进源。
 */
@Composable
fun ScrollTopChrome(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit,
    // 外部滚动驱动（节点页分页+LazyGrid 嵌套滚动累计不可靠时由页面
    // 按列表状态直供累计滚动 px，与嵌套累计取大者）
    externalScrollPx: (() -> Float)? = null,
    content: @Composable (contentModifier: Modifier) -> Unit,
) {
    val hazeState = rememberHazeState()
    val scheme = MiuixTheme.colorScheme
    val style = HazeStyle(
        backgroundColor = scheme.surface.copy(alpha = 0f),
        tints = listOf(HazeTint(scheme.surface.copy(alpha = 0.32f))),
        blurRadius = 24.dp,
    )
    val density = LocalDensity.current
    val statusBarPx = with(density) {
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding().roundToPx()
    }
    // 带高实测（状态栏 + 标题区）：首帧用近似值种子，标题列量到后即刻校正
    var chromeHeightPx by remember {
        mutableIntStateOf(statusBarPx + with(density) { 56.dp.roundToPx() })
    }
    // 渐显距离 = 标题区高度：滚过一个标题区，带到满强度
    val fadePx = (chromeHeightPx - statusBarPx).coerceAtLeast(1)

    val scrollPx = remember { mutableFloatStateOf(0f) }
    val connection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                // consumed.y 为负 = 内容上行（页面向下滚），取反累计
                scrollPx.floatValue = (scrollPx.floatValue - consumed.y).coerceAtLeast(0f)
                return Offset.Zero
            }
        }
    }
    // 带是否生效只看「滚过没有」这个布尔（派生状态，翻转才重组）：
    // 静止时带子整层不存在，不是靠 alpha 藏着
    val bandActive by remember {
        derivedStateOf {
            maxOf(scrollPx.floatValue, externalScrollPx?.invoke() ?: 0f) > 0.5f
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        content(
            Modifier
                .fillMaxSize()
                .nestedScroll(connection)
                .hazeSource(hazeState),
        )
        if (bandActive) {
            val bandAlpha = (
                maxOf(scrollPx.floatValue, externalScrollPx?.invoke() ?: 0f) / fadePx
                ).coerceIn(0f, 1f)
            if (com.interstellar.proxy.ui.components.glass.GlassDegrade.glassEnabled) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .zIndex(2f)
                        .height(with(density) { chromeHeightPx.toDp() })
                        .graphicsLayer { alpha = bandAlpha }
                        .hazeEffect(state = hazeState, style = style) {
                            progressive = HazeProgressive.verticalGradient(
                                startIntensity = 1f,
                                endIntensity = 0f,
                            )
                        },
                )
            } else {
                // 玻璃关（0.8.4 全局开关）：顶栏带实色表面色渐显，
                // 无模糊，标题可读性不变
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .zIndex(2f)
                        .height(with(density) { chromeHeightPx.toDp() })
                        .background(scheme.surface.copy(alpha = bandAlpha)),
                )
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .zIndex(3f)
                .onSizeChanged { chromeHeightPx = it.height },
        ) {
            // 状态栏高度算进带高，标题本身落在 inset 之下
            Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
            topBar()
        }
    }
}

/** 可滚内容顶部留白：状态栏 + 标题区，让首屏不被顶栏挡住，仍可滚入模糊下。 */
@Composable
fun topChromeClearance(titleBlock: Dp = 56.dp): Dp =
    WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + titleBlock
