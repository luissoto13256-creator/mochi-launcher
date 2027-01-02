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

package app.lawnchair.ui.preferences.destinations

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.lawnchair.mochi.MochiColorPreset
import app.lawnchair.mochi.MochiPreferences
import app.lawnchair.mochi.audio.MochiSoundManager
import app.lawnchair.mochi.blur.MochiNativeBlur
import app.lawnchair.mochi.icons.MochiStickerProcessor
import app.lawnchair.mochi.widget.MochiCompanionState
import app.lawnchair.mochi.widget.MochiMascotRenderer
import app.lawnchair.theme.ExpressiveThemeOverrides
import app.lawnchair.ui.preferences.components.layout.PreferenceLayout
import app.lawnchair.ui.theme.MochiExpressivePillBadge
import app.lawnchair.ui.theme.mochiOmbreBorder
import com.android.launcher3.R
import kotlin.math.roundToInt

/**
 * Material 3 Expressive rounded-card scaffold (`24dp` corners, pastel/Monet accents)
 * powering Mochi Studio preferences.
 */
@Composable
fun MochiPreferenceScaffold(
    label: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    PreferenceLayout(
        label = label,
        backArrowVisible = true,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

@Composable
private fun MochiExpressiveCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(ExpressiveThemeOverrides.PreferenceCardCornerRadius),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (title != null) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            content()
        }
    }
}

