package com.cadence.shifts.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cadence.shifts.R
import com.cadence.shifts.ui.theme.Blue500
import com.cadence.shifts.ui.theme.Blue700
import com.cadence.shifts.ui.theme.Cyan50
import com.cadence.shifts.ui.theme.Cyan500
import com.cadence.shifts.ui.theme.FestiveCrimson
import com.cadence.shifts.ui.theme.FestiveCrimsonBright
import com.cadence.shifts.ui.theme.FestiveGoldBright
import com.cadence.shifts.ui.theme.FestivePine
import com.cadence.shifts.ui.theme.HeroIndigoEnd
import com.cadence.shifts.ui.theme.HeroMidnightMid
import com.cadence.shifts.ui.theme.HeroMidnightStart
import com.cadence.shifts.ui.theme.Indigo600
import com.cadence.shifts.ui.theme.NewYearChampagne
import com.cadence.shifts.ui.theme.NewYearGold
import com.cadence.shifts.ui.theme.NewYearIndigo
import com.cadence.shifts.ui.theme.NewYearSparkleCyan
import com.cadence.shifts.ui.theme.PureWhite
import com.cadence.shifts.ui.theme.Slate200
import com.cadence.shifts.util.SeasonalThemeMode
import com.cadence.shifts.util.rememberSeasonalMode
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar

@Composable
fun CadenceAppRevealContainer(
    triggerKey: Int,
    displayName: String?,
    content: @Composable () -> Unit
) {
    var showOverlay by remember(triggerKey) { mutableStateOf(true) }
    var fastDismiss by remember(triggerKey) { mutableStateOf(false) }

    val logoScale = remember(triggerKey) { Animatable(0.58f) }
    val logoRotation = remember(triggerKey) { Animatable(-16f) }
    val ringSweep = remember(triggerKey) { Animatable(0f) }
    val rippleProgress = remember(triggerKey) { Animatable(0f) }
    val textProgress = remember(triggerKey) { Animatable(0f) }
    val overlayAlpha = remember(triggerKey) { Animatable(1f) }
    val contentReveal = remember(triggerKey) { Animatable(0f) }

    LaunchedEffect(triggerKey) {
        showOverlay = true
        fastDismiss = false
        coroutineScope {
            launch {
                logoScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
            launch {
                logoRotation.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = 0.72f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
            launch {
                ringSweep.animateTo(
                    targetValue = 360f,
                    animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
                )
            }
            launch {
                rippleProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing)
                )
            }
            launch {
                delay(90L)
                textProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = 0.85f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        }
        val waitUntilMs = System.currentTimeMillis() + 360L
        while (!fastDismiss && System.currentTimeMillis() < waitUntilMs) {
            delay(35L)
        }
        coroutineScope {
            launch {
                overlayAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
                )
            }
            launch {
                contentReveal.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = 0.88f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        }
        showOverlay = false
    }

    val scaleContent = 0.975f + (0.025f * contentReveal.value.coerceIn(0f, 1f))
    val alphaContent = if (showOverlay) {
        0.55f + 0.45f * contentReveal.value.coerceIn(0f, 1f)
    } else {
        1f
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scaleContent
                    scaleY = scaleContent
                    alpha = alphaContent
                }
        ) {
            content()
        }

        if (showOverlay) {
            WelcomeCurvedOverlay(
                displayName = displayName,
                logoScale = logoScale.value,
                logoRotation = logoRotation.value,
                ringSweep = ringSweep.value,
                rippleProgress = rippleProgress.value,
                textProgress = textProgress.value,
                overlayAlpha = overlayAlpha.value,
                onTapSkip = { fastDismiss = true }
            )
        }
    }
}

