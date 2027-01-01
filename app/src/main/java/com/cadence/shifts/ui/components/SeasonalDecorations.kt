package com.cadence.shifts.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cadence.shifts.R
import com.cadence.shifts.ui.theme.FestiveCrimson
import com.cadence.shifts.ui.theme.FestiveCrimsonBright
import com.cadence.shifts.ui.theme.FestiveCrimsonDeep
import com.cadence.shifts.ui.theme.FestiveCrimsonSoft
import com.cadence.shifts.ui.theme.FestiveGold
import com.cadence.shifts.ui.theme.FestiveGoldBright
import com.cadence.shifts.ui.theme.FestiveIce
import com.cadence.shifts.ui.theme.FestivePineBright
import com.cadence.shifts.ui.theme.FestiveWireDark
import com.cadence.shifts.ui.theme.FestiveWireLight
import com.cadence.shifts.ui.theme.NewYearChampagne
import com.cadence.shifts.ui.theme.NewYearGold
import com.cadence.shifts.ui.theme.NewYearIndigo
import com.cadence.shifts.ui.theme.PureWhite
import com.cadence.shifts.ui.theme.cadenceColors
import com.cadence.shifts.util.SeasonalThemeMode
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class SnowflakeSpec(
    val xFraction: Float,
    val yOffset: Float,
    val speed: Float,
    val radiusDp: Float,
    val driftAmplitudeDp: Float,
    val driftPhase: Float,
    val alpha: Float,
    val isStarFlake: Boolean
)

/**
 * Lightweight, non-interactive animated snowfall backdrop tuned for both light and dark surfaces.
 */
@Composable
fun SnowfallOverlay(
    modifier: Modifier = Modifier,
    flakeCount: Int = 28,
    onDarkSurface: Boolean = MaterialTheme.cadenceColors.isDark,
    alphaScale: Float = 1f
) {
    val flakes = remember(flakeCount) {
        List(flakeCount) { i ->
            val seed = (i + 1) * 37
            SnowflakeSpec(
                xFraction = ((seed * 19) % 100) / 100f,
                yOffset = ((seed * 29) % 100) / 100f,
                speed = 0.65f + (((seed * 13) % 10) / 10f) * 0.9f,
                radiusDp = 1.6f + (((seed * 7) % 5) * 0.65f),
                driftAmplitudeDp = 8f + (((seed * 11) % 6) * 2.8f),
                driftPhase = (seed % 360) * (PI.toFloat() / 180f),
                alpha = 0.35f + (((seed * 23) % 6) * 0.09f),
                isStarFlake = i % 5 == 0
            )
        }
    }

    val transition = rememberInfiniteTransition(label = "seasonal_snowfall")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "snowfall_progress"
    )

    val primaryColor = if (onDarkSurface) PureWhite else FestiveIce
    val secondaryColor = if (onDarkSurface) FestiveIce else PureWhite

    Canvas(modifier = modifier) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        flakes.forEachIndexed { idx, flake ->
            val yCycle = (flake.yOffset + progress * flake.speed) % 1f
            val y = yCycle * (size.height + 24.dp.toPx()) - 12.dp.toPx()
            val sway = sin((progress * 2f * PI.toFloat() * flake.speed) + flake.driftPhase) *
                flake.driftAmplitudeDp.dp.toPx()
            val x = (flake.xFraction * size.width) + sway
            val radius = flake.radiusDp.dp.toPx()
            val color = (if (idx % 2 == 0) primaryColor else secondaryColor)
                .copy(alpha = (flake.alpha * alphaScale).coerceIn(0f, 1f))

            if (flake.isStarFlake) {
                drawTinyStarSnowflake(Offset(x, y), radius * 1.45f, color)
            } else {
                drawCircle(color = color, radius = radius, center = Offset(x, y))
            }
        }
    }
}

