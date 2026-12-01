package com.interstellar.proxy.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

/**
 * MIUIX (HyperOS) 主题层。
 *
 * 只在 [InterstellarTheme] 内部、[AppRoot] 外包一层 [MiuixTheme]，
 * 方便后续页面改用 miuix 组件。本层不处理系统栏。
 *
 * 开关是编译期常量：改造工作不许动数据层，没有地方持久化运行时开关。
 * 翻转 [USE_MIUIIX] 后重新构建即可切换。
 *
 * 色板走 Monet 模式，种子色取自 App 已有的马卡龙强调色预设
 *（[Accents.current]）。Light/Dark 模式下 keyColor 会被忽略，
 * 只有 MonetLight / MonetDark 才会把它当作种子色生成动态色板。
 */
const val USE_MIUIIX = true

/**
 * [USE_MIUIIX] 打开时用 miuix 主题包装 [content]；关闭时原样透传。
 *
 * 深浅解析与 [InterstellarTheme] 完全一致（含旧名 aerospace / day），
 * 两层亮度始终对齐。
 */
@Composable
fun MiuixThemeLayer(
    themeMode: String = "system", // system | light | dark
    content: @Composable () -> Unit,
) {
    if (!USE_MIUIIX) {
        content()
        return
    }
    val dark = when (themeMode) {
        "dark", "aerospace" -> true
        "light", "day" -> false
        else -> isSystemInDarkTheme()
    }
    val keyColor = Accents.current(dark)
    val controller = remember(dark, keyColor) {
        ThemeController(
            if (dark) ColorSchemeMode.MonetDark else ColorSchemeMode.MonetLight,
            keyColor = keyColor,
        )
    }
    MiuixTheme(controller = controller, content = content)
}
