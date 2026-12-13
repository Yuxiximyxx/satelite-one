package com.interstellar.proxy.ui.components.miuix

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.interstellar.proxy.ui.components.glass.GlassOverlayKind
import com.interstellar.proxy.ui.components.glass.RegisterGlassOverlay
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 全应用对话框（规范 §5/§6.1 第 2 项）：原地浮出居中、四周
 * 距边 24dp 不贴底不铺满、面板圆角 28dp、标题/正文左对齐
 * 分层。0.8.1 起走宿主层真液态玻璃（[RegisterGlassOverlay]，
 * 魔方弹窗同款采样），不再用独立 Dialog 窗口实色面板。
 * 面板内控件（输入框/分段条/按钮）落在玻璃面之上的清晰层。
 *
 * 高度封顶屏高约 75%（规范 §5，0.8.3）：标题固定、摘要与
 * 正文区内滚动、底部按钮（[actions]）固定不随滚；不许内容
 * 撑满全屏顶到状态栏。按钮一律走 [actions] 槽，不要塞进
 * [content]，否则会跟着正文一起滚走。
 */
@Composable
fun MxDialog(
    show: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    summary: String? = null,
    actions: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    RegisterGlassOverlay(
        show = show,
        kind = GlassOverlayKind.Dialog,
        onDismissRequest = onDismissRequest,
    ) {
        val scheme = MiuixTheme.colorScheme
        val panelMaxHeight = LocalConfiguration.current.screenHeightDp.dp * 0.75f
        Column(
            modifier = modifier
                .fillMaxWidth()
                .heightIn(max = panelMaxHeight)
                .padding(horizontal = 20.dp, vertical = 18.dp),
        ) {
            if (!title.isNullOrBlank()) {
                Text(
                    text = title,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface,
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(
                        top = if (title.isNullOrBlank()) 0.dp else 8.dp,
                    )
                    .verticalScroll(rememberScrollState()),
            ) {
                if (!summary.isNullOrBlank()) {
                    Text(
                        text = summary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = scheme.onSurfaceVariantSummary,
                    )
                }
                Spacer(
                    Modifier.height(
                        when {
                            !summary.isNullOrBlank() -> 16.dp
                            !title.isNullOrBlank() -> 8.dp
                            else -> 0.dp
                        },
                    ),
                )
                content()
            }
            if (actions != null) {
                Spacer(Modifier.height(16.dp))
                actions()
            }
        }
    }
}