private fun DrawScope.drawTinyStarSnowflake(center: Offset, arm: Float, color: Color) {
    val stroke = (arm * 0.28f).coerceAtLeast(1f)
    for (angle in listOf(0f, 60f, 120f)) {
        val rad = angle * (PI.toFloat() / 180f)
        val dx = cos(rad) * arm
        val dy = sin(rad) * arm
        drawLine(
            color = color,
            start = Offset(center.x - dx, center.y - dy),
            end = Offset(center.x + dx, center.y + dy),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Compact twinkling string lights strip suitable for placing directly below the TopAppBar divider
 * or along the top edge of featured cards.
 */
@Composable
fun HolidayStringLightsStrip(
    modifier: Modifier = Modifier,
    height: Dp = 18.dp,
    bulbCount: Int = 11
) {
    val isDark = MaterialTheme.cadenceColors.isDark
    val transition = rememberInfiniteTransition(label = "seasonal_lights")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "lights_phase"
    )
    val bulbPalette = remember {
        listOf(FestiveCrimsonBright, FestiveGoldBright, FestivePineBright, FestiveIce)
    }
    val wireColor = if (isDark) FestiveWireDark else FestiveWireLight

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val count = bulbCount.coerceAtLeast(4)
        val span = w / count
        val wirePath = Path().apply {
            moveTo(0f, 2.dp.toPx())
            for (i in 0 until count) {
                val xStart = i * span
                val xMid = xStart + span * 0.5f
                val xEnd = xStart + span
                quadraticTo(xMid, h * 0.55f, xEnd, 2.dp.toPx())
            }
        }
        drawPath(
            path = wirePath,
            color = wireColor.copy(alpha = if (isDark) 0.72f else 0.55f),
            style = Stroke(width = 1.25.dp.toPx())
        )

        for (i in 0 until count) {
            val bulbX = i * span + span * 0.5f
            val bulbY = h * 0.34f + 2.dp.toPx()
            val bulbColor = bulbPalette[i % bulbPalette.size]
            val wave = 0.5f + 0.5f * sin((phase * 2f * PI.toFloat()) + (i * 1.15f))
            val glowAlpha = if (isDark) 0.25f + wave * 0.45f else 0.16f + wave * 0.30f
            val coreAlpha = 0.65f + wave * 0.35f

            // Socket cap
            drawRect(
                color = wireColor,
                topLeft = Offset(bulbX - 1.6.dp.toPx(), bulbY - 4.dp.toPx()),
                size = Size(3.2.dp.toPx(), 2.8.dp.toPx())
            )
            // Ambient glow halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(bulbColor.copy(alpha = glowAlpha), Color.Transparent),
                    center = Offset(bulbX, bulbY + 1.5.dp.toPx()),
                    radius = 8.dp.toPx()
                ),
                radius = 8.dp.toPx(),
                center = Offset(bulbX, bulbY + 1.5.dp.toPx())
            )
            // Glowing bulb droplet
            drawCircle(
                color = bulbColor.copy(alpha = coreAlpha),
                radius = 2.6.dp.toPx(),
                center = Offset(bulbX, bulbY + 1.5.dp.toPx())
            )
        }
    }
}

/**
 * Playful vector Santa hat badge designed to perch on the top-right corner of the app logo.
 */
@Composable
fun FestiveHatAccent(
    modifier: Modifier = Modifier,
    size: Dp = 24.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        rotate(degrees = 18f, pivot = Offset(w * 0.48f, h * 0.58f)) {
            // Crimson hat cone draping to the right
            val hatPath = Path().apply {
                moveTo(w * 0.14f, h * 0.66f)
                quadraticTo(w * 0.36f, h * 0.08f, w * 0.86f, h * 0.34f)
                quadraticTo(w * 0.72f, h * 0.46f, w * 0.76f, h * 0.66f)
                close()
            }
            drawPath(
                path = hatPath,
                brush = Brush.linearGradient(
                    colors = listOf(FestiveCrimsonBright, FestiveCrimson, FestiveCrimsonDeep),
                    start = Offset(w * 0.15f, h * 0.18f),
                    end = Offset(w * 0.82f, h * 0.72f)
                )
            )
            // Soft white fur brim
            drawRoundRect(
                color = PureWhite,
                topLeft = Offset(w * 0.06f, h * 0.58f),
                size = Size(w * 0.76f, h * 0.22f),
                cornerRadius = CornerRadius(h * 0.12f, h * 0.12f)
            )
            // Round white pom-pom
            drawCircle(
                color = PureWhite,
                radius = w * 0.13f,
                center = Offset(w * 0.87f, h * 0.36f)
            )
        }
    }
}

/**
 * Delicate swaying bauble ornaments rendered inside the top-right corner of dark hero banners.
 */
@Composable
fun HeroOrnamentCluster(
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "hero_ornaments")
    val sway by transition.animateFloat(
        initialValue = -3.5f,
        targetValue = 3.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ornament_sway"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        drawHangingBauble(
            anchorX = w * 0.84f,
            stringLength = h * 0.24f,
            radius = 11.dp.toPx(),
            angleDeg = sway,
            bodyColors = listOf(FestiveGoldBright, FestiveGold),
            capColor = FestiveGoldBright
        )
        drawHangingBauble(
            anchorX = w * 0.93f,
            stringLength = h * 0.36f,
            radius = 13.dp.toPx(),
            angleDeg = -sway * 0.85f,
            bodyColors = listOf(FestiveCrimsonBright, FestiveCrimsonDeep),
            capColor = FestiveGoldBright
        )
    }
}

