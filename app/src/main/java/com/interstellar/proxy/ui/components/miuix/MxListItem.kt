package com.interstellar.proxy.ui.components.miuix

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.extra.SuperArrow
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 对应旧 [com.interstellar.proxy.ui.components.IosRow] 的签名。
 * [showChevron] 为真时走 miuix [SuperArrow]，否则走 [BasicComponent]。
 */
@Composable
fun MxListItem(
    icon: ImageVector? = null,
    iconBg: Color? = null,
    leading: (@Composable () -> Unit)? = null,
    title: String,
    subtitle: String? = null,
    value: String? = null,
    showChevron: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val start: (@Composable () -> Unit)? = when {
        leading != null -> leading
        icon != null -> {
            {
                Box(
                    modifier = Modifier
                        .size(29.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(iconBg ?: MiuixTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }
        else -> null
    }
    val end: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
        if (!value.isNullOrBlank()) {
            Text(
                value,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
        trailing?.invoke()
    }

    if (showChevron) {
        SuperArrow(
            title = title,
            summary = subtitle,
            startAction = start,
            endActions = end,
            onClick = onClick,
        )
    } else {
        BasicComponent(
            title = title,
            summary = subtitle,
            startAction = start,
            endActions = end,
            onClick = onClick,
        )
    }
}
