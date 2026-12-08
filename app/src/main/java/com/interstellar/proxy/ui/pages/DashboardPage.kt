package com.interstellar.proxy.ui.pages

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.interstellar.proxy.R
import com.interstellar.proxy.constant.Status
import com.interstellar.proxy.data.Settings
import com.interstellar.proxy.data.SubscriptionRepository
import com.interstellar.proxy.data.config.ConfigBuilder
import com.interstellar.proxy.ui.AppViewModel
import com.interstellar.proxy.ui.ConnectionsViewModel
import com.interstellar.proxy.ui.ProbeState
import com.interstellar.proxy.ui.components.glass.LiquidGlassIconButton
import com.interstellar.proxy.ui.components.glass.LiquidGlassStatusCard
import com.interstellar.proxy.ui.components.glass.LiquidGlassSurface
import com.interstellar.proxy.ui.components.miuix.MxCard
import com.interstellar.proxy.ui.components.miuix.MxSegmented
import com.interstellar.proxy.ui.components.miuix.MxTopBar
import com.interstellar.proxy.ui.components.miuix.ScrollTopChrome
import com.interstellar.proxy.ui.components.miuix.topChromeClearance
import com.interstellar.proxy.ui.localizedCountryName
import com.interstellar.proxy.ui.theme.LocalInterstellarColors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import io.nekohasekai.libbox.Libbox
import com.interstellar.proxy.core.CoreGroup
import com.interstellar.proxy.ui.components.dock.DockScrollBottomSpacer

private const val CORE_VERSION = "sing-box 1.14.0"
private const val MIHOMO_VERSION = "mihomo v1.19.30"
private const val XRAY_VERSION_CARD = "Xray v26.3.27"

