package com.interstellar.proxy.ui.components.miuix

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.interstellar.proxy.ui.components.glass.glassOutlineColor
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 全应用对话框（规范 §5/§6.1 第 2 项，0.8.0 全应用排查改）：
 * 原地浮出居中、四周距边 24dp 不贴底不铺满、面板圆角 16dp、
 * 标题/正文左对齐分层。独立 Dialog 窗口采不到宿主画面，走
 * §6.2 非采样磨砂（表面色 + 1dp 高光描边 + 投影）。
 * 旧版是 miuix SuperDialog 薄封装：底部锚定滑入、几何全吃
 * 库默认，与 ?说明弹窗形态不统一。
 */
@Composable
fun MxDialog(
    show: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    summary: String? = null,
    content: @Composable () -> Unit,
) {
    if (!show) return
    val scheme = MiuixTheme.colorScheme
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val shape = RoundedCornerShape(16.dp)
        Box(
            modifier = modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 24.dp, vertical = 24.dp),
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
                    .border(1.dp, glassOutlineColor(), shape)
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
                if (!summary.isNullOrBlank()) {
                    Text(
                        text = summary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = scheme.onSurfaceVariantSummary,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                Column(
                    modifier = Modifier
                        .padding(top = if (title.isNullOrBlank() && summary.isNullOrBlank()) 0.dp else 16.dp)
                        .heightIn(max = 560.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    content()
                }
            }
        }
    }
}
