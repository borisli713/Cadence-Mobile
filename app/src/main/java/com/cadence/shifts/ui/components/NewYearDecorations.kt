package com.cadence.shifts.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cadence.shifts.ui.theme.FestiveGold
import com.cadence.shifts.ui.theme.FestiveGoldBright
import com.cadence.shifts.ui.theme.NewYearChampagne
import com.cadence.shifts.ui.theme.NewYearGold
import com.cadence.shifts.ui.theme.NewYearIndigo
import com.cadence.shifts.ui.theme.NewYearSparkleCyan
import com.cadence.shifts.ui.theme.PureWhite
import com.cadence.shifts.ui.theme.cadenceColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class SparkleSpec(
    val xFraction: Float,
    val yOffset: Float,
    val speed: Float,
    val sizeDp: Float,
    val driftAmplitudeDp: Float,
    val phase: Float,
    val colorIndex: Int,
    val isRibbon: Boolean
)

/**
 * Lightweight animated New Year overlay combining gentle champagne confetti ribbons,
 * twinkling 4-point starbursts, and soft radial firework shimmer bursts.
 */
@Composable
fun NewYearSparkleOverlay(
    modifier: Modifier = Modifier,
    particleCount: Int = 30,
    onDarkSurface: Boolean = MaterialTheme.cadenceColors.isDark,
    alphaScale: Float = 1f
) {
    val particles = remember(particleCount) {
        List(particleCount) { i ->
            val seed = (i + 1) * 53
            SparkleSpec(
                xFraction = ((seed * 23) % 100) / 100f,
                yOffset = ((seed * 31) % 100) / 100f,
                speed = 0.55f + (((seed * 17) % 10) / 10f) * 0.75f,
                sizeDp = 2.6f + (((seed * 7) % 5) * 1.1f),
                driftAmplitudeDp = 10f + (((seed * 11) % 6) * 2.5f),
                phase = (seed % 360) * (PI.toFloat() / 180f),
                colorIndex = i % 4,
                isRibbon = i % 3 == 0
            )
        }
    }

    val transition = rememberInfiniteTransition(label = "new_year_sparkles")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "new_year_progress"
    )

    val palette = if (onDarkSurface) {
        remember { listOf(NewYearChampagne, FestiveGoldBright, NewYearSparkleCyan, PureWhite) }
    } else {
        remember { listOf(NewYearGold, FestiveGold, NewYearIndigo, NewYearSparkleCyan) }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // Two subtle pulsing starburst firework rings in the corners
        drawFireworkPulse(
            center = Offset(w * 0.18f, h * 0.22f),
            maxRadius = size.minDimension * 0.20f,
            cycle = (progress * 1.5f) % 1f,
            color = palette[1].copy(alpha = (if (onDarkSurface) 0.34f else 0.22f) * alphaScale)
        )
        drawFireworkPulse(
            center = Offset(w * 0.82f, h * 0.34f),
            maxRadius = size.minDimension * 0.18f,
            cycle = (progress * 1.5f + 0.5f) % 1f,
            color = palette[2].copy(alpha = (if (onDarkSurface) 0.30f else 0.20f) * alphaScale)
        )

        particles.forEach { p ->
            val yCycle = (p.yOffset + progress * p.speed) % 1f
            val y = yCycle * (h + 24.dp.toPx()) - 12.dp.toPx()
            val sway = sin((progress * 2f * PI.toFloat() * p.speed) + p.phase) *
                p.driftAmplitudeDp.dp.toPx()
            val x = (p.xFraction * w) + sway
            val twinkle = 0.45f + 0.55f * (0.5f + 0.5f * sin(progress * 6f * PI.toFloat() + p.phase))
            val color = palette[p.colorIndex].copy(alpha = (twinkle * 0.78f * alphaScale).coerceIn(0f, 1f))
            val px = p.sizeDp.dp.toPx()

            if (p.isRibbon) {
                rotate(degrees = (progress * 360f + p.phase * 57f) % 360f, pivot = Offset(x, y)) {
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(x - px * 0.9f, y - px * 0.32f),
                        size = Size(px * 1.8f, px * 0.64f),
                        cornerRadius = CornerRadius(px * 0.3f, px * 0.3f)
                    )
                }
            } else {
                drawFourPointStar(Offset(x, y), px * 1.15f, color)
            }
        }
    }
}

