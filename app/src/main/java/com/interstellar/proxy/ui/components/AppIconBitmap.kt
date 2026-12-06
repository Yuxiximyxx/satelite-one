package com.interstellar.proxy.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 把应用图标（含 API 26+ AdaptiveIconDrawable）栅格化成 Bitmap。
 * Compose [androidx.compose.ui.res.painterResource] 不能加载 adaptive XML，
 * 在 MagicOS 上会抛 Only VectorDrawables and rasterized asset types…（0.5.18 设置闪退）。
 */
fun Context.loadAppIconBitmap(sizePx: Int): Bitmap? {
    val drawable = runCatching {
        packageManager.getApplicationIcon(packageName)
    }.getOrNull() ?: return null
    return drawable.toBitmapKeepingAdaptive(sizePx)
}

fun Drawable.toBitmapKeepingAdaptive(sizePx: Int): Bitmap {
    if (this is BitmapDrawable && bitmap != null && !bitmap.isRecycled) {
        if (bitmap.width == sizePx && bitmap.height == sizePx) return bitmap
        return Bitmap.createScaledBitmap(bitmap, sizePx, sizePx, true)
    }
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    if (Build.VERSION.SDK_INT >= 26 && this is AdaptiveIconDrawable) {
        // 完整自适应图标：背景 + 前景一起画进画布，不丢背景
        setBounds(0, 0, sizePx, sizePx)
        draw(canvas)
    } else {
        setBounds(0, 0, sizePx, sizePx)
        draw(canvas)
    }
    return bitmap
}

@Composable
fun AppIconImage(
    size: Dp = 58.dp,
    corner: Dp = 14.dp,
    contentDescription: String?,
) {
    val context = LocalContext.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val bmp = remember(size, density.density) {
        val px = with(density) { size.roundToPx() }
        context.loadAppIconBitmap(px)
    }
    if (bmp != null) {
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = contentDescription,
            modifier = Modifier
                .size(size)
                .clip(RoundedCornerShape(corner)),
        )
    }
}
