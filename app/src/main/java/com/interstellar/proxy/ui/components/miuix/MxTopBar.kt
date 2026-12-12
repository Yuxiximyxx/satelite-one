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
 */
@Composable
fun MxTopBar(
    title: String,
    modifier: Modifier = Modifier,
    titleNote: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val scheme = MiuixTheme.colorScheme
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.align(Alignment.Center),
        ) {
            Text(
                title,
                style = MiuixTheme.textStyles.title3,
                color = scheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!titleNote.isNullOrBlank()) {
                Text(
                    titleNote,
                    color = scheme.onSurfaceVariantSummary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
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
