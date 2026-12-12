package com.interstellar.proxy.ui.pages

import androidx.activity.compose.rememberLauncherForActivityResult
import com.interstellar.proxy.ui.components.glass.BackToTopButton
import com.interstellar.proxy.ui.components.glass.GlassDegrade
import com.interstellar.proxy.ui.components.glass.GlassToast
import com.interstellar.proxy.ui.components.glass.LiquidGlassIconButton
import androidx.compose.ui.platform.LocalContext
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import androidx.compose.material.icons.filled.QrCodeScanner

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.foundation.clickable
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.ExperimentalMaterial3Api
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.interstellar.proxy.R
import com.interstellar.proxy.data.Settings
import com.interstellar.proxy.data.SubscriptionRepository
import com.interstellar.proxy.ui.AppViewModel
import com.interstellar.proxy.ui.components.miuix.MxButton
import com.interstellar.proxy.ui.components.miuix.MxDialogActions
import com.interstellar.proxy.ui.components.miuix.MxButtonStyle
import com.interstellar.proxy.ui.components.miuix.MxCard
import com.interstellar.proxy.ui.components.miuix.MxCardRadius
import com.interstellar.proxy.ui.components.miuix.MxDialog
import com.interstellar.proxy.ui.components.miuix.MxSectionLabel
import com.interstellar.proxy.ui.components.miuix.MxTextField
import com.interstellar.proxy.ui.components.miuix.MxTopBar
import com.interstellar.proxy.ui.components.miuix.ScrollTopChrome
import com.interstellar.proxy.ui.components.miuix.topChromeClearance
import com.interstellar.proxy.ui.theme.LocalInterstellarColors
import com.interstellar.proxy.ui.theme.Motion
import io.nekohasekai.libbox.Libbox
import kotlinx.coroutines.launch
import com.interstellar.proxy.ui.components.dock.DockScrollBottomSpacer
import com.interstellar.proxy.ui.components.dock.LocalDockBottomInset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionsPage(viewModel: AppViewModel) {
    val colors = LocalInterstellarColors.current
    val subscriptions by viewModel.subscriptions.collectAsState()
    val refreshing by viewModel.refreshing.collectAsState()
    val activeId by viewModel.activeSubscriptionId.collectAsState()
    val mixEnabled by viewModel.mixEnabled.collectAsState()
    val mixIds by viewModel.mixSubscriptionIds.collectAsState()
    val toast by viewModel.toast.collectAsState()
    val scrollState = rememberScrollState()
    val scrollScope = rememberCoroutineScope()
    var showAdd by remember { mutableStateOf(false) }
    var scanSeedUrl by remember { mutableStateOf("") }
    var scanSeedText by remember { mutableStateOf("") }
    val context = LocalContext.current
    val scanLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        val raw = result.contents?.trim().orEmpty()
        if (raw.isEmpty()) {
            GlassToast.show(context.getString(R.string.subs_scan_failed))
        } else if (raw.startsWith("http://") || raw.startsWith("https://") ||
            raw.startsWith("clash://") || raw.startsWith("clashmeta://") ||
            raw.startsWith("satelite://")
        ) {
            scanSeedUrl = raw
            scanSeedText = ""
            showAdd = true
        } else {
            scanSeedUrl = ""
            scanSeedText = raw
            showAdd = true
        }
    }
    var editTarget by remember { mutableStateOf<SubscriptionRepository.Subscription?>(null) }
    var deleteTarget by remember { mutableStateOf<SubscriptionRepository.Subscription?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = { viewModel.refreshAll() },
            modifier = Modifier.fillMaxSize(),
        ) {
        ScrollTopChrome(
            topBar = {
                MxTopBar(
                    title = stringResource(R.string.subs_title),
                    modifier = Modifier.padding(horizontal = 16.dp),
                    trailing = {
                        // 顶栏玻璃圆钮（§7.3）：48dp、+ 图标、钮体细描边与
                        // 主题前景色由 LiquidGlassIconButton 内建（同首页先例）
                        LiquidGlassIconButton(
                            icon = Icons.Filled.Add,
                            contentDescription = stringResource(R.string.subs_add),
                            onClick = {
                                scanSeedUrl = ""
                                scanSeedText = ""
                                showAdd = true
                            },
                        )
                    },
                )
            },
        ) { contentMod ->
        Column(
            modifier = contentMod
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(topChromeClearance()))

            MxSectionLabel(stringResource(R.string.subs_list_section))

            if (subscriptions.isEmpty()) {
                EmptyHint(text = stringResource(R.string.subs_empty_hint))
            } else {
                // 大圆角表面容器卡（§6.10 长列表口径，同节点页）：边距 16 内
                // 通栏、圆角 16、surfaceContainer、容器内边距 12、卡间隙 12；
                // 订阅卡底色改 surface 与容器拉开一档、加细描边定界。
                MxCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = 12.dp,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        subscriptions.forEach { sub ->
                            val isActive = !mixEnabled && sub.id == activeId
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(MxCardRadius))
                                    .background(MiuixTheme.colorScheme.surface)
                                    .border(
                                        // 使用中的卡片用强调色描边（primaryBorder 只有 30% 透明度，这里不够明显）
                                        width = if (isActive) 2.dp else 1.dp,
                                        color = if (isActive) {
                                            colors.primary.copy(alpha = 0.6f)
                                        } else {
                                            MiuixTheme.colorScheme.outline
                                        },
                                        shape = RoundedCornerShape(MxCardRadius),
                                    ),
                            ) {
                                SubscriptionCard(
                                    sub = sub,
                                    active = isActive,
                                    checked = if (mixEnabled) sub.id in mixIds else null,
                                    onClick = {
                                        if (mixEnabled) {
                                            viewModel.toggleMixSubscription(sub.id)
                                        } else {
                                            viewModel.activateSubscription(sub.id)
                                        }
                                    },
                                    onRefresh = { viewModel.refreshSubscription(sub.id, fromPull = false) },
                                    onEdit = { editTarget = sub },
                                    onDelete = { deleteTarget = sub },
                                )
                            }
                        }
                    }
                }
            }
            DockScrollBottomSpacer()
        }
        } // ScrollTopChrome
        }
        SubscriptionsToast(viewModel, Modifier.align(Alignment.BottomCenter))

        // 回到顶部玻璃钮（§6.10）：本页是 Column 滚动、无 LazyListState，
        // 用同款 BackToTopButton；阈值照 BackToTopForLazy 口径约 1.5 屏，
        // 订阅少滚不过阈值不浮现；Toast 在场时隐藏、不叠第三层玻璃。
        // 底边停在悬浮底栏上方 12dp：LocalDockBottomInset = 导航 inset +
        // 112（栏顶在其上 28），故回顶钮底距 = inset - 16。
        val backToTopThresholdPx = with(LocalDensity.current) {
            (LocalConfiguration.current.screenHeightDp.dp * 1.5f).roundToPx()
        }
        BackToTopButton(
            visible = scrollState.value > backToTopThresholdPx && toast == null,
            onClick = {
                scrollScope.launch {
                    if (GlassDegrade.reduceMotion) scrollState.scrollTo(0)
                    else scrollState.animateScrollTo(0)
                }
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = 16.dp,
                    bottom = (LocalDockBottomInset.current - 16.dp).coerceAtLeast(16.dp),
                ),
        )
    }

    editTarget?.let { target ->
        EditSubscriptionDialog(
            subscription = target,
            onSave = { name, url ->
                viewModel.updateSubscription(target.id, name, url)
                editTarget = null
            },
            onDismiss = { editTarget = null },
        )
    }

    val pendingDelete = deleteTarget
    MxDialog(
        show = pendingDelete != null,
        onDismissRequest = { deleteTarget = null },
        title = stringResource(R.string.subs_delete_title),
        summary = pendingDelete?.let { stringResource(R.string.subs_delete_confirm, it.name) },
    ) {
        MxDialogActions {
            MxButton(
                text = stringResource(R.string.subs_cancel),
                modifier = Modifier.weight(1f),
                onClick = { deleteTarget = null },
            )
            MxButton(
                text = stringResource(R.string.subs_delete),
                style = MxButtonStyle.Danger,
                modifier = Modifier.weight(1f),
                onClick = {
                    pendingDelete?.let { viewModel.removeSubscription(it.id) }
                    deleteTarget = null
                },
            )
        }
    }

    if (showAdd) {
        val adding by viewModel.addingSub.collectAsState()
        val addError by viewModel.addSubError.collectAsState()
        // close the dialog when the import lands; keep it open on failure so
        // the typed URL survives for a retry
        val countAtOpen = remember { viewModel.subscriptions.value.size }
        androidx.compose.runtime.LaunchedEffect(adding) {
            if (!adding && viewModel.subscriptions.value.size > countAtOpen) {
                showAdd = false
            }
        }
        AddSubscriptionDialog(
            loading = adding,
            onCancel = { viewModel.cancelAddSubscription() },
            error = addError,
            onDismiss = {
                showAdd = false
                scanSeedUrl = ""
                scanSeedText = ""
            },
            initialUrl = scanSeedUrl,
            initialText = scanSeedText,
            onScanQr = {
                scanLauncher.launch(
                    ScanOptions()
                        .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                        .setPrompt(context.getString(R.string.subs_scan_qr))
                        .setBeepEnabled(false)
                        .setOrientationLocked(true),
                )
            },
            onAddUrl = { name, url ->
                viewModel.addSubscriptionFromUrl(name, url)
            },
            onAddText = { name, text ->
                viewModel.addSubscriptionFromText(name, text)
            },
        )
    }
}

