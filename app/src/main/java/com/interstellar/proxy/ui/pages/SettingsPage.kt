package com.interstellar.proxy.ui.pages

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.fillMaxHeight
import kotlin.math.roundToInt
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.runtime.mutableStateMapOf
import com.interstellar.proxy.ui.components.dock.LocalDockBottomInset
import com.interstellar.proxy.ui.components.glass.GlassDegrade
import com.interstellar.proxy.ui.components.glass.FloatingFilterChips
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.interstellar.proxy.BuildConfig
import com.interstellar.proxy.ui.AppViewModel
import com.interstellar.proxy.data.UpdateWorker
import com.interstellar.proxy.data.SettingsBackup
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import com.interstellar.proxy.R
import com.interstellar.proxy.data.CustomRulesStore
import com.interstellar.proxy.data.DnsOverridesStore
import com.interstellar.proxy.data.Settings
import com.interstellar.proxy.data.WebDavClient
import com.interstellar.proxy.data.StatusCopyTemplates
import com.interstellar.proxy.data.net.AppUpdateChecker
import com.interstellar.proxy.ui.components.AppIconImage
import com.interstellar.proxy.ui.components.glass.LiquidGlassStatusCard
import com.interstellar.proxy.ui.components.miuix.MxButton
import com.interstellar.proxy.ui.components.miuix.MxDialogActions
import com.interstellar.proxy.ui.components.miuix.MxButtonStyle
import com.interstellar.proxy.ui.components.miuix.MxCard
import com.interstellar.proxy.ui.components.miuix.MxDialog
import com.interstellar.proxy.ui.components.miuix.MxHelpIcon
import com.interstellar.proxy.ui.components.miuix.MxTitleWithHelp
import com.interstellar.proxy.ui.components.miuix.MxSectionLabel
import com.interstellar.proxy.ui.components.miuix.MxSegmented
import com.interstellar.proxy.ui.components.miuix.MxSwitch
import com.interstellar.proxy.ui.components.miuix.MxTextField
import com.interstellar.proxy.ui.components.miuix.MxToggleRow
import com.interstellar.proxy.ui.components.miuix.MxTopBar
import com.interstellar.proxy.ui.components.miuix.ScrollTopChrome
import com.interstellar.proxy.ui.components.miuix.topChromeClearance
import com.interstellar.proxy.ui.theme.Accents
import com.interstellar.proxy.ui.theme.LocalInterstellarColors
import kotlinx.coroutines.launch
import com.interstellar.proxy.ui.components.dock.DockScrollBottomSpacer

private var onThemeChanged: (() -> Unit)? = null

/** Registered by MainActivity so setting changes re-compose the theme. */
fun setThemeChangedListener(listener: () -> Unit) {
    onThemeChanged = listener
}

private var onLanguageChanged: (() -> Unit)? = null

/** Registered by MainActivity: swaps LocalContext (localized resources) in place. */
fun setLanguageChangedListener(listener: () -> Unit) {
    onLanguageChanged = listener
}

enum class SettingsSubPage { Settings, About, PerApp, Connections, Logs, Rules, Dns, Proxy, Appearance, ConnectionCore, SubscriptionSettings, DataBackup, SecurityLock, Advanced }

/** Bottom-dock root tabs (satelite's navbar, phone layout). */
enum class MainTab { Home, Nodes, Subscriptions, Settings }

/** hiddify-style: phone uses 2 tabs (Home/Settings); these pages push in. */
@Composable
fun settingsSubPageTitle(page: SettingsSubPage): String = when (page) {
    SettingsSubPage.Settings -> stringResource(R.string.settings_title)
    SettingsSubPage.About -> stringResource(R.string.settings_section_about)
    SettingsSubPage.PerApp -> stringResource(R.string.settings_subpage_per_app)
    SettingsSubPage.Connections -> stringResource(R.string.settings_subpage_connections)
    SettingsSubPage.Logs -> stringResource(R.string.settings_subpage_logs)
    SettingsSubPage.Rules -> stringResource(R.string.settings_subpage_rules)
    SettingsSubPage.Dns -> stringResource(R.string.settings_subpage_dns)
    SettingsSubPage.Proxy -> stringResource(R.string.settings_subpage_proxy)
    SettingsSubPage.Appearance -> stringResource(R.string.settings_section_appearance)
    SettingsSubPage.ConnectionCore -> stringResource(R.string.settings_cat_connection_core)
    SettingsSubPage.SubscriptionSettings -> stringResource(R.string.subs_settings_title)
    SettingsSubPage.DataBackup -> stringResource(R.string.settings_cat_data_backup)
    SettingsSubPage.SecurityLock -> stringResource(R.string.settings_cat_security_lock)
    SettingsSubPage.Advanced -> stringResource(R.string.settings_cat_advanced)
}

private fun isIgnoringBatteryOptimizations(context: android.content.Context): Boolean =
    (context.getSystemService(android.content.Context.POWER_SERVICE) as? android.os.PowerManager)
        ?.isIgnoringBatteryOptimizations(context.packageName) ?: false

/**
 * Settings root (0.5.31 分类二级页): 一级页只留高频项（主题 / 开机后自动连接）
 * 与分类入口行，其余设置按 外观 / 连接与内核 / 数据与备份 / 安全与应用锁 /
 * 高级 五个分类沉到二级页（关于沿用既有子页）。每项只有一个归属，纯搬家不改语义。
 */
