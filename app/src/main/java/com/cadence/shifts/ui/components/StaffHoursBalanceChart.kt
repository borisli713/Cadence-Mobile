package com.cadence.shifts.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.cadence.shifts.R
import com.cadence.shifts.data.model.Shift
import com.cadence.shifts.data.model.StaffDirectoryEntry
import com.cadence.shifts.domain.FairnessEngine
import com.cadence.shifts.ui.theme.Blue600
import com.cadence.shifts.ui.theme.Emerald600
import com.cadence.shifts.ui.theme.cadenceColors
import kotlin.math.max

@Composable
fun StaffHoursBalanceChart(
    staffDirectory: List<StaffDirectoryEntry>,
    shifts: List<Shift>,
    modifier: Modifier = Modifier
) {
    val rows = remember(staffDirectory, shifts) {
        val scheduledByUid = FairnessEngine.computeScheduledHoursByUid(shifts)
        staffDirectory.map { s ->
            val scheduled = scheduledByUid[s.uid] ?: s.scheduledHoursThisWeek
            val total = s.totalHoursWorked + scheduled
            StaffChartRow(
                name = s.displayName,
                logged = s.totalHoursWorked,
                scheduled = scheduled,
                target = max(1.0, s.weeklyHoursTarget),
                total = total
            )
        }.sortedBy { it.total / it.target }
    }

    var revealTriggered by remember { mutableStateOf(false) }
    LaunchedEffect(rows.size) {
        revealTriggered = true
    }
    val barProgress by animateFloatAsState(
        targetValue = if (revealTriggered) 1f else 0f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "chart_bar_reveal"
    )

    val palette = MaterialTheme.cadenceColors
    CadenceCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.chart_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Emerald600)
                    )
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Blue600)
                    )
                    Box(
                        modifier = Modifier
                            .size(width = 3.dp, height = 10.dp)
                            .background(palette.textPrimary)
                    )
                }
            }
            Text(
                text = stringResource(R.string.chart_legend),
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary
            )
        }

        if (rows.isEmpty()) {
            Text(
                text = stringResource(R.string.chart_empty),
                style = MaterialTheme.typography.bodySmall,
                color = palette.textSecondary,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        } else {
            val maxAxis = remember(rows) {
                max(45.0, rows.maxOf { max(it.total, it.target) } * 1.1)
            }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                rows.take(10).forEach { row ->
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = row.name,
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.textPrimary
                            )
                            Text(
                                text = stringResource(
                                    R.string.chart_hours_format,
                                    FairnessEngine.formatHours(row.logged),
                                    FairnessEngine.formatHours(row.scheduled),
                                    row.target.toInt()
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary
                            )
                        }

                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                        ) {
                            val w = size.width
                            val h = size.height
                            val radius = CornerRadius(h / 2f, h / 2f)

                            // Track
                            drawRoundRect(
                                color = palette.surfaceMuted,
                                topLeft = Offset.Zero,
                                size = Size(w, h),
                                cornerRadius = radius
                            )

                            // Logged hours (Emerald)
                            val loggedW = ((row.logged / maxAxis) * w * barProgress).toFloat().coerceIn(0f, w)
                            if (loggedW > 0f) {
                                drawRoundRect(
                                    color = Emerald600,
                                    topLeft = Offset.Zero,
                                    size = Size(loggedW, h),
                                    cornerRadius = radius
                                )
                            }

                            // Scheduled hours (Blue)
                            val schedW = ((row.scheduled / maxAxis) * w * barProgress).toFloat()
                                .coerceIn(0f, (w - loggedW).coerceAtLeast(0f))
                            if (schedW > 0f) {
                                drawRoundRect(
                                    color = Blue600,
                                    topLeft = Offset(loggedW, 0f),
                                    size = Size(schedW, h),
                                    cornerRadius = radius
                                )
                            }

                            // Target marker
                            val targetX = ((row.target / maxAxis) * w).toFloat().coerceIn(2f, w - 2f)
                            drawLine(
                                color = palette.textPrimary,
                                start = Offset(targetX, 0f),
                                end = Offset(targetX, h),
                                strokeWidth = 3f
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class StaffChartRow(
    val name: String,
    val logged: Double,
    val scheduled: Double,
    val target: Double,
    val total: Double
)