@Composable
private fun SubscriptionCard(
    sub: SubscriptionRepository.Subscription,
    active: Boolean,
    /** Mix mode: checked state of this subscription; null = activate mode. */
    checked: Boolean?,
    onClick: () -> Unit,
    onRefresh: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = LocalInterstellarColors.current
    val used = sub.uploadBytes + sub.downloadBytes
    val ratio = if (sub.totalBytes > 0) {
        (used.toFloat() / sub.totalBytes).coerceIn(0f, 1f)
    } else {
        0f
    }
    val expireText = if (sub.expireSeconds > 0) {
        val days = ((sub.expireSeconds * 1000 - System.currentTimeMillis()) / 86_400_000L).toInt()
        when {
            days < 0 -> stringResource(R.string.subs_expired)
            days == 0 -> stringResource(R.string.subs_expire_today)
            else -> stringResource(R.string.subs_expire_in_days, days)
        }
    } else {
        null
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                sub.name,
                color = colors.text,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            when {
                checked != null -> Icon(
                    imageVector = if (checked) {
                        Icons.Filled.CheckCircle
                    } else {
                        Icons.Outlined.RadioButtonUnchecked
                    },
                    contentDescription = if (checked) {
                        stringResource(R.string.subs_joined)
                    } else {
                        stringResource(R.string.subs_not_joined)
                    },
                    tint = if (checked) colors.primary else colors.border,
                    modifier = Modifier.size(22.dp),
                )

                active -> Text(
                    stringResource(R.string.subs_active),
                    color = colors.primary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        // 副行：用量 · 到期 · 节点数一行收口（旧版用量/节点数左右散排、
        // 到期另起一行、格式胶囊挤在副行尾）
        val sublineParts = buildList {
            if (sub.totalBytes > 0) {
                add("${Libbox.formatBytes(used)} / ${Libbox.formatBytes(sub.totalBytes)}")
            }
            expireText?.let { add(it) }
            add(stringResource(R.string.subs_node_count, sub.nodes.size))
        }
        Text(
            sublineParts.joinToString(" · "),
            color = colors.textTertiary,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (sub.totalBytes > 0) {
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    // 轨道色：卡底已改 surface 与容器拉开一档，轨道反用
                    // surfaceContainer 成凹槽（同首页口径）
                    .background(MiuixTheme.colorScheme.surfaceContainer),
            ) {
                val animated by animateFloatAsState(
                    targetValue = ratio,
                    animationSpec = Motion.smooth(),
                    label = "traffic",
                )
                val barColor = when {
                    ratio >= 0.9f -> colors.danger
                    ratio >= 0.7f -> colors.warning
                    else -> colors.primary
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animated)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(barColor),
                )
            }
        }
        // 格式标签：进度条下独立小胶囊行，不再挤副行
        val format = com.interstellar.proxy.data.subscription.RawConfigFormat.from(sub.configFormat)
        if (format != null) {
            // raw only takes effect when the format matches the running
            // core and the retained body is still on disk — show the truth
            val rawOn = Settings.useRawConfigEnabled
            val coreKind = Settings.coreKind
            val matchesCore = when (format) {
                com.interstellar.proxy.data.subscription.RawConfigFormat.CLASH ->
                    coreKind == com.interstellar.proxy.core.CoreKind.MIHOMO
                com.interstellar.proxy.data.subscription.RawConfigFormat.SINGBOX ->
                    coreKind == com.interstellar.proxy.core.CoreKind.SINGBOX
                com.interstellar.proxy.data.subscription.RawConfigFormat.XRAY ->
                    coreKind == com.interstellar.proxy.core.CoreKind.XRAY
            }
            val effective = rawOn && matchesCore &&
                SubscriptionRepository.rawFileOf(sub.id).isFile
            Spacer(Modifier.height(10.dp))
            Row {
                FormatBadge(
                    label = format.label,
                    active = rawOn,
                    activeHint = if (effective) {
                        stringResource(R.string.subs_raw_badge_on)
                    } else {
                        stringResource(R.string.subs_raw_badge_fallback)
                    },
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        // 动作行（§7）：40dp 触控文字钮、同排间距 8dp；更新主色，
        // 删除危险色独立置右、不做玻璃、不与普通钮贴排
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SubActionText(stringResource(R.string.subs_edit), colors.accent) { onEdit() }
            if (sub.url != null) {
                var copied by remember { mutableStateOf(false) }
                LaunchedEffect(copied) {
                    if (copied) {
                        kotlinx.coroutines.delay(1500)
                        copied = false
                    }
                }
                SubActionText(
                    if (copied) stringResource(R.string.subs_copied) else stringResource(R.string.subs_copy),
                    colors.accent,
                ) {
                    runCatching {
                        com.interstellar.proxy.InterstellarApplication.clipboard.setPrimaryClip(
                            android.content.ClipData.newPlainText("subscription", sub.url),
                        )
                    }
                    copied = true
                }
                SubActionText(
                    stringResource(R.string.subs_update),
                    colors.primary,
                    FontWeight.SemiBold,
                ) { onRefresh() }
            }
            Spacer(Modifier.weight(1f))
            SubActionText(stringResource(R.string.subs_delete), colors.danger) { onDelete() }
        }
    }
}

/** 订阅卡动作行文字钮：40dp 触控高（规范行内小钮下限）。 */
@Composable
private fun SubActionText(
    text: String,
    color: androidx.compose.ui.graphics.Color,
    fontWeight: FontWeight = FontWeight.Normal,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .height(40.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp),
    ) {
        Text(text, color = color, fontSize = 15.sp, fontWeight = fontWeight)
    }
}

/** Small pill identifying the retained raw-config format; glows when raw mode is on. */
@Composable
private fun FormatBadge(label: String, active: Boolean, activeHint: String) {
    val colors = LocalInterstellarColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (active) colors.primaryMuted else MiuixTheme.colorScheme.surfaceContainer)
            .border(
                1.dp,
                if (active) colors.primaryBorder else colors.border,
                RoundedCornerShape(50),
            )
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(
            label,
            color = if (active) colors.primary else colors.textTertiary,
            fontSize = 10.sp,
        )
        if (active) {
            Spacer(Modifier.width(4.dp))
            Text(activeHint, color = colors.primary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun EditSubscriptionDialog(
    subscription: SubscriptionRepository.Subscription,
    onSave: (name: String, url: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember(subscription.id) { mutableStateOf(subscription.name) }
    var url by remember(subscription.id) { mutableStateOf(subscription.url ?: "") }

    MxDialog(
        show = true,
        onDismissRequest = onDismiss,
        title = stringResource(R.string.subs_edit_title),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            MxTextField(
                value = name,
                onValueChange = { name = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = stringResource(R.string.subs_field_name),
            )
            Spacer(Modifier.height(8.dp))
            MxTextField(
                value = url,
                onValueChange = { url = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = stringResource(R.string.subs_field_url_optional),
            )
            Spacer(Modifier.height(16.dp))
            MxDialogActions {
                MxButton(
                    text = stringResource(R.string.subs_cancel),
                    modifier = Modifier.weight(1f),
                    onClick = onDismiss,
                )
                MxButton(
                    text = stringResource(R.string.subs_save),
                    style = MxButtonStyle.Primary,
                    modifier = Modifier.weight(1f),
                    onClick = { onSave(name, url) },
                )
            }
        }
    }
}

/** 底部悬浮玻璃 toast：订阅更新成功/失败反馈，自动消退。 */
@Composable
private fun SubscriptionsToast(viewModel: AppViewModel, modifier: Modifier = Modifier) {
    val toast by viewModel.toast.collectAsState()
    // 底部偏移吃宿主底栏留白（导航 inset + 112 ≥ 100 + inset），
    // 旧版贴底 18dp 正压在悬浮底栏区间里、会被栏盖住
    val dockBottom = LocalDockBottomInset.current
    androidx.compose.animation.AnimatedVisibility(
        visible = toast != null,
        enter = slideInVertically(
            tween(240, easing = com.interstellar.proxy.ui.theme.Motion.EaseOutQuart),
        ) { it / 2 } + fadeIn(tween(240)),
        exit = fadeOut(tween(200)) + slideOutVertically(tween(220)) { it / 2 },
        modifier = modifier
            .padding(horizontal = 24.dp)
            .padding(bottom = dockBottom),
    ) {
        val t = toast ?: return@AnimatedVisibility
        val colors = LocalInterstellarColors.current
        val ok = t.kind == com.interstellar.proxy.ui.UiToast.Kind.Success
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                // 表面色统一（0.5.29）：旧 panelSolid 是藏青实色，
                // 与全应用表面系脱节；改主题 surfaceContainer 令牌。
                .background(MiuixTheme.colorScheme.surfaceContainer)
                .border(
                    1.dp,
                    if (ok) colors.primaryBorder else colors.border,
                    RoundedCornerShape(50),
                )
                .padding(horizontal = 16.dp, vertical = 11.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (ok) colors.success else colors.danger),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                t.text,
                color = colors.text,
                fontSize = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