@Composable
fun SettingsPage(
    onOpen: (SettingsSubPage) -> Unit,
    onProxyChanged: () -> Unit = {},
    onSplitRulesEnabled: (Boolean) -> Unit = {},
) {

    ScrollTopChrome(
        topBar = {
            MxTopBar(
                title = stringResource(R.string.settings_title),
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        },
    ) { contentMod ->
    Column(
        modifier = contentMod
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        // 给固定顶栏留空，内容可从栏下滚过
        Spacer(Modifier.height(topChromeClearance()))

        // 分组标准（§4）：按场景分、组名名词短语、关于收尾；
        // 「常用/分类/高级」兜底组解散（0.6.0）。
        // ---- 连接 ----
        PrefSectionLabel(stringResource(R.string.settings_group_connection))
        MxCard(modifier = Modifier.fillMaxWidth(), contentPadding = 0.dp) {
            var startOnBoot by remember { mutableStateOf(Settings.startOnBoot) }
            PrefToggleRow(
                title = stringResource(R.string.settings_start_on_boot_title),
                help = stringResource(R.string.settings_start_on_boot_desc),
                checked = startOnBoot,
                onChange = {
                    startOnBoot = it
                    Settings.startOnBoot = it
                },
            )
            PrefNavRow(
                title = stringResource(R.string.settings_cat_connection_core),
                value = when (Settings.outboundMode) {
                    com.interstellar.proxy.data.config.ConfigBuilder.OutboundMode.GLOBAL ->
                        stringResource(R.string.settings_mode_global)
                    com.interstellar.proxy.data.config.ConfigBuilder.OutboundMode.DIRECT ->
                        stringResource(R.string.rule_action_direct)
                    else -> stringResource(R.string.settings_mode_rule)
                },
                onClick = { onOpen(SettingsSubPage.ConnectionCore) },
            )
        }

        Spacer(Modifier.height(12.dp))

        // ---- 订阅设置（0.7.1 改二级页：一级只留导航行+摘要，
        // 配置模式/合并/自动更新整块下沉子页，不再平铺占大半屏）----
        PrefSectionLabel(stringResource(R.string.subs_settings_title))
        MxCard(modifier = Modifier.fillMaxWidth(), contentPadding = 0.dp) {
            val subsViewModel: AppViewModel = viewModel()
            val subscriptions by subsViewModel.subscriptions.collectAsState()
            val mixEnabled by subsViewModel.mixEnabled.collectAsState()
            val mixIds by subsViewModel.mixSubscriptionIds.collectAsState()
            val activeId by subsViewModel.activeSubscriptionId.collectAsState()
            val intervalLabel = when (Settings.autoUpdateIntervalHours) {
                1 -> stringResource(R.string.subs_interval_hourly)
                12 -> stringResource(R.string.subs_interval_12h)
                24 -> stringResource(R.string.subs_interval_daily)
                else -> stringResource(R.string.subs_interval_6h)
            }
            val summary = buildString {
                if (mixEnabled) {
                    append("Mix · ")
                    append(stringResource(R.string.subs_mix_checked_count, mixIds.size, subscriptions.size))
                } else {
                    append(subscriptions.firstOrNull { it.id == activeId }?.name ?: "—")
                }
                append(" · ")
                append(stringResource(R.string.subs_auto_update_title))
                append(" ")
                append(
                    if (Settings.autoUpdateEnabled) intervalLabel
                    else stringResource(R.string.dash_scope_off),
                )
            }
            PrefNavRow(
                title = stringResource(R.string.subs_settings_title),
                desc = summary,
                onClick = { onOpen(SettingsSubPage.SubscriptionSettings) },
            )
        }

        Spacer(Modifier.height(12.dp))

        // ---- 外观与语言（深浅色跟随系统，只留主题色与语言）----
        PrefSectionLabel(stringResource(R.string.settings_group_appearance_language))
        MxCard(modifier = Modifier.fillMaxWidth(), contentPadding = 0.dp) {
            PrefNavRow(
                title = stringResource(R.string.settings_section_appearance),
                value = Accents.presets.firstOrNull { it.id == Accents.selectedId }
                    ?.let { stringResource(it.labelRes) },
                onClick = { onOpen(SettingsSubPage.Appearance) },
            )
        }

        Spacer(Modifier.height(12.dp))

        // ---- 数据与安全 ----
        PrefSectionLabel(stringResource(R.string.settings_group_data_security))
        MxCard(modifier = Modifier.fillMaxWidth(), contentPadding = 0.dp) {
            PrefNavRow(
                title = stringResource(R.string.settings_cat_data_backup),
                value = if (Settings.webdavUrl.isBlank()) {
                    stringResource(R.string.settings_not_set)
                } else {
                    Settings.webdavUrl
                },
                onClick = { onOpen(SettingsSubPage.DataBackup) },
            )
            PrefNavRow(
                title = stringResource(R.string.settings_cat_security_lock),
                value = stringResource(
                    if (Settings.appLockEnabled) R.string.dash_scope_on else R.string.dash_scope_off,
                ),
                onClick = { onOpen(SettingsSubPage.SecurityLock) },
            )
        }

        Spacer(Modifier.height(12.dp))

        // ---- 通知与诊断（原「高级」按场景改名下沉）----
        PrefSectionLabel(stringResource(R.string.settings_group_notifications))
        MxCard(modifier = Modifier.fillMaxWidth(), contentPadding = 0.dp) {
            PrefNavRow(
                title = stringResource(R.string.settings_cat_advanced),
                onClick = { onOpen(SettingsSubPage.Advanced) },
            )
        }

        Spacer(Modifier.height(12.dp))

        // ---- 关于（收尾）----
        PrefSectionLabel(stringResource(R.string.settings_section_about))
        MxCard(modifier = Modifier.fillMaxWidth(), contentPadding = 0.dp) {
            PrefNavRow(
                title = stringResource(R.string.settings_section_about),
                desc = stringResource(R.string.settings_about_desc, BuildConfig.VERSION_NAME),
                onClick = { onOpen(SettingsSubPage.About) },
            )
        }

        DockScrollBottomSpacer()
    }
    }
} // ScrollTopChrome


/**
 * 订阅设置二级页（0.7.1）：原设置页一级平铺的配置模式 / 合并订阅 /
 * 自动更新整块下沉至此，按分组标准三组排卡；顶栏（居中标题 +
 * 返回玻璃钮 + 渐进模糊）由 MainActivity SubPageContainer 统一给，
 * 本页只排内容，顶部避让由容器统一加。
 */
@Composable
fun SubscriptionSettingsPage() {
    val subsViewModel: AppViewModel = viewModel()
    val subsContext = androidx.compose.ui.platform.LocalContext.current
    val subsColors = LocalInterstellarColors.current
    val subscriptions by subsViewModel.subscriptions.collectAsState()
    val mixEnabled by subsViewModel.mixEnabled.collectAsState()
    val mixIds by subsViewModel.mixSubscriptionIds.collectAsState()
    val useRawConfig by subsViewModel.useRawConfig.collectAsState()
    var autoUpdate by remember { mutableStateOf(Settings.autoUpdateEnabled) }
    var interval by remember { mutableStateOf(Settings.autoUpdateIntervalHours) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(topChromeClearance(64.dp) + 10.dp))
        PrefSectionLabel(stringResource(R.string.subs_config_mode_section))
        MxCard(modifier = Modifier.fillMaxWidth(), contentPadding = 0.dp) {
            MxToggleRow(
                title = stringResource(R.string.subs_use_raw_config_title),
                subtitle = when {
                    useRawConfig -> stringResource(R.string.subs_use_raw_config_on)
                    else -> stringResource(R.string.subs_use_raw_config_off)
                },
                help = stringResource(R.string.subs_use_raw_config_footer),
                checked = useRawConfig,
                onChange = { subsViewModel.setUseRawConfig(it) },
            )
        }
        Spacer(Modifier.height(12.dp))
        PrefSectionLabel(stringResource(R.string.subs_mix_section))
        MxCard(modifier = Modifier.fillMaxWidth(), contentPadding = 0.dp) {
            MxToggleRow(
                title = stringResource(R.string.subs_mix_title),
                subtitle = when {
                    useRawConfig -> stringResource(R.string.subs_mix_unavailable)
                    mixEnabled -> stringResource(R.string.subs_mix_checked_count, mixIds.size, subscriptions.size)
                    else -> null
                },
                help = stringResource(R.string.subs_mix_footer),
                checked = mixEnabled,
                enabled = !useRawConfig,
                onChange = { subsViewModel.setMixEnabled(it) },
            )
        }
        Spacer(Modifier.height(12.dp))
        PrefSectionLabel(stringResource(R.string.subs_auto_update_section))
        MxCard(modifier = Modifier.fillMaxWidth(), contentPadding = 0.dp) {
            MxToggleRow(
                title = stringResource(R.string.subs_auto_update_title),
                help = stringResource(R.string.subs_auto_update_footer),
                checked = autoUpdate,
                onChange = {
                    autoUpdate = it
                    Settings.autoUpdateEnabled = it
                    UpdateWorker.reschedule(subsContext)
                },
            )
            if (autoUpdate) {
                // 档位型数值竖排勾选行（§4.3），不用横排分段条
                Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp)) {
                    listOf(
                        1 to stringResource(R.string.subs_interval_hourly),
                        6 to stringResource(R.string.subs_interval_6h),
                        12 to stringResource(R.string.subs_interval_12h),
                        24 to stringResource(R.string.subs_interval_daily),
                    ).forEach { (hours, label) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clickable {
                                    interval = hours
                                    Settings.autoUpdateIntervalHours = hours
                                    UpdateWorker.reschedule(subsContext)
                                }
                                .padding(vertical = 6.dp),
                        ) {
                            Text(
                                text = label,
                                fontSize = 15.sp,
                                color = subsColors.text,
                                modifier = Modifier.weight(1f),
                            )
                            if (interval == hours) {
                                Text(
                                    text = "✓",
                                    color = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.primary,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }
        DockScrollBottomSpacer()
    }
}

/** 外观二级页：主题色与语言（主题模式留一级页常用区）。 */
@Composable
fun AppearanceSettingsPage() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(topChromeClearance(64.dp) + 10.dp))

        PrefSectionLabel(stringResource(R.string.settings_section_appearance))
        MxCard(modifier = Modifier.fillMaxWidth(), contentPadding = 0.dp) {
            PrefSwatchRow(
                title = stringResource(R.string.settings_accent_title),
                help = stringResource(R.string.settings_accent_desc),
            )
            var appLanguage by remember { mutableStateOf(Settings.appLanguage) }
            PrefSegRow(
                title = androidx.compose.ui.res.stringResource(R.string.settings_language_title),
                help = androidx.compose.ui.res.stringResource(R.string.settings_language_desc),
                items = listOf(
                    androidx.compose.ui.res.stringResource(R.string.settings_language_system),
                    "中文",
                    "English",
                ),
                selected = listOf(
                    com.interstellar.proxy.ktx.AppLanguage.SYSTEM,
                    com.interstellar.proxy.ktx.AppLanguage.CHINESE,
                    com.interstellar.proxy.ktx.AppLanguage.ENGLISH,
                ).indexOf(appLanguage).coerceAtLeast(0),
                onSelect = { index ->
                    val value = listOf(
                        com.interstellar.proxy.ktx.AppLanguage.SYSTEM,
                        com.interstellar.proxy.ktx.AppLanguage.CHINESE,
                        com.interstellar.proxy.ktx.AppLanguage.ENGLISH,
                    )[index]
                    appLanguage = value
                    Settings.appLanguage = value
                    // swap LocalContext (localized resources) under the tree —
                    // in-place string swap, no activity recreate / flash
                    onLanguageChanged?.invoke()
                },
            )
        }

        DockScrollBottomSpacer()
    }
}

