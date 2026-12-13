package com.interstellar.proxy.ui.pages

import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.rememberLazyListState
import com.interstellar.proxy.ui.components.glass.BackToTopForLazy
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.interstellar.proxy.R
import com.interstellar.proxy.data.SimpleRouteRule
import com.interstellar.proxy.ui.AppViewModel
import com.interstellar.proxy.ui.components.miuix.MxButton
import com.interstellar.proxy.ui.components.miuix.MxDialogActions
import com.interstellar.proxy.ui.components.miuix.MxButtonStyle
import com.interstellar.proxy.ui.components.miuix.MxDialog
import com.interstellar.proxy.ui.components.miuix.MxSectionLabel
import com.interstellar.proxy.ui.components.miuix.MxSegmented
import com.interstellar.proxy.ui.components.miuix.MxSwitch
import com.interstellar.proxy.ui.components.miuix.MxTextField
import com.interstellar.proxy.ui.localizedLabel
import com.interstellar.proxy.ui.theme.LocalInterstellarColors
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 手动分流规则(手机简版): 域名 → 直连 / 代理 / 指定节点。
 * 规则优先级最高,先于大陆绕过等内置规则。
 */
@Composable
fun CustomRulesPage(viewModel: AppViewModel) {
    val colors = LocalInterstellarColors.current
    val rules by viewModel.simpleRules.collectAsState()
    var editing by remember { mutableStateOf<SimpleRouteRule?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(com.interstellar.proxy.ui.components.miuix.topChromeClearance(64.dp)))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                MxSectionLabel(
                    stringResource(R.string.rules_title),
                    // 试匹配说明一并收进 ?（0.8.2）
                    help = stringResource(R.string.rules_footer) + "\n\n" +
                        stringResource(R.string.rules_try_match_note),
                )
            }
            MxButton(
                text = stringResource(R.string.rules_add),
                style = MxButtonStyle.Primary,
                onClick = {
                    editing = null
                    showEditor = true
                },
            )
        }

        Spacer(Modifier.height(8.dp))

        var tryHost by remember { mutableStateOf("") }
        MxTextField(
            value = tryHost,
            onValueChange = { tryHost = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = stringResource(R.string.rules_try_match_hint),
        )
        val tryResult = remember(tryHost, rules) {
            val host = tryHost.trim().lowercase().trim('.')
            if (host.isEmpty()) null
            else {
                rules.firstOrNull { rule ->
                    if (!rule.enabled) return@firstOrNull false
                    val d = rule.domain.trim().lowercase().trim('.')
                    if (d.isEmpty()) return@firstOrNull false
                    host == d || host.endsWith(".$d") || host.contains(d)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            when {
                tryHost.isBlank() -> ""
                tryResult == null -> stringResource(R.string.rules_try_match_miss)
                else -> stringResource(
                    R.string.rules_try_match_hit,
                    tryResult.domain,
                    tryResult.action.localizedLabel(),
                )
            },
            color = if (tryResult != null) colors.primary else MiuixTheme.colorScheme.onSurfaceVariantSummary,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            modifier = Modifier.padding(bottom = 8.dp),
        )

        if (rules.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 48.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(R.string.rules_empty_hint),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                )
            }
        } else {
            val ruleListState = rememberLazyListState()
            Box(modifier = Modifier.weight(1f)) {
            LazyColumn(state = ruleListState, modifier = Modifier.fillMaxSize()) {
                items(rules, key = { it.id }) { rule ->
                    SimpleRuleRow(
                        rule = rule,
                        onToggle = { viewModel.setSimpleRuleEnabled(rule.id, it) },
                        onEdit = {
                            editing = rule
                            showEditor = true
                        },
                    )
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
            BackToTopForLazy(
                state = ruleListState,
                modifier = Modifier.align(Alignment.BottomEnd)
                    .padding(bottom = 16.dp),
            )
            }
        }

        Spacer(Modifier.height(16.dp))
    }

    // 对话框放在页面 Scaffold 内容槽内、LazyColumn 之外，才能写到 MiuixPopupHost
    RuleEditorSheet(
        show = showEditor,
        initial = editing,
        viewModel = viewModel,
        onDismiss = { showEditor = false },
        onSave = { rule ->
            viewModel.upsertSimpleRule(rule)
            showEditor = false
            editing = null
        },
        onDelete = editing?.let { rule ->
            {
                viewModel.removeSimpleRule(rule.id)
                showEditor = false
                editing = null
            }
        },
    )
}

@Composable
private fun SimpleRuleRow(
    rule: SimpleRouteRule,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
) {
    val colors = LocalInterstellarColors.current
    val scheme = MiuixTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
            .padding(vertical = 10.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                rule.domain,
                color = if (rule.enabled) scheme.onBackground else scheme.onSurfaceVariantSummary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                rule.action.localizedLabel(),
                color = when (rule.action) {
                    SimpleRouteRule.Action.DIRECT -> colors.success
                    SimpleRouteRule.Action.PROXY -> scheme.onSurfaceVariantSummary
                    SimpleRouteRule.Action.NODE -> scheme.primary
                },
                fontSize = 12.sp,
            )
        }
        MxSwitch(checked = rule.enabled, onChange = onToggle)
        // 删除已收进编辑弹层的 Danger 位（旧版行内 30dp ✕ 点按即删、无确认）
    }
}

