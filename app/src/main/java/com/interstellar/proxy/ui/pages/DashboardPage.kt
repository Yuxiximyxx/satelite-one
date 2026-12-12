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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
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
import com.interstellar.proxy.BuildConfig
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
        // ── 首页（0.7.0 按规范 §4.4 魔方首页版式重排）：左上大标题 +
        // 右上玻璃圆钮；状态大卡（胶囊标签排 + 大字节点名 + 电源钮 +
        // 水印）→ 并排数字卡 → 分组卡（流量 / 模式 / 核心与出口 / 订阅，
        // 组题蓝竖条）。启停入口仍为状态卡右侧圆形玻璃电源钮；顶栏渐进
        // 模糊走 ScrollTopChrome（0.5.32 定版不动，与其他页面共用）。
        // 布局按规范：内容边距 16、卡间隙 12、卡内边距 16，
        // 底部消费 Dock 留白。只改版式层级，功能与数据来源不变。
        ScrollTopChrome(
            topBar = {
                // 顶栏只留大标题（0.8.0 小乐定）：连接入口改到下方
                // 「连接数」数字卡整卡可点，不再与右上图表钮重复
                MxTopBar(
                    title = stringResource(R.string.app_name),
                    bigTitle = true,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            },
        ) { contentMod ->
            Column(
                modifier = contentMod
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
            ) {
                Spacer(Modifier.height(topChromeClearance(64.dp)))

                // 版式重排共用派生值（口径与重排前一致，只提前计算）：
                // 路由/切换模式文案供状态卡标签与「模式」组导航行共用；
                // 连接数供数字卡与流量摘要共用；内核序/版本供标签与
                // 「核心与出口」组共用。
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
                val connectionCount = when (coreKind) {
                    com.interstellar.proxy.core.CoreKind.MIHOMO -> mihomoConnectionCount
                    else -> activeConnectionCount
                }
                val coreOrder = listOf(
                    com.interstellar.proxy.core.CoreKind.SINGBOX,
                    com.interstellar.proxy.core.CoreKind.MIHOMO,
                    com.interstellar.proxy.core.CoreKind.XRAY,
                )
                val coreVersionLabel = when (coreKind) {
                    com.interstellar.proxy.core.CoreKind.MIHOMO -> MIHOMO_VERSION
                    com.interstellar.proxy.core.CoreKind.XRAY -> XRAY_VERSION_CARD
                    else -> CORE_VERSION
                }

                // ── 状态大卡（规范 §4.4 / §9.2 悬浮液态玻璃）：顶部胶囊
                // 标签排（版本 / 内核 / 路由模式，真数据）→ 左信息列
                // （状态行圆点 + 已连接/未连接 → 大字节点名 → 协议 · 延迟）
                // + 右电源钮（启停唯一入口），电源钮后低透明大号水印图标
                // （先画、不可点，不遮挡点击，溢出由卡面 clip 裁掉）。
                LiquidGlassStatusCard(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PowerSettingsNew,
                        contentDescription = null,
                        tint = colors.primary.copy(alpha = 0.07f),
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .offset(x = 32.dp)
                            .size(128.dp),
                    )
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            StatusTag("v${BuildConfig.VERSION_NAME}")
                            StatusTag(coreKind.displayName)
                            StatusTag(routingLabel)
                        }
                        Spacer(Modifier.height(12.dp))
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
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .then(if (picking) Modifier.graphicsLayer { alpha = pickPulse } else Modifier)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onOpenTab(MainTab.Nodes) }
                                        .padding(vertical = 4.dp),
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
                                            .padding(vertical = 6.dp),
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
                                        modifier = Modifier.padding(vertical = 6.dp),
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
                        // Healthy / Switched / Keep 会重复状态、延迟和「模式」组切换行，不再展示。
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

                // ── 并排数字卡（规范 §4.4）：左连接数（口径同原流量
                // 摘要：mihomo 走 mihomoConnectionCount、其余走活跃连接数）、
                // 右运行时长（TickingElapsed，未运行显示 —，原「核心」半幅
                // 卡的时长迁此）。大数字 + 小灰标签，等宽、间隙 12。
                // 等高对齐（0.8.1 真机反馈）：IntrinsicSize.Max 取齐
                // 两卡高度，数字/标签基线一致（左卡标签带 › 曾更高）
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                ) {
                    NumberCard(
                        label = stringResource(R.string.dash_stat_connections),
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        onClick = { onOpenSubPage(SettingsSubPage.Connections) },
                    ) {
                        Text(
                            connectionCount.toString(),
                            color = colors.text,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                        )
                    }
                    NumberCard(
                        label = stringResource(R.string.dash_stat_runtime),
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    ) {
                        if (running && connectedAt > 0L) {
                            TickingElapsed(connectedAt) { elapsed ->
                                Text(
                                    elapsed,
                                    color = colors.text,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1,
                                )
                            }
                        } else {
                            Text(
                                "—",
                                color = colors.text,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // ── 「流量」组：组题蓝竖条在卡外（规范 §4.1/§4.4），
                // 卡内不再重复「流量」小标签，只留右上总量摘要。
                DashSectionLabel(stringResource(R.string.dash_caption_traffic))
                // 流量整幅卡：右上总量摘要；读数双列——↓ 左半、↑ 右半，
                // 每列大速率下带该方向累计量小字。数据口径不变，
                // 点击进连接页不变。
                val down = Libbox.formatBytes(speed.downlinkPerSecond)
                val up = Libbox.formatBytes(speed.uplinkPerSecond)
                val total = Libbox.formatBytes(speed.uplinkTotal + speed.downlinkTotal)
                MxCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onOpenSubPage(SettingsSubPage.Connections) },
                    contentPadding = 16.dp,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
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

                // ── 「模式」组：路由模式 / 切换模式是导航入口（点进分流
                // 设置 / 节点页），按 §4.3 语义归位为设置页同款导航行
                // （标题 + 右侧当前值 + 箭头），不再做大胶囊。独立成组、
                // 放在「核心与出口」之前：组名与行义对齐，且模式是高频
                // 入口，不埋进核心组。应用分流只在设置里配置，不在此重复。
                DashSectionLabel(stringResource(R.string.settings_mode_title))
                MxCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = 0.dp,
                ) {
                    DashNavRow(
                        title = stringResource(R.string.dash_label_route),
                        value = routingLabel,
                        onClick = { onOpenSubPage(SettingsSubPage.Proxy) },
                    )
                    DashNavRow(
                        title = stringResource(R.string.dash_label_switch),
                        value = switchModeLabel,
                        onClick = { onOpenTab(MainTab.Nodes) },
                    )
                }

                Spacer(Modifier.height(12.dp))

                // ── 「核心与出口」组：原「核心 / 出口网络」并排半幅卡取消，
                // 核心版本与出口 IP 并入本组卡、不丢数据。卡内 label 小灰字
                // + value 大字行式（§4.4）：内核行下接内核三选分段条
                // （页内短标签切换，§4.3 保留 MxSegmented）；出口网络行
                // 点击行为同原出口卡（无 IP 先探测 + 开 IpRiskSheet）。
                DashSectionLabel(stringResource(R.string.dash_group_core_exit))
                MxCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = 0.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
                    ) {
                        Text(
                            stringResource(R.string.dash_core_label),
                            color = colors.textTertiary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            coreVersionLabel,
                            color = colors.text,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(10.dp))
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val knownIp = (probe as? ProbeState.Done)?.result?.ip?.takeIf { it.isNotBlank() }
                                    ?: Settings.lastExitIp.takeIf { it.isNotBlank() }
                                if (knownIp == null && probe !is ProbeState.Running) {
                                    viewModel.probeNetwork()
                                }
                                showIpRisk = true
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                stringResource(R.string.dash_caption_probe),
                                color = colors.textTertiary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                            )
                            Spacer(Modifier.height(2.dp))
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
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )

                                is ProbeState.Failed -> Text(
                                    stringResource(R.string.dash_probe_failed),
                                    color = colors.warning,
                                    fontSize = 14.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )

                                ProbeState.Idle -> Text(
                                    stringResource(R.string.dash_probe_idle),
                                    color = colors.textTertiary,
                                    fontSize = 14.sp,
                                )
                            }
                            val sp = probe
                            if (sp is ProbeState.Done) {
                                Spacer(Modifier.height(2.dp))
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
                        }
                        Spacer(Modifier.width(12.dp))
                        Text("›", color = colors.textTertiary, fontSize = 20.sp)
                    }
                }

                Spacer(Modifier.height(12.dp))

                // ── 「订阅」组：组题蓝竖条在卡外，卡内只留摘要 + 名称 + 进度条。
                DashSectionLabel(stringResource(R.string.dash_caption_subs))
                // 订阅整幅卡：右上节点/用量摘要 → 名称 → 进度条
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
                    // 右上节点/用量摘要；卡内只剩名称 + 进度条，
                    // 高度贴合内容、不留死区。
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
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

