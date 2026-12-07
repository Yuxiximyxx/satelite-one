package com.interstellar.proxy.ui.pages

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.interstellar.proxy.R
import com.interstellar.proxy.ui.components.miuix.MxButton
import com.interstellar.proxy.ui.components.miuix.MxDialogActions
import com.interstellar.proxy.ui.components.miuix.MxButtonStyle
import com.interstellar.proxy.ui.components.miuix.MxDialog
import com.interstellar.proxy.ui.components.miuix.MxSegmented
import com.interstellar.proxy.ui.components.miuix.MxTextField
import com.interstellar.proxy.ui.theme.LocalInterstellarColors
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun AddSubscriptionDialog(
    onDismiss: () -> Unit,
    onAddUrl: (name: String, url: String) -> Unit,
    onAddText: (name: String, text: String) -> Unit,
    loading: Boolean = false,
    onCancel: () -> Unit = {},
    error: String? = null,
    show: Boolean = true,
    initialUrl: String = "",
    initialText: String = "",
    onScanQr: (() -> Unit)? = null,
) {
    val colors = LocalInterstellarColors.current
    val scheme = MiuixTheme.colorScheme
    val seededUrl = initialUrl.trim()
    val seededText = initialText.trim()
    var name by remember { mutableStateOf("") }
    var url by remember(seededUrl) { mutableStateOf(seededUrl) }
    var text by remember(seededText) { mutableStateOf(seededText) }
    // 扫码 / 链接 / 文本 三者并列（规范反馈 t182u）
    var mode by remember(seededUrl, seededText) {
        mutableStateOf(
            when {
                seededUrl.isNotEmpty() -> "url"
                seededText.isNotEmpty() -> "text"
                else -> "url"
            },
        )
    } // scan | url | text

    val tabItems = buildList {
        if (onScanQr != null) add(stringResource(R.string.subs_scan_qr))
        add(stringResource(R.string.adddlg_tab_url))
        add(stringResource(R.string.adddlg_tab_text))
    }
    val selectedTab = when {
        onScanQr != null && mode == "scan" -> 0
        onScanQr != null && mode == "url" -> 1
        onScanQr != null && mode == "text" -> 2
        mode == "text" -> 1
        else -> 0
    }

    MxDialog(
        show = show,
        onDismissRequest = { if (!loading) onDismiss() },
        title = stringResource(R.string.adddlg_title),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            MxSegmented(
                items = tabItems,
                selected = selectedTab,
                onSelect = { idx ->
                    mode = when {
                        onScanQr != null && idx == 0 -> "scan"
                        onScanQr != null && idx == 1 -> "url"
                        onScanQr != null && idx == 2 -> "text"
                        idx == 1 -> "text"
                        else -> "url"
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))

            if (mode == "scan" && onScanQr != null) {
                Text(
                    stringResource(R.string.subs_scan_qr_cd),
                    color = scheme.onSurfaceVariantSummary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
                MxButton(
                    text = stringResource(R.string.subs_scan_qr),
                    style = MxButtonStyle.Primary,
                    enabled = !loading,
                    onClick = onScanQr,
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                MxTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = stringResource(R.string.adddlg_field_name_optional),
                )
                Spacer(Modifier.height(8.dp))
                if (mode == "url") {
                    val context = androidx.compose.ui.platform.LocalContext.current
                    MxTextField(
                        value = url,
                        onValueChange = { url = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = stringResource(R.string.adddlg_url_placeholder),
                        trailingIcon = {
                            Text(
                                stringResource(R.string.adddlg_paste),
                                color = scheme.primary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable {
                                        runCatching {
                                            val cm = context.getSystemService(android.content.ClipboardManager::class.java)
                                            val pasted = cm?.primaryClip?.getItemAt(0)?.text?.toString()?.trim()
                                            if (!pasted.isNullOrBlank()) url = pasted
                                        }
                                    }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                            )
                        },
                    )
                } else {
                    MxTextField(
                        value = text,
                        onValueChange = { text = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        placeholder = stringResource(R.string.adddlg_text_placeholder),
                        singleLine = false,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            if (!loading && error != null) {
                Text(
                    error,
                    color = colors.danger,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(bottom = 10.dp),
                )
            }

            if (mode == "scan") {
                MxDialogActions {
                    MxButton(
                        text = stringResource(R.string.adddlg_cancel),
                        modifier = Modifier.weight(1f),
                        onClick = onDismiss,
                        enabled = !loading,
                    )
                }
            } else {
                val enabled = if (mode == "url") url.isNotBlank() else text.isNotBlank()
                if (loading) {
                    MxDialogActions {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                stringResource(R.string.adddlg_importing),
                                color = scheme.onSurfaceVariantSummary,
                                fontSize = 13.sp,
                            )
                            Spacer(Modifier.width(12.dp))
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                size = 18.dp,
                            )
                        }
                        MxButton(
                            text = stringResource(R.string.adddlg_cancel),
                            style = MxButtonStyle.Danger,
                            modifier = Modifier.weight(1f),
                            onClick = onCancel,
                        )
                    }
                } else {
                    MxDialogActions {
                        MxButton(
                            text = stringResource(R.string.adddlg_cancel),
                            modifier = Modifier.weight(1f),
                            onClick = onDismiss,
                        )
                        MxButton(
                            text = stringResource(R.string.adddlg_import),
                            style = MxButtonStyle.Primary,
                            modifier = Modifier.weight(1f),
                            enabled = enabled,
                            onClick = {
                                if (enabled) {
                                    if (mode == "url") onAddUrl(name, url) else onAddText(name, text)
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
