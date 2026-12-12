package com.interstellar.proxy.ui.pages

import androidx.compose.animation.core.LinearEasing
import androidx.compose.ui.graphics.luminance
import com.interstellar.proxy.ui.components.glass.GlassDegrade
import com.interstellar.proxy.ui.components.glass.BackToTopButton
import com.interstellar.proxy.ui.components.glass.FloatingFilterChips
import com.interstellar.proxy.ui.components.glass.GlassToast
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.interstellar.proxy.R
import com.interstellar.proxy.constant.Status
import com.interstellar.proxy.core.CoreGroup
import com.interstellar.proxy.data.Settings
import com.interstellar.proxy.data.SubscriptionRepository
import com.interstellar.proxy.data.config.ConfigBuilder
import com.interstellar.proxy.data.model.ProxyNode
import com.interstellar.proxy.ui.AppViewModel
import com.interstellar.proxy.ui.ProbeState
import com.interstellar.proxy.ui.components.dock.LocalDockBottomInset
import com.interstellar.proxy.ui.components.glass.LiquidGlassIconButton
import com.interstellar.proxy.ui.components.glass.LiquidGlassSurface
import com.interstellar.proxy.ui.components.miuix.MxBottomSheet
import com.interstellar.proxy.ui.components.miuix.MxButton
import com.interstellar.proxy.ui.components.miuix.MxButtonStyle
import com.interstellar.proxy.ui.components.miuix.MxCardRadius
import com.interstellar.proxy.ui.components.miuix.MxDialog
import com.interstellar.proxy.ui.components.miuix.MxInnerRadius
import com.interstellar.proxy.ui.components.miuix.MxSegmented
import com.interstellar.proxy.ui.components.miuix.MxTopBar
import com.interstellar.proxy.ui.components.miuix.ScrollTopChrome
import com.interstellar.proxy.ui.components.miuix.topChromeClearance
import com.interstellar.proxy.ui.localizedGroupName
import com.interstellar.proxy.ui.theme.LocalInterstellarColors
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.theme.MiuixTheme

private data class NodeEntry(
    val tag: String,
    val type: String,
    val delay: Int = 0,
    val testedAt: Long = 0,
    val title: String? = null,
    /** Source subscription name in mix mode; null otherwise. */
    val source: String? = null,
    /** Full node model when the tag maps into the stored pool. */
    val node: ProxyNode? = null,
) {
    val label: String get() = title ?: tag
}

private fun isGroupItem(item: NodeEntry): Boolean {
    // mihomo reports "Selector"/"URLTest" capitalized, libbox lowercase
    val t = item.type.lowercase()
    return item.tag == ConfigBuilder.AUTO_TAG || t == "urltest" || t == "selector"
}

/** One swipeable group page: a real core group, or the virtual 智能 page. */
private data class TabPage(
    val tag: String,
    val group: CoreGroup?,
    val isSmart: Boolean,
)

/** Per-tab derived list state (items / highlight / test scope). */
private data class TabComputed(
    val nodeItems: List<NodeEntry>,
    val groupItems: List<NodeEntry>,
    val selectedTag: String,
    val testScopeTags: List<String>?,
)

private fun TabPage.isMain(mainGroup: CoreGroup?): Boolean = group?.tag == mainGroup?.tag

/**
 * The pre-0.5.30 single-tab computation, parameterized by page so every
 * pager page derives its own items/highlight/scope with identical rules.
 */
private fun computeTab(
    page: TabPage,
    groups: List<CoreGroup>,
    mainGroup: CoreGroup?,
    storedNodes: List<ProxyNode>,
    delays: Map<String, Int>,
    sourceByTag: Map<String, String>,
    nodeByTag: Map<String, ProxyNode>,
    liveSelectedByTag: Map<String, String>,
    storedSelected: String?,
    smartCurrentTag: String?,
): TabComputed {
    val currentTab = page.group
    val isMainTab = page.isMain(mainGroup)
    val isSmartTab = page.isSmart
    val liveItems = currentTab?.items ?: emptyList()
    val allItems = if (liveItems.isNotEmpty()) {
        liveItems.map { item ->
            NodeEntry(
                tag = item.tag,
                type = item.type,
                delay = delays[item.tag] ?: item.urlTestDelay,
                testedAt = item.urlTestTime,
                source = sourceByTag[item.tag],
                node = nodeByTag[item.tag],
            )
        }
    } else {
        val tags = ConfigBuilder.tagsFor(storedNodes)
        storedNodes.zip(tags).map { (node, tag) ->
            NodeEntry(
                tag,
                node.type.wire,
                delays[tag] ?: 0,
                source = sourceByTag[tag],
                node = node,
            )
        }
    }
    val nodeItems = allItems.filterNot(::isGroupItem)
    // group references ride at the list head — only on GROUP tabs, where
    // they pick a nested sub-group inside the group (raw configs nest
    // selectors). The MAIN tab's group cards are gone: pointing main at
    // a urltest group is exactly what the ⚡ tab capsules already do
    // (with real selected state), so the cards read as dead weight.
    // The auto group reference is always skipped: the 自动 tab IS its switch.
    val groupItems = if (isMainTab) {
        emptyList()
    } else {
        allItems.filter(::isGroupItem).filterNot { it.tag == ConfigBuilder.AUTO_TAG }
    }
    // a group-tab test/ping covers only that group's nodes — its member
    // tags that map into the stored pool (raw-config member names that
    // don't map degrade to a whole-pool run)
    val testScopeTags = if (isMainTab) {
        null
    } else {
        currentTab?.items?.map { it.tag }
            ?.filter { nodeByTag.containsKey(it) }
            ?.takeIf { it.isNotEmpty() }
    }
    // smart mode is only ever visible in the STORED selection (the live
    // group always names a concrete node) — it wins the highlight race;
    // on the smart tab highlight the node the engine currently rides.
    // Selection precedence: LIVE core state first (fresh truth), then the
    // stored pick (instant feedback while the stopped core just baked it
    // into the config), then the config's baked default. Static-first
    // would shadow every runtime switch with a stale baked default.
    val runtimeSelected: String? =
        (liveSelectedByTag[currentTab?.tag] ?: currentTab?.selected)?.takeIf { it.isNotBlank() }
    val mainRuntimeSelected: String? = when {
        mainGroup == null -> null
        else -> liveSelectedByTag[mainGroup.tag]
            ?: storedSelected?.takeIf { it.isNotBlank() && it != ConfigBuilder.SMART_TAG }
            ?: mainGroup.selected
    }?.takeIf { it.isNotBlank() }
    val selectedTag = when {
        isSmartTab -> smartCurrentTag ?: ""
        !isMainTab -> {
            // main riding a concrete node that lives in THIS group (a
            // manual pick made from the tab) wins the highlight;
            // otherwise the group's own selection (auto pick / pinned node)
            val mainSel = mainRuntimeSelected
            if (mainSel != null && groups.none { it.tag == mainSel } &&
                currentTab?.items?.any { it.tag == mainSel } == true
            ) {
                mainSel
            } else {
                runtimeSelected ?: ""
            }
        }
        storedSelected == ConfigBuilder.SMART_TAG -> ConfigBuilder.SMART_TAG
        else -> {
            val sel = mainRuntimeSelected
            // 选中项本身是个分组(auto / 机场 ♻️)时,高亮穿透到该分组
            // 当前指向的节点 —— 点自动后主列表能看到实际出口
            val through = if (sel != null && groups.any { it.tag == sel }) {
                liveSelectedByTag[sel] ?: groups.find { it.tag == sel }?.selected
            } else {
                sel
            }
            through
                ?: storedSelected.takeIf { !it.isNullOrBlank() }
                ?: ConfigBuilder.AUTO_TAG
        }
    }
    return TabComputed(
        nodeItems = nodeItems,
        groupItems = groupItems,
        selectedTag = selectedTag,
        testScopeTags = testScopeTags,
    )
}

