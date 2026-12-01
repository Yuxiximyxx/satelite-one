package com.interstellar.proxy.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

/**
 * MIUIX (HyperOS) theme layer — Phase 1 of the MIUIX migration.
 *
 * This file only *nests* miuix's [MiuixTheme] around the app content so
 * later phases can start using miuix components; it deliberately does
 * not restyle anything yet. [InterstellarTheme] stays on the outside and
 * keeps providing the app's own color system and the system-bar
 * handling — this layer never touches the system bars.
 *
 * The switch is compile-time on purpose: the data layer is off-limits
 * for migration work, so there is nowhere sanctioned to persist a
 * runtime toggle. Flip [USE_MIUIIX] and rebuild to switch.
 */
const val USE_MIUIIX = false

/**
 * Wraps [content] in miuix's theme when [USE_MIUIIX] is on, and passes
 * [content] through untouched when it is off.
 *
 * Dark/light resolution mirrors [InterstellarTheme] exactly (including
 * the legacy "aerospace" / "day" mode names), so both layers always
 * agree on brightness. The miuix controller's seed color follows the
 * app's existing macaron accent ([Accents.current]) — no new state is
 * introduced.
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
            if (dark) ColorSchemeMode.Dark else ColorSchemeMode.Light,
            keyColor = keyColor,
        )
    }
    MiuixTheme(controller = controller, content = content)
}