@Composable
private fun MochiToggleRow(
    title: String,
    summary: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun MochiStudioPreferences(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val prefs = remember(context) { MochiPreferences.getInstance(context) }

    val colorPreset by prefs.colorPreset.collectAsState()
    val fontRoundness by prefs.fontRoundness.collectAsState()
    val universalBlur by prefs.universalBlurEnabled.collectAsState()
    val liquidGlass by prefs.liquidGlassEnabled.collectAsState()
    val materialGlass by prefs.materialGlassEnabled.collectAsState()
    val materialGlassIntensity by prefs.materialGlassIntensity.collectAsState()
    val liquidNeural by prefs.liquidNeuralEnabled.collectAsState()
    val liquidGlassIntensity by prefs.liquidGlassIntensity.collectAsState()
    val neuralEnabled by prefs.neuralExpressiveEnabled.collectAsState()
    val blurRadiusDp by prefs.blurRadiusDp.collectAsState()
    val companionEnabled by prefs.companionEnabled.collectAsState()
    val stickerMode by prefs.stickerModeEnabled.collectAsState()
    val stickerCream by prefs.stickerCreamBorder.collectAsState()
    val folderArc by prefs.folderArcLayoutEnabled.collectAsState()
    val springPhysics by prefs.springPhysicsEnabled.collectAsState()
    val particles by prefs.celebratoryParticlesEnabled.collectAsState()
    val soundsEnabled by prefs.soundEffectsEnabled.collectAsState()
    val navController = app.lawnchair.ui.preferences.LocalNavController.current

    val mascotState = remember(context) { MochiCompanionState.readFromSystem(context) }

    MochiPreferenceScaffold(
        label = stringResource(R.string.mochi_studio_title),
        modifier = modifier,
    ) {
        // Hero card: Live Mochi Mascot preview & Rust engine badge
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .mochiOmbreBorder(RoundedCornerShape(30.dp), width = 1.dp, alpha = 0.55f),
            shape = RoundedCornerShape(30.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Canvas(modifier = Modifier.size(72.dp)) {
                    MochiMascotRenderer.draw(drawContext.canvas.nativeCanvas, size.width, size.height, mascotState)
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.mochi_app_name),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = "${stringResource(mascotState.mood.labelRes)} • ${mascotState.batteryPercent}%",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    val engineText = if (MochiNativeBlur.isNativeLoaded) {
                        stringResource(R.string.mochi_engine_loaded)
                    } else {
                        stringResource(R.string.mochi_engine_fallback)
                    }
                    MochiExpressivePillBadge(
                        text = "${stringResource(R.string.mochi_engine_status)}: $engineText",
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        // Expressive Theme & Pastel Presets card
        MochiExpressiveCard(title = stringResource(R.string.mochi_section_theme)) {
            Text(
                text = stringResource(R.string.mochi_preset_label),
                style = MaterialTheme.typography.bodyLarge,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val presetEntries = listOf(
                    MochiColorPreset.MONET_DYNAMIC to R.string.mochi_preset_monet,
                    MochiColorPreset.SAKURA_CREAM to R.string.mochi_preset_sakura,
                    MochiColorPreset.MATCHA_LATTE to R.string.mochi_preset_matcha,
                    MochiColorPreset.BLUEBERRY_MILK to R.string.mochi_preset_blueberry,
                    MochiColorPreset.LAVENDER_MIST to R.string.mochi_preset_lavender,
                )
                presetEntries.forEach { (preset, labelRes) ->
                    val selected = colorPreset == preset
                    val corner by animateDpAsState(if (selected) 24.dp else 14.dp, label = "swatchCorner")
                    val borderColor by animateColorAsState(
                        if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        label = "swatchBorder",
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                prefs.setColorPreset(preset)
                                MochiSoundManager.playPop(context)
                            }
                            .padding(4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(corner))
                                .background(Color(preset.primaryHex))
                                .border(2.5.dp, borderColor, RoundedCornerShape(corner)),
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${stringResource(R.string.mochi_font_roundness)}: $fontRoundness",
                style = MaterialTheme.typography.bodyLarge,
            )
            Slider(
                value = fontRoundness.toFloat(),
                onValueChange = { prefs.setFontRoundness(it.roundToInt()) },
                valueRange = 0f..100f,
            )
        }

        // MaterialGlass (Rahkeen), Liquid Neural & Universal Blur card
        MochiExpressiveCard(title = stringResource(R.string.mochi_section_glass)) {
            app.lawnchair.mochi.materialglass.MaterialGlassPreviewCard(
                enabled = materialGlass,
                intensity = materialGlassIntensity,
            )
            val badgeRes = when {
                !materialGlass -> R.string.mochi_material_glass_badge_off
                app.lawnchair.mochi.materialglass.isMaterialGlassShaderSupported -> R.string.mochi_material_glass_badge_on
                else -> R.string.mochi_material_glass_badge_fallback
            }
            MochiExpressivePillBadge(
                text = stringResource(badgeRes),
                containerColor = if (materialGlass) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                },
                contentColor = if (materialGlass) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            MochiToggleRow(
                title = stringResource(R.string.mochi_material_glass),
                summary = stringResource(R.string.mochi_material_glass_summary),
                checked = materialGlass,
                onCheckedChange = {
                    MochiSoundManager.playPop(context)
                    prefs.setMaterialGlassEnabled(it)
                },
            )
            if (materialGlass) {
                Text(
                    text = "${stringResource(R.string.mochi_material_glass_intensity)}: ${(materialGlassIntensity * 100).roundToInt()}%",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Slider(
                    value = materialGlassIntensity,
                    onValueChange = prefs::setMaterialGlassIntensity,
                    valueRange = 0f..1f,
                )
            }
            MochiToggleRow(
                title = stringResource(R.string.liquid_neural_mode_toggle),
                summary = stringResource(R.string.liquid_neural_mode_toggle_summary),
                checked = liquidNeural,
                onCheckedChange = {
                    MochiSoundManager.playPop(context)
                    prefs.setLiquidNeuralEnabled(it)
                },
            )
            if (liquidNeural) {
                Text(
                    text = "${stringResource(R.string.liquid_neural_glass_intensity)}: ${(liquidGlassIntensity * 100).roundToInt()}%",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Slider(
                    value = liquidGlassIntensity,
                    onValueChange = prefs::setLiquidGlassIntensity,
                    valueRange = 0f..1f,
                )
            }
            MochiToggleRow(
                title = stringResource(R.string.mochi_universal_blur),
                summary = stringResource(R.string.mochi_universal_blur_summary),
                checked = universalBlur,
                onCheckedChange = prefs::setUniversalBlurEnabled,
            )
            MochiToggleRow(
                title = stringResource(R.string.mochi_liquid_glass),
                summary = stringResource(R.string.mochi_liquid_glass_summary),
                checked = liquidGlass,
                onCheckedChange = prefs::setLiquidGlassEnabled,
            )
            Text(
                text = "${stringResource(R.string.mochi_blur_radius)}: ${blurRadiusDp.roundToInt()} dp",
                style = MaterialTheme.typography.bodyMedium,
            )
            Slider(
                value = blurRadiusDp,
                onValueChange = prefs::setBlurRadiusDp,
                valueRange = 4f..48f,
            )
        }

        // Neural Expressive UI (Promoted to Stable)
        MochiExpressiveCard(title = stringResource(R.string.mochi_neural_section_title)) {
            MochiToggleRow(
                title = stringResource(R.string.mochi_neural_master_toggle),
                summary = stringResource(R.string.mochi_neural_master_summary),
                checked = neuralEnabled,
                onCheckedChange = {
                    MochiSoundManager.playPop(context)
                    prefs.setNeuralExpressiveEnabled(it)
                },
            )
            if (neuralEnabled) {
                FilledTonalButton(
                    onClick = { navController.navigate(app.lawnchair.ui.preferences.navigation.NeuralExpressive) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.mochi_neural_configure_label))
                }
            }
        }

        // Mascot, Icons & Spring Motion card
        MochiExpressiveCard(title = stringResource(R.string.mochi_section_kawaii)) {
            MochiToggleRow(
                title = stringResource(R.string.mochi_companion_enabled),
                summary = stringResource(R.string.mochi_companion_summary),
                checked = companionEnabled,
                onCheckedChange = prefs::setCompanionEnabled,
            )
            MochiToggleRow(
                title = stringResource(R.string.mochi_sticker_mode),
                summary = stringResource(R.string.mochi_sticker_mode_summary),
                checked = stickerMode,
                onCheckedChange = {
                    prefs.setStickerModeEnabled(it)
                    MochiStickerProcessor.clearCache()
                },
            )
            MochiToggleRow(
                title = stringResource(R.string.mochi_sticker_cream),
                summary = stringResource(R.string.mochi_sticker_cream_summary),
                checked = stickerCream,
                onCheckedChange = {
                    prefs.setStickerCreamBorder(it)
                    MochiStickerProcessor.clearCache()
                },
            )
            MochiToggleRow(
                title = stringResource(R.string.mochi_folder_arc),
                summary = stringResource(R.string.mochi_folder_arc_summary),
                checked = folderArc,
                onCheckedChange = prefs::setFolderArcLayoutEnabled,
            )
            MochiToggleRow(
                title = stringResource(R.string.mochi_spring_physics),
                summary = stringResource(R.string.mochi_spring_physics_summary),
                checked = springPhysics,
                onCheckedChange = prefs::setSpringPhysicsEnabled,
            )
            MochiToggleRow(
                title = stringResource(R.string.mochi_particles),
                summary = stringResource(R.string.mochi_particles_summary),
                checked = particles,
                onCheckedChange = prefs::setCelebratoryParticlesEnabled,
            )
        }

        // Sound & Haptic Feedback card
        MochiExpressiveCard(title = stringResource(R.string.mochi_section_audio)) {
            MochiToggleRow(
                title = stringResource(R.string.mochi_sounds_enabled),
                summary = stringResource(R.string.mochi_sounds_summary),
                checked = soundsEnabled,
                onCheckedChange = prefs::setSoundEffectsEnabled,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FilledTonalButton(onClick = { MochiSoundManager.playPop(context, forcePreview = true) }) {
                    Text(stringResource(R.string.mochi_sound_preview_pop))
                }
                Button(onClick = { MochiSoundManager.playChime(context, forcePreview = true) }) {
                    Text(stringResource(R.string.mochi_sound_preview_chime))
                }
            }
        }

        // Legal attribution card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Text(
                text = stringResource(R.string.mochi_licenses_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}
