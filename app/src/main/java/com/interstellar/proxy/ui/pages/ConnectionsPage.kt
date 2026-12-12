package com.interstellar.proxy.ui.pages

import android.content.ClipData
import androidx.compose.foundation.lazy.rememberLazyListState
import com.interstellar.proxy.ui.components.glass.BackToTopForLazy
import com.interstellar.proxy.ui.components.glass.GlassToast
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.interstellar.proxy.R
import com.interstellar.proxy.constant.Status
import com.interstellar.proxy.core.CoreKind
import com.interstellar.proxy.data.Settings
import com.interstellar.proxy.ui.ActiveConnection
import com.interstellar.proxy.ui.AppViewModel
import com.interstellar.proxy.ui.ConnectionsViewModel
import com.interstellar.proxy.ui.components.miuix.MxBottomSheet
import com.interstellar.proxy.ui.components.miuix.MxButton
import com.interstellar.proxy.ui.components.miuix.MxButtonStyle
import com.interstellar.proxy.ui.components.miuix.MxCard
import com.interstellar.proxy.ui.components.miuix.MxTextField
import com.interstellar.proxy.ui.localizedGroupName
import com.interstellar.proxy.ui.theme.LocalInterstellarColors
import io.nekohasekai.libbox.Libbox
import com.interstellar.proxy.ui.components.dock.DockScrollBottomSpacer
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun ConnectionsPage(viewModel: ConnectionsViewModel, appViewModel: AppViewModel) {
    val colors = LocalInterstellarColors.current
    val scheme = MiuixTheme.colorScheme
    val connections by viewModel.connections.collectAsState()
    val connected by viewModel.connected.collectAsState()
    val status by appViewModel.status.collectAsState()
    var search by rememberSaveable { mutableStateOf("") }
    var detailId by rememberSaveable { mutableStateOf<String?>(null) }
    val kernelUp = connected || status == Status.Started || status == Status.Starting
    val detail = detailId?.let { id -> connections.find { it.id == id } }
    LaunchedEffect(detailId, detail) {
        if (detailId != null && detail == null) detailId = null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(com.interstellar.proxy.ui.components.miuix.topChromeClearance(64.dp)))

        // header stats
        val active = connections.filter { !it.closed }
        val totalUp = active.sumOf { it.uplink }
        val totalDown = active.sumOf { it.downlink }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.conn_active_count, active.size),
                    color = scheme.onBackground,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    "↑ ${Libbox.formatBytes(totalUp)}  ↓ ${Libbox.formatBytes(totalDown)}",
                    color = scheme.onSurfaceVariantSummary,
                    fontSize = 12.sp,
                )
            }
            if (active.isNotEmpty()) {
                MxButton(
                    text = stringResource(R.string.conn_close_all),
                    onClick = { viewModel.closeAll() },
                    style = MxButtonStyle.Danger,
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        MxTextField(
            value = search,
            onValueChange = { search = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = stringResource(R.string.conn_search_hint),
        )
        Spacer(Modifier.height(10.dp))

        val supportsConnections = when (Settings.coreKind) {
            CoreKind.SINGBOX, CoreKind.MIHOMO -> true
            CoreKind.XRAY -> false
        }
        when {
            !kernelUp -> EmptyHint(text = stringResource(R.string.conn_kernel_not_running))
            !supportsConnections -> EmptyHint(text = stringResource(R.string.conn_empty_xray))
            connections.isEmpty() -> EmptyHint(
                text = if (connected) stringResource(R.string.conn_empty) else stringResource(R.string.conn_syncing),
            )
            else -> {
                val filtered = connections.filter { c ->
                    if (search.isBlank()) true
                    else {
                        val q = search
                        c.domain.contains(q, true) ||
                            c.destination.contains(q, true) ||
                            c.rule.contains(q, true) ||
                            (c.process?.contains(q, true) == true) ||
                            c.chains.any { it.contains(q, true) }
                    }
                }
                if (filtered.isEmpty()) {
                    EmptyHint(text = stringResource(R.string.conn_filter_empty))
                } else {
                    val connListState = rememberLazyListState()
                    Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = connListState,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(filtered, key = { it.id }) { conn ->
                            ConnectionRow(conn, onOpen = { detailId = conn.id }) {
                                viewModel.closeConnection(conn.id)
                            }
                        }
                        item { DockScrollBottomSpacer() }
                    }
                    BackToTopForLazy(
                        state = connListState,
                        modifier = Modifier.align(Alignment.BottomEnd)
                            .padding(bottom = 16.dp),
                    )
                    }
                }
            }
        }
    }

    // 详情面板放在 LazyColumn 外，点击连接打开；流量/持续时间随连接流实时刷新
    ConnectionDetailSheet(
        show = detail != null,
        conn = detail,
        onDismiss = { detailId = null },
        onCloseConnection = {
            detail?.let { viewModel.closeConnection(it.id) }
            detailId = null
        },
    )
}

