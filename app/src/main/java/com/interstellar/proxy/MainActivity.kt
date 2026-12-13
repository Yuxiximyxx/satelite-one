package com.interstellar.proxy

import android.Manifest
import com.interstellar.proxy.ui.components.miuix.MxDialog
import com.interstellar.proxy.ui.components.miuix.MxButtonStyle
import com.interstellar.proxy.ui.components.miuix.MxButton
import com.interstellar.proxy.ui.components.miuix.MxDialogActions
import com.interstellar.proxy.data.ImportOffer
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.Lifecycle
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.LaunchedEffect
import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.fragment.app.FragmentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.zIndex
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import com.interstellar.proxy.InterstellarApplication
import com.interstellar.proxy.R
import com.interstellar.proxy.data.Settings
import com.interstellar.proxy.ui.AppViewModel
import com.interstellar.proxy.ui.ConnectionsViewModel
import com.interstellar.proxy.ui.LogsViewModel
import com.interstellar.proxy.ui.AppLock
import com.interstellar.proxy.ui.pages.ConnectionsPage
import com.interstellar.proxy.ui.pages.DashboardPage
import com.interstellar.proxy.ui.pages.LogsPage
import com.interstellar.proxy.ui.pages.PerAppProxyPage
import com.interstellar.proxy.ui.pages.SettingsPage
import com.interstellar.proxy.ui.pages.AboutPage
import com.interstellar.proxy.ui.pages.SettingsSubPage
import com.interstellar.proxy.ui.components.dock.FloatingDockTab
import com.interstellar.proxy.ui.components.dock.FloatingGlassBar
import com.interstellar.proxy.ui.components.dock.LocalDockBottomInset
import com.interstellar.proxy.ui.components.dock.subPageScrollBottomInset
import com.interstellar.proxy.ui.components.glass.LocalLayerBackdrop
import com.interstellar.proxy.ui.components.glass.LiquidGlassIconButton
import com.interstellar.proxy.ui.components.glass.GlassDegrade
import com.interstellar.proxy.ui.components.glass.GlassToastHost
import com.interstellar.proxy.ui.components.glass.GlassOverlayHost
import com.interstellar.proxy.ui.components.glass.GlassOverlayState
import com.interstellar.proxy.ui.components.glass.LocalGlassOverlayState
import com.interstellar.proxy.ui.components.miuix.ScrollTopChrome
import com.interstellar.proxy.ui.components.miuix.topChromeClearance
import com.interstellar.proxy.ui.components.dock.dockScrollBottomInset
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.interstellar.proxy.ui.theme.LocalInterstellarColors
import com.interstellar.proxy.ui.theme.Motion
import com.interstellar.proxy.ui.theme.InterstellarTheme
import com.interstellar.proxy.ui.theme.MiuixThemeLayer
import com.interstellar.proxy.ui.components.miuix.MxAppScaffold
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarDisplayMode
import top.yukonga.miuix.kmp.basic.NavigationBarItem

class MainActivity : FragmentActivity() {

    private var pendingStart: (() -> Unit)? = null
    /** Deep Link 原文；Compose 侧消费后清空。 */
    private val pendingDeepLink = mutableStateOf<String?>(null)

    override fun onStart() {
        super.onStart()
        if (com.interstellar.proxy.data.Settings.appLockEnabled && !AppLock.unlockedThisSession) {
            AppLock.authenticate(
                this,
                onSuccess = { },
                onFail = { moveTaskToBack(true) },
            )
        }
    }

    override fun onStop() {
        super.onStop()
        AppLock.lockOnBackground()
    }

    private val vpnPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            val pending = pendingStart
            pendingStart = null
            pending?.invoke()
        }

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
        )
        WindowCompat.setDecorFitsSystemWindows(window, false)
        @Suppress("DEPRECATION")
        run {
            window.statusBarColor = 0x00000000
            window.navigationBarColor = 0x00000000
        }
        // 不关对比度强制时，系统会在手势条区压不透明黑带
        if (Build.VERSION.SDK_INT >= 29) {
            window.isNavigationBarContrastEnforced = false
        }
        if (Build.VERSION.SDK_INT >= 35) {
            window.isStatusBarContrastEnforced = false
        }
        if (pendingDeepLink.value == null) {
            pendingDeepLink.value = deepLinkRawFrom(intent)
        }
        setContent {
            // 深浅跟随系统、主题色固定 MIUIX 蓝、语言跟随系统
            // （0.8.4 删外观与语言设置，只留默认一套）
            var nav by remember { mutableStateOf(NavState()) }
            InterstellarTheme(themeMode = "system") {
                MiuixThemeLayer(themeMode = "system") {
                    AppRoot(
                        nav = nav,
                        onNavChange = { nav = it },
                        deepLinkRaw = pendingDeepLink.value,
                        onDeepLinkConsumed = { pendingDeepLink.value = null },
                        requestVpnThenStart = { onReady ->
                            val prepare = VpnService.prepare(this)
                            android.util.Log.d("InterstellarUI", "vpn prepare=" + (prepare != null))
                            if (prepare != null) {
                                pendingStart = onReady
                                vpnPermissionLauncher.launch(prepare)
                            } else {
                                onReady()
                            }
                        },
                    )
                }
            }
        }
        requestNotificationPermissionIfNeeded()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingDeepLink.value = deepLinkRawFrom(intent)
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

