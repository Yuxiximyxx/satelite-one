package com.interstellar.proxy.ui.pages

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.ui.res.painterResource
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
import android.widget.Toast
import com.interstellar.proxy.R
import com.interstellar.proxy.data.CustomRulesStore
import com.interstellar.proxy.data.DnsOverridesStore
import com.interstellar.proxy.data.Settings
import com.interstellar.proxy.data.WebDavClient
import com.interstellar.proxy.data.StatusCopyTemplates
import com.interstellar.proxy.data.net.AppUpdateChecker
import com.interstellar.proxy.ui.components.glass.LiquidGlassStatusCard
import com.interstellar.proxy.ui.components.miuix.MxButton
import com.interstellar.proxy.ui.components.miuix.MxButtonStyle
import com.interstellar.proxy.ui.components.miuix.MxCard
import com.interstellar.proxy.ui.components.miuix.MxDialog
import com.interstellar.proxy.ui.components.miuix.MxHelpIcon
import com.interstellar.proxy.ui.components.miuix.MxTitleWithHelp
import com.interstellar.proxy.ui.components.miuix.MxSegmented
import com.interstellar.proxy.ui.components.miuix.MxSwitch
import com.interstellar.proxy.ui.components.miuix.MxTextField
import com.interstellar.proxy.ui.components.miuix.MxTopBar
import com.interstellar.proxy.ui.components.miuix.TopBarProgressiveScrim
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

enum class SettingsSubPage { Settings, PerApp, Connections, Logs, Rules, Dns, Proxy }

/** Bottom-dock root tabs (satelite's navbar, phone layout). */
enum class MainTab { Home, Nodes, Subscriptions, Settings }

/** hiddify-style: phone uses 2 tabs (Home/Settings); these pages push in. */
@Composable
fun settingsSubPageTitle(page: SettingsSubPage): String = when (page) {
    SettingsSubPage.Settings -> stringResource(R.string.settings_title)
    SettingsSubPage.PerApp -> stringResource(R.string.settings_subpage_per_app)
    SettingsSubPage.Connections -> stringResource(R.string.settings_subpage_connections)
    SettingsSubPage.Logs -> stringResource(R.string.settings_subpage_logs)
    SettingsSubPage.Rules -> stringResource(R.string.settings_subpage_rules)
    SettingsSubPage.Dns -> stringResource(R.string.settings_subpage_dns)
    SettingsSubPage.Proxy -> stringResource(R.string.settings_subpage_proxy)
}

private fun isIgnoringBatteryOptimizations(context: android.content.Context): Boolean =
    (context.getSystemService(android.content.Context.POWER_SERVICE) as? android.os.PowerManager)
        ?.isIgnoringBatteryOptimizations(context.packageName) ?: false

/**
 * Settings per the reference design: uppercase kicker + big title,
 * sectioned glass cards with plain title/description rows (no icon
 * squares, no separators) and right-aligned controls.
 */
