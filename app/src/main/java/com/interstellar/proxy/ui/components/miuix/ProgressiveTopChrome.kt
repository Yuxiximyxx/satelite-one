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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
 * 可滚动页顶栏渐进模糊（规范 §6.6 / §1）。
 *
 * 状态栏沉浸：模糊层盖住状态栏区域；标题文字在状态栏 inset 之下。
 * 内容可滚到状态栏下，根布局不要提前 statusBarsPadding。
 *
 * - [content] 接收带 [hazeSource] 的 Modifier，应包住可滚实色内容；
 * - 顶栏区对下层做垂直渐变模糊（1→0）+ 表面色 tint，不是玻璃层；
 * - 顶栏动作钮仍由调用方放在 [topBar] 里（独立非采样磨砂钮）。
 */
@Composable
fun ProgressiveTopChrome(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit,
    content: @Composable (contentModifier: Modifier) -> Unit,
) {
    val hazeState = rememberHazeState()
    val scheme = MiuixTheme.colorScheme
    val tint = scheme.surface.copy(alpha = 0.62f)
    Box(modifier = modifier.fillMaxSize()) {
        content(
            Modifier
                .fillMaxSize()
                .hazeSource(hazeState),
        )
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .zIndex(2f)
                .hazeEffect(
                    state = hazeState,
                    style = HazeStyle(
                        backgroundColor = scheme.surface.copy(alpha = 0f),
                        tints = listOf(HazeTint(tint)),
                        blurRadius = 24.dp,
                    ),
                ) {
                    progressive = HazeProgressive.verticalGradient(
                        startIntensity = 1f,
                        endIntensity = 0f,
                    )
                },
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