/** Stable fingerprint of a clipboard text, used to avoid re-prompting for the same clip. */
private fun clipFingerprint(text: String): String =
    java.security.MessageDigest.getInstance("SHA-256")
        .digest(text.toByteArray())
        .joinToString("") { "%02x".format(it) }
        .take(16)

private fun deepLinkRawFrom(intent: Intent?): String? =
    intent?.dataString?.trim()?.takeIf { it.isNotEmpty() }

/** navigation state: bottom-dock tab + optional pushed sub-page stack. */
data class NavState(
    val tab: com.interstellar.proxy.ui.pages.MainTab = com.interstellar.proxy.ui.pages.MainTab.Home,
    val pages: List<SettingsSubPage> = emptyList(),
)

@Composable
fun AppRoot(
    nav: NavState,
    onNavChange: (NavState) -> Unit,
    deepLinkRaw: String? = null,
    onDeepLinkConsumed: () -> Unit = {},
    requestVpnThenStart: (onReady: () -> Unit) -> Unit,
) {
    val colors = LocalInterstellarColors.current
    val appViewModel: AppViewModel = viewModel()
    val logsViewModel: LogsViewModel = viewModel()
    val connectionsViewModel: ConnectionsViewModel = viewModel()

    DisposableEffect(Unit) {
        appViewModel.connect()
        logsViewModel.connect()
        connectionsViewModel.connect()
        onDispose {
            appViewModel.disconnect()
            logsViewModel.disconnect()
            connectionsViewModel.disconnect()
        }
    }

    fun push(page: SettingsSubPage) = onNavChange(nav.copy(pages = nav.pages + page))
    fun pop() = onNavChange(nav.copy(pages = nav.pages.dropLast(1)))

    val context = LocalContext.current
    var importCandidate by remember { mutableStateOf<ImportOffer.Candidate?>(null) }

    fun considerImport(raw: String, fromClipboard: Boolean) {
        val candidate = ImportOffer.detect(raw) ?: return
        if (fromClipboard) {
            val fp = clipFingerprint(raw)
            if (fp == Settings.lastImportPromptClip) return
            Settings.lastImportPromptClip = fp
        }
        importCandidate = candidate
    }

    LaunchedEffect(deepLinkRaw) {
        val raw = deepLinkRaw
        if (!raw.isNullOrBlank()) {
            considerImport(raw, fromClipboard = false)
            onDeepLinkConsumed()
        }
    }

    val activity = androidx.compose.ui.platform.LocalView.current.context as? ComponentActivity
    DisposableEffect(activity) {
        val owner = activity ?: return@DisposableEffect onDispose { }
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                GlassDegrade.refresh(context)
                val clip = runCatching {
                    InterstellarApplication.clipboard.primaryClip
                        ?.takeIf { it.itemCount > 0 }
                        ?.getItemAt(0)
                        ?.coerceToText(context)
                        ?.toString()
                }.getOrNull()
                if (!clip.isNullOrBlank()) {
                    considerImport(clip, fromClipboard = true)
                }
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

    // 内容层录制供给上提 AppRoot（0.8.1 弹窗玻璃）：录制子树只含
    // 页面内容（tab 根 + 子页），悬浮底栏与弹窗宿主是录制层之外的
    // 兄弟节点采样它——采样源不含任何玻璃层，防自引用。
    val backdrop = rememberLayerBackdrop()
    val overlayState = remember { GlassOverlayState() }
    val tabs = com.interstellar.proxy.ui.pages.MainTab.entries
    val pagerState = androidx.compose.foundation.pager.rememberPagerState(
        initialPage = nav.tab.ordinal,
    ) { tabs.size }
    val pagerScope = androidx.compose.runtime.rememberCoroutineScope()
    fun jumpTo(tab: com.interstellar.proxy.ui.pages.MainTab) {
        if (nav.tab != tab) onNavChange(nav.copy(tab = tab, pages = emptyList()))
        pagerScope.launch { pagerState.scrollToPage(tab.ordinal) }
    }
    // system back on a non-home tab returns Home first
    androidx.activity.compose.BackHandler(
        enabled = nav.pages.isEmpty() && pagerState.currentPage != 0,
    ) {
        jumpTo(com.interstellar.proxy.ui.pages.MainTab.Home)
    }

    MxAppScaffold {
    CompositionLocalProvider(
        LocalLayerBackdrop provides backdrop,
        LocalGlassOverlayState provides overlayState,
    ) {
    // 最外层铺满页面底色到物理底边，底栏下不垫实色带（规格 §2.1 / 红线 5）
    val imeVisible = WindowInsets.ime
        .getBottom(androidx.compose.ui.platform.LocalDensity.current) > 0
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg),
    ) {
        // 底栏双态（0.8.4）：悬浮形态内容全高、底栏浮在其上；
        // 贴底形态内容区收进 Column 上部、通栏底栏占底部一行，
        // 内容不被栏遮挡（与魔方同口径）
        Column(modifier = Modifier.fillMaxSize()) {
        // 录制层：页面内容全量录进 backdrop 供底栏/弹窗采样
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .layerBackdrop(backdrop)
                .background(colors.bg),
        ) {
                // push navigation: sub-pages slide in from the right
                AnimatedContent(
                    targetState = nav.pages,
                    transitionSpec = {
                        val entering = targetState.size > initialState.size
                        val exiting = targetState.size < initialState.size
                        when {
                            entering -> (
                                slideInHorizontally(tween(300, easing = Motion.Ease)) { it } + fadeIn(tween(300))
                                ) togetherWith (
                                slideOutHorizontally(tween(300, easing = Motion.Ease)) { -it / 3 } + fadeOut(tween(200))
                                )

                            exiting -> (
                                slideInHorizontally(tween(300, easing = Motion.Ease)) { -it / 3 } + fadeIn(tween(200))
                                ) togetherWith (
                                slideOutHorizontally(tween(300, easing = Motion.Ease)) { it } + fadeOut(tween(300))
                                )

                            else -> fadeIn(tween(220)) togetherWith fadeOut(tween(220))
                        }
                    },
                    label = "nav",
                ) { pages ->
                    val current = pages.lastOrNull()
                    if (current != null) {
                        val subNavBottom = WindowInsets.navigationBars
                            .asPaddingValues()
                            .calculateBottomPadding()
                        CompositionLocalProvider(
                            LocalDockBottomInset provides subPageScrollBottomInset(subNavBottom),
                        ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .windowInsetsPadding(
                                    // §1 沉浸：内容伸进状态栏；标题避让由 ScrollTopChrome 处理
                                    WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
                                ),
                        ) {
                        SubPageContainer(
                            title = com.interstellar.proxy.ui.pages.settingsSubPageTitle(current),
                            onBack = { pop() },
                        ) {
                            when (current) {
                                SettingsSubPage.Settings -> SettingsPage(
                                    onOpen = { sub -> push(sub) },
                                    onProxyChanged = { appViewModel.refreshProxyConfig() },
                                    onSplitRulesEnabled = { appViewModel.setSplitRulesEnabled(it) },
                                )
                                SettingsSubPage.About -> AboutPage()
                                SettingsSubPage.PerApp -> PerAppProxyPage()
                                SettingsSubPage.Connections -> ConnectionsPage(connectionsViewModel, appViewModel)
                                SettingsSubPage.Logs -> LogsPage(logsViewModel)
                                SettingsSubPage.Proxy -> com.interstellar.proxy.ui.pages.ProxySettingsPage(appViewModel) { sub -> push(sub) }
                                SettingsSubPage.Rules -> com.interstellar.proxy.ui.pages.CustomRulesPage(appViewModel)
                                SettingsSubPage.Dns -> com.interstellar.proxy.ui.pages.DnsOverridesPage(appViewModel)
                                SettingsSubPage.ConnectionCore -> com.interstellar.proxy.ui.pages.ConnectionSettingsPage(
                                    onOpen = { sub -> push(sub) },
                                    onSplitRulesEnabled = { appViewModel.setSplitRulesEnabled(it) },
                                )
                                SettingsSubPage.SubscriptionSettings -> com.interstellar.proxy.ui.pages.SubscriptionSettingsPage()
                                SettingsSubPage.DataBackup -> com.interstellar.proxy.ui.pages.DataBackupSettingsPage()
                                SettingsSubPage.SecurityLock -> com.interstellar.proxy.ui.pages.SecuritySettingsPage()
                                SettingsSubPage.Advanced -> com.interstellar.proxy.ui.pages.AdvancedSettingsPage { sub -> push(sub) }
                            }
                        }
                        }
                        }
                    } else {
                        // tab roots live in a HorizontalPager: finger-following drag,
                        // snap settle (iOS-style), gestures owned by the pager itself.
                        // A user swipe writes NO state at all (zero recomposition at
                        // settle); only programmatic jumps go through jumpTo.
                        val navBottomPadding = WindowInsets.navigationBars
                            .asPaddingValues()
                            .calculateBottomPadding()
                        // 底栏双态（0.8.4）：悬浮形态留白 = 导航 inset
                        // + 112；贴底通栏形态内容区已在栏上方，只留
                        // 28（浮层底边停内容底上方 12 的口径不变）
                        val bottomInset = if (GlassDegrade.floatingDock) {
                            dockScrollBottomInset(navBottomPadding)
                        } else {
                            28.dp
                        }
                        CompositionLocalProvider(
                            LocalDockBottomInset provides bottomInset,
                        ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .windowInsetsPadding(
                                        // §1 沉浸：勿 statusBarsPadding 顶出内容，否则 Haze 采不到状态栏区
                                        WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
                                    )
                                    .windowInsetsPadding(
                                        WindowInsets.ime.only(WindowInsetsSides.Bottom),
                                    ),
                            ) {
                            androidx.compose.foundation.pager.HorizontalPager(
                                state = pagerState,
                                modifier = Modifier.fillMaxSize(),
                            ) { page ->
                                when (tabs[page]) {
                                    com.interstellar.proxy.ui.pages.MainTab.Home -> DashboardPage(
                                        viewModel = appViewModel,
                                        connectionsViewModel = connectionsViewModel,
                                        onStart = { requestVpnThenStart { appViewModel.startProxy() } },
                                        onOpenSubPage = { sub -> push(sub) },
                                        onOpenTab = { t -> jumpTo(t) },
                                    )

                                    com.interstellar.proxy.ui.pages.MainTab.Nodes ->
                                        com.interstellar.proxy.ui.pages.NodesPage(appViewModel)

                                    com.interstellar.proxy.ui.pages.MainTab.Subscriptions ->
                                        com.interstellar.proxy.ui.pages.SubscriptionsPage(appViewModel)

                                    com.interstellar.proxy.ui.pages.MainTab.Settings -> SettingsPage(
                                        onOpen = { sub -> push(sub) },
                                        onProxyChanged = { appViewModel.refreshProxyConfig() },
                                    onSplitRulesEnabled = { appViewModel.setSplitRulesEnabled(it) },
                                    )
                                }
                            }
                            }
                        }
                        } // CompositionLocalProvider dock inset
                    }
                }
        } // 录制层结束：底栏与弹窗宿主在其外采样
        // 贴底通栏底栏（悬浮关）：标准 MIUIX 通栏，子页/键盘时隐藏
        if (!GlassDegrade.floatingDock && nav.pages.isEmpty() && !imeVisible) {
            NavigationBar(
                mode = NavigationBarDisplayMode.IconAndText,
            ) {
                val dockItems = listOf(
                    Triple(Icons.Outlined.Home, Icons.Filled.Home, R.string.main_tab_home),
                    Triple(Icons.Outlined.Hub, Icons.Filled.Hub, R.string.main_tab_nodes),
                    Triple(Icons.Outlined.Subscriptions, Icons.Filled.Subscriptions, R.string.main_tab_subs),
                    Triple(Icons.Outlined.Settings, Icons.Filled.Settings, R.string.main_tab_settings),
                )
                dockItems.forEachIndexed { i, (icon, iconSelected, labelRes) ->
                    NavigationBarItem(
                        selected = pagerState.currentPage == i,
                        onClick = { jumpTo(tabs[i]) },
                        icon = if (pagerState.currentPage == i) iconSelected else icon,
                        label = stringResource(labelRes),
                    )
                }
            }
        }
        } // Column：内容区 + 贴底底栏
        // 悬浮底栏：录制层外兄弟节点；子页在场 / 键盘弹起时隐藏；
        // 玻璃关时栏体实色（FloatingGlassBar glass 参数）
        if (GlassDegrade.floatingDock && nav.pages.isEmpty() && !imeVisible) FloatingGlassBar(
            backdrop = backdrop,
            items = listOf(
                FloatingDockTab(Icons.Outlined.Home, Icons.Filled.Home, stringResource(R.string.main_tab_home)),
                FloatingDockTab(Icons.Outlined.Hub, Icons.Filled.Hub, stringResource(R.string.main_tab_nodes)),
                FloatingDockTab(Icons.Outlined.Subscriptions, Icons.Filled.Subscriptions, stringResource(R.string.main_tab_subs)),
                FloatingDockTab(Icons.Outlined.Settings, Icons.Filled.Settings, stringResource(R.string.main_tab_settings)),
            ),
            selectedIndex = pagerState.currentPage,
            onSelect = { i -> jumpTo(tabs[i]) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .zIndex(10f),
            glass = GlassDegrade.glassEnabled,
        )
        // 弹窗宿主：真液态玻璃采样内容层（§5），压在底栏之上
        GlassOverlayHost(
            state = overlayState,
            backdrop = backdrop,
            modifier = Modifier.zIndex(20f),
        )

    val pendingImport = importCandidate
    MxDialog(
        show = pendingImport != null,
        onDismissRequest = { importCandidate = null },
        title = stringResource(R.string.import_offer_title),
        summary = when (pendingImport) {
            is ImportOffer.Candidate.Url -> stringResource(R.string.import_offer_url_summary)
            is ImportOffer.Candidate.Text -> stringResource(R.string.import_offer_text_summary)
            null -> null
        },
        actions = {
        MxDialogActions {
            MxButton(
                text = stringResource(R.string.import_offer_dismiss),
                onClick = { importCandidate = null },
                modifier = Modifier.weight(1f),
            )
            MxButton(
                text = stringResource(R.string.import_offer_confirm),
                style = MxButtonStyle.Primary,
                modifier = Modifier.weight(1f),
                onClick = {
                    when (val c = importCandidate) {
                        is ImportOffer.Candidate.Url -> appViewModel.addSubscriptionFromUrl("", c.url)
                        is ImportOffer.Candidate.Text -> appViewModel.addSubscriptionFromText("", c.text)
                        null -> Unit
                    }
                    importCandidate = null
                    onNavChange(nav.copy(tab = com.interstellar.proxy.ui.pages.MainTab.Subscriptions, pages = emptyList()))
                },
            )
        }
        },
    ) {
    }
    // 玻璃 Toast 宿主（§6.10）：最外层浮层、录制子树之外；
    // 一级页停底栏上方 12dp，子页停导航 inset 上方 16dp。
    val toastNavBottom = WindowInsets.navigationBars
        .asPaddingValues().calculateBottomPadding()
    GlassToastHost(
        bottomPadding = toastNavBottom + when {
            nav.pages.isNotEmpty() -> 16.dp
            GlassDegrade.floatingDock -> 96.dp
            else -> 76.dp
        },
        modifier = Modifier.align(Alignment.BottomCenter),
    )
    }
    }
    }
}

