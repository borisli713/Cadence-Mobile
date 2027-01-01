package com.cadence.shifts.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cadence.shifts.R
import com.cadence.shifts.ui.theme.FestiveCrimson
import com.cadence.shifts.ui.theme.FestiveCrimsonSoft
import com.cadence.shifts.ui.theme.FestiveGoldBright
import com.cadence.shifts.ui.theme.NewYearGold
import com.cadence.shifts.ui.theme.cadenceColors
import com.cadence.shifts.util.SeasonalHelper
import com.cadence.shifts.util.SeasonalThemeMode

private fun seasonalModeIcon(mode: SeasonalThemeMode): ImageVector = when (mode) {
    SeasonalThemeMode.OFF -> Icons.Rounded.VisibilityOff
    SeasonalThemeMode.CHRISTMAS -> Icons.Rounded.AcUnit
    SeasonalThemeMode.NEW_YEAR -> Icons.Rounded.Celebration
}

@Composable
private fun seasonalAccentColor(mode: SeasonalThemeMode): Color {
    val palette = MaterialTheme.cadenceColors
    return when (mode) {
        SeasonalThemeMode.OFF -> palette.textSecondary
        SeasonalThemeMode.CHRISTMAS -> if (palette.isDark) FestiveCrimsonSoft else FestiveCrimson
        SeasonalThemeMode.NEW_YEAR -> if (palette.isDark) FestiveGoldBright else NewYearGold
    }
}

@Composable
fun SeasonalSettingsRow(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = MaterialTheme.cadenceColors
    val currentMode by SeasonalHelper.seasonalModeFlow.collectAsStateWithLifecycle()

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = palette.surfaceSubtle,
        border = BorderStroke(1.dp, palette.borderStrong),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .minimumInteractiveComponentSize()
            .testTag("profile_seasonal_button")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = seasonalModeIcon(currentMode),
                contentDescription = null,
                tint = seasonalAccentColor(currentMode),
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.seasonal_settings_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textPrimary
                )
                Text(
                    text = stringResource(currentMode.labelRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = palette.textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun SeasonalPickerDialog(
    onDismiss: () -> Unit,
    onModeSelected: (SeasonalThemeMode) -> Unit
) {
    val palette = MaterialTheme.cadenceColors
    val selectedMode by SeasonalHelper.seasonalModeFlow.collectAsStateWithLifecycle()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Celebration,
                contentDescription = null,
                tint = seasonalAccentColor(selectedMode)
            )
        },
        title = {
            Text(
                text = stringResource(R.string.seasonal_picker_title),
                color = palette.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.seasonal_picker_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SeasonalThemeMode.entries.forEach { mode ->
                        val isSelected = mode == selectedMode
                        val accent = seasonalAccentColor(mode)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) palette.infoBg else palette.surfaceSubtle,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) palette.brandAccentStrong.copy(alpha = 0.5f) else palette.borderStrong
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onModeSelected(mode) }
                                .testTag("seasonal_option_${mode.key}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(
                                            if (isSelected) palette.surface else palette.surfaceMuted
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = seasonalModeIcon(mode),
                                        contentDescription = null,
                                        tint = if (isSelected) accent else palette.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(mode.labelRes),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) palette.brandAccentStrong else palette.textPrimary
                                    )
                                    Text(
                                        text = stringResource(mode.descriptionRes),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                }
                                if (isSelected) {
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = palette.brandAccentStrong,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close))
            }
        }
    )
}