/** 连接与内核二级页：分流全组 + 连通性检查 / VPN 阻断。 */
@Composable
fun ConnectionSettingsPage(
    onOpen: (SettingsSubPage) -> Unit,
    onSplitRulesEnabled: (Boolean) -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(topChromeClearance(64.dp) + 10.dp))

        // ---- 分流（本页是分流配置的唯一入口）----
        PrefSectionLabel(stringResource(R.string.settings_section_split))
        MxCard(modifier = Modifier.fillMaxWidth(), contentPadding = 0.dp) {
            var splitMaster by remember { mutableStateOf(Settings.splitRulesEnabled) }
            val hasEnabledRules = CustomRulesStore.rules.any { it.enabled }
            val splitActive = hasEnabledRules && splitMaster &&
                Settings.outboundMode == com.interstellar.proxy.data.config.ConfigBuilder.OutboundMode.RULE
            PrefToggleRow(
                title = stringResource(R.string.nodes_split_rules_title),
                desc = when {
                    !hasEnabledRules -> stringResource(R.string.nodes_split_rules_no_rules)
                    splitActive -> stringResource(R.string.nodes_split_rules_active)
                    else -> stringResource(R.string.nodes_split_rules_off)
                },
                checked = splitMaster,
                onChange = {
                    splitMaster = it
                    onSplitRulesEnabled(it)
                },
            )
            PrefNavRow(
                title = stringResource(R.string.settings_per_app_title),
                help = stringResource(R.string.settings_per_app_desc),
                value = when {
                    !Settings.perAppProxyEnabled -> stringResource(R.string.settings_per_app_disabled)
                    Settings.perAppProxyMode == Settings.PER_APP_PROXY_INCLUDE ->
                        stringResource(R.string.settings_per_app_whitelist_count, Settings.perAppProxyList.size)
                    else ->
                        stringResource(R.string.settings_per_app_blacklist_count, Settings.perAppProxyList.size)
                },
                onClick = { onOpen(SettingsSubPage.PerApp) },
            )
            PrefNavRow(
                title = stringResource(R.string.settings_subpage_proxy),
                help = stringResource(R.string.settings_routing_desc),
                value = when (Settings.outboundMode) {
                    com.interstellar.proxy.data.config.ConfigBuilder.OutboundMode.GLOBAL ->
                        stringResource(R.string.settings_mode_global)
                    com.interstellar.proxy.data.config.ConfigBuilder.OutboundMode.DIRECT ->
                        stringResource(R.string.rule_action_direct)
                    else -> stringResource(R.string.settings_mode_rule)
                },
                onClick = { onOpen(SettingsSubPage.Proxy) },
            )
            val dnsTotal = DnsOverridesStore.entries.size
            val dnsOn = DnsOverridesStore.entries.count { it.enabled }
            PrefNavRow(
                title = stringResource(R.string.settings_subpage_dns),
                help = stringResource(R.string.settings_dns_desc),
                value = when {
                    dnsTotal == 0 -> stringResource(R.string.settings_not_set)
                    else -> stringResource(R.string.settings_enabled_count, dnsOn)
                },
                onClick = { onOpen(SettingsSubPage.Dns) },
            )
        }

        Spacer(Modifier.height(16.dp))

        // ---- 连接行为 ----
        PrefSectionLabel(stringResource(R.string.settings_subpage_connections))
        MxCard(modifier = Modifier.fillMaxWidth(), contentPadding = 0.dp) {
            var connCheck by remember { mutableStateOf(Settings.connectivityCheckOnConnect) }
            PrefToggleRow(
                title = stringResource(R.string.settings_conn_check_title),
                help = stringResource(R.string.settings_conn_check_desc),
                checked = connCheck,
                onChange = {
                    connCheck = it
                    Settings.connectivityCheckOnConnect = it
                },
            )
            var vpnBlocking by remember { mutableStateOf(Settings.vpnBlocking) }
            PrefToggleRow(
                title = stringResource(R.string.settings_vpn_blocking_title),
                help = stringResource(R.string.settings_vpn_blocking_desc),
                checked = vpnBlocking,
                onChange = {
                    vpnBlocking = it
                    Settings.vpnBlocking = it
                },
            )
        }

        DockScrollBottomSpacer()
    }
}