/** SubPageContainer 标题行高度：纵 padding 8×2 + 最小高 48 = 64dp，内容避让按此计。 */
private val SUBPAGE_TITLE_BLOCK = 64.dp

/** Pushed sub-page with glass capsule header + system back support. */
@Composable
private fun SubPageContainer(
    title: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    val scheme = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme
    androidx.activity.compose.BackHandler { onBack() }
    // 底部留白由内容侧 LocalDockBottomInset；顶栏 §6.6 渐进模糊。
    ScrollTopChrome(
        topBar = {
            // 子页顶栏与魔方对齐（0.6.0）：返回玻璃钮左、标题绝对居中 title3
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .heightIn(min = 48.dp),
            ) {
                LiquidGlassIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.main_back),
                    onClick = onBack,
                    modifier = Modifier.align(Alignment.CenterStart),
                )
                Text(
                    title,
                    style = top.yukonga.miuix.kmp.theme.MiuixTheme.textStyles.title3,
                    color = scheme.onSurface,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        },
    ) { contentMod ->
        // 子页统一顶部避让（§1/§6.6）：内容槽先让出状态栏 + 标题行，
        // 各页不再自加 clearance——此前只有关于页做对，其余子页首行
        // 钻进模糊带与标题行打架（日志页大标题被盖、DNS 添加钮贴状态栏）。
        // 顶部避让由各子页放进滚动内容首部（0.8.0 排查改）：
        // 旧版容器在滚动区外垫 clearance，内容永远滚不进
        // §6.6 模糊带、带子只糊底色。各页首个 Spacer /
        // contentPadding 用 topChromeClearance(64.dp)。
        Box(modifier = contentMod) {
            content()
        }
    }
}