private fun DrawScope.drawHangingBauble(
    anchorX: Float,
    stringLength: Float,
    radius: Float,
    angleDeg: Float,
    bodyColors: List<Color>,
    capColor: Color
) {
    rotate(degrees = angleDeg, pivot = Offset(anchorX, 0f)) {
        drawLine(
            color = capColor.copy(alpha = 0.65f),
            start = Offset(anchorX, 0f),
            end = Offset(anchorX, stringLength),
            strokeWidth = 1.2.dp.toPx()
        )
        val centerY = stringLength + radius
        drawRoundRect(
            color = capColor.copy(alpha = 0.9f),
            topLeft = Offset(anchorX - radius * 0.32f, stringLength - 2.dp.toPx()),
            size = Size(radius * 0.64f, radius * 0.38f),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    PureWhite.copy(alpha = 0.55f),
                    bodyColors.first().copy(alpha = 0.82f),
                    bodyColors.last().copy(alpha = 0.72f)
                ),
                center = Offset(anchorX - radius * 0.32f, centerY - radius * 0.32f),
                radius = radius * 1.3f
            ),
            radius = radius,
            center = Offset(anchorX, centerY)
        )
    }
}

/**
 * Compact festive greeting pill used on the hero card, auth header, and welcome overlay.
 */
@Composable
fun SeasonalGreetingPill(
    modifier: Modifier = Modifier,
    mode: SeasonalThemeMode = SeasonalThemeMode.CHRISTMAS,
    onDarkSurface: Boolean = true
) {
    if (mode == SeasonalThemeMode.OFF) return

    val isNewYear = mode == SeasonalThemeMode.NEW_YEAR
    val bgColor = if (isNewYear) {
        if (onDarkSurface) NewYearIndigo.copy(alpha = 0.36f) else NewYearGold.copy(alpha = 0.14f)
    } else {
        if (onDarkSurface) FestiveCrimson.copy(alpha = 0.32f) else FestiveCrimson.copy(alpha = 0.12f)
    }
    val borderColor = if (isNewYear) {
        if (onDarkSurface) NewYearChampagne.copy(alpha = 0.55f) else NewYearGold.copy(alpha = 0.38f)
    } else {
        if (onDarkSurface) FestiveGoldBright.copy(alpha = 0.48f) else FestiveCrimson.copy(alpha = 0.28f)
    }
    val textColor = if (isNewYear) {
        if (onDarkSurface) NewYearChampagne else NewYearGold
    } else {
        if (onDarkSurface) FestiveGoldBright else FestiveCrimsonDeep
    }
    val iconTint = if (isNewYear) {
        if (onDarkSurface) FestiveGoldBright else NewYearIndigo
    } else {
        if (onDarkSurface) FestiveCrimsonSoft else FestiveCrimson
    }
    val icon = if (isNewYear) Icons.Rounded.AutoAwesome else Icons.Rounded.AcUnit
    val labelRes = if (isNewYear) R.string.seasonal_new_year_greeting else R.string.seasonal_greeting

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = stringResource(labelRes),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = textColor,
                maxLines = 1
            )
        }
    }
}

@Composable
fun SeasonalBackdropOverlay(
    mode: SeasonalThemeMode,
    modifier: Modifier = Modifier,
    count: Int = 28,
    onDarkSurface: Boolean = MaterialTheme.cadenceColors.isDark,
    alphaScale: Float = 1f
) {
    when (mode) {
        SeasonalThemeMode.CHRISTMAS -> SnowfallOverlay(
            modifier = modifier,
            flakeCount = count,
            onDarkSurface = onDarkSurface,
            alphaScale = alphaScale
        )
        SeasonalThemeMode.NEW_YEAR -> NewYearSparkleOverlay(
            modifier = modifier,
            particleCount = count,
            onDarkSurface = onDarkSurface,
            alphaScale = alphaScale
        )
        SeasonalThemeMode.OFF -> Unit
    }
}

@Composable
fun SeasonalGarlandStrip(
    mode: SeasonalThemeMode,
    modifier: Modifier = Modifier,
    height: Dp = 16.dp,
    count: Int = 10
) {
    when (mode) {
        SeasonalThemeMode.CHRISTMAS -> HolidayStringLightsStrip(modifier = modifier, height = height, bulbCount = count)
        SeasonalThemeMode.NEW_YEAR -> NewYearGarlandStrip(modifier = modifier, height = height, starCount = count)
        SeasonalThemeMode.OFF -> Unit
    }
}

@Composable
fun SeasonalLogoAccent(
    mode: SeasonalThemeMode,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp
) {
    when (mode) {
        SeasonalThemeMode.CHRISTMAS -> FestiveHatAccent(modifier = modifier, size = size)
        SeasonalThemeMode.NEW_YEAR -> NewYearBadgeAccent(modifier = modifier, size = size)
        SeasonalThemeMode.OFF -> Unit
    }
}

@Composable
fun SeasonalHeroOrnaments(
    mode: SeasonalThemeMode,
    modifier: Modifier = Modifier
) {
    when (mode) {
        SeasonalThemeMode.CHRISTMAS -> HeroOrnamentCluster(modifier = modifier)
        SeasonalThemeMode.NEW_YEAR -> NewYearHeroOrnaments(modifier = modifier)
        SeasonalThemeMode.OFF -> Unit
    }
}

