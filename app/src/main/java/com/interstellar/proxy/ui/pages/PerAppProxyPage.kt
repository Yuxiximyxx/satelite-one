package com.interstellar.proxy.ui.pages

import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.lazy.rememberLazyListState
import com.interstellar.proxy.ui.components.glass.BackToTopForLazy
import com.interstellar.proxy.ui.components.glass.GlassToast
import android.graphics.drawable.Drawable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.interstellar.proxy.R
import com.interstellar.proxy.data.Settings
import com.interstellar.proxy.ui.AppEntry
import com.interstellar.proxy.ui.PerAppProxyViewModel
import com.interstellar.proxy.ui.components.dock.DockScrollBottomSpacer
import com.interstellar.proxy.ui.components.miuix.MxButton
import com.interstellar.proxy.ui.components.miuix.MxHelpIcon
import com.interstellar.proxy.ui.components.miuix.MxTitleWithHelp
import com.interstellar.proxy.ui.components.miuix.MxButtonStyle
import com.interstellar.proxy.ui.components.miuix.MxCard
import com.interstellar.proxy.ui.components.miuix.MxSegmented
import com.interstellar.proxy.ui.components.miuix.MxSwitch
import com.interstellar.proxy.ui.components.miuix.MxTextField
import com.interstellar.proxy.ui.theme.LocalInterstellarColors
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun PerAppProxyPage() {
    val scheme = MiuixTheme.colorScheme
    val vm: PerAppProxyViewModel = viewModel()
    val apps by vm.apps.collectAsState()
    val loading by vm.loading.collectAsState()
    val enabled by vm.enabled.collectAsState()
    val mode by vm.mode.collectAsState()
    val selected by vm.selected.collectAsState()
    val search by vm.search.collectAsState()
    val showSystemApps by vm.showSystemApps.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(com.interstellar.proxy.ui.components.miuix.topChromeClearance(64.dp)))
        // 返回钮 + 标题由 SubPageContainer 统一提供，本页不再自带（旧版双顶栏并存）

        // enable + mode
        MxCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        MxTitleWithHelp(
                            title = stringResource(R.string.perapp_enable),
                            help = stringResource(R.string.perapp_mode_include_desc) + "\n\n" +
                                stringResource(R.string.perapp_mode_exclude_desc),
                            color = scheme.onBackground,
                            fontSize = 14.sp,
                        )
                    }
                    MxSwitch(
                        checked = enabled,
                        onChange = { vm.setEnabled(it) },
                    )
                }
                if (enabled) {
                    Spacer(Modifier.height(12.dp))
                    MxSegmented(
                        items = listOf(
                            stringResource(R.string.perapp_mode_include),
                            stringResource(R.string.perapp_mode_exclude),
                        ),
                        selected = if (mode == Settings.PER_APP_PROXY_INCLUDE) 0 else 1,
                        onSelect = { index ->
                            vm.setMode(
                                if (index == 0) Settings.PER_APP_PROXY_INCLUDE else Settings.PER_APP_PROXY_EXCLUDE,
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.perapp_selected_count, selected.size),
                        color = scheme.onSurfaceVariantSummary,
                        fontSize = 12.sp,
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        if (!enabled) {
            EmptyHint(text = stringResource(R.string.perapp_enable_hint))
            return@Column
        }

        // search + bulk actions
        MxTextField(
            value = search,
            onValueChange = { vm.setSearch(it) },
            modifier = Modifier.fillMaxWidth(),
            placeholder = stringResource(R.string.perapp_search_hint),
        )
        Spacer(Modifier.height(8.dp))

        val visible = apps
            .asSequence()
            // toggle off: launchable non-system apps (the drawer list);
            // toggle on: every installed package, launcher-less system
            // components included (Google Play 服务 / Google 服务框架 …)
            .filter { if (showSystemApps) true else it.launchable && !it.systemApp }
            .filter {
                search.isBlank() ||
                    it.label.contains(search, true) ||
                    it.packageName.contains(search, true)
            }
            .sortedWith(
                compareByDescending<AppEntry> { it.packageName in selected }
                    .thenByDescending { it.isSelf }
                    .thenBy { it.label.lowercase() },
            )
            .toList()

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.perapp_show_system), color = scheme.onBackground, fontSize = 14.sp, modifier = Modifier.weight(1f))
            MxSwitch(
                checked = showSystemApps,
                onChange = { vm.setShowSystemApps(it) },
            )
        }
        Spacer(Modifier.height(8.dp))

        val context = LocalContext.current
        // 三钮等宽平分，长文案不挤出（旧版内容定宽，窄屏有溢出风险）
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            MxButton(text = stringResource(R.string.perapp_auto_select), style = MxButtonStyle.Primary, modifier = Modifier.weight(1f), onClick = {
                val n = vm.selectCommon()
                GlassToast.show(
                    if (n > 0) {
                        context.getString(R.string.perapp_common_selected, n)
                    } else {
                        context.getString(R.string.perapp_common_none)
                    },
                )
            })
            MxButton(text = stringResource(R.string.perapp_select_visible), modifier = Modifier.weight(1f), onClick = { vm.selectAllVisible(visible) })
            MxButton(text = stringResource(R.string.perapp_clear), modifier = Modifier.weight(1f), onClick = { vm.clearSelection() })
            MxHelpIcon(
                text = stringResource(R.string.perapp_auto_select_hint),
                title = stringResource(R.string.perapp_auto_select),
            )
        }
        Spacer(Modifier.height(8.dp))

        when {
            loading -> EmptyHint(text = stringResource(R.string.perapp_loading))
            visible.isEmpty() -> EmptyHint(text = stringResource(R.string.perapp_empty))
            else -> {
                val appListState = rememberLazyListState()
                Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = appListState,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(visible, key = { it.packageName }) { app ->
                        AppRow(
                            app = app,
                            checked = app.packageName in selected,
                            onToggle = { vm.toggle(app.packageName) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                    item { DockScrollBottomSpacer() }
                }
                BackToTopForLazy(
                    state = appListState,
                    modifier = Modifier.align(Alignment.BottomEnd)
                        .padding(bottom = 16.dp),
                )
                }
            }
        }
    }
}

