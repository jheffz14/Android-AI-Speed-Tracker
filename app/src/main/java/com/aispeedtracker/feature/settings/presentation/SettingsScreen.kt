package com.aispeedtracker.feature.settings.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aispeedtracker.R
import com.aispeedtracker.feature.settings.data.SettingsRepository
import com.aispeedtracker.feature.settings.domain.AppSettings
import com.aispeedtracker.ui.theme.AISpeedTrackerTheme
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val repository = remember { SettingsRepository.get(context) }
    val settings by repository.settings.collectAsStateWithLifecycle()
    SettingsContent(
        settings = settings,
        onSettingsChange = repository::update,
        onBack = onBack,
        modifier = modifier,
    )
}

@Composable
private fun SettingsContent(
    settings: AppSettings,
    onSettingsChange: (AppSettings) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(16.dp))

            SectionTitle(stringResource(R.string.settings_detection_section))
            SettingSlider(
                title = stringResource(R.string.settings_confidence_title),
                description = stringResource(R.string.settings_confidence_desc),
                valueText = stringResource(
                    R.string.settings_value_percent,
                    (settings.confidenceThreshold * 100).roundToInt(),
                ),
                value = settings.confidenceThreshold,
                valueRange = 0.2f..0.8f,
                steps = 11,
                onValueChange = {
                    onSettingsChange(settings.copy(confidenceThreshold = it))
                },
            )
            SettingSlider(
                title = stringResource(R.string.settings_max_objects_title),
                description = stringResource(R.string.settings_max_objects_desc),
                valueText = settings.maxObjects.toString(),
                value = settings.maxObjects.toFloat(),
                valueRange = 1f..20f,
                steps = 18,
                onValueChange = {
                    onSettingsChange(settings.copy(maxObjects = it.roundToInt()))
                },
            )
            SettingSlider(
                title = stringResource(R.string.settings_duplicates_title),
                description = stringResource(R.string.settings_duplicates_desc),
                valueText = stringResource(
                    R.string.settings_value_percent,
                    (settings.duplicateOverlap * 100).roundToInt(),
                ),
                value = settings.duplicateOverlap,
                valueRange = 0.1f..0.9f,
                steps = 7,
                onValueChange = {
                    onSettingsChange(settings.copy(duplicateOverlap = it))
                },
            )

            Spacer(Modifier.height(16.dp))
            SectionTitle(stringResource(R.string.settings_tracking_section))
            SettingSlider(
                title = stringResource(R.string.settings_min_iou_title),
                description = stringResource(R.string.settings_min_iou_desc),
                valueText = stringResource(
                    R.string.settings_value_percent,
                    (settings.minIoU * 100).roundToInt(),
                ),
                value = settings.minIoU,
                valueRange = 0.1f..0.8f,
                steps = 6,
                onValueChange = {
                    onSettingsChange(settings.copy(minIoU = it))
                },
            )
            SettingSlider(
                title = stringResource(R.string.settings_missed_title),
                description = stringResource(R.string.settings_missed_desc),
                valueText = stringResource(R.string.settings_value_frames, settings.maxMissedFrames),
                value = settings.maxMissedFrames.toFloat(),
                valueRange = 1f..15f,
                steps = 13,
                onValueChange = {
                    onSettingsChange(settings.copy(maxMissedFrames = it.roundToInt()))
                },
            )

            Spacer(Modifier.height(16.dp))
            SectionTitle(stringResource(R.string.settings_speed_section))
            SettingSlider(
                title = stringResource(R.string.settings_window_title),
                description = stringResource(R.string.settings_window_desc),
                valueText = stringResource(R.string.settings_value_frames, settings.speedWindow),
                value = settings.speedWindow.toFloat(),
                valueRange = 2f..15f,
                steps = 12,
                onValueChange = {
                    onSettingsChange(settings.copy(speedWindow = it.roundToInt()))
                },
            )
            SettingSlider(
                title = stringResource(R.string.settings_scene_width_title),
                description = stringResource(R.string.settings_scene_width_desc),
                valueText = if (settings.sceneWidthMeters <= 0f) {
                    stringResource(R.string.settings_value_off)
                } else {
                    stringResource(R.string.settings_value_meters, settings.sceneWidthMeters)
                },
                value = settings.sceneWidthMeters,
                valueRange = 0f..5f,
                steps = 49,
                onValueChange = {
                    onSettingsChange(settings.copy(sceneWidthMeters = it))
                },
            )

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onBack,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.settings_back))
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .padding(bottom = 4.dp)
            .semantics { heading() },
    )
}

@Composable
private fun SettingSlider(
    title: String,
    description: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsPreview() {
    AISpeedTrackerTheme {
        SettingsContent(settings = AppSettings(), onSettingsChange = {}, onBack = {})
    }
}
