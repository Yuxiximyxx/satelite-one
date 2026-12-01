package com.interstellar.proxy.ui.components.miuix

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.extra.SuperSwitch
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 对应旧 [com.interstellar.proxy.ui.components.IosSectionLabel]，
 * 底层换成 miuix [SmallTitle]。
 */
@Composable
fun MxSectionLabel(text: String, modifier: Modifier = Modifier) {
    SmallTitle(text = text, modifier = modifier)
}

/**
 * 对应旧 [com.interstellar.proxy.ui.components.IosHairline]。
 */
@Composable
fun MxHairline(startInset: Dp = 16.dp) {
    HorizontalDivider(modifier = Modifier.padding(start = startInset))
}

/**
 * 对应旧 [com.interstellar.proxy.ui.components.IosSectionFooter]。
 */
@Composable
fun MxSectionFooter(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        style = MiuixTheme.textStyles.body2,
        modifier = modifier.padding(start = 28.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
    )
}

/**
 * 对应旧 [com.interstellar.proxy.ui.components.IosToggleRow]，
 * 底层换成 miuix [SuperSwitch]。
 */
@Composable
fun MxToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit,
) {
    SuperSwitch(
        title = title,
        summary = subtitle,
        checked = checked,
        onCheckedChange = { if (enabled) onChange(it) },
        enabled = enabled,
    )
}