@Composable
fun SettingsPage(
    onOpen: (SettingsSubPage) -> Unit,
    onProxyChanged: () -> Unit = {},
    onSplitRulesEnabled: (Boolean) -> Unit = {},
) {
    val colors = LocalInterstellarColors.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val appViewModel: AppViewModel = viewModel()
    var themeMode by remember { mutableStateOf(Settings.themeMode) }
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
            themeMode = payload.themeMode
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

    fun normalizedTheme(): String = when (themeMode) {
        "aerospace" -> "dark"
        "day" -> "light"
        else -> themeMode
    }

    Box(modifier = Modifier.fillMaxSize()) {
    // §6.6：顶栏区渐进表面色 tint（非玻璃层）；与页面底色衔接，无横向分界实色带
    TopBarProgressiveScrim(Modifier.align(Alignment.TopCenter), height = 112.dp)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        MxTopBar(kicker = "PREFERENCES", title = stringResource(R.string.settings_title))

        // ---- 外观 ----
        PrefSectionLabel(stringResource(R.string.settings_section_appearance))
        MxCard(modifier = Modifier.fillMaxWidth(), contentPadding = 0.dp) {
            var heroStyle by remember { mutableStateOf(Settings.heroStyle) }
            PrefSegRow(
                title = stringResource(R.string.settings_theme_title),
                help = stringResource(R.string.settings_theme_desc),
                items = listOf(
                    stringResource(R.string.settings_theme_system),
                    stringResource(R.string.settings_theme_light),
                    stringResource(R.string.settings_theme_dark),
                ),
                selected = listOf("system", "light", "dark").indexOf(normalizedTheme()),
                onSelect = { index ->
                    val mode = listOf("system", "light", "dark")[index]
                    themeMode = mode
                    Settings.themeMode = mode
                    onThemeChanged?.invoke()
                },
            )
            PrefSegRow(
                title = stringResource(R.string.settings_hero_style_title),
                help = stringResource(R.string.settings_hero_style_desc),
                items = listOf(
                    stringResource(R.string.settings_hero_smiley),
                    stringResource(R.string.settings_hero_orbit),
                ),
                selected = if (heroStyle == "orbit") 1 else 0,
                onSelect = { index ->
                    heroStyle = if (index == 1) "orbit" else "smiley"
                    Settings.heroStyle = heroStyle
                },
            )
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

        Spacer(Modifier.height(16.dp))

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

        // ---- 诊断 ----
        PrefSectionLabel(stringResource(R.string.settings_section_diagnostics))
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

        // ---- 通知与快捷开关 ----
        PrefSectionLabel(
            stringResource(R.string.settings_section_status_copy),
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
                ) {
                    MxTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        label = editTitle,
                        singleLine = editKey != "body",
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Text(
                            stringResource(R.string.subs_cancel),
                            color = LocalInterstellarColors.current.textSecondary,
                            fontSize = 14.sp,
                            modifier = Modifier
                                .clickable { editingTpl = null }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                        Text(
                            stringResource(R.string.help_got_it),
                            color = LocalInterstellarColors.current.accent,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clickable {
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
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // ---- 系统（原误放在「关于」里的运行项）----
        PrefSectionLabel(stringResource(R.string.settings_section_system))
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
            PrefNavRow(
                title = stringResource(R.string.settings_always_on_vpn_title),
                help = stringResource(R.string.settings_always_on_vpn_desc),
                onClick = {
                    runCatching {
                        context.startActivity(android.content.Intent(android.provider.Settings.ACTION_VPN_SETTINGS))
                    }
                },
            )
            PrefNavRow(
                title = stringResource(R.string.settings_battery_title),
                desc = if (batteryIgnored) {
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

        Spacer(Modifier.height(16.dp))

        // ---- 关于（规范 §8）----
        PrefSectionLabel(stringResource(R.string.settings_section_about))
        AboutHeaderBlock()
        Spacer(Modifier.height(12.dp))
        MxCard(modifier = Modifier.fillMaxWidth(), contentPadding = 0.dp) {
            PrefNavRow(
                title = stringResource(R.string.about_version_card),
                desc = stringResource(R.string.about_core_env, Settings.coreKind.displayName),
                value = BuildConfig.VERSION_NAME,
            )
        }
        Spacer(Modifier.height(12.dp))
        MxCard(modifier = Modifier.fillMaxWidth(), contentPadding = 0.dp) {
            PrefNavRow(
                title = stringResource(R.string.about_intro_title),
                desc = stringResource(R.string.about_intro_body),
            )
        }
        Spacer(Modifier.height(12.dp))
        MxCard(modifier = Modifier.fillMaxWidth(), contentPadding = 0.dp) {
            PrefNavRow(
                title = stringResource(R.string.about_project_repo),
                desc = AppUpdateChecker.REPO_URL,
                onClick = {
                    runCatching {
                        context.startActivity(
                            android.content.Intent(
                                android.content.Intent.ACTION_VIEW,
                                android.net.Uri.parse(AppUpdateChecker.REPO_URL),
                            ),
                        )
                    }
                },
            )
        }
        Spacer(Modifier.height(16.dp))
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        ) {
            Text(
                stringResource(R.string.about_footer_tagline),
                color = LocalInterstellarColors.current.textTertiary,
                fontSize = 12.sp,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.about_copyright),
                color = LocalInterstellarColors.current.textTertiary,
                fontSize = 11.sp,
            )
        }

        Spacer(Modifier.height(16.dp))

        // ---- 备份与恢复（置于页末，紧贴 DockScrollBottomSpacer，避免被底栏挡住）----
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
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Text(
                        stringResource(R.string.settings_webdav_save),
                        color = colors.accent,
                        modifier = Modifier
                            .clickable {
                                Settings.webdavUrl = url.trim()
                                Settings.webdavUser = user
                                Settings.webdavPassword = pass
                                showWebdav = false
                            }
                            .padding(8.dp),
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        stringResource(R.string.settings_webdav_upload),
                        color = if (busy) colors.textTertiary else colors.primary,
                        modifier = Modifier
                            .clickable(enabled = !busy) {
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
                            }
                            .padding(8.dp),
                    )
                    Text(
                        stringResource(R.string.settings_webdav_download),
                        color = if (busy) colors.textTertiary else colors.primary,
                        modifier = Modifier
                            .clickable(enabled = !busy) {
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
                            }
                            .padding(8.dp),
                    )
                }
            }
        }
        backupMessage?.let { msg ->
            Text(
                msg,
                color = colors.textSecondary,
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 14.dp, top = 8.dp, end = 14.dp),
            )
        }

        DockScrollBottomSpacer()
    }
    } // Box + progressive scrim
}

