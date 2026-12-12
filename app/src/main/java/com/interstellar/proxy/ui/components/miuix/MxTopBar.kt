package com.interstellar.proxy.ui.components.miuix

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 页面顶栏（0.6.0 与魔方/规范对齐）：居中标题（miuix title3）、
 * 高 56dp、无英文眉题小字；动作钮在右、标题绝对居中不被挤偏。
 * 规范 §6.6：不衬实色顶栏带、不做整条玻璃；内容滚过时靠宿主
 * [ScrollTopChrome] 做滚动驱动的渐进模糊 + 表面色 tint（0.5.32
 * 定版不动）。[titleNote] 为标题下的一行小字注（如当前订阅名）。
 * [bigTitle] 为首页形态（规范 §4.4，魔方首页）：左对齐 40sp Bold
 * 大标题 + 右上玻璃圆钮；默认 false 时居中 title3 不变，其他页面零影响。
 */
@Composable
fun MxTopBar(
    title: String,
    modifier: Modifier = Modifier,
    titleNote: String? = null,
    bigTitle: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    val scheme = MiuixTheme.colorScheme
    Box(
        modifier = modifier
            .fillMaxWidth()
            // 大标题形态标题块 64dp（40sp 字高），其余页 56dp 不变；
            // 调用方 clearance 同步传 64dp，模糊带按实测高走
            .height(if (bigTitle) 64.dp else 56.dp),
    ) {
        Column(
            horizontalAlignment = if (bigTitle) Alignment.Start else Alignment.CenterHorizontally,
            modifier = Modifier.align(if (bigTitle) Alignment.CenterStart else Alignment.Center),
        ) {
            if (bigTitle) {
                Text(
                    title,
                    color = scheme.onSurface,
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Text(
                    title,
                    style = MiuixTheme.textStyles.title3,
                    color = scheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!titleNote.isNullOrBlank()) {
                Text(
                    titleNote,
                    color = scheme.onSurfaceVariantSummary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = if (bigTitle) TextAlign.Start else TextAlign.Center,
                )
            }
        }
        if (trailing != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.align(Alignment.CenterEnd),
            ) {
                trailing()
            }
        }
    }
}