/** 安全与应用锁二级页：应用锁 + 始终开启的 VPN（系统侧锁定）。 */
@Composable
fun SecuritySettingsPage() {
    val context = androidx.compose.ui.platform.LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(topChromeClearance(64.dp) + 10.dp))

        PrefSectionLabel(stringResource(R.string.settings_cat_security_lock))
        MxCard(modifier = Modifier.fillMaxWidth(), contentPadding = 0.dp) {
            var appLock by remember { mutableStateOf(Settings.appLockEnabled) }
            PrefToggleRow(
                title = stringResource(R.string.settings_app_lock_title),
                help = stringResource(R.string.settings_app_lock_desc),
                checked = appLock,
                onChange = {
                    appLock = it
                    Settings.appLockEnabled = it
                    if (!it) com.interstellar.proxy.ui.AppLock.unlockedThisSession = true
                },
            )
            PrefNavRow(
                title = stringResource(R.string.settings_always_on_vpn_title),
                help = stringResource(R.string.settings_always_on_vpn_desc),
                onClick = {
                    runCatching {
                        context.startActivity(android.content.Intent(android.provider.Settings.ACTION_VPN_SETTINGS))
                    }
                },
            )
        }

        DockScrollBottomSpacer()
    }
}

/** 数据与备份二级页：本地导出 / 导入 + WebDAV 同步。 */
@Composable
fun DataBackupSettingsPage() {
    val colors = LocalInterstellarColors.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val appViewModel: AppViewModel = viewModel()
    var backupMessage by remember { mutableStateOf<String?>(null) }
    val backupScope = rememberCoroutineScope()
    var showWebdav by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val body = SettingsBackup.encode(SettingsBackup.export())
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(body.toByteArray(Charsets.UTF_8))
            } ?: error("openOutputStream")
            backupMessage = context.getString(R.string.settings_backup_export_ok)
        }.onFailure {
            backupMessage = context.getString(
                R.string.settings_backup_export_failed,
                it.message ?: "",
            )
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val text = context.contentResolver.openInputStream(uri)?.use { inp ->
                inp.readBytes().toString(Charsets.UTF_8)
            } ?: error("openInputStream")
            val payload = SettingsBackup.decode(text)
            appViewModel.applyLocalBackup(payload)
            Accents.select(payload.accentId)
            onThemeChanged?.invoke()
            onLanguageChanged?.invoke()
            UpdateWorker.reschedule(context)
            backupMessage = context.getString(R.string.settings_backup_import_ok)
        }.onFailure {
            val msg = if (it is IllegalArgumentException) {
                context.getString(R.string.settings_backup_invalid)
            } else {
                context.getString(R.string.settings_backup_import_failed, it.message ?: "")
            }
            backupMessage = msg
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(topChromeClearance(64.dp) + 10.dp))

        // ---- 备份与恢复 ----
        PrefSectionLabel(
            stringResource(R.string.settings_backup_section),
            help = stringResource(R.string.settings_backup_export_desc),
        )
        MxCard(modifier = Modifier.fillMaxWidth(), contentPadding = 0.dp) {
            PrefNavRow(
                title = stringResource(R.string.settings_backup_export_title),
                help = stringResource(R.string.settings_backup_export_desc),
                onClick = {
                    val stamp = java.text.SimpleDateFormat(
                        "yyyyMMdd-HHmm",
                        java.util.Locale.getDefault(),
                    ).format(java.util.Date())
                    exportLauncher.launch("satelite-one-backup-$stamp.json")
                },
            )
            PrefNavRow(
                title = stringResource(R.string.settings_backup_import_title),
                help = stringResource(R.string.settings_backup_import_desc),
                onClick = {
                    importLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                },
            )
            PrefNavRow(
                title = stringResource(R.string.settings_webdav_title),
                help = stringResource(R.string.settings_webdav_desc),
                value = if (Settings.webdavUrl.isBlank()) {
                    stringResource(R.string.settings_not_set)
                } else {
                    Settings.webdavUrl
                },
                onClick = { showWebdav = true },
            )
        }
        if (showWebdav) {
            var url by remember { mutableStateOf(Settings.webdavUrl) }
            var user by remember { mutableStateOf(Settings.webdavUser) }
            var pass by remember { mutableStateOf(Settings.webdavPassword) }
            var busy by remember { mutableStateOf(false) }
            MxDialog(
                show = true,
                onDismissRequest = { if (!busy) showWebdav = false },
                title = stringResource(R.string.settings_webdav_title),
        actions = {
                // 标准对话框钮行（§7.3）：旧版是裸文字「保存/上传/下载」约 35dp、且无取消钮
                MxDialogActions {
                    MxButton(
                        text = stringResource(R.string.subs_cancel),
                        modifier = Modifier.weight(1f),
                        enabled = !busy,
                        onClick = { showWebdav = false },
                    )
                    MxButton(
                        text = stringResource(R.string.settings_webdav_save),
                        style = MxButtonStyle.Primary,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            Settings.webdavUrl = url.trim()
                            Settings.webdavUser = user
                            Settings.webdavPassword = pass
                            showWebdav = false
                        },
                    )
                }
                Spacer(Modifier.height(12.dp))
                MxDialogActions {
                    MxButton(
                        text = stringResource(R.string.settings_webdav_upload),
                        modifier = Modifier.weight(1f),
                        enabled = !busy,
                        onClick = {
                            Settings.webdavUrl = url.trim()
                            Settings.webdavUser = user
                            Settings.webdavPassword = pass
                            busy = true
                            backupScope.launch {
                                val msg = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val body = SettingsBackup.encode(SettingsBackup.export())
                                        WebDavClient.upload(
                                            Settings.webdavUrl,
                                            Settings.webdavUser,
                                            Settings.webdavPassword,
                                            "satelite-one-backup.json",
                                            body,
                                        )
                                        context.getString(R.string.settings_webdav_upload_ok)
                                    }.getOrElse {
                                        context.getString(
                                            R.string.settings_webdav_failed,
                                            it.message ?: "",
                                        )
                                    }
                                }
                                backupMessage = msg
                                busy = false
                                showWebdav = false
                            }
                        },
                    )
                    MxButton(
                        text = stringResource(R.string.settings_webdav_download),
                        modifier = Modifier.weight(1f),
                        enabled = !busy,
                        onClick = {
                            Settings.webdavUrl = url.trim()
                            Settings.webdavUser = user
                            Settings.webdavPassword = pass
                            busy = true
                            backupScope.launch {
                                val result = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val raw = WebDavClient.download(
                                            Settings.webdavUrl,
                                            Settings.webdavUser,
                                            Settings.webdavPassword,
                                            "satelite-one-backup.json",
                                        )
                                        SettingsBackup.decode(raw)
                                    }
                                }
                                result.onSuccess { payload ->
                                    appViewModel.applyLocalBackup(payload)
                                    backupMessage = context.getString(R.string.settings_webdav_download_ok)
                                }.onFailure {
                                    backupMessage = context.getString(
                                        R.string.settings_webdav_failed,
                                        it.message ?: "",
                                    )
                                }
                                busy = false
                                showWebdav = false
                            }
                        },
                    )
                }
        },
            ) {
                MxTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = stringResource(R.string.settings_webdav_url),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                MxTextField(
                    value = user,
                    onValueChange = { user = it },
                    label = stringResource(R.string.settings_webdav_user),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                MxTextField(
                    value = pass,
                    onValueChange = { pass = it },
                    label = stringResource(R.string.settings_webdav_password),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
            }
        }
        backupMessage?.let { msg ->
            Text(
                msg,
                color = colors.textSecondary,
                fontSize = 12.sp,
                // 与卡片边缘成线：页面横边距 16 已在外层，自身不再叠 14dp 缩进
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        DockScrollBottomSpacer()
    }
}

/** 高级二级页：通知与状态文案、诊断入口、电池优化豁免。 */
@Composable
fun AdvancedSettingsPage(
    onOpen: (SettingsSubPage) -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    // 悬浮筛选胶囊行（§6.10 长子页）：三组锚点跳转 + 选中跟随。
    // 本页在子页容器内、无内容采样供给，胶囊走非采样磨砂（§6.2）。
    val advScroll = rememberScrollState()
    val advAnchors = remember { mutableStateMapOf<Int, Int>() }
    val advScope = rememberCoroutineScope()
    val advLabels = listOf(
        stringResource(R.string.settings_section_status_copy),
        stringResource(R.string.settings_section_diagnostics),
        stringResource(R.string.settings_section_system),
    )
    val advSelected = advLabels.indices.lastOrNull { i ->
        (advAnchors[i] ?: Int.MAX_VALUE) <= advScroll.value + 8
    } ?: 0
    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(advScroll)
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(topChromeClearance(64.dp) + 10.dp))

        // ---- 通知与快捷开关 ----
        PrefSectionLabel(
            stringResource(R.string.settings_section_status_copy),
            modifier = Modifier.onGloballyPositioned {
                advAnchors[0] = it.positionInParent().y.roundToInt()
            },
            help = stringResource(R.string.settings_status_copy_placeholders) + "\n\n" +
                stringResource(R.string.settings_status_copy_placeholders_desc),
        )
        MxCard(modifier = Modifier.fillMaxWidth(), contentPadding = 0.dp) {
            var dynamicNotification by remember { mutableStateOf(Settings.dynamicNotification) }
            var titleTpl by remember { mutableStateOf(Settings.notificationTitleTemplate) }
            var bodyTpl by remember { mutableStateOf(Settings.notificationBodyTemplate) }
            var tileLabelTpl by remember { mutableStateOf(Settings.tileLabelTemplate) }
            var tileSubtitleTpl by remember { mutableStateOf(Settings.tileSubtitleTemplate) }
            var editingTpl by remember { mutableStateOf<String?>(null) }
            PrefToggleRow(
                title = stringResource(R.string.settings_dynamic_notification_title),
                help = stringResource(R.string.settings_dynamic_notification_desc),
                checked = dynamicNotification,
                onChange = {
                    dynamicNotification = it
                    Settings.dynamicNotification = it
                },
            )
            fun tplValue(raw: String) =
                raw.trim().ifBlank { null }
            PrefNavRow(
                title = stringResource(R.string.settings_notification_title_tpl),
                value = tplValue(titleTpl) ?: stringResource(R.string.settings_tpl_unset),
                onClick = { editingTpl = "title" },
            )
            PrefNavRow(
                title = stringResource(R.string.settings_notification_body_tpl),
                value = tplValue(bodyTpl) ?: stringResource(R.string.settings_tpl_unset),
                onClick = { editingTpl = "body" },
            )
            PrefNavRow(
                title = stringResource(R.string.settings_tile_label_tpl),
                value = tplValue(tileLabelTpl) ?: stringResource(R.string.settings_tpl_unset),
                onClick = { editingTpl = "tileLabel" },
            )
            PrefNavRow(
                title = stringResource(R.string.settings_tile_subtitle_tpl),
                value = tplValue(tileSubtitleTpl) ?: stringResource(R.string.settings_tpl_unset),
                onClick = { editingTpl = "tileSubtitle" },
            )
            val previewStatus = stringResource(R.string.status_started)
            val previewValues = StatusCopyTemplates.snapshot(context, previewStatus)
            val previewTitle = StatusCopyTemplates.titleOrDefault(
                titleTpl,
                previewValues,
                stringResource(R.string.app_tagline),
            )
            val previewBody = StatusCopyTemplates.bodyOrDefault(
                bodyTpl,
                previewValues,
                if (dynamicNotification) {
                    "${previewValues["up"]} ↑  ${previewValues["down"]} ↓"
                } else {
                    previewStatus
                },
            )
            val previewTileLabel = StatusCopyTemplates.titleOrDefault(
                tileLabelTpl,
                previewValues,
                stringResource(R.string.app_name),
            )
            val previewTileSub = StatusCopyTemplates.bodyOrDefault(
                tileSubtitleTpl,
                previewValues,
                previewStatus,
            )
            PrefRowShell(
                title = stringResource(R.string.settings_status_copy_preview_title),
                desc = listOf(previewTitle, previewBody, previewTileLabel, previewTileSub).joinToString("\n"),
            ) {}
            PrefNavRow(
                title = stringResource(R.string.settings_status_copy_reset),
                onClick = {
                    titleTpl = ""
                    bodyTpl = ""
                    tileLabelTpl = ""
                    tileSubtitleTpl = ""
                    Settings.notificationTitleTemplate = ""
                    Settings.notificationBodyTemplate = ""
                    Settings.tileLabelTemplate = ""
                    Settings.tileSubtitleTemplate = ""
                },
            )
            val editKey = editingTpl
            if (editKey != null) {
                var draft by remember(editKey) {
                    mutableStateOf(
                        when (editKey) {
                            "title" -> titleTpl
                            "body" -> bodyTpl
                            "tileLabel" -> tileLabelTpl
                            else -> tileSubtitleTpl
                        },
                    )
                }
                val editTitle = when (editKey) {
                    "title" -> stringResource(R.string.settings_notification_title_tpl)
                    "body" -> stringResource(R.string.settings_notification_body_tpl)
                    "tileLabel" -> stringResource(R.string.settings_tile_label_tpl)
                    else -> stringResource(R.string.settings_tile_subtitle_tpl)
                }
                MxDialog(
                    show = true,
                    onDismissRequest = { editingTpl = null },
                    title = editTitle,
                    actions = {
                        MxDialogActions {
                            MxButton(
                                text = stringResource(R.string.subs_cancel),
                                modifier = Modifier.weight(1f),
                                onClick = { editingTpl = null },
                            )
                            MxButton(
                                text = stringResource(R.string.subs_save),
                                style = MxButtonStyle.Primary,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    when (editKey) {
                                        "title" -> {
                                            titleTpl = draft
                                            Settings.notificationTitleTemplate = draft
                                        }
                                        "body" -> {
                                            bodyTpl = draft
                                            Settings.notificationBodyTemplate = draft
                                        }
                                        "tileLabel" -> {
                                            tileLabelTpl = draft
                                            Settings.tileLabelTemplate = draft
                                        }
                                        else -> {
                                            tileSubtitleTpl = draft
                                            Settings.tileSubtitleTemplate = draft
                                        }
                                    }
                                    editingTpl = null
                                },
                            )
                        }
                    },
                ) {
                    MxTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        label = editTitle,
                        singleLine = editKey != "body",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))

        // ---- 诊断 ----
        PrefSectionLabel(
            stringResource(R.string.settings_section_diagnostics),
            modifier = Modifier.onGloballyPositioned {
                advAnchors[1] = it.positionInParent().y.roundToInt()
            },
        )
        MxCard(modifier = Modifier.fillMaxWidth(), contentPadding = 0.dp) {
            PrefNavRow(
                title = stringResource(R.string.settings_subpage_connections),
                help = stringResource(R.string.conn_empty),
                onClick = { onOpen(SettingsSubPage.Connections) },
            )
            PrefNavRow(
                title = stringResource(R.string.settings_subpage_logs),
                help = stringResource(R.string.settings_logs_desc),
                onClick = { onOpen(SettingsSubPage.Logs) },
            )
        }

        Spacer(Modifier.height(16.dp))

        // ---- 系统 ----
        PrefSectionLabel(
            stringResource(R.string.settings_section_system),
            modifier = Modifier.onGloballyPositioned {
                advAnchors[2] = it.positionInParent().y.roundToInt()
            },
        )
        val activity = androidx.compose.ui.platform.LocalView.current.context
        var batteryIgnored by remember {
            mutableStateOf(isIgnoringBatteryOptimizations(context))
        }
        val lifecycleOwner = activity as? androidx.activity.ComponentActivity
        DisposableEffect(lifecycleOwner) {
            val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                    batteryIgnored = isIgnoringBatteryOptimizations(context)
                }
            }
            lifecycleOwner?.lifecycle?.addObserver(observer)
            onDispose { lifecycleOwner?.lifecycle?.removeObserver(observer) }
        }
        MxCard(modifier = Modifier.fillMaxWidth(), contentPadding = 0.dp) {
            PrefNavRow(
                title = stringResource(R.string.settings_battery_title),
                // 说明收进 ?（0.8.2），副标题只留状态值（value）
                help = if (batteryIgnored) {
                    stringResource(R.string.settings_battery_desc_ignored)
                } else {
                    stringResource(R.string.settings_battery_desc_request)
                },
                value = if (batteryIgnored) stringResource(R.string.settings_battery_exempted) else null,
                onClick = {
                    runCatching {
                        val packageUri = android.net.Uri.parse("package:" + context.packageName)
                        context.startActivity(
                            if (batteryIgnored) {
                                android.content.Intent(
                                    android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    packageUri,
                                )
                            } else {
                                android.content.Intent(
                                    android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                    packageUri,
                                )
                            },
                        )
                    }
                },
            )
        }

        DockScrollBottomSpacer()
        Spacer(Modifier.height(48.dp))
    }
    FloatingFilterChips(
        labels = advLabels,
        selectedIndex = advSelected,
        onSelect = { i ->
            val target = advAnchors[i] ?: return@FloatingFilterChips
            advScope.launch {
                if (GlassDegrade.reduceMotion) advScroll.scrollTo(target)
                else advScroll.animateScrollTo(target)
            }
        },
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = LocalDockBottomInset.current - 8.dp),
    )
    }
}


