package com.interstellar.proxy.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

/**
 * MIUIX (HyperOS) 主题层。
 *
 * 只在 [InterstellarTheme] 内部、AppRoot 外包一层 [MiuixTheme]。
 * 色板走 miuix 默认 Light/Dark 中性色板（卡片深 #242424 / 浅白、
 * 开关主色底白钮，与魔方一致），primary 即库默认 MIUIX 蓝
 * （浅 #3482FF / 深 #277AF7）。0.8.4 删主题色选择，只留默认
 * 这一套颜色；旧 accentId 落盘值忽略。
 */
const val USE_MIUIIX = true

/**
 * [USE_MIUIIX] 打开时用 miuix 主题包装 [content]；关闭时原样透传。
 * 深浅解析与 [InterstellarTheme] 一致（跟随系统）。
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
    val controller = remember(dark) {
        ThemeController(
            if (dark) ColorSchemeMode.Dark else ColorSchemeMode.Light,
            lightColors = lightColorScheme(),
            darkColors = darkColorScheme(),
        )
    }
    MiuixTheme(controller = controller, content = content)
}
