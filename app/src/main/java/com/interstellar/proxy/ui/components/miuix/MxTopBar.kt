package com.interstellar.proxy.ui.components.miuix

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 对应旧 [com.interstellar.proxy.ui.components.PageHeader] 的签名。
 * 仍作为页面内容区大标题使用（不是 Scaffold 的 topBar），
 * 颜色与字号改走 miuix 色板与风格。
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
