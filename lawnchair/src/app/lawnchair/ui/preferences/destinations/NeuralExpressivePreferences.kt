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

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.toPath
import app.lawnchair.mochi.MochiPreferences
import app.lawnchair.mochi.NeuralMotionProfile
import app.lawnchair.mochi.audio.MochiSoundManager
import app.lawnchair.theme.ExpressiveThemeOverrides
import app.lawnchair.ui.preferences.LocalIsExpandedScreen
import app.lawnchair.ui.preferences.components.layout.ExpandAndShrink
import app.lawnchair.ui.preferences.components.layout.PreferenceLayout
import app.lawnchair.ui.theme.MochiExpressivePillBadge
import app.lawnchair.ui.theme.mochiOmbreBorder
import com.android.launcher3.R
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NeuralExpressivePreferences(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val prefs = remember(context) { MochiPreferences.getInstance(context) }

    val enabled by prefs.neuralExpressiveEnabled.collectAsState()
    val motionProfile by prefs.neuralMotionProfile.collectAsState()
    val stiffness by prefs.neuralSpringStiffness.collectAsState()
    val scrollTilt by prefs.neuralScrollInertiaTilt.collectAsState()
    val ombreBorders by prefs.neuralOmbreBorders.collectAsState()
    val ombreIntensity by prefs.neuralOmbreIntensity.collectAsState()
    val solarTint by prefs.neuralSolarCycleTint.collectAsState()
    val batteryEco by prefs.neuralBatteryEcoDegradation.collectAsState()
    val dynamicFont by prefs.neuralDynamicFontWeight.collectAsState()
    val shapeMorph by prefs.neuralShapeMorphEnabled.collectAsState()
    val progressiveBlur by prefs.neuralProgressiveBlur.collectAsState()
    val chromaticAberration by prefs.neuralChromaticAberration.collectAsState()
    val cornerDp by prefs.neuralContainerCornerDp.collectAsState()
    val heroLimit by prefs.neuralHeroMomentsLimit.collectAsState()
    val floatingDock by prefs.neuralFloatingGlassDock.collectAsState()
    val connectedToggles by prefs.neuralConnectedDrawerToggles.collectAsState()
    val folderHalo by prefs.neuralFolderChromaticHalo.collectAsState()
    val quickStepSprings by prefs.neuralQuickStepSprings.collectAsState()
    val syncHaptics by prefs.neuralSyncHaptics.collectAsState()

    val morph = remember { ExpressiveThemeOverrides.createPillToCloverMorph() }
    val morphProgress by animateFloatAsState(
        targetValue = if (enabled && shapeMorph) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "neuralHeroMorph",
    )

    PreferenceLayout(
        label = stringResource(R.string.mochi_neural_section_title),
        backArrowVisible = !LocalIsExpandedScreen.current,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Hero Card with Pill-to-Clover Morph + Master Toggle
            val heroShape = RoundedCornerShape(cornerDp.dp)
            val heroBg = if (enabled) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            }
            val morphColor = MaterialTheme.colorScheme.primary.copy(alpha = if (enabled) 0.24f else 0.12f)

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .mochiOmbreBorder(
                        shape = heroShape,
                        width = if (enabled && ombreBorders) 1.5.dp else 1.dp,
                        alpha = if (enabled) ombreIntensity else 0.25f,
                    ),
                shape = heroShape,
                color = heroBg,
                tonalElevation = 1.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(68.dp)
                                .drawWithCache {
                                    val path = morph.toPath(progress = morphProgress)
                                    val matrix = Matrix()
                                    matrix.scale(size.width / 2f, size.height / 2f)
                                    matrix.translate(1f, 1f)
                                    val composePath = path.asComposePath()
                                    composePath.transform(matrix)
                                    onDrawBehind {
                                        drawPath(composePath, color = morphColor)
                                    }
                                },
                        ) {
                            Image(
                                painter = painterResource(R.drawable.mochi_mascot_kawaii),
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            MochiExpressivePillBadge(
                                text = stringResource(
                                    if (enabled) R.string.mochi_neural_hero_badge_on else R.string.mochi_neural_hero_badge_off,
                                ),
                                containerColor = if (enabled) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer
                                },
                                contentColor = if (enabled) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                },
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.mochi_neural_master_toggle),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = stringResource(R.string.mochi_neural_hero_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = enabled,
                            onCheckedChange = {
                                if (syncHaptics) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                MochiSoundManager.playPop(context)
                                prefs.setNeuralExpressiveEnabled(it)
                            },
                        )
                    }
                }
            }

            ExpandAndShrink(visible = enabled) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // 1. Organic Spring Physics
                    NeuralSectionCard(
                        title = stringResource(R.string.mochi_neural_physics_section),
                        cornerDp = cornerDp,
                        ombreBorders = ombreBorders,
                        ombreIntensity = ombreIntensity,
                    ) {
                        Text(
                            text = stringResource(R.string.mochi_neural_motion_profile),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        val profiles = listOf(
                            NeuralMotionProfile.BALANCED to R.string.mochi_neural_profile_balanced,
                            NeuralMotionProfile.ELASTIC to R.string.mochi_neural_profile_elastic,
                            NeuralMotionProfile.SNAPPY to R.string.mochi_neural_profile_snappy,
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            profiles.forEachIndexed { index, (profile, labelRes) ->
                                SegmentedButton(
                                    selected = motionProfile == profile,
                                    onClick = {
                                        MochiSoundManager.playPop(context)
                                        prefs.setNeuralMotionProfile(profile)
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(index = index, count = profiles.size),
                                    label = {
                                        Text(
                                            text = stringResource(labelRes),
                                            maxLines = 1,
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    },
                                )
                            }
                        }
                        NeuralSliderRow(
                            label = stringResource(R.string.mochi_neural_stiffness),
                            valueLabel = "${(stiffness * 100).roundToInt()}%",
                            value = stiffness,
                            valueRange = 0.5f..1.5f,
                            onValueChange = { prefs.setNeuralSpringStiffness(it) },
                        )
                        NeuralToggleRow(
                            title = stringResource(R.string.mochi_neural_scroll_tilt),
                            summary = stringResource(R.string.mochi_neural_scroll_tilt_summary),
                            checked = scrollTilt,
                            onCheckedChange = { prefs.setNeuralScrollInertiaTilt(it) },
                        )
                    }

                    // 2. Ombre Color, Local Context & Typography
                    NeuralSectionCard(
                        title = stringResource(R.string.mochi_neural_ombre_section),
                        cornerDp = cornerDp,
                        ombreBorders = ombreBorders,
                        ombreIntensity = ombreIntensity,
                    ) {
                        NeuralToggleRow(
                            title = stringResource(R.string.mochi_neural_ombre_borders),
                            summary = stringResource(R.string.mochi_neural_ombre_borders_summary),
                            checked = ombreBorders,
                            onCheckedChange = { prefs.setNeuralOmbreBorders(it) },
                        )
                        if (ombreBorders) {
                            NeuralSliderRow(
                                label = stringResource(R.string.mochi_neural_ombre_intensity),
                                valueLabel = "${(ombreIntensity * 100).roundToInt()}%",
                                value = ombreIntensity,
                                valueRange = 0.2f..1.0f,
                                onValueChange = { prefs.setNeuralOmbreIntensity(it) },
                            )
                        }
                        NeuralToggleRow(
                            title = stringResource(R.string.mochi_neural_solar_tint),
                            summary = stringResource(R.string.mochi_neural_solar_tint_summary),
                            checked = solarTint,
                            onCheckedChange = { prefs.setNeuralSolarCycleTint(it) },
                        )
                        NeuralToggleRow(
                            title = stringResource(R.string.mochi_neural_battery_eco),
                            summary = stringResource(R.string.mochi_neural_battery_eco_summary),
                            checked = batteryEco,
                            onCheckedChange = { prefs.setNeuralBatteryEcoDegradation(it) },
                        )
                        NeuralToggleRow(
                            title = stringResource(R.string.mochi_neural_dynamic_font),
                            summary = stringResource(R.string.mochi_neural_dynamic_font_summary),
                            checked = dynamicFont,
                            onCheckedChange = { prefs.setNeuralDynamicFontWeight(it) },
                        )
                    }

                    // 3. Pill UI, Shape-Morph & Liquid Glass
                    NeuralSectionCard(
                        title = stringResource(R.string.mochi_neural_shapes_section),
                        cornerDp = cornerDp,
                        ombreBorders = ombreBorders,
                        ombreIntensity = ombreIntensity,
                    ) {
                        NeuralToggleRow(
                            title = stringResource(R.string.mochi_neural_shape_morph),
                            summary = stringResource(R.string.mochi_neural_shape_morph_summary),
                            checked = shapeMorph,
                            onCheckedChange = { prefs.setNeuralShapeMorphEnabled(it) },
                        )
                        NeuralToggleRow(
                            title = stringResource(R.string.mochi_neural_progressive_blur),
                            summary = stringResource(R.string.mochi_neural_progressive_blur_summary),
                            checked = progressiveBlur,
                            onCheckedChange = { prefs.setNeuralProgressiveBlur(it) },
                        )
                        NeuralToggleRow(
                            title = stringResource(R.string.mochi_neural_chromatic_aberration),
                            summary = stringResource(R.string.mochi_neural_chromatic_aberration_summary),
                            checked = chromaticAberration,
                            onCheckedChange = { prefs.setNeuralChromaticAberration(it) },
                        )
                        NeuralSliderRow(
                            label = stringResource(R.string.mochi_neural_corner_dp),
                            valueLabel = "$cornerDp dp",
                            value = cornerDp.toFloat(),
                            valueRange = 16f..40f,
                            onValueChange = { prefs.setNeuralContainerCornerDp(it.roundToInt()) },
                        )
                        Text(
                            text = stringResource(R.string.mochi_neural_hero_limit),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            listOf(1, 2).forEachIndexed { index, limit ->
                                SegmentedButton(
                                    selected = heroLimit == limit,
                                    onClick = {
                                        MochiSoundManager.playPop(context)
                                        prefs.setNeuralHeroMomentsLimit(limit)
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(index = index, count = 2),
                                    label = { Text("$limit") },
                                )
                            }
                        }
                    }

                    // 4. Launcher Surfaces Integration
                    NeuralSectionCard(
                        title = stringResource(R.string.mochi_neural_surfaces_section),
                        cornerDp = cornerDp,
                        ombreBorders = ombreBorders,
                        ombreIntensity = ombreIntensity,
                    ) {
                        NeuralToggleRow(
                            title = stringResource(R.string.mochi_neural_floating_dock),
                            summary = stringResource(R.string.mochi_neural_floating_dock_summary),
                            checked = floatingDock,
                            onCheckedChange = { prefs.setNeuralFloatingGlassDock(it) },
                        )
                        NeuralToggleRow(
                            title = stringResource(R.string.mochi_neural_drawer_toggles),
                            summary = stringResource(R.string.mochi_neural_drawer_toggles_summary),
                            checked = connectedToggles,
                            onCheckedChange = { prefs.setNeuralConnectedDrawerToggles(it) },
                        )
                        NeuralToggleRow(
                            title = stringResource(R.string.mochi_neural_folder_halo),
                            summary = stringResource(R.string.mochi_neural_folder_halo_summary),
                            checked = folderHalo,
                            onCheckedChange = { prefs.setNeuralFolderChromaticHalo(it) },
                        )
                        NeuralToggleRow(
                            title = stringResource(R.string.mochi_neural_quickstep_springs),
                            summary = stringResource(R.string.mochi_neural_quickstep_springs_summary),
                            checked = quickStepSprings,
                            onCheckedChange = { prefs.setNeuralQuickStepSprings(it) },
                        )
                    }

                    // 5. Synchronized Haptic Composition
                    NeuralSectionCard(
                        title = stringResource(R.string.mochi_neural_haptics_section),
                        cornerDp = cornerDp,
                        ombreBorders = ombreBorders,
                        ombreIntensity = ombreIntensity,
                    ) {
                        NeuralToggleRow(
                            title = stringResource(R.string.mochi_neural_sync_haptics),
                            summary = stringResource(R.string.mochi_neural_sync_haptics_summary),
                            checked = syncHaptics,
                            onCheckedChange = { prefs.setNeuralSyncHaptics(it) },
                        )
                        FilledTonalButton(
                            onClick = {
                                MochiSoundManager.playChime(context)
                                prefs.resetNeuralExpressiveDefaults()
                            },
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(text = stringResource(R.string.mochi_neural_reset_defaults))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NeuralSectionCard(
    title: String,
    cornerDp: Int,
    ombreBorders: Boolean,
    ombreIntensity: Float,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerDp.coerceIn(16, 36).dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (ombreBorders) {
                    Modifier.mochiOmbreBorder(shape, width = 1.dp, alpha = ombreIntensity * 0.65f)
                } else {
                    Modifier
                },
            ),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            content()
        }
    }
}

@Composable
private fun NeuralToggleRow(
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
private fun NeuralSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
        )
    }
}
