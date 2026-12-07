package com.interstellar.proxy.ui.pages

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
import com.interstellar.proxy.ui.components.FaceMark
import com.interstellar.proxy.ui.components.OrbitHero
import com.interstellar.proxy.ui.components.miuix.MxCard
import com.interstellar.proxy.ui.components.glass.LiquidGlassIconButton
import com.interstellar.proxy.ui.components.miuix.chromeContentTopClearance
import com.interstellar.proxy.ui.components.glass.LiquidGlassStatusCard
import com.interstellar.proxy.ui.components.miuix.MxSegmented
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.interstellar.proxy.ui.localizedCountryName
import com.interstellar.proxy.ui.theme.LocalInterstellarColors
import com.interstellar.proxy.ui.theme.Motion
import io.nekohasekai.libbox.Libbox
import com.interstellar.proxy.core.CoreGroup
import com.interstellar.proxy.ui.components.dock.DockScrollBottomSpacer
import com.interstellar.proxy.ui.components.dock.LocalDockBottomInset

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
    // 智能模式状态行是否展示（与状态卡内渲染同一判定，提升到页级供一屏化预算计高）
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
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val viewportHeight = maxHeight
        // ── 首页一屏化（0.5.24，小乐拍板换思路：不再纠缠顶栏模糊，整页装进一屏）──
        // 预算模型：可用高 = 屏高 − 顶栏留白 − 底栏留白 − 8dp 安全量。
        // 固定块（不缩放，0.5.23 定的字号/触控规格不动）：状态卡骨架 ≈177
        // （内边距 32 + 标题 24 + 节点行 45 + 协议行 36 + 双胶囊 40）+ 内核行 40
        // + 仪表卡两行 208 = 425；智能状态行出现时 +24。可缩放池 = 雷达 148
        // + 段间隙 52 + 状态卡内间隙 20 = 220：先给雷达（148 等比缩，下限 84），
        // 余量给间隙（等比缩，下限 35%）；间隙连下限都凑不出（矮屏/分屏）
        // 才回退旧的可滚动布局兜底，主流屏高下恒为一屏不可滚。
        // 0.5.25：富余留白改沉顶——弹性 Spacer 放在内容列首（标题行之下、
        // 雷达之上），内容块整体下移，底部只留 dockInset + 8dp 安全量，
        // 不再像 0.5.24 那样把富余全堆在底栏上方。topClearance 仍作顶栏
        // 预留估算（状态栏 + 72dp 标题区 ≥ 流内标题行实际高，差额由列首
        // 弹性 Spacer 吸收）。
        val topClearance = chromeContentTopClearance()
        val dockInset = LocalDockBottomInset.current
        val availHeight = viewportHeight - topClearance - dockInset - 8.dp
        val fixedCore = 425.dp + if (showSmartLine) 24.dp else 0.dp
        val heroFit = (148.dp * ((availHeight - fixedCore) / 220.dp)).coerceIn(84.dp, 148.dp)
        val gapPool = availHeight - fixedCore - heroFit
        val gapScale = (gapPool / 72.dp).coerceIn(0.35f, 1f)
        val fitMode = gapPool >= 72.dp * 0.35f
        val heroSize = (if (fitMode) heroFit else 148.dp).coerceAtMost(maxWidth - 140.dp)
        val gapHero = if (fitMode) 12.dp * gapScale else 12.dp
        val gapAfterCard = if (fitMode) 12.dp * gapScale else 12.dp
        val gapAfterCore = if (fitMode) 16.dp * gapScale else 16.dp
        val gapRows = if (fitMode) 12.dp * gapScale else 12.dp
        val cardSpacerBig = if (fitMode) 12.dp * gapScale else 12.dp
        val cardSpacerSmall = if (fitMode) 8.dp * gapScale else 8.dp
        val scrollState = rememberScrollState()
        // ── 首页顶栏（0.5.25）：删 ProgressiveTopChrome 渐进模糊——首页已一屏
        // 不滚动，模糊带没有存在意义；顶栏回归普通透明让位（状态栏 inset +
        // 流内标题行），标题与动作钮直接锐利显示。其余主页/子页的模糊不动。
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) {
                // 与其余三主页 MxTopBar 同规格：kicker 在上、28sp 大标题在下
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.app_tagline).uppercase(),
                        color = colors.textTertiary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 2.5.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(R.string.app_name),
                        color = colors.text,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                LiquidGlassIconButton(
                    icon = Icons.AutoMirrored.Outlined.TrendingUp,
                    contentDescription = stringResource(R.string.dash_monitor),
                    onClick = { onOpenSubPage(SettingsSubPage.Connections) },
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .then(if (fitMode) Modifier else Modifier.verticalScroll(scrollState))
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (fitMode) {
                    // 富余沉顶（0.5.25）：弹性留白落在标题行之下、雷达之上，
                    // 内容块整体下移；底部只留 dockInset + 安全量（见列尾），
                    // 不再把富余全堆在底栏上方留出一大片空带。
                    Spacer(Modifier.weight(1f))
                }

                // ── Hero：状态驱动的主视觉，点击连接/断开
                val heroStyle = Settings.heroStyle
                HeroButton(
                    status = status,
                    enabled = !busy,
                    heroSize = heroSize,
                    style = heroStyle,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (running) viewModel.stopProxy() else onStart()
                    },
                )

                Spacer(Modifier.height(gapHero))

                // ── 首页状态大卡（规范 §9.2）：悬浮液态玻璃，上标题下说明，16dp 通栏、与下方 12dp
                LiquidGlassStatusCard(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                // 上标题：连接状态
                Text(
                    text = when (status) {
                        Status.Started -> stringResource(R.string.dash_status_connected)
                        Status.Starting -> stringResource(R.string.dash_connecting)
                        Status.Stopping -> stringResource(R.string.dash_disconnecting)
                        Status.Stopped -> stringResource(R.string.dash_status_disconnected)
                    },
                    color = when (status) {
                        Status.Started -> colors.primary
                        Status.Starting, Status.Stopping -> colors.warning
                        Status.Stopped -> colors.text
                    },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                )

                Spacer(Modifier.height(cardSpacerSmall))

                // 下说明：节点名
                val connected = status == Status.Started || status == Status.Starting
                val context = androidx.compose.ui.platform.LocalContext.current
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

                // ── 协议 · 延迟（点击测速）
                if (running && mainGroup != null) {
                    val delay = delayOf(groups, delays)
                    val delayText = when {
                        delay <= 0 -> stringResource(R.string.dash_testing)
                        delay > 65000 -> stringResource(R.string.dash_timeout)
                        else -> stringResource(R.string.dash_delay_ms, delay)
                    }
                    val protocol = currentLeafTag(groups, delays, mainGroup)?.let { protocolByTag[it] }
                    Spacer(Modifier.height(2.dp))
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
                    Spacer(Modifier.height(2.dp))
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

                Spacer(Modifier.height(cardSpacerBig))

                // ── 状态标签: 路由模式与切换模式是连着时常用快捷入口；
                // 应用分流只在设置里配置，不再在此重复。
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
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    StatusChip(label = stringResource(R.string.dash_label_route), value = routingLabel) {
                        onOpenSubPage(SettingsSubPage.Proxy)
                    }
                    Spacer(Modifier.width(10.dp))
                    StatusChip(label = stringResource(R.string.dash_label_switch), value = switchModeLabel) {
                        onOpenTab(MainTab.Nodes)
                    }
                }

                // 智能模式状态行只保留告警与进行中/失败阶段；
                // Healthy / Switched / Keep 会重复标题、延迟和「切换模式」芯片，不再展示。
                // 展示判定已提升到页级（showSmartLine，一屏化预算按它计高）。
                if (showSmartLine) {
                    SmartStatusLine(
                        state = smartState,
                        running = running,
                        onClick = { onOpenTab(MainTab.Nodes) },
                    )
                }
                } // Column inside glass card
                } // LiquidGlassStatusCard

                Spacer(Modifier.height(gapAfterCard))

                val coreOrder = listOf(
                    com.interstellar.proxy.core.CoreKind.SINGBOX,
                    com.interstellar.proxy.core.CoreKind.MIHOMO,
                    com.interstellar.proxy.core.CoreKind.XRAY,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        stringResource(R.string.dash_core_label),
                        color = colors.textTertiary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 1.sp,
                        modifier = Modifier.width(30.dp),
                    )
                    MxSegmented(
                        items = coreOrder.map { it.displayName },
                        selected = coreOrder.indexOf(coreKind).coerceAtLeast(0),
                        onSelect = { i ->
                            val picked = coreOrder[i]
                            if (!busy && status != Status.Starting) {
                                viewModel.switchCore(picked)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        controlHeight = 40.dp,
                    )
                }

                Spacer(Modifier.height(gapAfterCore))

                // ── 仪表网格：核心 / 流量曲线 / 网络探测 / 订阅
                val down = Libbox.formatBytes(speed.downlinkPerSecond)
                val up = Libbox.formatBytes(speed.uplinkPerSecond)
                val total = Libbox.formatBytes(speed.uplinkTotal + speed.downlinkTotal)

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
                    val connectionCount = when (coreKind) {
                        com.interstellar.proxy.core.CoreKind.MIHOMO -> mihomoConnectionCount
                        else -> activeConnectionCount
                    }
                    InstrumentCard(
                        caption = stringResource(R.string.dash_caption_traffic),
                        onClick = { onOpenSubPage(SettingsSubPage.Connections) },
                        modifier = Modifier.weight(1f),
                        secondary = {
                            Text(
                                stringResource(R.string.dash_traffic_summary, total, connectionCount),
                                color = colors.textTertiary,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    ) {
                        // 两行堆叠：半宽卡里横排必挤掉单位（审计 E3），纵排保 ↓/↑ 值+单位完整
                        Column {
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
                                "↑ $up/s",
                                color = colors.danger,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(gapRows))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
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
                    InstrumentCard(
                        caption = stringResource(R.string.dash_caption_subs),
                        onClick = { onOpenTab(MainTab.Subscriptions) },
                        modifier = Modifier.weight(1f),
                        secondary = {
                            if (totalBytes > 0) {
                                val fraction = (used.toFloat() / totalBytes).coerceIn(0f, 1f)
                                val barColor = when {
                                    fraction >= 0.9f -> colors.danger
                                    fraction >= 0.7f -> colors.warning
                                    else -> colors.primary
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(androidx.compose.ui.graphics.lerp(colors.bgDeep, colors.text, 0.18f)),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(fraction)
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(barColor),
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                            }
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
                        },
                    ) {
                        Text(
                            label,
                            color = colors.text,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // 一屏模式：底部只留 Dock 留白 + 安全量（与段间隙同量级），富余
                // 已由列首弹性留白沉到内容上方；回退模式：照旧用底栏滚动留白
                if (fitMode) {
                    Spacer(Modifier.height(dockInset + 8.dp))
                } else {
                    DockScrollBottomSpacer()
                }
            } // 内容列
        } // 顶栏 + 内容根列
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

@Composable
private fun InstrumentCaption(text: String) {
    val colors = LocalInterstellarColors.current
    Text(
        text,
        color = colors.textTertiary,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 1.sp,
        modifier = Modifier.padding(start = 12.dp, bottom = 6.dp),
    )
}

/** 遥测卡：实色 MxCard（规范 §9.3），左上小标签，所有卡统一尺寸。 */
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
        contentPadding = 10.dp,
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

/** All four dashboard instruments share one exact height so the grid stays uniform. */
/** Smart-mode status line, shown above the core segment while smart is on. */
@Composable
private fun SmartStatusLine(
    state: com.interstellar.proxy.ui.SmartSwitchEngine.SmartState,
    running: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalInterstellarColors.current
    val context = androidx.compose.ui.platform.LocalContext.current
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
private fun StatusChip(label: String, value: String, onClick: () -> Unit) {
    val colors = LocalInterstellarColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(colors.bgDeep)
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

/** Hero：笑脸或轨道样式，按压缩放。 */
@Composable
private fun HeroButton(
    status: Status,
    enabled: Boolean,
    heroSize: Dp,
    style: String,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = Motion.snappy(),
        label = "heroScale",
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(heroSize)
            .scale(scale)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            ),
    ) {
        if (style == "orbit") {
            OrbitHero(status = status, heroSize = heroSize)
        } else {
            FaceMark(status = status, faceSize = heroSize)
        }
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