@Composable
private fun AppRow(
    app: AppEntry,
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MiuixTheme.colorScheme
    MxCard(modifier = modifier.fillMaxWidth(), contentPadding = 12.dp) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggle() },
        ) {
            AppIcon(app, size = 38.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    app.label + if (app.isSelf) stringResource(R.string.perapp_self_suffix) else "",
                    color = scheme.onBackground,
                    fontSize = 14.sp,
                    maxLines = 1,
                )
                Text(
                    app.packageName,
                    color = scheme.onSurfaceVariantSummary,
                    fontSize = 12.sp,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.width(8.dp))
            CheckboxDot(checked = checked)
        }
    }
}

@Composable
private fun CheckboxDot(checked: Boolean) {
    val scheme = MiuixTheme.colorScheme
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(if (checked) scheme.primary else androidx.compose.ui.graphics.Color.Transparent)
            .border(
                width = if (checked) 2.dp else 1.5.dp,
                color = if (checked) scheme.primary else scheme.outline,
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(scheme.onPrimary),
            )
        }
    }
}

@Composable
private fun AppIcon(app: AppEntry, size: androidx.compose.ui.unit.Dp) {
    val bitmap = app.icon?.toImageBitmap()
    val scheme = MiuixTheme.colorScheme
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            // 表面色统一（0.5.29）：图标底改主题 surfaceContainer
            // 令牌，与全应用表面系一致（原 secondaryContainer 偏色）。
            .background(scheme.surfaceContainer),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            androidx.compose.foundation.Image(
                bitmap = bitmap,
                contentDescription = app.label,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(app.label.take(1), color = scheme.onSurfaceVariantSummary, fontSize = 16.sp)
        }
    }
}

private fun Drawable.toImageBitmap(): ImageBitmap? {
    if (this is BitmapDrawable && bitmap != null) {
        return bitmap.asImageBitmap()
    }
    return runCatching {
        val bitmap = android.graphics.Bitmap.createBitmap(
            intrinsicWidth.coerceAtLeast(1),
            intrinsicHeight.coerceAtLeast(1),
            android.graphics.Bitmap.Config.ARGB_8888,
        )
        val canvas = android.graphics.Canvas(bitmap)
        setBounds(0, 0, canvas.width, canvas.height)
        draw(canvas)
        bitmap.asImageBitmap()
    }.getOrNull()
}
