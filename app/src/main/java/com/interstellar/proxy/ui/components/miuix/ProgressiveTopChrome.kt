package com.interstellar.proxy.ui.components.miuix

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
 * 可滚动页顶栏渐进模糊（规范 §6.6）。
 *
 * - [content] 接收带 [hazeSource] 的 Modifier，应包住可滚实色内容；
 * - 顶栏区对下层做垂直渐变模糊（1→0）+ 表面色 tint，不是玻璃层；
 * - 顶栏动作钮仍由调用方放在 [topBar] 里（独立非采样磨砂钮）。
 *
 * 勿把悬浮底栏放进 content（底栏在 MainActivity 录制层外）。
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
            topBar()
        }
    }
}
