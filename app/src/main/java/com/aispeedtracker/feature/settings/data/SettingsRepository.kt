package com.aispeedtracker.feature.settings.data

import android.content.Context
import android.content.SharedPreferences
import com.aispeedtracker.feature.settings.domain.AppSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Stores [AppSettings] in SharedPreferences and shares one instance across the app. */
class SettingsRepository private constructor(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    /** Last saved settings for fast access on the camera thread. */
    @Volatile
    var current: AppSettings = _settings.value
        private set

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        val updated = read()
        current = updated
        _settings.value = updated
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun update(settings: AppSettings) {
        prefs.edit()
            .putFloat(KEY_CONFIDENCE, settings.confidenceThreshold)
            .putInt(KEY_MAX_OBJECTS, settings.maxObjects)
            .putFloat(KEY_DUPLICATE_OVERLAP, settings.duplicateOverlap)
            .putFloat(KEY_MIN_IOU, settings.minIoU)
            .putInt(KEY_MAX_MISSED_FRAMES, settings.maxMissedFrames)
            .putInt(KEY_SPEED_WINDOW, settings.speedWindow)
            .putFloat(KEY_SCENE_WIDTH, settings.sceneWidthMeters)
            .apply()
    }

    private fun read(): AppSettings {
        val defaults = AppSettings()
        return AppSettings(
            confidenceThreshold = prefs.getFloat(KEY_CONFIDENCE, defaults.confidenceThreshold),
            maxObjects = prefs.getInt(KEY_MAX_OBJECTS, defaults.maxObjects),
            duplicateOverlap = prefs.getFloat(KEY_DUPLICATE_OVERLAP, defaults.duplicateOverlap),
            minIoU = prefs.getFloat(KEY_MIN_IOU, defaults.minIoU),
            maxMissedFrames = prefs.getInt(KEY_MAX_MISSED_FRAMES, defaults.maxMissedFrames),
            speedWindow = prefs.getInt(KEY_SPEED_WINDOW, defaults.speedWindow),
            sceneWidthMeters = prefs.getFloat(KEY_SCENE_WIDTH, defaults.sceneWidthMeters),
        )
    }

    companion object {
        private const val PREFS_NAME = "settings"
        private const val KEY_CONFIDENCE = "confidence_threshold"
        private const val KEY_MAX_OBJECTS = "max_objects"
        private const val KEY_DUPLICATE_OVERLAP = "duplicate_overlap"
        private const val KEY_MIN_IOU = "min_iou"
        private const val KEY_MAX_MISSED_FRAMES = "max_missed_frames"
        private const val KEY_SPEED_WINDOW = "speed_window"
        private const val KEY_SCENE_WIDTH = "scene_width_meters"

        @Volatile
        private var instance: SettingsRepository? = null

        fun get(context: Context): SettingsRepository =
            instance ?: synchronized(this) {
                instance ?: SettingsRepository(context.applicationContext).also { instance = it }
            }
    }
}