private fun DrawScope.drawFireworkPulse(
    center: Offset,
    maxRadius: Float,
    cycle: Float,
    color: Color
) {
    val fade = (1f - cycle).coerceIn(0f, 1f) * cycle.coerceAtMost(0.25f) * 4f
    val rayColor = color.copy(alpha = color.alpha * fade)
    val outer = maxRadius * (0.28f + cycle * 0.72f)
    val inner = outer * 0.58f
    val rays = 10
    for (i in 0 until rays) {
        val angle = (i * (360f / rays)) * (PI.toFloat() / 180f)
        val dx = cos(angle)
        val dy = sin(angle)
        drawLine(
            color = rayColor,
            start = Offset(center.x + dx * inner, center.y + dy * inner),
            end = Offset(center.x + dx * outer, center.y + dy * outer),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawFourPointStar(center: Offset, arm: Float, color: Color) {
    val waist = arm * 0.28f
    val path = Path().apply {
        moveTo(center.x, center.y - arm)
        quadraticTo(center.x + waist, center.y - waist, center.x + arm, center.y)
        quadraticTo(center.x + waist, center.y + waist, center.x, center.y + arm)
        quadraticTo(center.x - waist, center.y + waist, center.x - arm, center.y)
        quadraticTo(center.x - waist, center.y - waist, center.x, center.y - arm)
        close()
    }
    drawPath(path = path, color = color)
}

/**
 * Sleek shimmering New Year garland strip placed below the TopAppBar divider.
 */
@Composable
fun NewYearGarlandStrip(
    modifier: Modifier = Modifier,
    height: Dp = 18.dp,
    starCount: Int = 11
) {
    val isDark = MaterialTheme.cadenceColors.isDark
    val transition = rememberInfiniteTransition(label = "new_year_garland")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "new_year_garland_phase"
    )
    val palette = if (isDark) {
        remember { listOf(NewYearChampagne, NewYearSparkleCyan, FestiveGoldBright, PureWhite) }
    } else {
        remember { listOf(NewYearGold, NewYearIndigo, FestiveGold, NewYearSparkleCyan) }
    }
    val lineColor = if (isDark) FestiveGoldBright.copy(alpha = 0.42f) else NewYearGold.copy(alpha = 0.35f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val count = starCount.coerceAtLeast(4)
        val span = w / count
        val ribbon = Path().apply {
            moveTo(0f, 3.dp.toPx())
            for (i in 0 until count) {
                val xStart = i * span
                quadraticTo(xStart + span * 0.5f, h * 0.65f, xStart + span, 3.dp.toPx())
            }
        }
        drawPath(path = ribbon, color = lineColor, style = Stroke(width = 1.2.dp.toPx()))

        for (i in 0 until count) {
            val x = i * span + span * 0.5f
            val y = h * 0.38f + 2.dp.toPx()
            val wave = 0.5f + 0.5f * sin(phase * 2f * PI.toFloat() + i * 1.1f)
            val color = palette[i % palette.size]
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = (0.18f + wave * 0.36f)), Color.Transparent),
                    center = Offset(x, y),
                    radius = 8.dp.toPx()
                ),
                radius = 8.dp.toPx(),
                center = Offset(x, y)
            )
            drawFourPointStar(
                center = Offset(x, y),
                arm = (3.2f + wave * 1.4f).dp.toPx(),
                color = color.copy(alpha = 0.72f + wave * 0.28f)
            )
        }
    }
}

/**
 * Crisp golden sparkling crown/star badge perched on the top-right corner of the app logo.
 */
@Composable
fun NewYearBadgeAccent(
    modifier: Modifier = Modifier,
    size: Dp = 24.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        rotate(degrees = 14f, pivot = Offset(w * 0.5f, h * 0.55f)) {
            val crown = Path().apply {
                moveTo(w * 0.14f, h * 0.72f)
                lineTo(w * 0.10f, h * 0.34f)
                lineTo(w * 0.32f, h * 0.50f)
                lineTo(w * 0.50f, h * 0.18f)
                lineTo(w * 0.68f, h * 0.50f)
                lineTo(w * 0.90f, h * 0.34f)
                lineTo(w * 0.86f, h * 0.72f)
                close()
            }
            drawPath(
                path = crown,
                brush = Brush.linearGradient(
                    colors = listOf(NewYearChampagne, FestiveGoldBright, NewYearGold),
                    start = Offset(w * 0.1f, h * 0.2f),
                    end = Offset(w * 0.9f, h * 0.75f)
                )
            )
            drawRoundRect(
                color = PureWhite.copy(alpha = 0.9f),
                topLeft = Offset(w * 0.14f, h * 0.68f),
                size = Size(w * 0.72f, h * 0.11f),
                cornerRadius = CornerRadius(h * 0.06f, h * 0.06f)
            )
            drawFourPointStar(
                center = Offset(w * 0.86f, h * 0.20f),
                arm = w * 0.16f,
                color = PureWhite
            )
        }
    }
}

/**
 * Swaying golden star ornaments for the top-right edge of dark hero banners.
 */
@Composable
fun NewYearHeroOrnaments(
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "new_year_hero_ornaments")
    val sway by transition.animateFloat(
        initialValue = -3.8f,
        targetValue = 3.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "new_year_sway"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        drawHangingStar(
            anchorX = w * 0.84f,
            stringLength = h * 0.25f,
            arm = 11.dp.toPx(),
            angleDeg = sway,
            color = NewYearChampagne
        )
        drawHangingStar(
            anchorX = w * 0.93f,
            stringLength = h * 0.37f,
            arm = 13.dp.toPx(),
            angleDeg = -sway * 0.8f,
            color = FestiveGoldBright
        )
    }
}

private fun DrawScope.drawHangingStar(
    anchorX: Float,
    stringLength: Float,
    arm: Float,
    angleDeg: Float,
    color: Color
) {
    rotate(degrees = angleDeg, pivot = Offset(anchorX, 0f)) {
        drawLine(
            color = color.copy(alpha = 0.6f),
            start = Offset(anchorX, 0f),
            end = Offset(anchorX, stringLength),
            strokeWidth = 1.2.dp.toPx()
        )
        val center = Offset(anchorX, stringLength + arm * 0.7f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(color.copy(alpha = 0.42f), Color.Transparent),
                center = center,
                radius = arm * 1.6f
            ),
            radius = arm * 1.6f,
            center = center
        )
        drawFourPointStar(center, arm, color.copy(alpha = 0.95f))
    }
}