@Composable
private fun WelcomeCurvedOverlay(
    displayName: String?,
    logoScale: Float,
    logoRotation: Float,
    ringSweep: Float,
    rippleProgress: Float,
    textProgress: Float,
    overlayAlpha: Float,
    onTapSkip: () -> Unit
) {
    val greetingRes = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> R.string.welcome_greeting_morning
            in 12..17 -> R.string.welcome_greeting_afternoon
            else -> R.string.welcome_greeting_evening
        }
    }
    val firstName = remember(displayName) {
        displayName?.trim()?.substringBefore(" ")?.takeIf { it.isNotBlank() }
    }
    val textSlidePx = with(LocalDensity.current) { 22.dp.toPx() }
    val overlayLiftPx = with(LocalDensity.current) { 18.dp.toPx() }
    val seasonalMode = rememberSeasonalMode()
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = overlayAlpha.coerceIn(0f, 1f)
                translationY = -(1f - overlayAlpha.coerceIn(0f, 1f)) * overlayLiftPx
                val liftScale = 1f + (1f - overlayAlpha.coerceIn(0f, 1f)) * 0.03f
                scaleX = liftScale
                scaleY = liftScale
            }
            .background(
                Brush.linearGradient(
                    colors = listOf(HeroMidnightStart, HeroMidnightMid, HeroIndigoEnd)
                )
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onTapSkip
            )
            .safeDrawingPadding()
            .testTag("welcome_animation_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val topGlow = when (seasonalMode) {
                SeasonalThemeMode.CHRISTMAS -> FestiveCrimson
                SeasonalThemeMode.NEW_YEAR -> NewYearGold
                SeasonalThemeMode.OFF -> Blue500
            }
            val bottomGlow = when (seasonalMode) {
                SeasonalThemeMode.CHRISTMAS -> FestivePine
                SeasonalThemeMode.NEW_YEAR -> NewYearIndigo
                SeasonalThemeMode.OFF -> Indigo600
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        topGlow.copy(alpha = 0.28f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.82f, size.height * 0.18f),
                    radius = size.minDimension * 0.58f
                ),
                radius = size.minDimension * 0.58f,
                center = Offset(size.width * 0.82f, size.height * 0.18f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        bottomGlow.copy(alpha = 0.28f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.18f, size.height * 0.82f),
                    radius = size.minDimension * 0.52f
                ),
                radius = size.minDimension * 0.52f,
                center = Offset(size.width * 0.18f, size.height * 0.82f)
            )
        }

        SeasonalBackdropOverlay(
            mode = seasonalMode,
            modifier = Modifier.fillMaxSize(),
            count = 36,
            onDarkSurface = true,
            alphaScale = 0.85f
        )

        Column(
            modifier = Modifier.padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Box(
                modifier = Modifier.size(124.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val rippleRadius = (size.minDimension * 0.34f) + (size.minDimension * 0.18f * rippleProgress)
                    val rippleAlpha = (1f - rippleProgress).coerceIn(0f, 1f) * 0.45f
                    drawCircle(
                        color = Cyan50.copy(alpha = rippleAlpha),
                        radius = rippleRadius,
                        style = Stroke(width = 2.dp.toPx())
                    )
                    val arcPadding = 10.dp.toPx()
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = when (seasonalMode) {
                                SeasonalThemeMode.CHRISTMAS -> listOf(FestiveGoldBright, FestiveCrimsonBright, Cyan50, FestiveGoldBright)
                                SeasonalThemeMode.NEW_YEAR -> listOf(FestiveGoldBright, NewYearChampagne, NewYearSparkleCyan, FestiveGoldBright)
                                SeasonalThemeMode.OFF -> listOf(Cyan50, Cyan500, Indigo600, Cyan50)
                            }
                        ),
                        startAngle = -90f,
                        sweepAngle = ringSweep,
                        useCenter = false,
                        topLeft = Offset(arcPadding, arcPadding),
                        size = Size(size.width - arcPadding * 2, size.height - arcPadding * 2),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                Box(
                    modifier = Modifier.graphicsLayer {
                        scaleX = logoScale
                        scaleY = logoScale
                        rotationZ = logoRotation
                    }
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.24f)),
                        shadowElevation = 12.dp,
                        modifier = Modifier.size(78.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(24.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(Blue500, Blue700, Indigo600)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = stringResource(R.string.app_name),
                                tint = PureWhite,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }
                    SeasonalLogoAccent(
                        mode = seasonalMode,
                        size = 40.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 12.dp, y = (-16).dp)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.graphicsLayer {
                    val p = textProgress.coerceIn(0f, 1f)
                    alpha = p
                    translationY = (1f - p) * textSlidePx
                }
            ) {
                SeasonalGreetingPill(
                    mode = seasonalMode,
                    onDarkSurface = true
                )

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = PureWhite.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, PureWhite.copy(alpha = 0.20f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(greetingRes),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = Cyan50
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = if (firstName != null) {
                        stringResource(R.string.welcome_opening_personal, firstName)
                    } else {
                        stringResource(R.string.welcome_opening_generic)
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = stringResource(R.string.tagline),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate200.copy(alpha = 0.88f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
