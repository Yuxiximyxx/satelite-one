package com.interstellar.proxy.ui.components.miuix

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 页面内容区大标题（不是 Scaffold topBar）。
 * 规范 §6.6：不衬实色顶栏带、不做整条玻璃；下层内容可滚过时靠宿主
 * [TopBarProgressiveScrim] 做渐进模糊 + 表面色 tint。
 */
@Composable
fun MxTopBar(
    kicker: String,
    title: String,
    modifier: Modifier = Modifier,
    titleNote: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val scheme = MiuixTheme.colorScheme
    Row(
        verticalAlignment = Alignment.Top,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 4.dp, top = 6.dp, end = 4.dp, bottom = 6.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                kicker,
                color = scheme.onSurfaceVariantSummary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 2.5.sp,
            )
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    title,
                    color = scheme.onBackground,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                )
                if (!titleNote.isNullOrBlank()) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        titleNote,
                        color = scheme.onSurfaceVariantSummary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(bottom = 5.dp),
                    )
                }
            }
        }
        trailing?.invoke()
    }
}

/**
 * 顶栏渐进遮罩（§6.6）：自上而下由强到弱叠表面色 tint。
 * 真 Haze 模糊由 [TopBarHazeScrim] 在能接入 hazeSource 的宿主使用；
 * 本遮罩保证无 haze 时仍有一致的渐变衔接，且不是玻璃层。
 */
@Composable
fun TopBarProgressiveScrim(
    modifier: Modifier = Modifier,
    height: androidx.compose.ui.unit.Dp = 120.dp,
) {
    val scheme = MiuixTheme.colorScheme
    val surface = scheme.surface
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(
                Brush.verticalGradient(
                    0f to surface.copy(alpha = 0.92f),
                    0.55f to surface.copy(alpha = 0.45f),
                    1f to Color.Transparent,
                ),
            ),
    )
}
