package com.interstellar.proxy.ui.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.interstellar.proxy.R
import com.interstellar.proxy.data.DnsOverridesStore
import com.interstellar.proxy.data.DnsPresets
import com.interstellar.proxy.data.model.DnsOverrideEntry
import com.interstellar.proxy.data.model.isValidIpLiteral
import com.interstellar.proxy.ui.AppViewModel
import com.interstellar.proxy.ui.components.miuix.MxBottomSheet
import com.interstellar.proxy.ui.components.miuix.MxButton
import com.interstellar.proxy.ui.components.miuix.MxButtonStyle
import com.interstellar.proxy.ui.components.miuix.MxCard
import com.interstellar.proxy.ui.components.miuix.MxInnerRadius
import com.interstellar.proxy.ui.components.miuix.MxListItem
import com.interstellar.proxy.ui.components.dock.DockScrollBottomSpacer
import com.interstellar.proxy.ui.components.miuix.MxSectionLabel
import com.interstellar.proxy.ui.components.miuix.MxSwitch
import com.interstellar.proxy.ui.components.miuix.MxTextField
import com.interstellar.proxy.ui.theme.LocalInterstellarColors
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun DnsOverridesPage(viewModel: AppViewModel) {
    val entries by viewModel.dnsOverrides.collectAsState()
    var editing by remember { mutableStateOf<DnsOverrideEntry?>(null) }
    var creating by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(com.interstellar.proxy.ui.components.miuix.topChromeClearance(64.dp)))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.weight(1f))
            TextButton(
                text = stringResource(R.string.dns_add),
                onClick = { creating = true },
                colors = ButtonDefaults.textButtonColorsPrimary(),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MxSectionLabel(
                stringResource(R.string.dns_title),
                help = stringResource(R.string.dns_footer),
            )
            Text(
                stringResource(R.string.dns_presets_title),
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                fontSize = 12.sp,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DnsPresets.all.forEach { preset ->
                    Text(
                        preset.titleResHint,
                        color = LocalInterstellarColors.current.primary,
                        fontSize = 12.sp,
                        modifier = Modifier
                            // 表面/圆角统一（0.5.29）：旧 bgDeep 藏青井 +
                            // 10dp 自调圆角；改 surfaceContainer 令牌 +
                            // 内层圆角令牌，与节点页工具行同系。
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(MxInnerRadius))
                            .background(MiuixTheme.colorScheme.surfaceContainer)
                            .clickable { viewModel.applyDnsPreset(preset.id) }
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                    )
                }
            }
            Text(
                stringResource(R.string.dns_presets_hint),
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                fontSize = 11.sp,
            )
            if (entries.isEmpty()) {
                MxCard(modifier = Modifier.fillMaxWidth(), contentPadding = 0.dp) {
                    Text(
                        stringResource(R.string.dns_empty_hint),
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            } else {
                MxCard(modifier = Modifier.fillMaxWidth(), contentPadding = 0.dp) {
                    entries.forEach { entry ->
                        DnsOverrideRow(
                            entry = entry,
                            onToggle = { viewModel.setDnsOverrideEnabled(entry.id, it) },
                            onClick = { editing = entry },
                        )
                    }
                }
            }
            DockScrollBottomSpacer()
        }
    }

    DnsOverrideEditorSheet(
        show = creating || editing != null,
        initial = editing,
        onDismiss = {
            creating = false
            editing = null
        },
        onSave = { entry ->
            viewModel.upsertDnsOverride(entry)
            creating = false
            editing = null
        },
        onDelete = editing?.let { existing ->
            {
                viewModel.removeDnsOverride(existing.id)
                creating = false
                editing = null
            }
        },
    )
}

@Composable
private fun DnsOverrideRow(
    entry: DnsOverrideEntry,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit,
) {
    MxListItem(
        title = entry.displayName().ifBlank { stringResource(R.string.dns_unnamed) },
        subtitle = stringResource(R.string.dns_entry_summary, entry.parsedDomains().size, entry.ip),
        showChevron = false,
        onClick = onClick,
        trailing = {
            MxSwitch(checked = entry.enabled, onChange = onToggle)
        },
    )
}

@Composable
private fun DnsOverrideEditorSheet(
    show: Boolean,
    initial: DnsOverrideEntry?,
    onDismiss: () -> Unit,
    onSave: (DnsOverrideEntry) -> Unit,
    onDelete: (() -> Unit)?,
) {
    val colors = LocalInterstellarColors.current
    var domains by remember(initial, show) { mutableStateOf(initial?.domains ?: "") }
    var ip by remember(initial, show) { mutableStateOf(initial?.ip ?: "") }
    val entryId = remember(initial, show) { initial?.id ?: DnsOverridesStore.newId() }

    val draft = DnsOverrideEntry(
        id = entryId,
        enabled = initial?.enabled ?: true,
        domains = domains,
        ip = ip.trim(),
    )
    val domainsOk = draft.parsedDomains().isNotEmpty()
    val ipOk = isValidIpLiteral(ip)
    val canSave = domainsOk && ipOk

    val title = if (initial == null) {
        stringResource(R.string.dns_editor_add_title)
    } else {
        stringResource(R.string.dns_editor_edit_title)
    }

    MxBottomSheet(
        show = show,
        onDismissRequest = onDismiss,
        title = title,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding(),
        ) {
            MxTextField(
                value = domains,
                onValueChange = { domains = it },
                modifier = Modifier.fillMaxWidth(),
                label = stringResource(R.string.dns_field_domains),
                placeholder = stringResource(R.string.dns_field_domains_hint),
            )
            Spacer(Modifier.height(14.dp))

            MxTextField(
                value = ip,
                onValueChange = { ip = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = stringResource(R.string.dns_field_ip_hint),
                label = stringResource(R.string.dns_field_ip),
            )

            Spacer(Modifier.height(8.dp))
            val hint = when {
                !domainsOk -> stringResource(R.string.dns_hint_no_domains)
                !ipOk -> stringResource(R.string.dns_hint_bad_ip)
                else -> stringResource(R.string.dns_hint_summary, draft.parsedDomains().size, draft.ip)
            }
            Text(
                hint,
                color = if (domainsOk && !ipOk) colors.warning else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                fontSize = 12.sp,
            )

            Spacer(Modifier.height(18.dp))
            MxButton(
                text = stringResource(R.string.dns_save),
                onClick = { onSave(draft) },
                modifier = Modifier.fillMaxWidth(),
                style = MxButtonStyle.Primary,
                enabled = canSave,
            )
            if (onDelete != null) {
                Spacer(Modifier.height(8.dp))
                MxButton(
                    text = stringResource(R.string.dns_delete),
                    onClick = onDelete,
                    modifier = Modifier.fillMaxWidth(),
                    style = MxButtonStyle.Danger,
                )
            }
        }
    }
}
