package com.interstellar.proxy.ui.components.miuix

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.interstellar.proxy.ui.components.dock.LocalDockBottomInset
import com.interstellar.proxy.ui.components.glass.GlassOverlayKind
import com.interstellar.proxy.ui.components.glass.RegisterGlassOverlay
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 全应用底部弹窗（规范 §5/§6.1 第 3 项）：四周悬浮不贴边
 * （左右距边 16dp）、底部抬出悬浮底栏、面板圆角 16dp、
 * 标题左对齐。0.8.1 起走宿主层真液态玻璃
 * （[RegisterGlassOverlay]），不再用独立 Dialog 窗口实色面板。
 * 弹窗作用域内 [LocalDockBottomInset]=0，内容不误用页留白。
 */
@Composable
fun MxBottomSheet(
    show: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable () -> Unit,
) {
    RegisterGlassOverlay(
        show = show,
        kind = GlassOverlayKind.BottomSheet,
        onDismissRequest = onDismissRequest,
    ) {
        val scheme = MiuixTheme.colorScheme
        CompositionLocalProvider(LocalDockBottomInset provides 0.dp) {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
            ) {
                if (!title.isNullOrBlank()) {
                    Text(
                        text = title,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurface,
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }
                Column(
                    modifier = Modifier
                        .heightIn(max = 600.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    content()
                }
            }
        }
    }
}
