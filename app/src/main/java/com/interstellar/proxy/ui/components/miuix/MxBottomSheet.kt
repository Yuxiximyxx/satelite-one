package com.interstellar.proxy.ui.components.miuix

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.interstellar.proxy.ui.components.dock.LocalDockBottomInset
import com.interstellar.proxy.ui.components.glass.glassOutlineColor
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 全应用底部弹窗（规范 §5/§6.1 第 3 项，0.8.0 全应用排查改）：
 * 四周悬浮不贴边（左右距边 16dp）、底部抬出悬浮底栏
 * （底距 = 导航 inset + 68 栏高 + 16 距底 + 16 间隙）、
 * 面板圆角 16dp、标题左对齐。独立 Dialog 窗口走 §6.2
 * 非采样磨砂（表面色 + 高光描边 + 投影）。
 * 旧版 SuperBottomSheet 贴底铺满盖住底栏；0.5.18 整窗外抬
 * 露残影是库宿主问题，自写 Dialog 浮层不走那条路。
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
    if (!show) return
    val scheme = MiuixTheme.colorScheme
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val shape = RoundedCornerShape(16.dp)
        Box(
            contentAlignment = Alignment.BottomCenter,
            modifier = modifier
                .fillMaxWidth()
                .imePadding()
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 24.dp,
                    bottom = navBottom + 100.dp,
                ),
        ) {
            CompositionLocalProvider(LocalDockBottomInset provides 0.dp) {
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
}
