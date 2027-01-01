/*
 * Copyright 2026 Mochi Launcher Contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package app.lawnchair.mochi

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Optional color presets for Mochi Launcher.
 * [MONET_DYNAMIC] preserves native Android Material You (Monet) wallpaper extraction.
 */
enum class MochiColorPreset(
    val id: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val tertiaryHex: Long,
    val surfaceTintHex: Long,
) {
    MONET_DYNAMIC(
        id = "monet_dynamic",
        primaryHex = 0xFF6750A4,
        secondaryHex = 0xFF625B71,
        tertiaryHex = 0xFF7D5260,
        surfaceTintHex = 0xFF6750A4,
    ),
    SAKURA_CREAM(
        id = "sakura_cream",
        primaryHex = 0xFFFFB7C5,
        secondaryHex = 0xFFFFD6E0,
        tertiaryHex = 0xFFFFE5B4,
        surfaceTintHex = 0xFFFFF8F4,
    ),
    MATCHA_LATTE(
        id = "matcha_latte",
        primaryHex = 0xFFB5EAD7,
        secondaryHex = 0xFFC7E9B0,
        tertiaryHex = 0xFFFFDAC1,
        surfaceTintHex = 0xFFF4FBF6,
    ),
    BLUEBERRY_MILK(
        id = "blueberry_milk",
        primaryHex = 0xFFA8D8EA,
        secondaryHex = 0xFFBDE0FE,
        tertiaryHex = 0xFFFFC8DD,
        surfaceTintHex = 0xFFF4F9FE,
    ),
    LAVENDER_MIST(
        id = "lavender_mist",
        primaryHex = 0xFFC7CEEA,
        secondaryHex = 0xFFE2D1F9,
        tertiaryHex = 0xFFFFB7C5,
        surfaceTintHex = 0xFFF8F5FE,
    ),
    ;

    companion object {
        fun fromId(id: String?): MochiColorPreset = entries.firstOrNull { it.id == id } ?: MONET_DYNAMIC
    }
}

/**
 * Reactive preferences store for Mochi Launcher features.
 * Backed by an isolated SharedPreferences file (`mochi_prefs`) so Lawnchair's
 * DataStore schema stays untouched for clean upstream 16-dev merges.
 */
