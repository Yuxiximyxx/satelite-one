package com.interstellar.proxy.ui.components.miuix

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import top.yukonga.miuix.kmp.basic.Switch

/**
 * 对应旧 [com.interstellar.proxy.ui.components.IosSwitch] 的签名，
 * 底层换成 miuix [Switch]。
 */
@Composable
fun MxSwitch(
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Switch(
        checked = checked,
        onCheckedChange = onChange,
        modifier = modifier,
    )
}
