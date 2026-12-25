package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.InstrumentPalette
import com.example.ui.theme.SurfaceMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.instrumentDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "azimuth_preferences",
)

data class StoredPreferences(
    val surfaceMode: SurfaceMode = SurfaceMode.DARK,
    val palette: InstrumentPalette = InstrumentPalette.VERMILION,
    val highContrast: Boolean = false,
    val useDynamicColor: Boolean = false,
    val trueNorthRequested: Boolean = true,
    val coordsFormat: CoordsFormat = CoordsFormat.DMS,
    val elevationUnit: ElevationUnit = ElevationUnit.METERS,
    val bezelTickInterval: BezelTickInterval = BezelTickInterval.DEG_5,
    val hapticIntensity: HapticIntensity = HapticIntensity.CRISP,
    val rollZeroOffset: Float = 0f,
    val pitchZeroOffset: Float = 0f,
    val autoLevelMode: Boolean = false,
    val ringerModeOption: RingerModeOption = RingerModeOption.AUTO,
    val clickSoundEnabled: Boolean = true,
)

class InstrumentPreferences(private val context: Context) {

    private object Keys {
        val SURFACE_MODE = stringPreferencesKey("surface_mode")
        val PALETTE = stringPreferencesKey("palette")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val TRUE_NORTH = booleanPreferencesKey("true_north")
        val COORDS_FORMAT = stringPreferencesKey("coords_format")
        val ELEVATION_UNIT = stringPreferencesKey("elevation_unit")
        val BEZEL_TICK = stringPreferencesKey("bezel_tick_interval")
        val HAPTIC_INTENSITY = stringPreferencesKey("haptic_intensity")
        val ROLL_OFFSET = floatPreferencesKey("roll_zero_offset")
        val PITCH_OFFSET = floatPreferencesKey("pitch_zero_offset")
        val AUTO_LEVEL_MODE = booleanPreferencesKey("auto_level_mode")
        val RINGER_MODE_OPTION = stringPreferencesKey("ringer_mode_option")
        val CLICK_SOUND_ENABLED = booleanPreferencesKey("click_sound_enabled")

        // Legacy removed keys purged once on startup
        val LEGACY_MAP_MODE = booleanPreferencesKey("map_mode_enabled")
        val LEGACY_MAP_PROVIDER = stringPreferencesKey("map_provider")
        val LEGACY_CUSTOM_TILE_URL = stringPreferencesKey("custom_tile_url")
    }

    val preferencesFlow: Flow<StoredPreferences> = context.instrumentDataStore.data.map { prefs ->
        StoredPreferences(
            surfaceMode = parseSurfaceMode(prefs[Keys.SURFACE_MODE]),
            palette = prefs[Keys.PALETTE].toEnumOrDefault(InstrumentPalette.VERMILION),
            highContrast = prefs[Keys.HIGH_CONTRAST] ?: false,
            useDynamicColor = prefs[Keys.USE_DYNAMIC_COLOR] ?: false,
            trueNorthRequested = prefs[Keys.TRUE_NORTH] ?: true,
            coordsFormat = prefs[Keys.COORDS_FORMAT].toEnumOrDefault(CoordsFormat.DMS),
            elevationUnit = prefs[Keys.ELEVATION_UNIT].toEnumOrDefault(ElevationUnit.METERS),
            bezelTickInterval = prefs[Keys.BEZEL_TICK].toEnumOrDefault(BezelTickInterval.DEG_5),
            hapticIntensity = prefs[Keys.HAPTIC_INTENSITY].toEnumOrDefault(HapticIntensity.CRISP),
            rollZeroOffset = prefs[Keys.ROLL_OFFSET] ?: 0f,
            pitchZeroOffset = prefs[Keys.PITCH_OFFSET] ?: 0f,
            autoLevelMode = prefs[Keys.AUTO_LEVEL_MODE] ?: false,
            ringerModeOption = prefs[Keys.RINGER_MODE_OPTION].toEnumOrDefault(RingerModeOption.AUTO),
            clickSoundEnabled = prefs[Keys.CLICK_SOUND_ENABLED] ?: true,
        )
    }

    suspend fun clearLegacyMapData() {
        context.instrumentDataStore.edit { prefs ->
            prefs.remove(Keys.LEGACY_MAP_MODE)
            prefs.remove(Keys.LEGACY_MAP_PROVIDER)
            prefs.remove(Keys.LEGACY_CUSTOM_TILE_URL)
            if (prefs[Keys.SURFACE_MODE].equals("AMOLED", ignoreCase = true)) {
                prefs[Keys.SURFACE_MODE] = SurfaceMode.DARK.name
            }
        }
    }

    suspend fun setSurfaceMode(mode: SurfaceMode) {
        context.instrumentDataStore.edit { it[Keys.SURFACE_MODE] = mode.name }
    }

    suspend fun setPalette(palette: InstrumentPalette) {
        context.instrumentDataStore.edit { it[Keys.PALETTE] = palette.name }
    }

    suspend fun setHighContrast(enabled: Boolean) {
        context.instrumentDataStore.edit { it[Keys.HIGH_CONTRAST] = enabled }
    }

    suspend fun setUseDynamicColor(enabled: Boolean) {
        context.instrumentDataStore.edit { it[Keys.USE_DYNAMIC_COLOR] = enabled }
    }

    suspend fun setTrueNorth(enabled: Boolean) {
        context.instrumentDataStore.edit { it[Keys.TRUE_NORTH] = enabled }
    }

    suspend fun setCoordsFormat(format: CoordsFormat) {
        context.instrumentDataStore.edit { it[Keys.COORDS_FORMAT] = format.name }
    }

    suspend fun setElevationUnit(unit: ElevationUnit) {
        context.instrumentDataStore.edit { it[Keys.ELEVATION_UNIT] = unit.name }
    }

    suspend fun setBezelTickInterval(interval: BezelTickInterval) {
        context.instrumentDataStore.edit { it[Keys.BEZEL_TICK] = interval.name }
    }

    suspend fun setHapticIntensity(intensity: HapticIntensity) {
        context.instrumentDataStore.edit { it[Keys.HAPTIC_INTENSITY] = intensity.name }
    }

    suspend fun setZeroOffsets(rollOffset: Float, pitchOffset: Float) {
        context.instrumentDataStore.edit {
            it[Keys.ROLL_OFFSET] = rollOffset
            it[Keys.PITCH_OFFSET] = pitchOffset
        }
    }

    suspend fun setAutoLevelMode(enabled: Boolean) {
        context.instrumentDataStore.edit { it[Keys.AUTO_LEVEL_MODE] = enabled }
    }

    suspend fun setRingerModeOption(option: RingerModeOption) {
        context.instrumentDataStore.edit { it[Keys.RINGER_MODE_OPTION] = option.name }
    }

    suspend fun setClickSoundEnabled(enabled: Boolean) {
        context.instrumentDataStore.edit { it[Keys.CLICK_SOUND_ENABLED] = enabled }
    }
}

private fun parseSurfaceMode(raw: String?): SurfaceMode {
    if (raw == null || raw.equals("AMOLED", ignoreCase = true)) {
        return SurfaceMode.DARK
    }
    return raw.toEnumOrDefault(SurfaceMode.DARK)
}

private inline fun <reified T : Enum<T>> String?.toEnumOrDefault(default: T): T {
    if (this == null) return default
    return enumValues<T>().firstOrNull { it.name == this } ?: default
}