@Composable
fun DashboardPage(
    viewModel: AppViewModel,
    connectionsViewModel: ConnectionsViewModel,
    onStart: () -> Unit = { viewModel.startProxy() },
    onOpenSubPage: (SettingsSubPage) -> Unit = {},
    onOpenTab: (MainTab) -> Unit = {},
) {
    val colors = LocalInterstellarColors.current
    val haptics = LocalHapticFeedback.current
    val status by viewModel.status.collectAsState()
    val speed by viewModel.speed.collectAsState()
    val groups by viewModel.groups.collectAsState()
    val delays by viewModel.delays.collectAsState()
    val busy by viewModel.busy.collectAsState()
    val storedSelected by viewModel.selectedOutboundTag.collectAsState()
    val subscriptions by viewModel.subscriptions.collectAsState()
    val activeSubscriptionId by viewModel.activeSubscriptionId.collectAsState()
    val mixEnabled by viewModel.mixEnabled.collectAsState()
    val mixSubscriptionIds by viewModel.mixSubscriptionIds.collectAsState()
    val connectedAt by viewModel.connectedAt.collectAsState()
    val connections by connectionsViewModel.connections.collectAsState()
    val history by viewModel.history.collectAsState()
    val routingMode by viewModel.routingMode.collectAsState()
    val coreKind by viewModel.coreKind.collectAsState()
    val mihomoConnectionCount by viewModel.mihomoConnectionCount.collectAsState()
    val probe by viewModel.probe.collectAsState()
    val smartState by viewModel.smartState.collectAsState()
    // 智能模式状态行是否展示（与状态卡内渲染同一判定）
    val smartPhase = smartState.phase
    val showSmartLine = storedSelected == ConfigBuilder.SMART_TAG && (smartState.alert != null ||
        smartPhase is com.interstellar.proxy.ui.SmartSwitchEngine.SmartPhase.Patrolling ||
        smartPhase is com.interstellar.proxy.ui.SmartSwitchEngine.SmartPhase.PatrolError ||
        smartPhase is com.interstellar.proxy.ui.SmartSwitchEngine.SmartPhase.PingScan ||
        smartPhase is com.interstellar.proxy.ui.SmartSwitchEngine.SmartPhase.RealTest ||
        smartPhase is com.interstellar.proxy.ui.SmartSwitchEngine.SmartPhase.Cooldown ||
        smartPhase is com.interstellar.proxy.ui.SmartSwitchEngine.SmartPhase.Failed)
    var showIpRisk by remember { mutableStateOf(false) }
    val running = status == Status.Started
    val activeConnectionCount = connections.count { !it.closed }
    // raw configs may not name any group "proxy" — fall back to the first selector
    val mainGroup = groups.find { it.tag == ConfigBuilder.GROUP_TAG }
        ?: groups.firstOrNull { it.type.equals("selector", ignoreCase = true) }
        ?: groups.firstOrNull()
    // tag → protocol (VLESS / TROJAN / …) for the current node pool
    val protocolByTag = remember(subscriptions, activeSubscriptionId, mixEnabled, mixSubscriptionIds) {
        val pool = SubscriptionRepository.poolOf(
            subscriptions,
            activeSubscriptionId,
            mixEnabled,
            mixSubscriptionIds,
        )
        ConfigBuilder.tagsFor(pool).zip(pool)
            .associate { (tag, node) -> tag to node.type.wire.uppercase() }
    }

    // 左右滑动切换 dock tab 的手势由 MainActivity 在 tab 根页统一挂载
    Box(modifier = Modifier.fillMaxSize()) {
        // ── 首页（0.5.27，按 B 稿效果图全推翻重做）：雷达/笑脸 Hero 删除，
        // 启停入口改为状态卡右侧的圆形玻璃电源钮；顶栏渐进模糊走
        // ScrollTopChrome（0.5.32 重写：滚动驱动，静止时带子不存在，
        // 与其他页面共用同一套）；页面恢复可滚动，
        // 一屏预算制（雷达缩放/弹性沉顶）整套撤销。布局按规范：
        // 内容边距 16、卡间隙 12、卡内边距 16，底部消费 Dock 留白。
        ScrollTopChrome(
            topBar = {
                MxTopBar(
                    kicker = stringResource(R.string.app_tagline).uppercase(),
                    title = stringResource(R.string.app_name),
                    modifier = Modifier.padding(horizontal = 16.dp),
                    trailing = {
                        LiquidGlassIconButton(
                            icon = Icons.AutoMirrored.Outlined.TrendingUp,
                            contentDescription = stringResource(R.string.dash_monitor),
                            onClick = { onOpenSubPage(SettingsSubPage.Connections) },
                        )
                    },
                )
            },
        ) { contentMod ->
            Column(
                modifier = contentMod
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            ) {
                Spacer(Modifier.height(topChromeClearance()))

                // ── 状态卡（规范 §9.2 悬浮液态玻璃）：左信息列 + 右电源钮。
                // 左：状态行（圆点 + 已连接/未连接）→ 节点名 → 协议 · 延迟；
                // 右：圆形玻璃电源钮，点击走与旧 Hero 同源的启停逻辑。
                LiquidGlassStatusCard(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                // 状态行：圆点 + 状态文案
                                val statusText = when (status) {
                                    Status.Started -> stringResource(R.string.dash_status_connected)
                                    Status.Starting -> stringResource(R.string.dash_connecting)
                                    Status.Stopping -> stringResource(R.string.dash_disconnecting)
                                    Status.Stopped -> stringResource(R.string.dash_status_disconnected)
                                }
                                val statusColor = when (status) {
                                    Status.Started -> colors.primary
                                    Status.Starting, Status.Stopping -> colors.warning
                                    Status.Stopped -> colors.textSecondary
                                }
                                val dotColor = when (status) {
                                    Status.Started -> colors.success
                                    Status.Starting, Status.Stopping -> colors.warning
                                    Status.Stopped -> colors.textTertiary
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(dotColor),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        statusText,
                                        color = statusColor,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                Spacer(Modifier.height(8.dp))

                                // 节点名（点击去节点页）
                                val connected = status == Status.Started || status == Status.Starting
                                val context = LocalContext.current
                                val resolvedNode = nodeRowValue(groups, delays, mainGroup, storedSelected)
                                val picking = connected && (resolvedNode == "自动" || resolvedNode == "未选择")
                                // 选择中呼吸动画只在 picking 时运转,其余时间零帧开销
                                val pickPulse = if (picking) {
                                    rememberInfiniteTransition(label = "pickPulse").animateFloat(
                                        initialValue = 0.35f,
                                        targetValue = 1f,
                                        animationSpec = infiniteRepeatable(
                                            tween(650, easing = LinearEasing),
                                            RepeatMode.Reverse,
                                        ),
                                        label = "pickAlpha",
                                    ).value
                                } else {
                                    1f
                                }
                                val nodeTitle = when {
                                    picking -> stringResource(R.string.dash_picking)
                                    resolvedNode != "未选择" -> with(context) {
                                        when (resolvedNode) {
                                            "自动" -> getString(R.string.group_auto)
                                            else -> com.interstellar.proxy.ui.LocalizedNames.groupName(context, resolvedNode)
                                        }
                                    }
                                    else -> stringResource(R.string.dash_node_none)
                                }
                                // 固定字号 + 固定行高：节点名长度/状态变化不影响下方布局
                                Text(
                                    nodeTitle,
                                    color = when {
                                        picking -> colors.textTertiary
                                        else -> colors.text
                                    },
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .then(if (picking) Modifier.graphicsLayer { alpha = pickPulse } else Modifier)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onOpenTab(MainTab.Nodes) }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                )

                                // 协议 · 延迟（点击测速）；未运行时同高占位提示行
                                if (running && mainGroup != null) {
                                    val delay = delayOf(groups, delays)
                                    val delayText = when {
                                        delay <= 0 -> stringResource(R.string.dash_testing)
                                        delay > 65000 -> stringResource(R.string.dash_timeout)
                                        else -> stringResource(R.string.dash_delay_ms, delay)
                                    }
                                    val protocol = currentLeafTag(groups, delays, mainGroup)?.let { protocolByTag[it] }
                                    Text(
                                        listOfNotNull(protocol, delayText).joinToString(" · "),
                                        color = colors.textTertiary,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { viewModel.urlTest(null) }
                                            .padding(horizontal = 8.dp, vertical = 8.dp),
                                    )
                                } else {
                                    // 与运行中的协议行同款内边距,两态行高一致,布局零漂移
                                    Text(
                                        when (status) {
                                            Status.Starting -> stringResource(R.string.dash_connecting)
                                            Status.Stopping -> stringResource(R.string.dash_disconnecting)
                                            else -> stringResource(R.string.dash_tap_to_connect)
                                        },
                                        color = colors.textTertiary,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                    )
                                }
                            }

                            Spacer(Modifier.width(16.dp))

                            // 电源钮：启停唯一入口，与旧 Hero 点击同源
                            PowerButton(
                                status = status,
                                enabled = !busy,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (running) viewModel.stopProxy() else onStart()
                                },
                            )
                        }

                        // 智能模式状态行只保留告警与进行中/失败阶段；
                        // Healthy / Switched / Keep 会重复状态、延迟和「切换模式」胶囊，不再展示。
                        if (showSmartLine) {
                            Spacer(Modifier.height(10.dp))
                            SmartStatusLine(
                                state = smartState,
                                running = running,
                                onClick = { onOpenTab(MainTab.Nodes) },
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // ── 模式胶囊行：路由模式 / 切换模式是常用快捷入口，从状态卡
                // 拿出独立成行、两颗等宽；应用分流只在设置里配置，不在此重复。
                val routingLabel = when (routingMode) {
                    "global" -> stringResource(R.string.dash_route_global)
                    "direct" -> stringResource(R.string.dash_route_direct)
                    else -> stringResource(R.string.dash_route_rule)
                }
                val switchModeLabel = when (storedSelected) {
                    ConfigBuilder.AUTO_TAG -> stringResource(R.string.dash_mode_auto)
                    ConfigBuilder.SMART_TAG -> stringResource(R.string.dash_mode_smart)
                    else -> stringResource(R.string.dash_mode_manual)
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    StatusChip(
                        label = stringResource(R.string.dash_label_route),
                        value = routingLabel,
                        modifier = Modifier.weight(1f),
                    ) {
                        onOpenSubPage(SettingsSubPage.Proxy)
                    }
                    StatusChip(
                        label = stringResource(R.string.dash_label_switch),
                        value = switchModeLabel,
                        modifier = Modifier.weight(1f),
                    ) {
                        onOpenTab(MainTab.Nodes)
                    }
                }

                Spacer(Modifier.height(12.dp))

                // ── 内核卡（0.5.29 标签归属）：「内核」标签原飘在分段条
                // 左侧卡外、孤置无所属表面；现收进卡内作小灰字标题
                // （与流量/订阅卡的卡内标题同款），分段条在标题下。
                val coreOrder = listOf(
                    com.interstellar.proxy.core.CoreKind.SINGBOX,
                    com.interstellar.proxy.core.CoreKind.MIHOMO,
                    com.interstellar.proxy.core.CoreKind.XRAY,
                )
                MxCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = 16.dp,
                ) {
                    Text(
                        stringResource(R.string.dash_core_label),
                        color = colors.textTertiary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 1.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    MxSegmented(
                        items = coreOrder.map { it.displayName },
                        selected = coreOrder.indexOf(coreKind).coerceAtLeast(0),
                        onSelect = { i ->
                            val picked = coreOrder[i]
                            if (!busy && status != Status.Starting) {
                                viewModel.switchCore(picked)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        controlHeight = 40.dp,
                    )
                }

                Spacer(Modifier.height(12.dp))

                // ── 流量整幅卡（0.5.32 排版重排）：旧版 ↓/↑ 两行大字
                // 全堆在左列、右半张卡空着。现：标题行左标签 + 右总量
                // 摘要；读数改双列——↓ 左半、↑ 右半，每列大速率下带
                // 该方向累计量小字，横向纵向都用满卡面。数据口径不变。
                val down = Libbox.formatBytes(speed.downlinkPerSecond)
                val up = Libbox.formatBytes(speed.uplinkPerSecond)
                val total = Libbox.formatBytes(speed.uplinkTotal + speed.downlinkTotal)
                val connectionCount = when (coreKind) {
                    com.interstellar.proxy.core.CoreKind.MIHOMO -> mihomoConnectionCount
                    else -> activeConnectionCount
                }
                MxCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onOpenSubPage(SettingsSubPage.Connections) },
                    contentPadding = 16.dp,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            stringResource(R.string.dash_caption_traffic),
                            color = colors.textTertiary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 1.sp,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            stringResource(R.string.dash_traffic_summary, total, connectionCount),
                            color = colors.textTertiary,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "↓ $down/s",
                                color = colors.success,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                stringResource(
                                    R.string.dash_traffic_total,
                                    Libbox.formatBytes(speed.downlinkTotal),
                                ),
                                color = colors.textTertiary,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "↑ $up/s",
                                color = colors.danger,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                stringResource(
                                    R.string.dash_traffic_total,
                                    Libbox.formatBytes(speed.uplinkTotal),
                                ),
                                color = colors.textTertiary,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // ── 核心 / 出口网络：并排两半幅卡
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    InstrumentCard(
                        caption = stringResource(R.string.dash_caption_core),
                        modifier = Modifier.weight(1f),
                        secondary = {
                            val coreLabel = when (coreKind) {
                                com.interstellar.proxy.core.CoreKind.MIHOMO -> MIHOMO_VERSION
                                com.interstellar.proxy.core.CoreKind.XRAY -> XRAY_VERSION_CARD
                                else -> CORE_VERSION
                            }
                            Text(
                                coreLabel,
                                color = colors.textTertiary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    ) {
                        if (running && connectedAt > 0L) {
                            TickingElapsed(connectedAt) { elapsed ->
                                Text(
                                    elapsed,
                                    color = colors.text,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1,
                                )
                            }
                        } else {
                            Text(
                                "—",
                                color = colors.text,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                            )
                        }
                    }
                    InstrumentCard(
                        caption = stringResource(R.string.dash_caption_probe),
                        onClick = {
                            val knownIp = (probe as? ProbeState.Done)?.result?.ip?.takeIf { it.isNotBlank() }
                                ?: Settings.lastExitIp.takeIf { it.isNotBlank() }
                            if (knownIp == null && probe !is ProbeState.Running) {
                                viewModel.probeNetwork()
                            }
                            showIpRisk = true
                        },
                        modifier = Modifier.weight(1f),
                        secondary = {
                            val sp = probe
                            if (sp is ProbeState.Done) {
                                Text(
                                    listOfNotNull(
                                        localizedCountryName(sp.result.country),
                                        stringResource(R.string.dash_delay_ms, sp.result.latencyMs),
                                        if (sp.result.viaProxy) stringResource(R.string.dash_probe_via_proxy) else stringResource(R.string.dash_probe_direct),
                                    ).joinToString(" · "),
                                    color = colors.textTertiary,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        },
                    ) {
                        when (val p = probe) {
                            ProbeState.Running -> Text(
                                stringResource(R.string.dash_probing),
                                color = colors.textTertiary,
                                fontSize = 15.sp,
                                fontFamily = FontFamily.Monospace,
                            )

                            is ProbeState.Done -> Text(
                                p.result.ip,
                                color = colors.text,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )

                            is ProbeState.Failed -> Text(
                                stringResource(R.string.dash_probe_failed),
                                color = colors.warning,
                                fontSize = 12.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )

                            ProbeState.Idle -> Text(
                                stringResource(R.string.dash_probe_idle),
                                color = colors.textTertiary,
                                fontSize = 13.sp,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // ── 订阅整幅卡：标题行（标签 + 节点/用量摘要）→ 名称 → 进度条
                val activeSub = subscriptions.find { it.id == activeSubscriptionId }
                val quotaSubs = if (mixEnabled) {
                    subscriptions.filter { it.id in mixSubscriptionIds }
                } else {
                    listOfNotNull(activeSub)
                }
                val pool = remember(quotaSubs) { quotaSubs.sumOf { it.nodes.size } }
                val used = quotaSubs.sumOf { it.uploadBytes + it.downloadBytes }
                val totalBytes = quotaSubs.sumOf { it.totalBytes }
                val label = when {
                    mixEnabled && quotaSubs.isNotEmpty() -> stringResource(R.string.dash_mix_subs, quotaSubs.size)
                    activeSub != null -> activeSub.name
                    else -> stringResource(R.string.dash_subs_none)
                }
                MxCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onOpenTab(MainTab.Subscriptions) },
                    contentPadding = 16.dp,
                ) {
                    // 标题行：左标签 + 右节点/用量摘要（0.5.32 排版重排：
                    // 摘要从卡底独占一行上提到标题行右侧，卡面横向用满；
                    // 卡内只剩名称 + 进度条，高度贴合内容、不留死区）
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            stringResource(R.string.dash_caption_subs),
                            color = colors.textTertiary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 1.sp,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            if (totalBytes > 0) {
                                stringResource(R.string.dash_sub_nodes_quota, pool, Libbox.formatBytes(used), Libbox.formatBytes(totalBytes))
                            } else {
                                stringResource(R.string.dash_sub_nodes, pool)
                            },
                            color = colors.textTertiary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        label,
                        color = colors.text,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (totalBytes > 0) {
                        val fraction = (used.toFloat() / totalBytes).coerceIn(0f, 1f)
                        val barColor = when {
                            fraction >= 0.9f -> colors.danger
                            fraction >= 0.7f -> colors.warning
                            else -> colors.primary
                        }
                        Spacer(Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(50))
                                // 轨道色统一（0.5.29）：旧 lerp(bgDeep, text)
                                // 是逐卡手调的藏青灰；改主题 surface 令牌，
                                // 在 surfaceContainer 卡面上成凹槽，与订阅页同口径。
                                .background(MiuixTheme.colorScheme.surface),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(barColor),
                            )
                        }
                    }
                }

                DockScrollBottomSpacer()
            }
        }
        val exitIp = (probe as? ProbeState.Done)?.result?.ip?.takeIf { it.isNotBlank() }
            ?: Settings.lastExitIp.takeIf { it.isNotBlank() }
        IpRiskSheet(
            show = showIpRisk,
            ip = exitIp,
            probeRunning = probe is ProbeState.Running,
            probeError = (probe as? ProbeState.Failed)?.message,
            onDismiss = { showIpRisk = false },
            onRetryProbe = { viewModel.probeNetwork() },
        )
    }
}

/**
 * 状态卡右侧的圆形玻璃电源钮（76dp）：启停唯一入口。
 * 非采样磨砂玻璃（§6.2，与状态卡/顶栏钮同质），图标色随状态：
 * 已连接=主色、过渡中=警告色、未连接=次级灰。busy 时禁用。
 */
@Composable
private fun PowerButton(
    status: Status,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalInterstellarColors.current
    val tint = when (status) {
        Status.Started -> colors.primary
        Status.Starting, Status.Stopping -> colors.warning
        Status.Stopped -> colors.textTertiary
    }
    LiquidGlassSurface(
        modifier = Modifier.size(76.dp),
        shape = CircleShape,
        onClick = if (enabled) onClick else null,
    ) {
        Icon(
            imageVector = Icons.Outlined.PowerSettingsNew,
            contentDescription = stringResource(
                if (status == Status.Started) R.string.dash_disconnect else R.string.dash_start_proxy,
            ),
            tint = tint,
            modifier = Modifier
                .align(Alignment.Center)
                .size(34.dp),
        )
    }
}

/** 遥测半幅卡：实色 MxCard（规范 §9.3），左上小标签，两卡统一尺寸。 */
@Composable
private fun InstrumentCard(
    caption: String,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    secondary: @Composable () -> Unit = {},
    content: @Composable () -> Unit,
) {
    val colors = LocalInterstellarColors.current
    MxCard(
        modifier = modifier
            .height(InstrumentCardHeight)
            .fillMaxWidth(),
        onClick = onClick,
        contentPadding = 16.dp,
    ) {
        Text(
            caption,
            color = colors.textTertiary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 1.sp,
        )
        Spacer(Modifier.height(4.dp))
        // 主要内容在剩余空间垂直居中, 次要内容贴底
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
        secondary()
    }
}

/** Both half-width instrument cards share one exact height so the row stays uniform. */
/** Smart-mode status line, shown inside the status card while smart is on. */
@Composable
private fun SmartStatusLine(
    state: com.interstellar.proxy.ui.SmartSwitchEngine.SmartState,
    running: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalInterstellarColors.current
    val context = LocalContext.current
    val delayText = state.currentDelayMs.takeIf { it > 0 }?.let { "${it}ms" }
    val body = when {
        !running -> stringResource(R.string.smart_idle_hint)
        state.alert != null -> com.interstellar.proxy.ui.LocalizedNames.smartAlertText(context, state.alert)
        else -> buildString {
            append(com.interstellar.proxy.ui.LocalizedNames.smartPhaseText(context, state.phase))
            state.currentTag?.let { append(" · " + com.interstellar.proxy.ui.LocalizedNames.groupName(context, it)) }
            delayText?.let { append(" · $it") }
        }
    }
    Row(
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(
            stringResource(R.string.group_smart),
            color = colors.primary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.width(6.dp))
        Text(
            body,
            color = if (state.alert != null) colors.warning else colors.textTertiary,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(end = 4.dp),
        )
    }
}

@Composable
private fun StatusChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = LocalInterstellarColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            // 表面色统一（0.5.29）：旧色板 bgDeep 偏藏青，与卡面
            // 表面系脱节；改主题 surfaceContainer 同一令牌。
            .background(MiuixTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text(
            label,
            color = colors.textTertiary,
            fontSize = 11.sp,
            letterSpacing = 0.5.sp,
        )
        Text(":", color = colors.textTertiary, fontSize = 11.sp)
        Text(
            value,
            color = colors.textSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

private val InstrumentCardHeight = 104.dp

/** 每秒走字的运行时长：ticker 状态收在叶子组件里,不触发整页重组。 */
@Composable
private fun TickingElapsed(connectedAt: Long, content: @Composable (String) -> Unit) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(connectedAt) {
        while (true) {
            now = System.currentTimeMillis()
            kotlinx.coroutines.delay(1000)
        }
    }
    content(formatElapsed(now - connectedAt))
}

private fun formatElapsed(ms: Long): String {
    val total = (ms.coerceAtLeast(0L) / 1000L)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

private fun nodeRowValue(
    groups: List<CoreGroup>,
    delays: Map<String, Int>,
    mainGroup: CoreGroup?,
    storedSelected: String,
): String {
    // live core selection first; when 未连接 fall back to the persisted tag
    val selected = mainGroup?.selected?.takeIf { it.isNotBlank() }
        ?: storedSelected.takeIf { it.isNotBlank() }
        ?: return "未选择"
    val leaf = resolveNow(groups, delays, selected)
    return if (leaf == ConfigBuilder.AUTO_TAG || leaf == ConfigBuilder.GROUP_TAG) "自动" else leaf
}

/** Leaf node tag currently in use (null when it stays on a group / auto itself). */
private fun currentLeafTag(
    groups: List<CoreGroup>,
    delays: Map<String, Int>,
    mainGroup: CoreGroup?,
): String? {
    val selected = mainGroup?.selected?.takeIf { it.isNotBlank() } ?: return null
    val leaf = resolveNow(groups, delays, selected)
    return leaf.takeIf { it != ConfigBuilder.AUTO_TAG && it != ConfigBuilder.GROUP_TAG }
}

/**
 * Walk selector / urltest until the leaf in use. Urltest's Now() is empty
 * until the first full test finishes — fall back to the current fastest
 * (or first) member so the home row does not sit on "自动" for seconds.
 */
private fun resolveNow(
    groups: List<CoreGroup>,
    delays: Map<String, Int>,
    tag: String,
    depth: Int = 0,
): String {
    if (depth > 5) return tag
    val group = groups.find { it.tag == tag } ?: return tag
    val next = group.selected
    if (!next.isNullOrBlank() && next != tag) {
        return resolveNow(groups, delays, next, depth + 1)
    }
    val items = groupItems(group)
    if (items.isEmpty()) return tag
    val fastest = items.minByOrNull { delayOfItem(it, delays).takeIf { d -> d > 0 } ?: Int.MAX_VALUE }
    val candidate = when {
        fastest != null && delayOfItem(fastest, delays) > 0 -> fastest.tag
        else -> items.first().tag
    }
    return if (candidate == tag) tag else resolveNow(groups, delays, candidate, depth + 1)
}

private fun groupItems(group: com.interstellar.proxy.core.CoreGroup) = group.items

private fun delayOfItem(item: com.interstellar.proxy.core.CoreGroupItem, delays: Map<String, Int>): Int =
    delays[item.tag]?.takeIf { it > 0 } ?: item.urlTestDelay

private fun delayOf(groups: List<com.interstellar.proxy.core.CoreGroup>, delays: Map<String, Int>): Int {
    val main = groups.find { it.tag == ConfigBuilder.GROUP_TAG }
        ?: groups.firstOrNull { it.type.equals("selector", ignoreCase = true) }
        ?: return 0
    val selected = main.selected ?: return 0
    val leaf = resolveNow(groups, delays, selected)
    delays[leaf]?.let { if (it > 0) return it }
    delays[selected]?.let { if (it > 0) return it }
    return 0
}
