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
import androidx.compose.material.icons.filled.Search
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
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

    // 头部/搜索/列表同滚（§6.10 头部不吸顶，0.8.0 连接页整改）：
    // 活跃数大字 + 上下行小字 + 危险钮同行，搜索为全圆角磨砂
    // 玻璃胶囊，列表包大圆角容器卡、条目行式 + 细分隔线。
    val active = connections.filter { !it.closed }
    val totalUp = active.sumOf { it.uplink }
    val totalDown = active.sumOf { it.downlink }
    val supportsConnections = when (Settings.coreKind) {
        CoreKind.SINGBOX, CoreKind.MIHOMO -> true
        CoreKind.XRAY -> false
    }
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
    val connListState = rememberLazyListState()
    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = connListState,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
        ) {
            item {
                Spacer(
                    Modifier.height(
                        com.interstellar.proxy.ui.components.miuix.topChromeClearance(64.dp),
                    ),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.conn_active_count, active.size),
                            color = scheme.onBackground,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "↑ ${Libbox.formatBytes(totalUp)}  ↓ ${Libbox.formatBytes(totalDown)}",
                            color = scheme.onSurfaceVariantSummary,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    if (active.isNotEmpty()) {
                        // 危险按钮口径（§7.3 红字独立实色，MxButton Danger）
                        MxButton(
                            text = stringResource(R.string.conn_close_all),
                            onClick = { viewModel.closeAll() },
                            style = MxButtonStyle.Danger,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                // 悬浮搜索胶囊形态（§6.1 第 12 项）：全圆角磨砂 + 细描边
                val dark = scheme.surfaceContainer.luminance() < 0.5f
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (dark) androidx.compose.ui.graphics.Color(0xFF2A2A2C).copy(alpha = 0.78f)
                            else androidx.compose.ui.graphics.Color(0xFFF2F2F7).copy(alpha = 0.82f),
                        )
                        .border(
                            1.dp,
                            com.interstellar.proxy.ui.components.glass.glassOutlineColor(),
                            RoundedCornerShape(50),
                        )
                        .padding(horizontal = 16.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = scheme.onSurfaceVariantSummary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (search.isEmpty()) {
                            Text(
                                stringResource(R.string.conn_search_hint),
                                color = scheme.onSurfaceVariantSummary,
                                fontSize = 15.sp,
                            )
                        }
                        BasicTextField(
                            value = search,
                            onValueChange = { search = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = scheme.onSurface,
                                fontSize = 15.sp,
                            ),
                            cursorBrush = SolidColor(scheme.primary),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (search.isNotEmpty()) {
                        IconButton(
                            onClick = { search = "" },
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = null,
                                tint = scheme.onSurfaceVariantSummary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            when {
                !kernelUp -> item {
                    EmptyHint(text = stringResource(R.string.conn_kernel_not_running))
                }
                !supportsConnections -> item {
                    EmptyHint(text = stringResource(R.string.conn_empty_xray))
                }
                connections.isEmpty() -> item {
                    EmptyHint(
                        text = if (connected) stringResource(R.string.conn_empty)
                        else stringResource(R.string.conn_syncing),
                    )
                }
                filtered.isEmpty() -> item {
                    EmptyHint(text = stringResource(R.string.conn_filter_empty))
                }
                else -> itemsIndexed(filtered, key = { _, it -> it.id }) { index, conn ->
                    ConnectionRow(
                        conn = conn,
                        first = index == 0,
                        last = index == filtered.lastIndex,
                        onOpen = { detailId = conn.id },
                    ) {
                        viewModel.closeConnection(conn.id)
                    }
                }
            }
            item { DockScrollBottomSpacer() }
        }
        BackToTopForLazy(
            state = connListState,
            modifier = Modifier.align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 16.dp),
        )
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
private fun ConnectionRow(
    conn: ActiveConnection,
    first: Boolean,
    last: Boolean,
    onOpen: () -> Unit,
    onClose: () -> Unit,
) {
    val scheme = MiuixTheme.colorScheme
    // 容器卡内行式：首/末行带容器圆角，中段直角，行间细分隔线
    val shape = RoundedCornerShape(
        topStart = if (first) 16.dp else 0.dp,
        topEnd = if (first) 16.dp else 0.dp,
        bottomStart = if (last) 16.dp else 0.dp,
        bottomEnd = if (last) 16.dp else 0.dp,
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(scheme.surfaceContainer)
            .clickable(onClick = onOpen)
            .padding(start = 16.dp, end = 8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(vertical = 8.dp),
        ) {
            // 状态点语义色：直连绿、代理主色、已关闭灰
            val direct = conn.rule.contains("DIRECT", true) ||
                conn.chains.any { it.contains("DIRECT", true) }
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            conn.closed -> scheme.onSurfaceVariantSummary
                            direct -> androidx.compose.ui.graphics.Color(0xFF34C759)
                            else -> scheme.primary
                        },
                    ),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    conn.domain,
                    color = if (conn.closed) scheme.onSurfaceVariantSummary else scheme.onBackground,
                    fontSize = 15.sp,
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
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    "↑${Libbox.formatBytes(conn.uplink)}",
                    color = scheme.onSurfaceVariantSummary,
                    fontSize = 11.sp,
                )
                Text(
                    "↓${Libbox.formatBytes(conn.downlink)}",
                    color = scheme.primary,
                    fontSize = 11.sp,
                )
            }
            Spacer(Modifier.width(4.dp))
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
        if (!last) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp)
                    .height(0.5.dp)
                    .background(scheme.dividerLine),
            )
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