/** Uppercase wide-tracked section label, reference style. */
@Composable
private fun PrefSectionLabel(text: String, help: String? = null) {
    val colors = LocalInterstellarColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 0.dp, bottom = 8.dp),
    ) {
        Text(
            text,
            color = colors.textTertiary,
            fontSize = 11.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
            letterSpacing = 2.sp,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (!help.isNullOrBlank()) {
            MxHelpIcon(text = help, title = text)
        }
    }
}

/**
 * 关于页头部（规范 §8）：非采样磨砂玻璃托图标，应用名 30sp，版本行，检查更新 200×48。
 * 检查更新只直连自有仓库 Releases，有新版 / 已最新 / 失败均明确反馈。
 */
@Composable
private fun AboutHeaderBlock() {
    val colors = LocalInterstellarColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth(),
    ) {
        LiquidGlassStatusCard(
            modifier = Modifier.size(92.dp),
            shape = RoundedCornerShape(24.dp),
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(R.mipmap.ic_launcher),
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier.size(58.dp).clip(RoundedCornerShape(14.dp)),
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(
            stringResource(R.string.app_name),
            color = colors.text,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.about_version_line, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
            color = colors.textTertiary,
            fontSize = 13.sp,
        )
        Spacer(Modifier.height(16.dp))
        CheckUpdatePrimaryButton()
    }
}

/** 页面主按钮：宽 200、高 48 写死（§7.3 / §8）。 */
@Composable
private fun CheckUpdatePrimaryButton() {
    val colors = LocalInterstellarColors.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<AppUpdateChecker.Result?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val networkErrorText = stringResource(R.string.settings_check_update_network_error)

    fun openReleases() {
        runCatching {
            context.startActivity(
                android.content.Intent(
                    android.content.Intent.ACTION_VIEW,
                    android.net.Uri.parse(AppUpdateChecker.RELEASES_PAGE),
                ),
            )
        }
    }

    fun startCheck() {
        if (checking) return
        checking = true
        error = null
        result = null
        scope.launch(Dispatchers.IO) {
            result = runCatching { AppUpdateChecker.check() }.getOrElse {
                error = it.message ?: networkErrorText
                null
            }
            checking = false
        }
    }

    val label = when {
        checking -> stringResource(R.string.settings_check_update_btn)
        result is AppUpdateChecker.Result.UpdateAvailable ->
            stringResource(R.string.settings_check_update_go)
        else -> stringResource(R.string.settings_check_update_title)
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        MxButton(
            text = label,
            onClick = {
                when (result) {
                    is AppUpdateChecker.Result.UpdateAvailable -> openReleases()
                    else -> startCheck()
                }
            },
            style = MxButtonStyle.Primary,
            modifier = Modifier.width(200.dp),
            enabled = !checking,
            minWidth = 200.dp,
        )
        val feedback = when (val r = result) {
            is AppUpdateChecker.Result.UpdateAvailable ->
                stringResource(R.string.settings_check_update_available, r.latestTag)
            is AppUpdateChecker.Result.UpToDate ->
                stringResource(R.string.settings_check_update_uptodate, r.currentTag)
            null -> error?.let { stringResource(R.string.settings_check_update_failed, it) }
        }
        if (!feedback.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(feedback, color = colors.textTertiary, fontSize = 12.sp)
        }
        if (checking) {
            Spacer(Modifier.height(8.dp))
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = colors.primary)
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
                fontSize = 15.sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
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
    PrefRowShell(title = title, desc = desc, help = help) {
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
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        MxTitleWithHelp(
            title = title,
            help = help,
            color = colors.text,
            fontSize = 15.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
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
        Spacer(Modifier.height(10.dp))
        MxSegmented(
            items = items,
            selected = selected,
            onSelect = onSelect,
            modifier = Modifier.fillMaxWidth(),
        )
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
        Spacer(Modifier.height(10.dp))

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
        Spacer(Modifier.height(24.dp))
    }
}