/** Search / bad-only filter + sort, identical rules on every page. */
private fun filterSortNodes(
    nodeItems: List<NodeEntry>,
    query: String,
    onlyBad: Boolean,
    delays: Map<String, Int>,
    sortMode: Int,
): List<NodeEntry> {
    val q = query.trim()
    val filtered = nodeItems.filter { item ->
        val d = delays[item.tag]?.takeIf { it > 0 } ?: item.delay
        val isBad = d <= 0 || d >= 65000
        if (onlyBad && !isBad) return@filter false
        if (q.isEmpty()) return@filter true
        val hay = buildString {
            append(item.label)
            append(' ')
            append(item.tag)
            append(' ')
            append(item.type)
            item.source?.let { append(' '); append(it) }
            item.node?.type?.wire?.let { append(' '); append(it) }
        }
        hay.contains(q, ignoreCase = true)
    }
    return when (sortMode) {
        1 -> filtered.sortedBy { it.tag.lowercase() }
        else -> filtered.sortedBy { item ->
            val d = delays[item.tag]?.takeIf { it > 0 } ?: item.delay
            if (d > 0) d else Int.MAX_VALUE
        }
    }
}

/** Small spinning arc used by the 测速 glass button and the Ping chip. */
@Composable
private fun SpinnerArc(color: Color, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "spinArc")
    val sweep by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            tween(900, easing = LinearEasing),
        ),
        label = "spinArcA",
    )
    Canvas(modifier = modifier.size(14.dp)) {
        drawArc(
            color = color,
            startAngle = sweep,
            sweepAngle = 270f,
            useCenter = false,
            style = Stroke(2.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}

/**
 * 当前出口叶子 tag：主选择器选中项穿透分组（live 选中优先，urltest
 * 未出结果时退最快成员，与首页 nodeRowValue/resolveNow 同口径）。
 * 智能模式以引擎当前 tag 为准。解析不到返回 null。
 */
private fun resolveExitTag(
    groups: List<CoreGroup>,
    liveSelectedByTag: Map<String, String>,
    delays: Map<String, Int>,
    mainGroup: CoreGroup?,
    storedSelected: String?,
    smartCurrentTag: String?,
): String? {
    var tag = when {
        storedSelected == ConfigBuilder.SMART_TAG ->
            smartCurrentTag?.takeIf { it.isNotBlank() }
                ?: mainGroup?.let { liveSelectedByTag[it.tag] }
        else ->
            mainGroup?.let { liveSelectedByTag[it.tag] }
                ?: storedSelected?.takeIf { it.isNotBlank() }
                ?: mainGroup?.selected
    }?.takeIf { it.isNotBlank() } ?: return null
    repeat(6) {
        val group = groups.find { it.tag == tag } ?: return tag
        val next = (liveSelectedByTag[tag] ?: group.selected)
            ?.takeIf { it.isNotBlank() && it != tag }
        if (next != null) {
            tag = next
        } else {
            // urltest 首测未完 Now 为空：退当前最快成员（无延迟退首个）
            val items = group.items
            if (items.isEmpty()) return tag
            val fastest = items.minByOrNull { item ->
                (delays[item.tag]?.takeIf { it > 0 } ?: item.urlTestDelay)
                    .takeIf { it > 0 } ?: Int.MAX_VALUE
            }
            val candidate = when {
                fastest != null &&
                    (delays[fastest.tag]?.takeIf { it > 0 } ?: fastest.urlTestDelay) > 0 ->
                    fastest.tag
                else -> items.first().tag
            }
            if (candidate == tag) return tag
            tag = candidate
        }
    }
    return tag
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NodesPage(viewModel: AppViewModel) {
    val colors = LocalInterstellarColors.current
    val liveGroups by viewModel.groups.collectAsState()
    val staticGroups by viewModel.staticGroups.collectAsState()
    // 分组结构永远来自磁盘上的 active.json(内核无关,切订阅立即生效、
    // 内核死掉/重启中也不会失真);内核轮询只覆盖运行时状态:
    // delays 流 + 下面这张 tag→当前选中 的表
    val groups = staticGroups
    val liveSelectedByTag = remember(liveGroups) {
        liveGroups.mapNotNull { g -> g.selected?.takeIf { it.isNotBlank() }?.let { g.tag to it } }.toMap()
    }
    val delays by viewModel.delays.collectAsState()
    val testing by viewModel.testing.collectAsState()
    val testProgress by viewModel.testProgress.collectAsState()
    val status by viewModel.status.collectAsState()
    val probe by viewModel.probe.collectAsState()
    val subscriptions by viewModel.subscriptions.collectAsState()
    val activeId by viewModel.activeSubscriptionId.collectAsState()
    val mixEnabled by viewModel.mixEnabled.collectAsState()
    val mixIds by viewModel.mixSubscriptionIds.collectAsState()
    val storedSelected by viewModel.selectedOutboundTag.collectAsState()
    val gridView by viewModel.nodesGridView.collectAsState()
    val smartState by viewModel.smartState.collectAsState()
    var sortMode by rememberSaveable { mutableStateOf(0) } // 0 延迟 1 名称
    var nodeQuery by rememberSaveable { mutableStateOf("") }
    var onlyBadNodes by rememberSaveable { mutableStateOf(false) }
    var showTools by remember { mutableStateOf(false) }
    var showSubPanel by remember { mutableStateOf(false) }
    var detailItem by remember { mutableStateOf<NodeEntry?>(null) }
    var detailPage by remember { mutableStateOf<TabPage?>(null) }
    // group tabs: live groups from the core (mihomo raw configs carry their
    // own proxy-groups; rewritten configs carry ours). null = main tab.
    var activeTab by rememberSaveable { mutableStateOf<String?>(null) }

    // 虚拟 自动/智能 分组只在程序自己生成的配置结构上有意义:机场原始
    // 配置自带自动选择分组,再插一个只会重复,且其选择目标 (auto/smart)
    // 在原始配置里不存在,点了必然无效。判定:存在我们生成的 auto 组。
    val autoGroup = groups.find { it.tag == ConfigBuilder.AUTO_TAG }
    val virtualTabs = autoGroup != null

    val mainGroup = groups.find { it.tag == ConfigBuilder.GROUP_TAG }
        // raw configs may not name any group "proxy" — fall back to the first
        // selector so the page and dashboard still have a main tab
        ?: groups.firstOrNull { it.type.equals("selector", ignoreCase = true) }
        ?: groups.firstOrNull()

    // the pool the generated config runs on: active sub, or the mix union
    val storedNodes = remember(subscriptions, activeId, mixEnabled, mixIds) {
        SubscriptionRepository.poolOf(subscriptions, activeId, mixEnabled, mixIds)
    }
    // mix source labels: tags follow pool order, so segment by subscription
    val sourceByTag = remember(subscriptions, storedNodes, mixEnabled, mixIds) {
        if (!mixEnabled) {
            emptyMap()
        } else {
            val names = buildList {
                subscriptions.filter { it.id in mixIds }.forEach { sub ->
                    repeat(sub.nodes.size) { add(sub.name) }
                }
            }
            ConfigBuilder.tagsFor(storedNodes).zip(names).toMap()
        }
    }
    // tag → full node model, so cards and the detail sheet can show protocol info
    val nodeByTag = remember(storedNodes) {
        ConfigBuilder.tagsFor(storedNodes).zip(storedNodes).toMap()
    }

    // ── 节点级测速反馈:运行中卡片转圈,结果到达即显示毫秒 ──
    val pingRunning by viewModel.pinging.collectAsState()
    var prevRunning by remember { mutableStateOf(false) }
    // nodes still waiting for THIS run's result — they spin; the pre-run
    // delay snapshot tells "new value" (arrived) from "stale value" (pending)
    var pendingTags by remember { mutableStateOf<Set<String>>(emptySet()) }
    var preRunDelays by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    val testRunning = testing || pingRunning
    LaunchedEffect(testRunning) {
        // run over — any never-arrived node drops back to its badge
        if (!testRunning && prevRunning) pendingTags = emptySet()
        prevRunning = testRunning
    }
    // results stream in one by one (ping / per-node probes) — a node whose
    // value moved off the pre-run snapshot is done; take it out of the
    // spinner set
    LaunchedEffect(delays) {
        if (pendingTags.isEmpty()) return@LaunchedEffect
        val arrived = pendingTags.filterTo(mutableSetOf()) { tag ->
            (delays[tag] ?: 0) != (preRunDelays[tag] ?: 0)
        }
        if (arrived.isNotEmpty()) pendingTags -= arrived
    }

    // ── 分组 tab: 虚拟 自动/智能 置前(仅程序生成配置),后跟真实分组 ──
    val tabs = buildList {
        if (virtualTabs) {
            add(GroupTab(ConfigBuilder.AUTO_TAG, auto = true))
            add(GroupTab(ConfigBuilder.SMART_TAG, auto = false))
        }
        groups.filterNot { virtualTabs && it.tag == ConfigBuilder.AUTO_TAG }.forEach {
            add(GroupTab(it.tag, auto = it.type.equals("urltest", ignoreCase = true)))
        }
    }
    val pages = remember(tabs, groups, mainGroup) {
        if (tabs.isEmpty()) {
            // no groups at all — a single page over the stored pool,
            // mirroring the old currentTab == null fallback
            listOf(TabPage(tag = mainGroup?.tag.orEmpty(), group = mainGroup, isSmart = false))
        } else {
            tabs.map { tab ->
                TabPage(
                    tag = tab.tag,
                    group = if (tab.tag == ConfigBuilder.SMART_TAG) {
                        mainGroup
                    } else {
                        groups.find { it.tag == tab.tag }
                    },
                    isSmart = tab.tag == ConfigBuilder.SMART_TAG,
                )
            }
        }
    }
    val autoByTag = remember(tabs) { tabs.associate { it.tag to it.auto } }
    val computedByTag = remember(
        pages, groups, mainGroup, storedNodes, delays, sourceByTag, nodeByTag,
        liveSelectedByTag, storedSelected, smartState,
    ) {
        pages.associate { page ->
            page.tag to computeTab(
                page = page,
                groups = groups,
                mainGroup = mainGroup,
                storedNodes = storedNodes,
                delays = delays,
                sourceByTag = sourceByTag,
                nodeByTag = nodeByTag,
                liveSelectedByTag = liveSelectedByTag,
                storedSelected = storedSelected,
                smartCurrentTag = smartState.currentTag,
            )
        }
    }

    // ── 当前出口（迷你条数据）：叶子 tag → 条目/所在页/IP/延迟 ──
    val exitTag = remember(
        groups, liveSelectedByTag, delays, mainGroup, storedSelected, smartState,
    ) {
        resolveExitTag(
            groups, liveSelectedByTag, delays, mainGroup,
            storedSelected, smartState.currentTag,
        )
    }
    val exitEntryPage = remember(exitTag, computedByTag, pages, nodeByTag, sourceByTag, delays) {
        val tag = exitTag ?: return@remember null
        for (page in pages) {
            val computed = computedByTag[page.tag] ?: continue
            val entry = (computed.nodeItems + computed.groupItems)
                .firstOrNull { it.tag == tag }
            if (entry != null) return@remember entry to page
        }
        // 不在任一页条目里但在节点池中：现场拼条目，详情照常可开
        val node = nodeByTag[tag] ?: return@remember null
        val page = pages.firstOrNull { it.isMain(mainGroup) } ?: pages.firstOrNull()
            ?: return@remember null
        NodeEntry(
            tag = tag,
            type = node.type.wire,
            delay = delays[tag] ?: 0,
            source = sourceByTag[tag],
            node = node,
        ) to page
    }
    val exitDelay = exitTag?.let { delays[it] ?: exitEntryPage?.first?.delay } ?: 0
    val exitIp = (probe as? ProbeState.Done)?.result?.ip?.takeIf { it.isNotBlank() }
        ?: Settings.lastExitIp.takeIf { it.isNotBlank() }

    // 顶栏模糊外部驱动：分页+LazyGrid 的嵌套滚动累计到不了
    // ScrollTopChrome（0.7.0 真机实证带子不显），由当前页列表
    // 状态直供累计滚动 px（首项偏移，滚过首项即满强度）。
    val nodesScrollPx = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    ScrollTopChrome(
        topBar = {
            // 订阅名改走底部订阅胶囊行，顶栏只留居中标题
            MxTopBar(
                title = stringResource(R.string.nodes_title),
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        },
        externalScrollPx = { nodesScrollPx.floatValue },
    ) { contentMod ->
    Column(
        modifier = contentMod,
    ) {
        // 不再 Spacer 占位把分页视口顶到标题下：分页全高铺到
        // 顶栏之下，列表靠 contentPadding 顶部让位，滚动时内容
        // 真正穿过 §6.6 渐进模糊带（0.7.0 模糊没了的根因）。

        val initialPageIndex = pages.indexOfFirst { it.tag == (activeTab ?: mainGroup?.tag) }
            .let { if (it < 0) 0 else it }
        val initialComputed = computedByTag[pages[initialPageIndex].tag]

        if (initialComputed == null || initialComputed.nodeItems.isEmpty()) {
            Box(
                modifier = Modifier.padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = topChromeClearance(),
                ),
            ) {
                EmptyHint(
                    text = if (mixEnabled) {
                        stringResource(R.string.nodes_empty_mix)
                    } else if (storedNodes.isEmpty()) {
                        stringResource(R.string.nodes_empty_no_subscription)
                    } else {
                        stringResource(R.string.nodes_empty_no_nodes)
                    },
                )
            }
            return@Column
        }

        // 分流规则总开关已收拢到设置「分流」区块，本页只负责选节点。

        // tab 集变化(切订阅/切配置)时整块重建:分页状态、每页列表
        // 状态都按新 tab 集重新起,避免页数变化后索引错位。
        key(pages.joinToString("|") { it.tag }) {
            val scope = rememberCoroutineScope()
            val pagerState = rememberPagerState(initialPage = initialPageIndex) { pages.size }
            val listStates = remember { pages.associate { it.tag to LazyListState() } }
            val gridStates = remember { pages.associate { it.tag to LazyGridState() } }
            val currentPage = pages.getOrNull(pagerState.currentPage) ?: pages.first()
            val currentComputed = computedByTag[currentPage.tag] ?: initialComputed

            // 落位语义与旧胶囊点选一致:智能页 engages 引擎;落到
            // urltest 分组页且主选择器带着它 = 切过去。首次落位
            // (含恢复保存的 tab)只镜像 activeTab、不触发动作。
            LaunchedEffect(pagerState) {
                var firstSettle = true
                snapshotFlow { pagerState.settledPage }.collect { idx ->
                    val page = pages.getOrNull(idx) ?: return@collect
                    activeTab = if (page.tag == mainGroup?.tag) null else page.tag
                    if (firstSettle) {
                        firstSettle = false
                        return@collect
                    }
                    if (page.isSmart) {
                        viewModel.selectSmartMode()
                    } else {
                        val g = page.group
                        val main = mainGroup
                        if (g != null && main != null &&
                            g.type.equals("urltest", ignoreCase = true) &&
                            main.items.any { it.tag == g.tag } &&
                            main.selected != g.tag
                        ) {
                            viewModel.selectNode(main.tag, g.tag)
                        }
                    }
                }
            }

            val openGroupPage: (String) -> Unit = { tag ->
                val idx = pages.indexOfFirst { it.tag == tag }
                if (idx >= 0) {
                    scope.launch { pagerState.animateScrollToPage(idx) }
                }
            }

            // 点节点:普通节点打开只读详情;分组/智能仍直接选用。
            // 长按普通节点也可快速选用。逻辑与旧单 tab 版一致,
            // 只是 currentTab 换成条目所在页。
            val selectNodeEntry: (NodeEntry, TabPage) -> Unit = { item, page ->
                val tabSelectable =
                    page.group?.type?.equals("selector", ignoreCase = true) == true
                when {
                    item.tag == ConfigBuilder.SMART_TAG -> viewModel.selectSmartMode()
                    isGroupItem(item) -> if (page.isMain(mainGroup) || tabSelectable) {
                        viewModel.selectNode(page.group?.tag ?: ConfigBuilder.GROUP_TAG, item.tag)
                    } else if (groups.any { it.tag == item.tag }) {
                        openGroupPage(item.tag)
                    } else {
                        Unit
                    }
                    !page.isMain(mainGroup) -> {
                        val tab = page.group
                        if (tab != null && tabSelectable &&
                            mainGroup?.items?.any { it.tag == item.tag } != true
                        ) {
                            viewModel.selectNodeViaGroup(tab.tag, item.tag)
                        } else {
                            viewModel.selectNode(mainGroup?.tag ?: ConfigBuilder.GROUP_TAG, item.tag)
                        }
                    }
                    else -> viewModel.selectNode(page.group?.tag ?: ConfigBuilder.GROUP_TAG, item.tag)
                }
            }
            val onNodeTap: (NodeEntry, TabPage) -> Unit = { item, page ->
                if (item.tag == ConfigBuilder.SMART_TAG || isGroupItem(item)) {
                    selectNodeEntry(item, page)
                } else {
                    detailItem = item
                    detailPage = page
                }
            }
            val onNodeLongPress: (NodeEntry, TabPage) -> Unit = { item, page ->
                if (!isGroupItem(item) && item.tag != ConfigBuilder.SMART_TAG) {
                    selectNodeEntry(item, page)
                }
            }

            // ── 底部悬浮层叠（§6.10 头部不吸顶，常驻走底部）──
            // LocalDockBottomInset = 导航 inset + 112（栏高68+距底16
            // +呼吸28），底栏顶边在 inset-28 处；最低浮层视觉底边
            // 停在 inset-16 = 栏顶上方 12dp（与旧回顶钮同口径）。
            // 自下而上两行（0.8.1 B 方案，三行占小半屏）：底栏 →12→
            // 出口迷你条(40，左侧并入订阅切换) →12→ 分组胶囊行
            // (视觉36，组件含上下各6内边距共48) →12→ 回顶钮。
            // 未连接无迷你条 / 单分组无胶囊行时层叠收拢；
            // 详情 sheet / 工具弹窗在场只隐藏迷你条与胶囊行，
            // 位置与列表让位不变，避免关弹窗时列表跳动。
            val dockInset = LocalDockBottomInset.current
            val showMiniBar = status == Status.Started
            val showChips = pages.size > 1
            val floatBase = (dockInset - 16.dp).coerceAtLeast(0.dp)
            val miniBarBottom = floatBase
            val chipsBottom = floatBase +
                if (showMiniBar) (40 + 12 - 6).dp else (-6).dp
            val backTopBottom = floatBase + when {
                showChips -> ((if (showMiniBar) 40 + 12 else 0) + 36 + 12).dp
                showMiniBar -> (40 + 12).dp
                else -> 0.dp
            }
            // 列表底部让位 = 最高常驻浮层视觉顶 + 12 呼吸
            val listBottomPadding = dockInset +
                (if (showMiniBar) 36.dp else 0.dp) +
                (if (showChips) 48.dp else 0.dp) -
                // 无迷你条时胶囊行视觉底边低 16dp，让位同步扣回
                (if (!showMiniBar && showChips) 16.dp else 0.dp)
            // 顶栏模糊外部驱动：当前页列表滚动量直供 ScrollTopChrome
            LaunchedEffect(pagerState.currentPage, gridView) {
                snapshotFlow {
                    val page = pages.getOrNull(pagerState.currentPage)
                    if (page == null) {
                        0f
                    } else if (gridView) {
                        val st = gridStates[page.tag]
                        if (st == null || st.firstVisibleItemIndex == 0) {
                            (st?.firstVisibleItemScrollOffset ?: 0).toFloat()
                        } else {
                            1000f
                        }
                    } else {
                        val st = listStates[page.tag]
                        if (st == null || st.firstVisibleItemIndex == 0) {
                            (st?.firstVisibleItemScrollOffset ?: 0).toFloat()
                        } else {
                            1000f
                        }
                    }
                }.collect { nodesScrollPx.floatValue = it }
            }
            // 键盘弹起时悬浮层一律隐藏（§6.10 弹窗同理）：内容区带
            // ime inset 收缩，胶囊/迷你条若不隐藏会被顶到键盘上方
            val imeVisible = androidx.compose.foundation.layout.WindowInsets.ime
                .getBottom(androidx.compose.ui.platform.LocalDensity.current) > 0
            val floatingHidden = detailItem != null || showTools || showSubPanel || imeVisible

            // 状态不设横幅:当前自动/智能/组选择一律用高亮表达 ——
            // 选中胶囊、当前节点卡片、组引用卡片、出口迷你条。

            // ── 分组分页:左右横滑切组,竖滚是当前组列表 ──
            // 搜索行是每页列表首个 item，随内容滚动（不吸顶）；
            // 节点段包大圆角表面容器（切片拼接，见 NodeContainerSlice）。
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier.fillMaxSize(),
            ) { pageIdx ->
                val page = pages[pageIdx]
                val computed = computedByTag[page.tag]
                val displayed = remember(computed, nodeQuery, onlyBadNodes, delays, sortMode) {
                    if (computed == null) {
                        emptyList()
                    } else {
                        val sorted = filterSortNodes(
                            computed.nodeItems, nodeQuery, onlyBadNodes, delays, sortMode,
                        )
                        // 组引用卡片置顶,后跟按序节点;搜索时隐藏组引用以免干扰
                        if (nodeQuery.isBlank() && !onlyBadNodes) {
                            computed.groupItems + sorted
                        } else {
                            sorted
                        }
                    }
                }
                val selectedTag = computed?.selectedTag.orEmpty()
                val emptyText = if (computed == null || computed.nodeItems.isEmpty()) {
                    stringResource(R.string.nodes_empty_no_nodes)
                } else {
                    stringResource(R.string.nodes_search_empty)
                }
                // 搜索行动作按本页作用域（可见页即当前页，与旧吸顶行一致）
                val searchRow: @Composable (Dp) -> Unit = { horizontalPadding ->
                    NodeSearchRow(
                        horizontalPadding = horizontalPadding,
                        query = nodeQuery,
                        onQueryChange = { nodeQuery = it },
                        testActive = testing || testProgress != null,
                        gridView = gridView,
                        toolsActive = onlyBadNodes || sortMode != 0,
                        onTest = {
                            if (!testRunning) {
                                preRunDelays = delays
                                pendingTags = (computed?.nodeItems ?: emptyList())
                                    .map { it.tag }.toSet()
                            }
                            // group page → its own group; main page → whole pool
                            viewModel.urlTest(
                                if (page.isMain(mainGroup)) null else page.group?.tag,
                                computed?.testScopeTags,
                            )
                        },
                        onOpenTools = { showTools = true },
                        onToggleView = { viewModel.setNodesGridView(!gridView) },
                    )
                }
                if (gridView) {
                    BoxWithConstraints(
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        // adaptive by width, capped at 3 columns per row
                        // （按旧内容宽 = 屏宽-32 计算，列数口径不变）
                        val columns = (((maxWidth - 32.dp) / 148.dp).toInt() + 1)
                            .coerceIn(1, 3)
                        LazyVerticalGrid(
                            state = gridStates.getValue(page.tag),
                            columns = GridCells.Fixed(columns),
                            verticalArrangement = Arrangement.spacedBy(0.dp),
                            horizontalArrangement = Arrangement.spacedBy(0.dp),
                            // 左右 22 = 容器边距16 + 切片外扩6（见 NodeGridContainerSlice）
                            contentPadding = PaddingValues(
                                start = 22.dp,
                                end = 22.dp,
                                top = topChromeClearance(),
                                bottom = listBottomPadding,
                            ),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            item(
                                span = { GridItemSpan(maxLineSpan) },
                                key = "\u0000nodes-search",
                            ) {
                                Box(Modifier.expandHorizontal(6.dp, 6.dp)) {
                                    searchRow(0.dp)
                                }
                            }
                            if (displayed.isEmpty()) {
                                item(
                                    span = { GridItemSpan(maxLineSpan) },
                                    key = "\u0000nodes-empty",
                                ) {
                                    Box(Modifier.expandHorizontal(6.dp, 6.dp)) {
                                        NodeContainerSlice(
                                            first = true,
                                            last = true,
                                            horizontalMargin = 0.dp,
                                        ) {
                                            Text(
                                                emptyText,
                                                color = colors.textTertiary,
                                                fontSize = 13.sp,
                                                modifier = Modifier.padding(vertical = 12.dp),
                                            )
                                        }
                                    }
                                }
                            } else {
                                val lastRowStart =
                                    ((displayed.size - 1) / columns) * columns
                                itemsIndexed(
                                    displayed,
                                    key = { _, item -> item.tag },
                                ) { index, item ->
                                    NodeGridContainerSlice(
                                        firstRow = index < columns,
                                        lastRow = index >= lastRowStart,
                                        column = index % columns,
                                        columns = columns,
                                    ) {
                                        Box(
                                            modifier = Modifier.alpha(
                                                if (item.tag == ConfigBuilder.SMART_TAG &&
                                                    selectedTag != ConfigBuilder.SMART_TAG
                                                ) {
                                                    0.6f
                                                } else {
                                                    1f
                                                },
                                            ),
                                        ) {
                                            NodeGridCell(
                                                item = item,
                                                delay = delays[item.tag] ?: item.delay,
                                                selected = item.tag == selectedTag,
                                                pending = item.tag in pendingTags,
                                                onClick = { onNodeTap(item, page) },
                                                onLongPress = { onNodeLongPress(item, page) },
                                            )
                                        }
                                    }
                                }
                                // 末行不满时补空切片，容器底边整行收口
                                val fillers =
                                    (columns - displayed.size % columns) % columns
                                items(fillers, key = { "\u0000nodes-filler-$it" }) { f ->
                                    NodeGridContainerSlice(
                                        firstRow = lastRowStart == 0,
                                        lastRow = true,
                                        column = (displayed.size + f) % columns,
                                        columns = columns,
                                    ) {
                                        Spacer(Modifier.height(88.dp))
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        state = listStates.getValue(page.tag),
                        verticalArrangement = Arrangement.spacedBy(0.dp),
                        contentPadding = PaddingValues(
                            top = topChromeClearance(),
                            bottom = listBottomPadding,
                        ),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        item(key = "\u0000nodes-search") {
                            searchRow(16.dp)
                        }
                        if (displayed.isEmpty()) {
                            item(key = "\u0000nodes-empty") {
                                NodeContainerSlice(first = true, last = true) {
                                    Text(
                                        emptyText,
                                        color = colors.textTertiary,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(vertical = 12.dp),
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(
                                displayed,
                                key = { _, item -> item.tag },
                            ) { index, item ->
                                NodeContainerSlice(
                                    first = index == 0,
                                    last = index == displayed.lastIndex,
                                ) {
                                    Box(
                                        modifier = Modifier.alpha(
                                            if (item.tag == ConfigBuilder.SMART_TAG &&
                                                selectedTag != ConfigBuilder.SMART_TAG
                                            ) {
                                                0.6f
                                            } else {
                                                1f
                                            },
                                        ),
                                    ) {
                                        NodeRow(
                                            item = item,
                                            delay = delays[item.tag] ?: item.delay,
                                            selected = item.tag == selectedTag,
                                            pending = item.tag in pendingTags,
                                            onClick = { onNodeTap(item, page) },
                                            onLongPress = { onNodeLongPress(item, page) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ── 当前出口迷你条（§6.1 第 7 项）：底栏上方 12dp ──
            if (showMiniBar && !floatingHidden) {
                ExitMiniBar(
                    subLabel = if (mixEnabled) {
                        "Mix · ${subscriptions.count { it.id in mixIds }}/${subscriptions.size}"
                    } else {
                        subscriptions.firstOrNull { it.id == activeId }?.name
                    },
                    // 单订阅不显示箭头、不可点（无可切换项）
                    onSubClick = if (subscriptions.size > 1) {
                        { showSubPanel = true }
                    } else {
                        null
                    },
                    name = exitEntryPage?.first?.let { entry ->
                        if (isGroupItem(entry)) localizedGroupName(entry.label) else entry.label
                    } ?: exitTag?.let { localizedGroupName(it) }
                        ?: stringResource(R.string.nodes_exit_unknown),
                    ip = exitIp,
                    delay = exitDelay,
                    tested = (exitEntryPage?.first?.testedAt ?: 0) > 0,
                    onClick = exitEntryPage?.let { (entry, entryPage) ->
                        {
                            detailItem = entry
                            detailPage = entryPage
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp)
                        .padding(bottom = miniBarBottom),
                )
            }

            // ── 分组胶囊行（§6.10）：迷你条上方 12dp 悬浮常驻，
            // 选中跟随当前页、点选滑页、自动横滚由组件内部处理 ──
            if (showChips && !floatingHidden) {
                FloatingFilterChips(
                    labels = pages.map { page ->
                        localizedGroupName(page.tag) +
                            if (autoByTag[page.tag] == true) " ⚡" else ""
                    },
                    selectedIndex = pagerState.currentPage,
                    onSelect = { idx ->
                        scope.launch { pagerState.animateScrollToPage(idx) }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = chipsBottom),
                )
            }

            // 回到顶部（§6.1 第 10 项）：当前组列表滚深后右下浮现，
            // 停在胶囊行上方 12dp（无胶囊/迷你条时逐层收拢）。
            // 首项是搜索行，阈值 +1 保持原节点数口径。
            val backTopVisible = if (gridView) {
                (gridStates[currentPage.tag]?.firstVisibleItemIndex ?: 0) > 25
            } else {
                (listStates[currentPage.tag]?.firstVisibleItemIndex ?: 0) > 13
            }
            BackToTopButton(
                visible = backTopVisible && !floatingHidden,
                onClick = {
                    scope.launch {
                        if (gridView) {
                            val st = gridStates[currentPage.tag]
                            if (GlassDegrade.reduceMotion) st?.scrollToItem(0)
                            else st?.animateScrollToItem(0)
                        } else {
                            val st = listStates[currentPage.tag]
                            if (GlassDegrade.reduceMotion) st?.scrollToItem(0)
                            else st?.animateScrollToItem(0)
                        }
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp)
                    .padding(bottom = backTopBottom),
            )
            } // pager Box

            // ── 工具收纳弹窗：仅超时/未测 + 排序 + Ping ──
            // （原可折叠头部工具行整行收进搜索行 Tune 钮，§6.10）
            MxDialog(
                show = showTools,
                onDismissRequest = { showTools = false },
                title = stringResource(R.string.nodes_tools_title),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    val badSelected = onlyBadNodes
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(MxInnerRadius))
                            .background(
                                if (badSelected) {
                                    colors.primaryMuted
                                } else {
                                    MiuixTheme.colorScheme.surfaceContainer
                                },
                            )
                            .clickable { onlyBadNodes = !onlyBadNodes }
                            .padding(horizontal = 14.dp),
                    ) {
                        Text(
                            stringResource(R.string.nodes_filter_bad_only),
                            color = if (badSelected) colors.primary else colors.textSecondary,
                            fontSize = 14.sp,
                            fontWeight = if (badSelected) {
                                FontWeight.SemiBold
                            } else {
                                FontWeight.Normal
                            },
                            maxLines = 1,
                        )
                        Spacer(Modifier.weight(1f))
                        if (badSelected) {
                            Text(
                                "✓",
                                color = colors.primary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        stringResource(R.string.nodes_sort_label),
                        color = colors.textTertiary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                    MxSegmented(
                        items = listOf(
                            stringResource(R.string.nodes_sort_delay),
                            stringResource(R.string.nodes_sort_name),
                        ),
                        selected = sortMode,
                        onSelect = { sortMode = it },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(14.dp))
                    // 直连 TCP Ping:不依赖内核,即时并发,结果流式回填；
                    // 点后关弹窗回列表看卡片转圈，作用域为当前页
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(MxInnerRadius))
                            .background(
                                if (pingRunning) {
                                    colors.primaryMuted
                                } else {
                                    MiuixTheme.colorScheme.surfaceContainer
                                },
                            )
                            .clickable {
                                if (!testRunning) {
                                    preRunDelays = delays
                                    pendingTags = currentComputed.nodeItems
                                        .map { it.tag }.toSet()
                                }
                                viewModel.tcpPingPool(currentComputed.testScopeTags)
                                showTools = false
                            },
                    ) {
                        if (pingRunning) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                SpinnerArc(color = colors.accent)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    stringResource(R.string.nodes_ping_running),
                                    color = colors.accent,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        } else {
                            Text(
                                "Ping",
                                color = colors.accent,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            // 订阅选择面板（0.8.1 B 方案）：迷你条左侧订阅区点开，
            // 玻璃底单（§5 新材质）；Mix 多选勾选不关面板，
            // 普通单选激活后关面板。选中态跟随当前订阅。
            MxBottomSheet(
                show = showSubPanel,
                onDismissRequest = { showSubPanel = false },
                title = stringResource(R.string.nodes_sub_panel_title),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    subscriptions.forEach { sub ->
                        val selected = if (mixEnabled) sub.id in mixIds
                        else sub.id == activeId
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .clickable {
                                    if (mixEnabled) {
                                        viewModel.toggleMixSubscription(sub.id)
                                    } else {
                                        viewModel.activateSubscription(sub.id)
                                        showSubPanel = false
                                    }
                                }
                                .padding(horizontal = 4.dp),
                        ) {
                            Text(
                                sub.name,
                                color = LocalInterstellarColors.current.text,
                                fontSize = 16.sp,
                                fontWeight = if (selected) FontWeight.Medium
                                else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (selected) {
                                Text(
                                    "✓",
                                    color = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.primary,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

            detailItem?.let { item ->
                NodeDetailSheet(
                    item = item,
                    onDismiss = { detailItem = null },
                    onSelect = {
                        detailPage?.let { selectNodeEntry(item, it) }
                        detailItem = null
                    },
                )
            }
        }
    }
    } // ScrollTopChrome
}

/**
 * 搜索行（每页列表首个 item，随内容滚动不吸顶，§6.10）：
 * 悬浮搜索胶囊 + 测速 / 筛选(Tune) / 视图三个玻璃圆钮。
 * 筛选钮右上角主色点 = 工具弹窗里有非默认项生效中。
 */
@Composable
private fun NodeSearchRow(
    horizontalPadding: Dp,
    query: String,
    onQueryChange: (String) -> Unit,
    testActive: Boolean,
    gridView: Boolean,
    toolsActive: Boolean,
    onTest: () -> Unit,
    onOpenTools: () -> Unit,
    onToggleView: () -> Unit,
) {
    val colors = LocalInterstellarColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding)
            .padding(bottom = 12.dp),
    ) {
        // 填充圆角搜索条:与分组卡 / 下方芯片同系,避免 MxTextField 厚描边
        // 悬浮搜索胶囊口径（§6.1 第 12 项）：全圆角磨砂玻璃 + 细描边
        val searchShape = RoundedCornerShape(50)
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = TextStyle(color = colors.text, fontSize = 15.sp),
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(searchShape)
                .background(
                    if (MiuixTheme.colorScheme.surfaceContainer.luminance() < 0.5f) {
                        Color(0xFF2A2A2C).copy(alpha = 0.78f)
                    } else {
                        Color(0xFFF2F2F7).copy(alpha = 0.82f)
                    },
                )
                .border(
                    1.dp,
                    com.interstellar.proxy.ui.components.glass.glassOutlineColor(),
                    searchShape,
                )
                .padding(horizontal = 14.dp),
            decorationBox = { inner ->
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    if (query.isEmpty()) {
                        Text(
                            stringResource(R.string.nodes_search_hint),
                            color = colors.textTertiary,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    inner()
                }
            },
        )
        Spacer(Modifier.width(8.dp))
        if (testActive) {
            LiquidGlassSurface(
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
            ) {
                SpinnerArc(
                    color = colors.primary,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        } else {
            LiquidGlassIconButton(
                icon = Icons.Filled.Speed,
                contentDescription = stringResource(R.string.nodes_url_test),
                onClick = onTest,
                size = 44.dp,
                iconSize = 22.dp,
            )
        }
        Spacer(Modifier.width(8.dp))
        Box {
            LiquidGlassIconButton(
                icon = Icons.Filled.Tune,
                contentDescription = stringResource(R.string.nodes_tools_title),
                onClick = onOpenTools,
                size = 44.dp,
                iconSize = 22.dp,
            )
            if (toolsActive) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(colors.primary),
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        LiquidGlassIconButton(
            icon = if (gridView) Icons.Filled.ViewAgenda else Icons.Filled.GridView,
            contentDescription = if (gridView) {
                stringResource(R.string.nodes_view_list)
            } else {
                stringResource(R.string.nodes_view_grid)
            },
            onClick = onToggleView,
            size = 40.dp,
            iconSize = 20.dp,
        )
    }
}

/**
 * 当前出口悬浮迷你条（§6.1 第 7 项，0.8.1 B 方案）：全圆角
 * 玻璃、高 40dp。左侧订阅区（当前订阅名 / Mix 摘要 + 小箭头，
 * 点开订阅选择面板；单订阅无箭头不可点）与右侧出口区（状态点
 * + 出口节点名 + IP + 延迟，点开详情）热区分离，中间竖分隔线。
 */
@Composable
private fun ExitMiniBar(
    subLabel: String?,
    onSubClick: (() -> Unit)?,
    name: String,
    ip: String?,
    delay: Int,
    tested: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = LocalInterstellarColors.current
    LiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp),
        shape = RoundedCornerShape(50),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxSize(),
        ) {
            if (subLabel != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxHeight()
                        .then(
                            if (onSubClick != null) {
                                Modifier.clickable { onSubClick() }
                            } else {
                                Modifier
                            },
                        )
                        .padding(start = 16.dp, end = 10.dp),
                ) {
                    Text(
                        subLabel,
                        color = colors.text,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 110.dp),
                    )
                    if (onSubClick != null) {
                        Text(
                            "⌄",
                            color = colors.textTertiary,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(start = 3.dp),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(18.dp)
                        .background(
                            com.interstellar.proxy.ui.components.glass.glassOutlineColor(),
                        ),
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .then(
                        if (onClick != null) {
                            Modifier.clickable { onClick() }
                        } else {
                            Modifier
                        },
                    )
                    .padding(start = 12.dp, end = 16.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(colors.success),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    name,
                    color = colors.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (ip != null) {
                    Spacer(Modifier.width(10.dp))
                    Text(
                        ip,
                        color = colors.textTertiary,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.width(10.dp))
                DelayBadge(delay, tested = tested)
            }
        }
    }
}

/**
 * 布局占位不变、绘制向左右各外扩：网格边缘列容器切片与
 * 全宽行借此把背景/内容铺出 contentPadding 之外。
 */
private fun Modifier.expandHorizontal(start: Dp, end: Dp): Modifier =
    layout { measurable, constraints ->
        val startPx = start.roundToPx()
        val endPx = end.roundToPx()
        val placeable = measurable.measure(
            constraints.copy(
                minWidth = (constraints.minWidth + startPx + endPx).coerceAtLeast(0),
                maxWidth = if (constraints.hasBoundedWidth) {
                    constraints.maxWidth + startPx + endPx
                } else {
                    constraints.maxWidth
                },
            ),
        )
        layout(constraints.maxWidth, placeable.height) {
            placeable.place(-startPx, 0)
        }
    }

/**
 * 节点段大圆角表面容器（列表版，§6.10）：懒列表里逐 item 切片
 * 拼接成整段容器——每片同 surfaceContainer 底、边距 16 内通栏、
 * 内边距 12、卡间隙由片底 12 构成；首片顶圆角、末片底圆角
 * 16dp 收口，中间片直角相接无缝。容器随内容滚动。
 */
@Composable
private fun NodeContainerSlice(
    first: Boolean,
    last: Boolean,
    horizontalMargin: Dp = 16.dp,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(
        topStart = if (first) 16.dp else 0.dp,
        topEnd = if (first) 16.dp else 0.dp,
        bottomStart = if (last) 16.dp else 0.dp,
        bottomEnd = if (last) 16.dp else 0.dp,
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalMargin)
            .clip(shape)
            .background(MiuixTheme.colorScheme.surfaceContainer),
    ) {
        Box(
            modifier = Modifier.padding(
                start = 12.dp,
                end = 12.dp,
                top = if (first) 12.dp else 0.dp,
                bottom = 12.dp,
            ),
        ) {
            content()
        }
    }
}

/**
 * 节点段大圆角表面容器（网格版）：同列表版切片拼接，按行列
 * 决定四角圆角与内边距（边缘 12、列间各 6 凑卡间隙 12；
 * 首行顶内边距 12、每行底 12 凑行间隙）。末行补空切片收口。
 */
@Composable
private fun NodeGridContainerSlice(
    firstRow: Boolean,
    lastRow: Boolean,
    column: Int,
    columns: Int,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(
        topStart = if (firstRow && column == 0) 16.dp else 0.dp,
        topEnd = if (firstRow && column == columns - 1) 16.dp else 0.dp,
        bottomStart = if (lastRow && column == 0) 16.dp else 0.dp,
        bottomEnd = if (lastRow && column == columns - 1) 16.dp else 0.dp,
    )
    // 网格 contentPadding 左右各 22，边缘列切片向外扩 6 把容器
    // 背景铺到边距 16 处；各列内边距统一 6/6，卡片等宽、
    // 列间隙 12、卡到容器边缘 12（22+6-16）。
    Box(
        modifier = Modifier
            .expandHorizontal(
                start = if (column == 0) 6.dp else 0.dp,
                end = if (column == columns - 1) 6.dp else 0.dp,
            )
            .fillMaxWidth()
            .clip(shape)
            .background(MiuixTheme.colorScheme.surfaceContainer),
    ) {
        Box(
            modifier = Modifier.padding(
                start = 6.dp,
                end = 6.dp,
                top = if (firstRow) 12.dp else 0.dp,
                bottom = 12.dp,
            ),
        ) {
            content()
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NodeRow(
    item: NodeEntry,
    delay: Int,
    selected: Boolean,
    pending: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
) {
    val colors = LocalInterstellarColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(MxCardRadius))
            .then(
                if (selected) {
                    Modifier
                        .background(colors.primaryMuted)
                        .border(1.dp, colors.primaryBorder, RoundedCornerShape(MxCardRadius))
                } else {
                    // 容器内卡片与 surfaceContainer 容器拉开一档：surface + outline
                    Modifier.background(MiuixTheme.colorScheme.surface).border(1.dp, MiuixTheme.colorScheme.outline, RoundedCornerShape(MxCardRadius))
                },
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongPress,
            )
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (selected) colors.primary else colors.border),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    // group cards carry functional tags — localize for display only
                    if (isGroupItem(item)) localizedGroupName(item.label) else item.label,
                    color = if (selected) colors.text else colors.textSecondary,
                    fontSize = 14.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    when {
                        isGroupItem(item) && item.type.equals("urltest", true) -> stringResource(R.string.nodes_group_urltest_arrow)
                        isGroupItem(item) -> stringResource(R.string.nodes_group_arrow)
                        item.node != null -> "${item.node.protocolSummary()} · ${item.node.server}:${item.node.port}"
                        else -> ""
                    },
                    color = colors.textTertiary,
                    fontSize = 11.sp,
                    fontFamily = if (isGroupItem(item)) null else FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            item.source?.let { source ->
                Spacer(Modifier.width(8.dp))
                Text(
                    source,
                    color = colors.textTertiary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 128.dp),
                )
            }
            if (isGroupItem(item)) {
                Text("›", color = colors.textTertiary, fontSize = 18.sp)
            } else if (pending) {
                TestingSpinner()
            } else {
                DelayBadge(delay, tested = item.testedAt > 0)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NodeGridCell(
    item: NodeEntry,
    delay: Int,
    selected: Boolean,
    pending: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
) {
    val colors = LocalInterstellarColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(88.dp)
            .clip(RoundedCornerShape(MxCardRadius))
            .then(
                if (selected) {
                    Modifier
                        .background(colors.primaryMuted)
                        .border(1.dp, colors.primaryBorder, RoundedCornerShape(MxCardRadius))
                } else {
                    // 容器内卡片与 surfaceContainer 容器拉开一档：surface + outline
                    Modifier.background(MiuixTheme.colorScheme.surface).border(1.dp, MiuixTheme.colorScheme.outline, RoundedCornerShape(MxCardRadius))
                },
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongPress,
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        // 层级：名称（2 行）→ 来源/协议一行小字 → 底行协议左 + 延迟徽章右
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                // group cards carry functional tags — localize for display only
                if (isGroupItem(item)) localizedGroupName(item.label) else item.label,
                color = if (selected) colors.text else colors.textSecondary,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val subLine = when {
                isGroupItem(item) -> null
                item.source != null && item.node != null ->
                    "${item.source} · ${item.node.protocolSummary()}"
                item.source != null -> item.source
                item.node != null -> item.node.protocolSummary()
                else -> null
            }
            subLine?.let { source ->
                Spacer(Modifier.height(2.dp))
                Text(
                    source,
                    color = colors.textTertiary,
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.weight(1f))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    when {
                        isGroupItem(item) && item.type.equals("urltest", true) ->
                            stringResource(R.string.nodes_group_urltest)
                        isGroupItem(item) -> stringResource(R.string.nodes_group)
                        item.node != null -> item.node.type.wire.uppercase()
                        else -> ""
                    },
                    color = colors.textTertiary,
                    fontSize = 10.sp,
                    fontFamily = if (isGroupItem(item)) null else FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(6.dp))
                if (isGroupItem(item)) {
                    Text("›", color = colors.textTertiary, fontSize = 16.sp)
                } else if (pending) {
                    TestingSpinner()
                } else {
                    DelayBadge(delay, tested = item.testedAt > 0)
                }
            }
        }
    }
}

@Composable
private fun NodeDetailSheet(
    item: NodeEntry,
    onDismiss: () -> Unit,
    onSelect: () -> Unit,
) {
    val colors = LocalInterstellarColors.current
    val context = androidx.compose.ui.platform.LocalContext.current
    MxBottomSheet(
        show = true,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.nodes_detail_title),
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(bottom = 10.dp),
        ) {
            DetailRow(stringResource(R.string.nodes_detail_name), item.tag)
            item.source?.let { DetailRow(stringResource(R.string.nodes_detail_source), it) }
            DetailRow(stringResource(R.string.nodes_detail_delay), when {
                item.delay > 0 -> stringResource(R.string.nodes_delay_ms_fmt, item.delay)
                item.testedAt > 0 -> stringResource(R.string.nodes_delay_timeout)
                else -> stringResource(R.string.nodes_delay_untested_full)
            })
            DetailRow(
                stringResource(R.string.nodes_detail_last_test),
                if (item.testedAt > 0) {
                    java.text.DateFormat.getDateTimeInstance()
                        .format(java.util.Date(item.testedAt * 1000))
                } else {
                    "—"
                },
            )

            item.node?.let { n ->
                SheetSection(stringResource(R.string.nodes_section_protocol))
                DetailRow(stringResource(R.string.nodes_detail_type), n.type.wire)
                DetailRow(stringResource(R.string.nodes_detail_network), when (n.network) {
                    "tcp" -> "TCP"
                    "ws" -> "WebSocket"
                    "grpc" -> "gRPC"
                    "http" -> "HTTP/2"
                    "h2" -> "HTTP/2"
                    "quic" -> "QUIC"
                    else -> n.network
                })
                DetailRow(
                    stringResource(R.string.nodes_detail_security),
                    when {
                        n.reality != null -> "REALITY"
                        n.tls -> "TLS"
                        else -> stringResource(R.string.nodes_security_none)
                    },
                )
                DetailRow(stringResource(R.string.nodes_detail_summary), n.protocolSummary())
                n.flow?.let { DetailRow("Flow", it) }
                n.sni?.let { DetailRow("SNI", it) }
                n.alpn?.takeIf { it.isNotEmpty() }?.let { DetailRow("ALPN", it.joinToString(", ")) }
                n.fingerprint?.let { DetailRow(stringResource(R.string.nodes_detail_utls_fingerprint), it) }
                if (n.insecure == true) DetailRow(stringResource(R.string.nodes_detail_allow_insecure), stringResource(R.string.nodes_value_yes))

                SheetSection(stringResource(R.string.nodes_section_server))
                DetailRow(stringResource(R.string.nodes_detail_address), n.server)
                DetailRow(stringResource(R.string.nodes_detail_port), "${n.port}")
                n.udp?.let { DetailRow("UDP", if (it) stringResource(R.string.nodes_value_supported) else stringResource(R.string.nodes_value_unsupported)) }
                n.wsPath?.let { DetailRow(stringResource(R.string.nodes_detail_ws_path), it) }
                n.grpcServiceName?.let { DetailRow(stringResource(R.string.nodes_detail_grpc_service), it) }
                n.httpHost?.takeIf { it.isNotEmpty() }?.let { DetailRow("HTTP Host", it.joinToString(", ")) }
                n.httpPath?.let { DetailRow(stringResource(R.string.nodes_detail_http_path), it) }
                n.headers?.takeIf { it.isNotEmpty() }?.let {
                    DetailRow(stringResource(R.string.nodes_detail_extra_headers), it.entries.joinToString(" · ") { (k, v) -> "$k=$v" })
                }

                // 协议特定参数
                val params = buildList {
                    n.method?.let { add(stringResource(R.string.nodes_param_cipher) to it) }
                    n.alterId?.let { add("alterId" to "$it") }
                    n.security?.let { add(stringResource(R.string.nodes_param_vmess_cipher) to it) }
                    if (n.type == com.interstellar.proxy.data.model.NodeType.HYSTERIA2 && !n.hy2ObfsPassword.isNullOrBlank()) {
                        add(stringResource(R.string.nodes_param_obfs) to stringResource(R.string.nodes_value_enabled))
                    }
                    n.upMbps?.let { add(stringResource(R.string.nodes_param_up) to "$it Mbps") }
                    n.downMbps?.let { add(stringResource(R.string.nodes_param_down) to "$it Mbps") }
                    n.congestionControl?.let { add(stringResource(R.string.nodes_param_cc) to it) }
                    n.udpRelayMode?.let { add(stringResource(R.string.nodes_param_udp_relay) to it) }
                    n.shadowTls?.let { add("Shadow-TLS" to "v${it.version}") }
                    n.plugin?.let { p ->
                        add(
                            stringResource(R.string.nodes_param_plugin) to buildString {
                                append(p)
                                n.pluginOpts?.takeIf { it.isNotEmpty() }?.let { opts ->
                                    append(" (")
                                    append(opts.entries.joinToString("; ") { (k, v) -> "$k=$v" })
                                    append(")")
                                }
                            },
                        )
                    }
                    n.wireguard?.let { wg ->
                        add("WireGuard" to stringResource(R.string.nodes_param_wireguard_fmt, wg.localAddress.size, wg.mtu ?: 1420))
                    }
                }
                if (params.isNotEmpty()) {
                    SheetSection(stringResource(R.string.nodes_section_params))
                    params.forEach { (k, v) -> DetailRow(k, v) }
                }

                SheetSection(stringResource(R.string.nodes_section_credentials))
                n.uuid?.let { DetailRow("UUID", it) }
                n.password?.let { DetailRow(stringResource(R.string.nodes_detail_password), it) }
                n.username?.let { DetailRow(stringResource(R.string.nodes_detail_username), it) }
                n.sshUser?.let { DetailRow(stringResource(R.string.nodes_detail_ssh_user), it) }
                n.sshKey?.let { DetailRow(stringResource(R.string.nodes_detail_ssh_key), it) }
                n.hy2ObfsPassword?.let { DetailRow(stringResource(R.string.nodes_detail_obfs_password), it) }
                n.reality?.let { reality ->
                    DetailRow(stringResource(R.string.nodes_detail_reality_pubkey), reality.publicKey)
                    reality.shortId?.let { DetailRow("REALITY shortId", it) }
                }
                n.wireguard?.let { wg ->
                    DetailRow(stringResource(R.string.nodes_detail_wg_privkey), wg.privateKey)
                    wg.peerPublicKey?.let { DetailRow(stringResource(R.string.nodes_detail_wg_peer_pubkey), it) }
                    wg.preSharedKey?.let { DetailRow("PSK", it) }
                }
                if (n.uuid == null && n.password == null && n.sshUser == null && n.username == null &&
                    n.sshKey == null && n.hy2ObfsPassword == null && n.reality == null && n.wireguard == null
                ) {
                    DetailRow("—", stringResource(R.string.nodes_detail_no_credentials))
                }
            }

            Spacer(Modifier.height(14.dp))
            val share = item.node?.let { com.interstellar.proxy.data.subscription.NodeShareLink.encode(it) }
            if (share != null) {
                MxButton(
                    text = stringResource(R.string.nodes_copy_share_link),
                    style = MxButtonStyle.Secondary,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                            as android.content.ClipboardManager
                        cm.setPrimaryClip(android.content.ClipData.newPlainText("share", share))
                        GlassToast.show(context.getString(R.string.nodes_share_copied))
                    },
                )
                Spacer(Modifier.height(8.dp))
            } else if (item.node != null) {
                Text(
                    stringResource(R.string.nodes_share_unavailable),
                    color = colors.textTertiary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            MxButton(
                text = stringResource(R.string.nodes_select_this),
                style = MxButtonStyle.Primary,
                modifier = Modifier.fillMaxWidth(),
                onClick = onSelect,
            )
        }
    }
}

@Composable
private fun SheetSection(title: String) {
    val colors = LocalInterstellarColors.current
    Text(
        title,
        color = colors.textTertiary,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 2.sp,
        modifier = Modifier.padding(top = 14.dp, bottom = 2.dp),
    )
}

@Composable
private fun DetailRow(label: String, value: String) {
    val colors = LocalInterstellarColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = colors.textTertiary, fontSize = 13.sp)
        Spacer(Modifier.weight(1f))
        Text(
            value,
            color = colors.text,
            fontSize = 13.sp,
            // long credentials (keys) wrap instead of being cut off
            maxLines = if (value.length > 60) 8 else 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
        )
    }
}

/** Per-node in-run spinner that replaces the delay badge while testing. */
@Composable
private fun TestingSpinner(modifier: Modifier = Modifier) {
    val color = LocalInterstellarColors.current.primary
    val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "nodeSpin")
    val sweep by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(750, easing = androidx.compose.animation.core.LinearEasing),
        ),
        label = "nodeSpinA",
    )
    androidx.compose.foundation.Canvas(modifier = modifier.size(14.dp)) {
        drawArc(
            color = color,
            startAngle = sweep,
            sweepAngle = 270f,
            useCenter = false,
            style = androidx.compose.ui.graphics.drawscope.Stroke(
                2.dp.toPx(),
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
            ),
        )
    }
}

@Composable
fun DelayBadge(delay: Int, modifier: Modifier = Modifier, tested: Boolean = false) {
    val colors = LocalInterstellarColors.current
    val timeoutLabel = stringResource(R.string.nodes_delay_timeout)
    val untestedLabel = stringResource(R.string.nodes_delay_untested)
    val (text, color) = when {
        // stamped but no delay → the test ran and the node failed/timed out
        delay <= 0 -> if (tested) timeoutLabel to colors.danger else untestedLabel to colors.textTertiary
        delay >= 65000 -> timeoutLabel to colors.danger
        delay < 200 -> stringResource(R.string.nodes_delay_ms_badge_fmt, delay) to colors.success
        delay < 300 -> stringResource(R.string.nodes_delay_ms_badge_fmt, delay) to colors.warning
        else -> stringResource(R.string.nodes_delay_ms_badge_fmt, delay) to colors.danger
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(text, color = color, fontSize = 12.sp)
    }
}

@Composable
fun EmptyHint(text: String) {
    val colors = LocalInterstellarColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 60.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Text(text, color = colors.textTertiary, fontSize = 13.sp)
    }
}


/** One tab chip: a real core group, or a virtual 自动/智能 entry. */
private data class GroupTab(val tag: String, val auto: Boolean)