/** 分组小标题竖条款（规范 §4.1，0.6.0 与魔方对齐）：主色竖条 + 14sp Medium。 */
@Composable
private fun PrefSectionLabel(text: String, help: String? = null, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.padding(start = 4.dp, end = 4.dp, top = 0.dp, bottom = 8.dp),
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(14.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.primary),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text,
            color = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.onBackground,
            fontSize = 14.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (!help.isNullOrBlank()) {
            MxHelpIcon(text = help, title = text)
        }
    }
}

/** Small capsule action chip for trailing slots (same style as 规则文件's 更新). */
@Composable
private fun CapsuleAction(text: String, accent: androidx.compose.ui.graphics.Color, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(accent.copy(alpha = 0.13f))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(50))
            .heightIn(min = 40.dp)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(
            text,
            color = accent,
            fontSize = 13.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
        )
    }
}

@Composable
private fun PrefRowShell(
    title: String,
    desc: String? = null,
    help: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit,
) {
    val colors = LocalInterstellarColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            MxTitleWithHelp(
                title = title,
                help = help,
                color = colors.text,
                fontSize = 16.sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
            )
            if (!desc.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    desc,
                    color = colors.textTertiary,
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        trailing()
    }
}

@Composable
private fun PrefToggleRow(
    title: String,
    desc: String? = null,
    help: String? = null,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    // 整行点按与拨开关同效（§4.3）
    PrefRowShell(title = title, desc = desc, help = help, onClick = { onChange(!checked) }) {
        MxSwitch(checked = checked, onChange = onChange)
    }
}

