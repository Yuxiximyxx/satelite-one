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
    var mode by remember(seededUrl, seededText) {
        mutableStateOf(
            when {
                seededUrl.isNotEmpty() -> "url"
                seededText.isNotEmpty() -> "text"
                else -> "url"
            },
        )
    } // url | text

    MxDialog(
        show = show,
        onDismissRequest = { if (!loading) onDismiss() },
        title = stringResource(R.string.adddlg_title),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            MxSegmented(
                items = listOf(
                    stringResource(R.string.adddlg_tab_url),
                    stringResource(R.string.adddlg_tab_text),
                ),
                selected = if (mode == "url") 0 else 1,
                onSelect = { mode = if (it == 0) "url" else "text" },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            if (onScanQr != null) {
                Text(
                    stringResource(R.string.subs_scan_qr),
                    color = scheme.primary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = !loading, onClick = onScanQr)
                        .padding(vertical = 12.dp),
                )
                Spacer(Modifier.height(8.dp))
            }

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

            Spacer(Modifier.height(16.dp))

            // 模态对话框会盖住页面级 toast，导入失败必须在对话框内可读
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

            val enabled = if (mode == "url") url.isNotBlank() else text.isNotBlank()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (loading) {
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
                    Spacer(Modifier.width(10.dp))
                    MxButton(
                        text = stringResource(R.string.adddlg_cancel),
                        style = MxButtonStyle.Danger,
                        onClick = onCancel,
                    )
                } else {
                    MxButton(
                        text = stringResource(R.string.adddlg_cancel),
                        onClick = onDismiss,
                    )
                    Spacer(Modifier.width(10.dp))
                    MxButton(
                        text = stringResource(R.string.adddlg_import),
                        style = MxButtonStyle.Primary,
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
