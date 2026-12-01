package com.interstellar.proxy.ui.components.miuix

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import top.yukonga.miuix.kmp.basic.TextField

/**
 * 对 miuix [TextField] 的薄封装。[placeholder] 会作为 label，
 * 并打开 [TextField] 的 useLabelAsPlaceholder。
 */
@Composable
fun MxTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "",
    placeholder: String? = null,
    singleLine: Boolean = true,
    enabled: Boolean = true,
    trailingIcon: @Composable (() -> Unit)? = null,
) {
    val resolvedLabel = label.ifBlank { placeholder.orEmpty() }
    TextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        label = resolvedLabel,
        useLabelAsPlaceholder = label.isBlank() && !placeholder.isNullOrBlank(),
        singleLine = singleLine,
        enabled = enabled,
        trailingIcon = trailingIcon,
    )
}