/**
 * 分组小标题竖条款：与设置页 PrefSectionLabel 同款（规范 §4.1，
 * 4×14dp 主色竖条 + 14sp Medium，上下间距与设置页一致：
 * 标题下 8dp、组间由调用方 Spacer 12dp 分隔）。
 */
@Composable
private fun DashSectionLabel(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 0.dp, bottom = 8.dp),
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(14.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MiuixTheme.colorScheme.primary),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text,
            color = MiuixTheme.colorScheme.onBackground,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 状态大卡顶部小胶囊标签（版本 / 内核 / 路由模式）：实色表面小胶囊，不可点。 */
@Composable
private fun StatusTag(text: String) {
    val colors = LocalInterstellarColors.current
    Text(
        text,
        color = colors.textSecondary,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(MiuixTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

/** 并排数字卡：实色 MxCard，大数字在上、小灰标签在下，两卡同高。 */
@Composable
private fun NumberCard(
    label: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val colors = LocalInterstellarColors.current
    MxCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = 16.dp,
        onClick = onClick,
    ) {
        content()
        Spacer(Modifier.height(4.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.height(20.dp),
        ) {
            Text(
                label,
                color = colors.textTertiary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (onClick != null) {
                Text(
                    "›",
                    color = colors.textTertiary,
                    fontSize = 16.sp,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }
        }
    }
}

/**
 * 导航行：与设置页 PrefNavRow 同款几何（标题 16sp Medium +
 * 右侧当前值 14sp 灰 + 箭头，行高 ≥56dp、横向内边距 16dp）。
 */
@Composable
private fun DashNavRow(
    title: String,
    value: String,
    onClick: () -> Unit,
) {
    val colors = LocalInterstellarColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(
            title,
            color = colors.text,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            value,
            color = colors.textTertiary,
            fontSize = 14.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.width(6.dp))
        Text("›", color = colors.textTertiary, fontSize = 20.sp)
    }
}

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