@Composable
private fun RuleEditorSheet(
    show: Boolean,
    initial: SimpleRouteRule?,
    viewModel: AppViewModel,
    onDismiss: () -> Unit,
    onSave: (SimpleRouteRule) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val colors = LocalInterstellarColors.current
    var domain by remember(initial, show) { mutableStateOf(initial?.domain ?: "") }
    var actionIndex by remember(initial, show) {
        mutableStateOf(
            when (initial?.action) {
                SimpleRouteRule.Action.DIRECT -> 0
                SimpleRouteRule.Action.NODE -> 2
                else -> 1
            },
        )
    }
    var nodeId by remember(initial, show) { mutableStateOf(initial?.nodeId ?: "") }
    var nodes by remember { mutableStateOf<List<Triple<String, String, String>>>(emptyList()) }
    LaunchedEffect(show) { if (show) nodes = viewModel.nodePickerEntries() }
    val actions = SimpleRouteRule.Action.entries
    val title = if (initial == null) {
        stringResource(R.string.rules_editor_add_title)
    } else {
        stringResource(R.string.rules_editor_edit_title)
    }

    MxDialog(
        show = show,
        onDismissRequest = onDismiss,
        title = title,
        actions = {
            MxDialogActions {
                MxButton(
                    text = stringResource(R.string.rules_cancel),
                    style = MxButtonStyle.Secondary,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                MxButton(
                    text = stringResource(R.string.rules_save),
                    style = MxButtonStyle.Primary,
                    enabled = domain.isNotBlank() &&
                        (actions[actionIndex] != SimpleRouteRule.Action.NODE || nodeId.isNotBlank()),
                    onClick = {
                        onSave(
                            SimpleRouteRule(
                                id = initial?.id ?: com.interstellar.proxy.data.SimpleRulesStore.newId(),
                                domain = domain,
                                action = actions[actionIndex],
                                nodeId = nodeId.takeIf { it.isNotBlank() },
                                enabled = initial?.enabled ?: true,
                            ),
                        )
                    },
                    modifier = Modifier.weight(1f),
                )
            }
            if (initial != null && onDelete != null) {
                Spacer(Modifier.height(12.dp))
                MxButton(
                    text = stringResource(R.string.subs_delete),
                    style = MxButtonStyle.Danger,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onDelete,
                )
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding(),
        ) {
            MxTextField(
                value = domain,
                onValueChange = { domain = it.trim() },
                modifier = Modifier.fillMaxWidth(),
                placeholder = "example.com",
            )

            Spacer(Modifier.height(14.dp))

            MxSegmented(
                items = actions.map { it.localizedLabel() },
                selected = actionIndex,
                onSelect = { actionIndex = it },
                modifier = Modifier.fillMaxWidth(),
                controlHeight = 40.dp,
            )

            if (actions[actionIndex] == SimpleRouteRule.Action.NODE) {
                Spacer(Modifier.height(10.dp))
                if (nodes.isEmpty()) {
                    Text(stringResource(R.string.rules_no_nodes), color = MiuixTheme.colorScheme.onSurfaceVariantSummary, fontSize = 12.sp)
                } else {
                    Text(stringResource(R.string.rules_select_node), color = MiuixTheme.colorScheme.onSurfaceVariantSummary, fontSize = 11.sp)
                    Spacer(Modifier.height(4.dp))
                    LazyColumn(modifier = Modifier.height(200.dp)) {
                        items(nodes, key = { it.first }) { (id, tag, _) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .clickable { nodeId = id }
                                    .padding(vertical = 7.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (nodeId == id) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.secondaryContainer,
                                        ),
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    tag,
                                    color = MiuixTheme.colorScheme.onBackground,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (nodeId == id) {
                                    Text(
                                        "✓",
                                        color = MiuixTheme.colorScheme.primary,
                                        fontSize = 18.sp,
                                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

        }
    }
}
