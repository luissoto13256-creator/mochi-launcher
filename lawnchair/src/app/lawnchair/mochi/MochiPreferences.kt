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

    private val _liquidGlassEnabled = MutableStateFlow(prefs.getBoolean(KEY_LIQUID_GLASS, true))
    val liquidGlassEnabled: StateFlow<Boolean> = _liquidGlassEnabled.asStateFlow()

    private val _materialGlassEnabled = MutableStateFlow(prefs.getBoolean(KEY_MATERIAL_GLASS, true))
    val materialGlassEnabled: StateFlow<Boolean> = _materialGlassEnabled.asStateFlow()

    private val _materialGlassIntensity = MutableStateFlow(
        prefs.getFloat(KEY_MATERIAL_GLASS_INTENSITY, DEFAULT_MATERIAL_GLASS_INTENSITY),
    )
    val materialGlassIntensity: StateFlow<Float> = _materialGlassIntensity.asStateFlow()

    private val _liquidNeuralEnabled = MutableStateFlow(prefs.getBoolean(KEY_LIQUID_NEURAL, true))
    val liquidNeuralEnabled: StateFlow<Boolean> = _liquidNeuralEnabled.asStateFlow()

    private val _liquidGlassIntensity = MutableStateFlow(
        prefs.getFloat(KEY_LIQUID_GLASS_INTENSITY, DEFAULT_LIQUID_GLASS_INTENSITY),
    )
    val liquidGlassIntensity: StateFlow<Float> = _liquidGlassIntensity.asStateFlow()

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

    // --- Neural Expressive UI (Stable, Deterministic, No AI) ---
    private val _neuralExpressiveEnabled = MutableStateFlow(prefs.getBoolean(KEY_NEURAL_EXPRESSIVE, true))
    val neuralExpressiveEnabled: StateFlow<Boolean> = _neuralExpressiveEnabled.asStateFlow()

    private val _neuralMotionProfile = MutableStateFlow(
        NeuralMotionProfile.fromId(prefs.getString(KEY_NEURAL_MOTION_PROFILE, null)),
    )
    val neuralMotionProfile: StateFlow<NeuralMotionProfile> = _neuralMotionProfile.asStateFlow()

    private val _neuralSpringStiffness = MutableStateFlow(prefs.getFloat(KEY_NEURAL_STIFFNESS, 1.0f))
    val neuralSpringStiffness: StateFlow<Float> = _neuralSpringStiffness.asStateFlow()

    private val _neuralScrollInertiaTilt = MutableStateFlow(prefs.getBoolean(KEY_NEURAL_SCROLL_TILT, true))
    val neuralScrollInertiaTilt: StateFlow<Boolean> = _neuralScrollInertiaTilt.asStateFlow()

    private val _neuralOmbreBorders = MutableStateFlow(prefs.getBoolean(KEY_NEURAL_OMBRE_BORDERS, true))
    val neuralOmbreBorders: StateFlow<Boolean> = _neuralOmbreBorders.asStateFlow()

    private val _neuralOmbreIntensity = MutableStateFlow(prefs.getFloat(KEY_NEURAL_OMBRE_INTENSITY, 0.65f))
    val neuralOmbreIntensity: StateFlow<Float> = _neuralOmbreIntensity.asStateFlow()

    private val _neuralSolarCycleTint = MutableStateFlow(prefs.getBoolean(KEY_NEURAL_SOLAR_TINT, true))
    val neuralSolarCycleTint: StateFlow<Boolean> = _neuralSolarCycleTint.asStateFlow()

    private val _neuralBatteryEcoDegradation = MutableStateFlow(prefs.getBoolean(KEY_NEURAL_BATTERY_ECO, true))
    val neuralBatteryEcoDegradation: StateFlow<Boolean> = _neuralBatteryEcoDegradation.asStateFlow()

    private val _neuralDynamicFontWeight = MutableStateFlow(prefs.getBoolean(KEY_NEURAL_DYNAMIC_FONT, true))
    val neuralDynamicFontWeight: StateFlow<Boolean> = _neuralDynamicFontWeight.asStateFlow()

    private val _neuralShapeMorphEnabled = MutableStateFlow(prefs.getBoolean(KEY_NEURAL_SHAPE_MORPH, true))
    val neuralShapeMorphEnabled: StateFlow<Boolean> = _neuralShapeMorphEnabled.asStateFlow()

    private val _neuralProgressiveBlur = MutableStateFlow(prefs.getBoolean(KEY_NEURAL_PROGRESSIVE_BLUR, true))
    val neuralProgressiveBlur: StateFlow<Boolean> = _neuralProgressiveBlur.asStateFlow()

    private val _neuralChromaticAberration = MutableStateFlow(prefs.getBoolean(KEY_NEURAL_CHROMATIC, true))
    val neuralChromaticAberration: StateFlow<Boolean> = _neuralChromaticAberration.asStateFlow()

    private val _neuralContainerCornerDp = MutableStateFlow(prefs.getInt(KEY_NEURAL_CORNER_DP, DEFAULT_NEURAL_CORNER_DP))
    val neuralContainerCornerDp: StateFlow<Int> = _neuralContainerCornerDp.asStateFlow()

    private val _neuralHeroMomentsLimit = MutableStateFlow(prefs.getInt(KEY_NEURAL_HERO_LIMIT, 2))
    val neuralHeroMomentsLimit: StateFlow<Int> = _neuralHeroMomentsLimit.asStateFlow()

    private val _neuralFloatingGlassDock = MutableStateFlow(prefs.getBoolean(KEY_NEURAL_FLOATING_DOCK, true))
    val neuralFloatingGlassDock: StateFlow<Boolean> = _neuralFloatingGlassDock.asStateFlow()

    private val _neuralConnectedDrawerToggles = MutableStateFlow(prefs.getBoolean(KEY_NEURAL_DRAWER_TOGGLES, true))
    val neuralConnectedDrawerToggles: StateFlow<Boolean> = _neuralConnectedDrawerToggles.asStateFlow()

    private val _neuralFolderChromaticHalo = MutableStateFlow(prefs.getBoolean(KEY_NEURAL_FOLDER_HALO, true))
    val neuralFolderChromaticHalo: StateFlow<Boolean> = _neuralFolderChromaticHalo.asStateFlow()

    private val _neuralQuickStepSprings = MutableStateFlow(prefs.getBoolean(KEY_NEURAL_QUICKSTEP_SPRINGS, true))
    val neuralQuickStepSprings: StateFlow<Boolean> = _neuralQuickStepSprings.asStateFlow()

    private val _neuralSyncHaptics = MutableStateFlow(prefs.getBoolean(KEY_NEURAL_SYNC_HAPTICS, true))
    val neuralSyncHaptics: StateFlow<Boolean> = _neuralSyncHaptics.asStateFlow()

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
        app.lawnchair.mochi.blur.MochiGlassRenderer.refreshRegisteredViews()
    }

    fun setLiquidGlassEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LIQUID_GLASS, enabled).apply()
        _liquidGlassEnabled.value = enabled
        app.lawnchair.mochi.blur.MochiGlassRenderer.refreshRegisteredViews()
    }

    fun setMaterialGlassEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_MATERIAL_GLASS, enabled).apply()
        _materialGlassEnabled.value = enabled
        app.lawnchair.mochi.blur.MochiGlassRenderer.refreshRegisteredViews()
    }

    fun setMaterialGlassIntensity(intensity: Float) {
        val clamped = intensity.coerceIn(0f, 1f)
        prefs.edit().putFloat(KEY_MATERIAL_GLASS_INTENSITY, clamped).apply()
        _materialGlassIntensity.value = clamped
        app.lawnchair.mochi.blur.MochiGlassRenderer.refreshRegisteredViews()
    }

    fun setLiquidNeuralEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LIQUID_NEURAL, enabled).apply()
        _liquidNeuralEnabled.value = enabled
        app.lawnchair.mochi.blur.MochiGlassRenderer.refreshRegisteredViews()
    }

    fun setLiquidGlassIntensity(intensity: Float) {
        val clamped = intensity.coerceIn(0f, 1f)
        prefs.edit().putFloat(KEY_LIQUID_GLASS_INTENSITY, clamped).apply()
        _liquidGlassIntensity.value = clamped
        app.lawnchair.mochi.blur.MochiGlassRenderer.refreshRegisteredViews()
    }

    fun setBlurRadiusDp(radiusDp: Float) {
        val clamped = radiusDp.coerceIn(4f, 48f)
        prefs.edit().putFloat(KEY_BLUR_RADIUS_DP, clamped).apply()
        _blurRadiusDp.value = clamped
        app.lawnchair.mochi.blur.MochiGlassRenderer.refreshRegisteredViews()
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

    fun setNeuralExpressiveEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NEURAL_EXPRESSIVE, enabled).apply()
        _neuralExpressiveEnabled.value = enabled
    }

    fun setNeuralMotionProfile(profile: NeuralMotionProfile) {
        prefs.edit().putString(KEY_NEURAL_MOTION_PROFILE, profile.id).apply()
        _neuralMotionProfile.value = profile
    }

    fun setNeuralSpringStiffness(multiplier: Float) {
        val clamped = multiplier.coerceIn(0.5f, 1.5f)
        prefs.edit().putFloat(KEY_NEURAL_STIFFNESS, clamped).apply()
        _neuralSpringStiffness.value = clamped
    }

    fun setNeuralScrollInertiaTilt(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NEURAL_SCROLL_TILT, enabled).apply()
        _neuralScrollInertiaTilt.value = enabled
    }

    fun setNeuralOmbreBorders(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NEURAL_OMBRE_BORDERS, enabled).apply()
        _neuralOmbreBorders.value = enabled
    }

    fun setNeuralOmbreIntensity(intensity: Float) {
        val clamped = intensity.coerceIn(0.2f, 1.0f)
        prefs.edit().putFloat(KEY_NEURAL_OMBRE_INTENSITY, clamped).apply()
        _neuralOmbreIntensity.value = clamped
    }

    fun setNeuralSolarCycleTint(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NEURAL_SOLAR_TINT, enabled).apply()
        _neuralSolarCycleTint.value = enabled
    }

    fun setNeuralBatteryEcoDegradation(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NEURAL_BATTERY_ECO, enabled).apply()
        _neuralBatteryEcoDegradation.value = enabled
    }

    fun setNeuralDynamicFontWeight(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NEURAL_DYNAMIC_FONT, enabled).apply()
        _neuralDynamicFontWeight.value = enabled
    }

    fun setNeuralShapeMorphEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NEURAL_SHAPE_MORPH, enabled).apply()
        _neuralShapeMorphEnabled.value = enabled
    }

    fun setNeuralProgressiveBlur(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NEURAL_PROGRESSIVE_BLUR, enabled).apply()
        _neuralProgressiveBlur.value = enabled
    }

    fun setNeuralChromaticAberration(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NEURAL_CHROMATIC, enabled).apply()
        _neuralChromaticAberration.value = enabled
    }

    fun setNeuralContainerCornerDp(cornerDp: Int) {
        val clamped = cornerDp.coerceIn(16, 40)
        prefs.edit().putInt(KEY_NEURAL_CORNER_DP, clamped).apply()
        _neuralContainerCornerDp.value = clamped
    }

    fun setNeuralHeroMomentsLimit(limit: Int) {
        val clamped = limit.coerceIn(1, 2)
        prefs.edit().putInt(KEY_NEURAL_HERO_LIMIT, clamped).apply()
        _neuralHeroMomentsLimit.value = clamped
    }

    fun setNeuralFloatingGlassDock(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NEURAL_FLOATING_DOCK, enabled).apply()
        _neuralFloatingGlassDock.value = enabled
    }

    fun setNeuralConnectedDrawerToggles(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NEURAL_DRAWER_TOGGLES, enabled).apply()
        _neuralConnectedDrawerToggles.value = enabled
    }

    fun setNeuralFolderChromaticHalo(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NEURAL_FOLDER_HALO, enabled).apply()
        _neuralFolderChromaticHalo.value = enabled
    }

    fun setNeuralQuickStepSprings(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NEURAL_QUICKSTEP_SPRINGS, enabled).apply()
        _neuralQuickStepSprings.value = enabled
    }

    fun setNeuralSyncHaptics(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NEURAL_SYNC_HAPTICS, enabled).apply()
        _neuralSyncHaptics.value = enabled
    }

    fun resetNeuralExpressiveDefaults() {
        setNeuralMotionProfile(NeuralMotionProfile.BALANCED)
        setNeuralSpringStiffness(1.0f)
        setNeuralScrollInertiaTilt(true)
        setNeuralOmbreBorders(true)
        setNeuralOmbreIntensity(0.65f)
        setNeuralSolarCycleTint(true)
        setNeuralBatteryEcoDegradation(true)
        setNeuralDynamicFontWeight(true)
        setNeuralShapeMorphEnabled(true)
        setNeuralProgressiveBlur(true)
        setNeuralChromaticAberration(true)
        setNeuralContainerCornerDp(DEFAULT_NEURAL_CORNER_DP)
        setNeuralHeroMomentsLimit(2)
        setNeuralFloatingGlassDock(true)
        setNeuralConnectedDrawerToggles(true)
        setNeuralFolderChromaticHalo(true)
        setNeuralQuickStepSprings(true)
        setNeuralSyncHaptics(true)
    }

    companion object {
        private const val PREFS_NAME = "mochi_prefs"
        private const val KEY_COLOR_PRESET = "mochi_color_preset"
        private const val KEY_FONT_ROUNDNESS = "mochi_font_roundness"
        private const val KEY_UNIVERSAL_BLUR = "mochi_universal_blur"
        private const val KEY_LIQUID_GLASS = "mochi_liquid_glass"
        private const val KEY_MATERIAL_GLASS = "mochi_material_glass_enabled"
        private const val KEY_MATERIAL_GLASS_INTENSITY = "mochi_material_glass_intensity"
        private const val KEY_LIQUID_NEURAL = "mochi_experimental_liquid_neural"
        private const val KEY_LIQUID_GLASS_INTENSITY = "mochi_liquid_glass_intensity"
        private const val KEY_BLUR_RADIUS_DP = "mochi_blur_radius_dp"
        private const val KEY_COMPANION_ENABLED = "mochi_companion_enabled"
        private const val KEY_STICKER_MODE = "mochi_sticker_mode"
        private const val KEY_STICKER_CREAM = "mochi_sticker_cream"
        private const val KEY_FOLDER_ARC = "mochi_folder_arc"
        private const val KEY_SPRING_PHYSICS = "mochi_spring_physics"
        private const val KEY_PARTICLES = "mochi_particles"
        private const val KEY_SOUNDS = "mochi_sounds"
        private const val KEY_NEURAL_EXPRESSIVE = "mochi_neural_expressive_enabled"
        private const val KEY_NEURAL_MOTION_PROFILE = "mochi_neural_motion_profile"
        private const val KEY_NEURAL_STIFFNESS = "mochi_neural_stiffness"
        private const val KEY_NEURAL_SCROLL_TILT = "mochi_neural_scroll_tilt"
        private const val KEY_NEURAL_OMBRE_BORDERS = "mochi_neural_ombre_borders"
        private const val KEY_NEURAL_OMBRE_INTENSITY = "mochi_neural_ombre_intensity"
        private const val KEY_NEURAL_SOLAR_TINT = "mochi_neural_solar_tint"
        private const val KEY_NEURAL_BATTERY_ECO = "mochi_neural_battery_eco"
        private const val KEY_NEURAL_DYNAMIC_FONT = "mochi_neural_dynamic_font"
        private const val KEY_NEURAL_SHAPE_MORPH = "mochi_neural_shape_morph"
        private const val KEY_NEURAL_PROGRESSIVE_BLUR = "mochi_neural_progressive_blur"
        private const val KEY_NEURAL_CHROMATIC = "mochi_neural_chromatic"
        private const val KEY_NEURAL_CORNER_DP = "mochi_neural_corner_dp"
        private const val KEY_NEURAL_HERO_LIMIT = "mochi_neural_hero_limit"
        private const val KEY_NEURAL_FLOATING_DOCK = "mochi_neural_floating_dock"
        private const val KEY_NEURAL_DRAWER_TOGGLES = "mochi_neural_drawer_toggles"
        private const val KEY_NEURAL_FOLDER_HALO = "mochi_neural_folder_halo"
        private const val KEY_NEURAL_QUICKSTEP_SPRINGS = "mochi_neural_quickstep_springs"
        private const val KEY_NEURAL_SYNC_HAPTICS = "mochi_neural_sync_haptics"

        const val DEFAULT_FONT_ROUNDNESS = 80
        const val DEFAULT_BLUR_RADIUS_DP = 25f
        const val DEFAULT_MATERIAL_GLASS_INTENSITY = 0.70f
        const val DEFAULT_LIQUID_GLASS_INTENSITY = 0.65f
        const val DEFAULT_NEURAL_CORNER_DP = 28

        @Volatile
        private var instance: MochiPreferences? = null

        @JvmStatic
        fun getInstance(context: Context): MochiPreferences = instance ?: synchronized(this) {
            instance ?: MochiPreferences(context).also { instance = it }
        }
    }
}

enum class NeuralMotionProfile(val id: String) {
    BALANCED("balanced"),
    ELASTIC("elastic"),
    SNAPPY("snappy"),
    ;

    companion object {
        fun fromId(id: String?): NeuralMotionProfile = entries.firstOrNull { it.id == id } ?: BALANCED
    }
}
