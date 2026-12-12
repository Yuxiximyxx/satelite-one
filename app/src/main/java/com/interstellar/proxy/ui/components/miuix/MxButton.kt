package com.interstellar.proxy.ui.components.miuix

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.interstellar.proxy.ui.theme.LocalInterstellarColors
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text

/** 对应旧 GlassButtonStyle。 */
enum class MxButtonStyle { Primary, Secondary, Danger }

/**
 * 规范 §7：主/次/危险按钮高 48、全胶囊（圆角 24）；尺寸写死。
 * 危险为独立实色红字按钮（§6.1/§7.3），不做红底、不做玻璃。
 */
@Composable
fun MxButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: MxButtonStyle = MxButtonStyle.Secondary,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
    minWidth: Dp = 58.dp,
) {
    val interstellar = LocalInterstellarColors.current
    val colors = when (style) {
        MxButtonStyle.Primary -> ButtonDefaults.buttonColorsPrimary()
        MxButtonStyle.Secondary -> ButtonDefaults.buttonColors()
        MxButtonStyle.Danger -> ButtonDefaults.buttonColors(
            color = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surfaceContainerHigh,
            contentColor = interstellar.danger,
            disabledColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surfaceContainerHigh,
            disabledContentColor = interstellar.danger.copy(alpha = 0.4f),
        )
    }
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        enabled = enabled,
        colors = colors,
        cornerRadius = 24.dp,
        minHeight = 48.dp,
        minWidth = minWidth,
    ) {
        leading?.invoke()
        if (leading != null) Spacer(Modifier.width(7.dp))
        Text(text, fontSize = 15.sp, maxLines = 1)
    }
}

/** 对话框标准双钮行（§7.3）：等宽、间距 12。 */
@Composable
fun MxDialogActions(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}
