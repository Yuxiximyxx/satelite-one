package com.interstellar.proxy.ui.components.miuix

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.interstellar.proxy.ui.theme.LocalInterstellarColors
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text

/** 对应旧 [com.interstellar.proxy.ui.components.GlassButtonStyle]。 */
enum class MxButtonStyle { Primary, Secondary, Danger }

/**
 * 对应旧 [com.interstellar.proxy.ui.components.GlassButton] 的签名，
 * 底层换成 miuix [Button]。Danger 语义色仍取自 Interstellar 色板
 *（miuix 没有对等的危险按钮色）。
 */
@Composable
fun MxButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: MxButtonStyle = MxButtonStyle.Secondary,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
) {
    val interstellar = LocalInterstellarColors.current
    val colors = when (style) {
        MxButtonStyle.Primary -> ButtonDefaults.buttonColorsPrimary()
        MxButtonStyle.Secondary -> ButtonDefaults.buttonColors()
        MxButtonStyle.Danger -> ButtonDefaults.buttonColors(
            color = interstellar.danger,
            contentColor = Color.White,
            disabledColor = interstellar.danger.copy(alpha = 0.35f),
            disabledContentColor = Color.White.copy(alpha = 0.6f),
        )
    }
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = colors,
    ) {
        leading?.invoke()
        if (leading != null) Spacer(Modifier.width(7.dp))
        Text(text)
    }
}