class MochiPreferences private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _colorPreset = MutableStateFlow(MochiColorPreset.fromId(prefs.getString(KEY_COLOR_PRESET, null)))
    val colorPreset: StateFlow<MochiColorPreset> = _colorPreset.asStateFlow()

    private val _fontRoundness = MutableStateFlow(prefs.getInt(KEY_FONT_ROUNDNESS, DEFAULT_FONT_ROUNDNESS))
    val fontRoundness: StateFlow<Int> = _fontRoundness.asStateFlow()

    init {
        app.lawnchair.font.GoogleSansFlexVariableFont.defaultRoundness = _fontRoundness.value.toFloat()
    }

    private val _universalBlurEnabled = MutableStateFlow(prefs.getBoolean(KEY_UNIVERSAL_BLUR, true))
    val universalBlurEnabled: StateFlow<Boolean> = _universalBlurEnabled.asStateFlow()

    private val _liquidGlassEnabled = MutableStateFlow(prefs.getBoolean(KEY_LIQUID_GLASS, false))
    val liquidGlassEnabled: StateFlow<Boolean> = _liquidGlassEnabled.asStateFlow()

    private val _blurRadiusDp = MutableStateFlow(prefs.getFloat(KEY_BLUR_RADIUS_DP, DEFAULT_BLUR_RADIUS_DP))
    val blurRadiusDp: StateFlow<Float> = _blurRadiusDp.asStateFlow()

    private val _companionEnabled = MutableStateFlow(prefs.getBoolean(KEY_COMPANION_ENABLED, true))
    val companionEnabled: StateFlow<Boolean> = _companionEnabled.asStateFlow()

    private val _stickerModeEnabled = MutableStateFlow(prefs.getBoolean(KEY_STICKER_MODE, false))
    val stickerModeEnabled: StateFlow<Boolean> = _stickerModeEnabled.asStateFlow()

    private val _stickerCreamBorder = MutableStateFlow(prefs.getBoolean(KEY_STICKER_CREAM, true))
    val stickerCreamBorder: StateFlow<Boolean> = _stickerCreamBorder.asStateFlow()

    private val _folderArcLayoutEnabled = MutableStateFlow(prefs.getBoolean(KEY_FOLDER_ARC, false))
    val folderArcLayoutEnabled: StateFlow<Boolean> = _folderArcLayoutEnabled.asStateFlow()

    private val _springPhysicsEnabled = MutableStateFlow(prefs.getBoolean(KEY_SPRING_PHYSICS, true))
    val springPhysicsEnabled: StateFlow<Boolean> = _springPhysicsEnabled.asStateFlow()

    private val _celebratoryParticlesEnabled = MutableStateFlow(prefs.getBoolean(KEY_PARTICLES, true))
    val celebratoryParticlesEnabled: StateFlow<Boolean> = _celebratoryParticlesEnabled.asStateFlow()

    // Spec requirement: acoustic feedback MUST default to false.
    private val _soundEffectsEnabled = MutableStateFlow(prefs.getBoolean(KEY_SOUNDS, false))
    val soundEffectsEnabled: StateFlow<Boolean> = _soundEffectsEnabled.asStateFlow()

    fun registerListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun unregisterListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }

    fun setColorPreset(preset: MochiColorPreset) {
        prefs.edit().putString(KEY_COLOR_PRESET, preset.id).apply()
        _colorPreset.value = preset
    }

    fun setFontRoundness(value: Int) {
        val clamped = value.coerceIn(0, 100)
        prefs.edit().putInt(KEY_FONT_ROUNDNESS, clamped).apply()
        _fontRoundness.value = clamped
        app.lawnchair.font.GoogleSansFlexVariableFont.defaultRoundness = clamped.toFloat()
    }

    fun setUniversalBlurEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_UNIVERSAL_BLUR, enabled).apply()
        _universalBlurEnabled.value = enabled
    }

    fun setLiquidGlassEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LIQUID_GLASS, enabled).apply()
        _liquidGlassEnabled.value = enabled
    }

    fun setBlurRadiusDp(radiusDp: Float) {
        val clamped = radiusDp.coerceIn(4f, 48f)
        prefs.edit().putFloat(KEY_BLUR_RADIUS_DP, clamped).apply()
        _blurRadiusDp.value = clamped
    }

    fun setCompanionEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_COMPANION_ENABLED, enabled).apply()
        _companionEnabled.value = enabled
    }

    fun setStickerModeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_STICKER_MODE, enabled).apply()
        _stickerModeEnabled.value = enabled
    }

    fun setStickerCreamBorder(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_STICKER_CREAM, enabled).apply()
        _stickerCreamBorder.value = enabled
    }

    fun setFolderArcLayoutEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_FOLDER_ARC, enabled).apply()
        _folderArcLayoutEnabled.value = enabled
    }

    fun setSpringPhysicsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SPRING_PHYSICS, enabled).apply()
        _springPhysicsEnabled.value = enabled
    }

    fun setCelebratoryParticlesEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_PARTICLES, enabled).apply()
        _celebratoryParticlesEnabled.value = enabled
    }

    fun setSoundEffectsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SOUNDS, enabled).apply()
        _soundEffectsEnabled.value = enabled
    }

    companion object {
        private const val PREFS_NAME = "mochi_prefs"
        private const val KEY_COLOR_PRESET = "mochi_color_preset"
        private const val KEY_FONT_ROUNDNESS = "mochi_font_roundness"
        private const val KEY_UNIVERSAL_BLUR = "mochi_universal_blur"
        private const val KEY_LIQUID_GLASS = "mochi_liquid_glass"
        private const val KEY_BLUR_RADIUS_DP = "mochi_blur_radius_dp"
        private const val KEY_COMPANION_ENABLED = "mochi_companion_enabled"
        private const val KEY_STICKER_MODE = "mochi_sticker_mode"
        private const val KEY_STICKER_CREAM = "mochi_sticker_cream"
        private const val KEY_FOLDER_ARC = "mochi_folder_arc"
        private const val KEY_SPRING_PHYSICS = "mochi_spring_physics"
        private const val KEY_PARTICLES = "mochi_particles"
        private const val KEY_SOUNDS = "mochi_sounds"

        const val DEFAULT_FONT_ROUNDNESS = 80
        const val DEFAULT_BLUR_RADIUS_DP = 25f

        @Volatile
        private var instance: MochiPreferences? = null

        @JvmStatic
        fun getInstance(context: Context): MochiPreferences =
            instance ?: synchronized(this) {
                instance ?: MochiPreferences(context).also { instance = it }
            }
    }
}