@Composable
private fun ConnectionRow(conn: ActiveConnection, onOpen: () -> Unit, onClose: () -> Unit) {
    val colors = LocalInterstellarColors.current
    val scheme = MiuixTheme.colorScheme
    MxCard(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        contentPadding = 12.dp,
        onClick = onOpen,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (conn.closed) scheme.onSurfaceVariantSummary else scheme.primary),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    conn.domain,
                    color = if (conn.closed) scheme.onSurfaceVariantSummary else scheme.onBackground,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val ruleLabel = localizedGroupName(conn.rule)
                val chainText = conn.chains.take(2).map { localizedGroupName(it) }.joinToString(" · ")
                Text(
                    buildString {
                        append(ruleLabel)
                        if (chainText.isNotEmpty()) append(" → ")
                        append(chainText)
                    },
                    color = scheme.onSurfaceVariantSummary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "↑${Libbox.formatBytes(conn.uplink)}",
                    color = scheme.onSurfaceVariantSummary,
                    fontSize = 10.sp,
                )
                Text(
                    "↓${Libbox.formatBytes(conn.downlink)}",
                    color = scheme.primary,
                    fontSize = 10.sp,
                )
            }
            Spacer(Modifier.width(8.dp))
            IconButton(
                onClick = onClose,
                modifier = Modifier.size(40.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.conn_close_one),
                    tint = scheme.onSurfaceVariantSummary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/** 连接详情面板:完整请求信息,值可长按选中复制,支持断开单条连接。 */
@Composable
private fun ConnectionDetailSheet(
    show: Boolean,
    conn: ActiveConnection?,
    onDismiss: () -> Unit,
    onCloseConnection: () -> Unit,
) {
    val colors = LocalInterstellarColors.current
    val scheme = MiuixTheme.colorScheme
    MxBottomSheet(
        show = show,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.conn_detail_title),
    ) {
        if (conn == null) return@MxBottomSheet
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(bottom = 10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(1f))
                if (conn.closed) {
                    Text(
                        stringResource(R.string.conn_closed),
                        color = scheme.onSurfaceVariantSummary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                } else {
                    MxButton(
                        text = stringResource(R.string.conn_disconnect),
                        onClick = onCloseConnection,
                        style = MxButtonStyle.Danger,
                    )
                }
            }
            Spacer(Modifier.height(14.dp))

            val startedAt = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
                .format(java.util.Date(conn.createdAt))
            val duration = (System.currentTimeMillis() - conn.createdAt).coerceAtLeast(0) / 1000
            val hourPart = if (duration >= 3600) stringResource(R.string.conn_duration_hour, duration / 3600) else ""
            val minutePart = if (duration >= 60) stringResource(R.string.conn_duration_minute, duration % 3600 / 60) else ""
            val secondPart = stringResource(R.string.conn_duration_second, duration % 60)
            val durationText = hourPart + minutePart + secondPart

            // values are selectable for copy (domain / destination / chains)
            androidx.compose.foundation.text.selection.SelectionContainer {
                Column {
                    DetailText(stringResource(R.string.conn_field_domain), conn.domain)
                    DetailText(stringResource(R.string.conn_field_destination), conn.destination)
                    DetailText(
                        stringResource(R.string.conn_field_protocol),
                        "${conn.network.uppercase()} · ${conn.protocol}",
                    )
                    conn.process?.let { DetailText(stringResource(R.string.conn_field_process), it) }
                    DetailText(stringResource(R.string.conn_field_rule), localizedGroupName(conn.rule))
                    DetailText(
                        stringResource(R.string.conn_field_chain),
                        conn.chains.map { localizedGroupName(it) }.joinToString(" → ").ifBlank { "—" },
                    )
                }
            }
            DetailText(
                stringResource(R.string.conn_field_status),
                if (conn.closed) stringResource(R.string.conn_closed) else stringResource(R.string.conn_status_active),
            )
            DetailText(
                stringResource(R.string.conn_field_traffic),
                "↑ ${Libbox.formatBytes(conn.uplink)}   ↓ ${Libbox.formatBytes(conn.downlink)}",
            )
            DetailText(
                stringResource(R.string.conn_field_started),
                stringResource(R.string.conn_started_at, startedAt, durationText),
            )
        }
    }
}

@Composable
private fun DetailText(label: String, value: String, copyable: Boolean = true) {
    val scheme = MiuixTheme.colorScheme
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .then(
                if (copyable && value.isNotBlank() && value != "—") {
                    Modifier.clickable {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText(label, value))
                        GlassToast.show(context.getString(R.string.conn_copied))
                    }
                } else Modifier,
            ),
    ) {
        Text(
            label,
            color = scheme.onSurfaceVariantSummary,
            fontSize = 13.sp,
            modifier = Modifier.width(72.dp),
        )
        Text(
            value,
            color = scheme.onBackground,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f),
        )
    }
}
