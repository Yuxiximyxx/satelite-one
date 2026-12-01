package com.interstellar.proxy.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.interstellar.proxy.constant.Status
import com.interstellar.proxy.ui.theme.LocalInterstellarColors
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 仪表盘状态胶囊。从旧 GlassComponents 迁出，表面改走 miuix 色板，
 * 呼吸动画与文案语义保持不变。
 */
@Composable
fun StatusPill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    active: Boolean = false,
) {
    val scheme = MiuixTheme.colorScheme
    val breath = if (active) {
        rememberInfiniteTransition(label = "pillBreath").animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing), RepeatMode.Reverse),
            label = "pillBreathAlpha",
        ).value
    } else {
        0f
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(scheme.surfaceContainer)
            .border(1.dp, scheme.outline, RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .graphicsLayer { alpha = if (active) breath * 0.5f else 0f }
                    .clip(CircleShape)
                    .background(color),
            )
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(color),
            )
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text,
            color = scheme.onSurfaceVariantSummary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.5.sp,
        )
    }
}

/**
 * 仪表盘轨道英雄图。从旧 GlassComponents 迁出，绘制逻辑不变。
 */
@Composable
fun OrbitHero(
    status: Status,
    modifier: Modifier = Modifier,
    heroSize: Dp = 200.dp,
) {
    val colors = LocalInterstellarColors.current
    val strokeColor by animateColorAsState(
        targetValue = when (status) {
            Status.Started -> colors.primary
            Status.Starting -> colors.accent
            Status.Stopping -> colors.warning
            Status.Stopped -> colors.textTertiary
        },
        animationSpec = tween(360),
        label = "orbitColor",
    )
    val running = status == Status.Started
    val angle: Float
    val pulse: Float
    if (running || status == Status.Starting) {
        val idle = rememberInfiniteTransition(label = "orbit")
        angle = idle.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(11_000, easing = LinearEasing)),
            label = "orbitAngle",
        ).value
        pulse = idle.animateFloat(
            initialValue = 0.6f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
            label = "orbitPulse",
        ).value
    } else {
        angle = 0f
        pulse = 1f
    }
    val orbitScale by animateFloatAsState(
        targetValue = if (status == Status.Starting) pulse else if (running) 1f + (pulse - 1f) * 0.25f else 1f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 200f),
        label = "orbitScale",
    )

    androidx.compose.foundation.Canvas(modifier = modifier.size(heroSize)) {
        val c = center
        val r = size.minDimension / 2f
        val glowR = r * 0.95f
        drawCircle(
            brush = Brush.radialGradient(
                listOf(strokeColor.copy(alpha = 0.30f), Color.Transparent),
                center = c,
                radius = glowR,
            ),
            radius = glowR,
            center = c,
        )
        scale(orbitScale, orbitScale, pivot = c) {
            listOf(0.94f, 0.66f, 0.40f).forEachIndexed { i, f ->
                drawCircle(
                    color = strokeColor.copy(alpha = (0.34f - i * 0.09f).coerceAtLeast(0.10f)),
                    radius = r * f,
                    center = c,
                    style = Stroke(width = 1.6f - i * 0.3f),
                )
            }
            rotate(if (running) angle * 0.5f else 0f, pivot = c) {
                val d = r * 0.115f
                drawPath(
                    Path().apply {
                        moveTo(c.x, c.y - d)
                        lineTo(c.x + d, c.y)
                        lineTo(c.x, c.y + d)
                        lineTo(c.x - d, c.y)
                        close()
                    },
                    color = strokeColor,
                )
            }
            if (running) {
                rotate(angle, pivot = c) {
                    drawCircle(color = strokeColor, radius = r * 0.032f, center = Offset(c.x + r * 0.94f, c.y))
                }
                rotate(-angle * 0.62f + 140f, pivot = c) {
                    drawCircle(
                        color = strokeColor.copy(alpha = 0.75f),
                        radius = r * 0.024f,
                        center = Offset(c.x + r * 0.66f, c.y),
                    )
                }
            } else {
                drawCircle(color = strokeColor, radius = r * 0.032f, center = Offset(c.x + r * 0.94f, c.y))
            }
        }
    }
}
