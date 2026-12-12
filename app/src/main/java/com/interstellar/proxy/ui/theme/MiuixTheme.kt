package com.interstellar.proxy.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

/**
 * MIUIX (HyperOS) 主题层。
 *
 * 只在 [InterstellarTheme] 内部、[AppRoot] 外包一层 [MiuixTheme]，
 * 方便后续页面改用 miuix 组件。本层不处理系统栏。
 *
 * 开关是编译期常量：改造工作不许动数据层，没有地方持久化运行时开关。
 * 翻转 [USE_MIUIIX] 后重新构建即可切换。
 *
 * 色板走 miuix 默认 Light/Dark 中性色板（卡片深 #242424 / 浅白、
 * 开关主色底白钮，与魔方一致），主题色（[Accents] 预设）只覆盖
 * primary 家族令牌（primary / primaryVariant / primaryContainer /
 * onPrimaryVariant / onTertiaryContainer / tertiaryContainer）。
 *
 * 0.7.1 前走 Monet 动态色板：种子色被 materialkolor 染遍全表，
 * surface / surfaceContainer / 开关轨道全带主题色调——切默认
 * MIUIX 蓝后卡片蓝灰、开关浅蓝底深蓝钮，与 miuix 本来配色
 * （开关 #277AF7 底白钮、卡片中性 #242424）对不上，真机实证。
 * MIUIX 蓝预设色值（浅 #3482FF / 深 #277AF7）与 miuix 0.8.8
 * lightColorScheme / darkColorScheme 的 primary 原值逐值一致，
 * 故默认档下本层与库默认色板完全等价。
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
    val preset = Accents.preset(Accents.selectedId)
    val controller = remember(dark, preset) {
        ThemeController(
            if (dark) ColorSchemeMode.Dark else ColorSchemeMode.Light,
            lightColors = accentScheme(dark = false, accent = preset.light),
            darkColors = accentScheme(dark = true, accent = preset.dark),
        )
    }
    MiuixTheme(controller = controller, content = content)
}


/**
 * 默认中性色板 + 主题色只染 primary 家族。派生口径照 miuix 默认
 * 蓝的相对关系：primaryVariant 略深、primaryContainer 略浅、
 * onPrimaryVariant 大幅提亮、tertiaryContainer 为主题色向卡片
 * 表面色混的浅底。MIUIX 蓝档派生值与库默认逐值接近（primary
 * 本身逐值一致），其余预设同理只动这六个令牌。
 */
private fun accentScheme(dark: Boolean, accent: Color): Colors {
    val base = if (dark) darkColorScheme() else lightColorScheme()
    val variant = lerp(accent, Color.Black, if (dark) 0.18f else 0.0f)
    val container = lerp(accent, Color.White, if (dark) 0.12f else 0.18f)
    val onVariant = lerp(accent, Color.White, if (dark) 0.45f else 0.62f)
    val tertiary = lerp(base.surfaceContainer, accent, if (dark) 0.22f else 0.10f)
    return if (dark) {
        darkColorScheme(
            primary = accent,
            primaryVariant = variant,
            onPrimaryVariant = onVariant,
            primaryContainer = container,
            tertiaryContainer = tertiary,
            tertiaryContainerVariant = tertiary,
            onTertiaryContainer = lerp(accent, Color.White, 0.18f),
            disabledPrimary = lerp(base.surfaceContainer, accent, 0.35f),
            disabledPrimaryButton = lerp(base.surfaceContainer, accent, 0.35f),
            disabledPrimarySlider = lerp(base.surfaceContainer, accent, 0.45f),
            sliderKeyPointForeground = lerp(accent, Color.White, 0.25f),
        )
    } else {
        lightColorScheme(
            primary = accent,
            primaryVariant = variant,
            onPrimaryVariant = onVariant,
            primaryContainer = container,
            tertiaryContainer = tertiary,
            tertiaryContainerVariant = tertiary,
            onTertiaryContainer = accent,
            disabledPrimary = lerp(Color.White, accent, 0.30f),
            disabledPrimaryButton = lerp(Color.White, accent, 0.30f),
            disabledPrimarySlider = lerp(Color.White, accent, 0.40f),
            sliderKeyPointForeground = lerp(accent, Color.White, 0.25f),
        )
    }
}