@Composable
private fun PrefSegRow(
    title: String,
    desc: String? = null,
    help: String? = null,
    items: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    // 标题和说明放在分段控件上方。若放进 Row 与
    // TabRowWithContour（内部 fillMaxWidth）并排，标题会被挤成竖排。
    val colors = LocalInterstellarColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        MxTitleWithHelp(
            title = title,
            help = help,
            color = colors.text,
            fontSize = 16.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
        )
        if (!desc.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                desc,
                color = colors.textTertiary,
                fontSize = 12.sp,
                lineHeight = 15.sp,
            )
        }
        // 设置类单选竖排勾选行（§4.3）：一选项一行、整行可点、
        // 选中行尾主色对勾；不许横排分段条做设置单选。
        items.forEachIndexed { index, item ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable { onSelect(index) }
                    .padding(vertical = 6.dp),
            ) {
                Text(
                    text = item,
                    color = colors.text,
                    fontSize = 15.sp,
                    modifier = Modifier.weight(1f),
                )
                if (index == selected) {
                    Text(
                        text = "✓",
                        color = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.primary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun PrefNavRow(
    title: String,
    desc: String? = null,
    help: String? = null,
    value: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val colors = LocalInterstellarColors.current
    PrefRowShell(title = title, desc = desc, help = help, onClick = onClick) {
        if (value != null) {
            Text(
                value,
                color = colors.textTertiary,
                fontSize = 14.sp,
                maxLines = 1,
            )
            if (onClick != null) Spacer(Modifier.width(6.dp))
        }
        if (onClick != null) {
            Text("›", color = colors.textTertiary, fontSize = 20.sp)
        }
    }
}

/** Macaron accent dots; the selected one grows and gains a ring. */
@Composable
private fun PrefSwatchRow(title: String, help: String? = null) {
    val colors = LocalInterstellarColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        MxTitleWithHelp(
            title = title,
            help = help,
            color = colors.text,
            fontSize = 15.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
        )
        Spacer(Modifier.height(12.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Accents.presets.forEach { preset ->
                AccentDot(
                    preset = preset,
                    selected = Accents.selectedId == preset.id,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun AccentDot(preset: Accents.Preset, selected: Boolean, modifier: Modifier = Modifier) {
    val colors = LocalInterstellarColors.current
    val scale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.94f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 420f),
        label = "accentDotScale",
    )
    val ringAlpha by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = tween(160),
        label = "accentDotRing",
    )
    val light = 0.2126f * colors.bg.red + 0.7152f * colors.bg.green + 0.0722f * colors.bg.blue > 0.5f
    Box(
        modifier = modifier
            .clickable { Accents.select(preset.id) },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .graphicsLayer { alpha = ringAlpha }
                        .clip(CircleShape)
                        .border(1.6.dp, colors.textTertiary, CircleShape),
                )
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(CircleShape)
                        .background(if (light) preset.light else preset.dark),
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                androidx.compose.ui.res.stringResource(preset.labelRes),
                color = if (selected) colors.text else colors.textTertiary,
                fontSize = 11.sp,
                maxLines = 1,
            )
        }
    }
}

/**
 * 分流专用设置页: 路由模式、规则细则、自定义规则入口与规则文件。
 * 应用分流名单在设置主页进入 PerApp 页编辑，不在此重复。
 * 首页的「路由模式」芯片跳到这里做实际修改（首页只报状态）。
 */
@Composable
fun ProxySettingsPage(viewModel: com.interstellar.proxy.ui.AppViewModel, onOpen: (SettingsSubPage) -> Unit) {
    val colors = LocalInterstellarColors.current
    val routingMode by viewModel.routingMode.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(topChromeClearance(64.dp) + 10.dp))

        // ---- 路由模式 ----
        PrefSectionLabel(stringResource(R.string.settings_routing_mode))
        MxCard(modifier = Modifier.fillMaxWidth(), contentPadding = 0.dp) {
            val modes = listOf(
                "rule" to stringResource(R.string.settings_mode_rule),
                "global" to stringResource(R.string.settings_mode_global),
                "direct" to stringResource(R.string.rule_action_direct),
            )
            PrefSegRow(
                title = stringResource(R.string.settings_mode_title),
                help = stringResource(R.string.settings_mode_desc) + "\n\n" +
                    stringResource(R.string.settings_routing_mode_footer),
                items = modes.map { it.second },
                selected = modes.indexOfFirst { it.first == routingMode }.coerceAtLeast(0),
                onSelect = { i -> viewModel.setClashMode(modes[i].first) },
            )
        }

        Spacer(Modifier.height(16.dp))

        // ---- 规则细则 ----
        PrefSectionLabel(
            stringResource(R.string.settings_rule_details),
            help = stringResource(R.string.settings_whitelist_mode_footer),
        )
        MxCard(modifier = Modifier.fillMaxWidth(), contentPadding = 0.dp) {
            var bypassLan by remember { mutableStateOf(Settings.bypassLanEnabled) }
            var bypassCn by remember { mutableStateOf(Settings.bypassCnEnabled) }
            var overseasProxy by remember { mutableStateOf(Settings.overseasProxyEnabled) }
            var fallbackDirect by remember { mutableStateOf(Settings.fallbackDirectEnabled) }
            var adBlock by remember { mutableStateOf(Settings.adBlockEnabled) }
            var regionGroups by remember { mutableStateOf(Settings.regionGroupsEnabled) }
            PrefToggleRow(
                title = stringResource(R.string.settings_bypass_lan_title),
                help = stringResource(R.string.settings_bypass_lan_desc),
                checked = bypassLan,
                onChange = {
                    bypassLan = it
                    Settings.bypassLanEnabled = it
                    viewModel.refreshProxyConfig()
                },
            )
            PrefToggleRow(
                title = stringResource(R.string.settings_bypass_cn_title),
                help = stringResource(R.string.settings_bypass_cn_desc),
                checked = bypassCn,
                onChange = {
                    bypassCn = it
                    Settings.bypassCnEnabled = it
                    viewModel.refreshProxyConfig()
                },
            )
            PrefToggleRow(
                title = stringResource(R.string.settings_overseas_proxy_title),
                help = stringResource(R.string.settings_overseas_proxy_desc),
                checked = overseasProxy,
                onChange = {
                    overseasProxy = it
                    Settings.overseasProxyEnabled = it
                    viewModel.refreshProxyConfig()
                },
            )
            PrefSegRow(
                title = stringResource(R.string.settings_fallback_title),
                help = stringResource(R.string.settings_fallback_desc),
                items = listOf(
                    stringResource(R.string.rule_action_proxy),
                    stringResource(R.string.rule_action_direct),
                ),
                selected = if (fallbackDirect) 1 else 0,
                onSelect = { i ->
                    fallbackDirect = i == 1
                    Settings.fallbackDirectEnabled = i == 1
                    viewModel.refreshProxyConfig()
                },
            )
            PrefToggleRow(
                title = stringResource(R.string.settings_adblock_title),
                help = stringResource(R.string.settings_adblock_desc),
                checked = adBlock,
                onChange = {
                    adBlock = it
                    Settings.adBlockEnabled = it
                    viewModel.refreshProxyConfig()
                },
            )
            PrefToggleRow(
                title = stringResource(R.string.settings_region_groups_title),
                help = stringResource(R.string.settings_region_groups_desc),
                checked = regionGroups,
                onChange = {
                    regionGroups = it
                    Settings.regionGroupsEnabled = it
                    viewModel.refreshProxyConfig()
                },
            )
        }
        Spacer(Modifier.height(16.dp))

        // ---- 规则入口 ----
        PrefSectionLabel(stringResource(R.string.settings_subpage_rules))
        MxCard(modifier = Modifier.fillMaxWidth(), contentPadding = 0.dp) {
            val ruleOn = com.interstellar.proxy.data.SimpleRulesStore.rules.count { it.enabled }
            PrefNavRow(
                title = stringResource(R.string.settings_subpage_rules),
                help = stringResource(R.string.settings_custom_rules_desc) + "\n\n" +
                    stringResource(R.string.settings_custom_rules_footer),
                value = if (ruleOn == 0) {
                    stringResource(R.string.settings_not_set)
                } else {
                    stringResource(R.string.settings_enabled_count, ruleOn)
                },
                onClick = { onOpen(SettingsSubPage.Rules) },
            )
        }

        Spacer(Modifier.height(16.dp))

        // ---- 规则文件 ----
        PrefSectionLabel(stringResource(R.string.settings_rule_files))
        MxCard(modifier = Modifier.fillMaxWidth(), contentPadding = 0.dp) {
            val updating by viewModel.ruleFilesUpdating.collectAsState()
            val updatedAt = Settings.ruleFilesUpdatedAt
            val lastUpdate = if (updatedAt > 0) {
                stringResource(
                    R.string.settings_rule_files_last_update,
                    java.text.SimpleDateFormat(
                        "yyyy-MM-dd HH:mm",
                        java.util.Locale.getDefault(),
                    ).format(java.util.Date(updatedAt)),
                )
            } else {
                stringResource(R.string.settings_rule_files_never_updated)
            }
            val filesKind = when (Settings.coreKind) {
                com.interstellar.proxy.core.CoreKind.MIHOMO ->
                    stringResource(R.string.settings_rule_files_geo_mihomo, Settings.coreKind.displayName)
                com.interstellar.proxy.core.CoreKind.XRAY ->
                    stringResource(R.string.settings_rule_files_geo_xray, Settings.coreKind.displayName)
                else ->
                    stringResource(R.string.settings_rule_files_srs, Settings.coreKind.displayName)
            }
            PrefRowShell(
                title = stringResource(R.string.settings_rule_files_update_title),
                help = stringResource(R.string.settings_rule_files_footer),
                desc = filesKind + "\n" + lastUpdate,
            ) {
                if (updating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = colors.primary,
                    )
                } else {
                    CapsuleAction(text = stringResource(R.string.settings_rule_files_update), accent = colors.primary) { viewModel.updateRuleFiles() }
                }
            }
        }
        DockScrollBottomSpacer()
    }
}
