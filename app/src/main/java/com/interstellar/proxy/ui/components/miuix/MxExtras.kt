package com.interstellar.proxy.ui.components.miuix

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.background
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.interstellar.proxy.R
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 对应旧 [com.interstellar.proxy.ui.components.IosSectionLabel]，
 * 底层换成 miuix [SmallTitle]。[help] 为说明文案时，在标题右侧显示问号，
 * 点按用 [MxDialog] 弹出原文，不再把长说明铺在标题下方。
 */
@Composable
fun MxSectionLabel(text: String, modifier: Modifier = Modifier, help: String? = null) {
    // 分组小标题竖条款（规范 §4.1，0.6.0 与魔方对齐）：主色竖条 +
    // 14sp Medium 前景色标题，取代灰色 SmallTitle。
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().padding(start = 4.dp, top = 8.dp, bottom = 8.dp),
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
            text = text,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = MiuixTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        if (!help.isNullOrBlank()) {
            MxHelpIcon(
                text = help,
                title = text,
                modifier = Modifier.padding(end = 8.dp),
            )
        }
    }
}

/**
 * 对应旧 [com.interstellar.proxy.ui.components.IosHairline]。
 */
@Composable
fun MxHairline(startInset: Dp = 16.dp) {
    HorizontalDivider(modifier = Modifier.padding(start = startInset))
}

/**
 * 对应旧 [com.interstellar.proxy.ui.components.IosSectionFooter]。
 * 长说明已统一收到 [MxHelpIcon]，此组件仅保留给尚未迁移的调用点。
 */
@Composable
fun MxSectionFooter(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        style = MiuixTheme.textStyles.body2,
        modifier = modifier.padding(start = 28.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
    )
}

/**
 * 对应旧 [com.interstellar.proxy.ui.components.IosToggleRow]。
 * [subtitle] 只放当前状态摘要；解释/帮助走 [help]（标题右侧问号）。
 */
@Composable
fun MxToggleRow(
    title: String,
    subtitle: String? = null,
    help: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit,
) {
    val scheme = MiuixTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            // 整行点按与拨开关同效（§4.3），行高约 56dp
            .heightIn(min = 56.dp)
            .then(
                if (enabled) Modifier.clickable { onChange(!checked) } else Modifier,
            )
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .then(if (!enabled) Modifier.alpha(0.45f) else Modifier),
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            MxTitleWithHelp(title = title, help = help, color = scheme.onSurface, fontSize = 16.sp)
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle,
                    color = scheme.onSurfaceVariantSummary,
                    style = MiuixTheme.textStyles.body2,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        MxSwitch(
            checked = checked,
            onChange = { if (enabled) onChange(it) },
        )
    }
}

/**
 * 标题右侧小问号（规范 §5，2026-12-13 小乐定）：点按后原地浮出
 * 说明弹窗。视觉圆标约 18.dp、触控区 40.dp，避免挡住右侧开关。
 * 弹窗左对齐标题+正文、四周悬浮不贴底、无「知道了」按钮，
 * 点弹窗外 / 返回关闭；独立 Dialog 窗口采不到宿主画面，走
 * §6.2 非采样磨砂（表面色 + 高光描边 + 投影），不冒充液态玻璃。
 */
@Composable
fun MxHelpIcon(
    text: String,
    modifier: Modifier = Modifier,
    title: String? = null,
) {
    var show by remember { mutableStateOf(false) }
    val scheme = MiuixTheme.colorScheme
    val cd = stringResource(R.string.help_icon_cd)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .semantics { contentDescription = cd }
            .clickable { show = true },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(18.dp)
                .border(1.dp, scheme.onSurfaceVariantSummary, CircleShape),
        ) {
            Text(
                "?",
                color = scheme.onSurfaceVariantSummary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
    if (show) {
        Dialog(
            onDismissRequest = { show = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            val shape = RoundedCornerShape(16.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 12.dp,
                            shape = shape,
                            clip = false,
                            ambientColor = Color.Black.copy(alpha = 0.22f),
                            spotColor = Color.Black.copy(alpha = 0.22f),
                        )
                        .clip(shape)
                        .background(scheme.surfaceContainer)
                        .border(
                            1.dp,
                            com.interstellar.proxy.ui.components.glass.glassOutlineColor(),
                            shape,
                        )
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                ) {
                    Text(
                        text = title ?: stringResource(R.string.help_dialog_title),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurface,
                    )
                    Text(
                        text = text,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = scheme.onSurfaceVariantSummary,
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .heightIn(max = 420.dp)
                            .verticalScroll(rememberScrollState()),
                    )
                }
            }
        }
    }
}

/** 标题与可选问号横排，问号紧跟标题而不占到开关的位置。 */
@Composable
fun MxTitleWithHelp(
    title: String,
    help: String? = null,
    color: Color = MiuixTheme.colorScheme.onSurface,
    fontSize: TextUnit = 16.sp,
    fontWeight: FontWeight = FontWeight.Normal,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            title,
            color = color,
            fontSize = fontSize,
            fontWeight = fontWeight,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (!help.isNullOrBlank()) {
            MxHelpIcon(text = help, title = title)
        }
    }
}

/**
 * 可展开的设置卡片：收起时标题 + 一行摘要，点按展开后再露出完整控件。
 * 视觉跟现有 [MxCard] / 设置行一致，不另起一套样式。
 */
@Composable
fun MxCollapseCard(
    title: String,
    summary: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MiuixTheme.colorScheme
    val rotation by animateFloatAsState(targetValue = if (expanded) 90f else -90f, label = "collapseChevron")
    MxCard(modifier = modifier.fillMaxWidth(), contentPadding = 0.dp) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onToggle)
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    title,
                    color = scheme.onSurface,
                    fontSize = 16.sp,
                )
                if (summary.isNotBlank()) {
                    Text(
                        summary,
                        color = scheme.onSurfaceVariantSummary,
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
            Text(
                "›",
                color = scheme.onSurfaceVariantSummary,
                fontSize = 22.sp,
                modifier = Modifier.graphicsLayer { rotationZ = rotation },
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.fillMaxWidth(), content = content)
        }
    }
}
