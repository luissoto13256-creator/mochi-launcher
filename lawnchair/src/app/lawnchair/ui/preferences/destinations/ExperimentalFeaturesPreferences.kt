package app.lawnchair.ui.preferences.destinations

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.hapticfeedback.LocalHapticFeedback
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import app.lawnchair.animation.FolderAnimationSpeed
import app.lawnchair.mochi.MochiPreferences
import app.lawnchair.mochi.audio.MochiSoundManager
import app.lawnchair.preferences.getAdapter
import app.lawnchair.preferences.preferenceManager
import app.lawnchair.preferences2.preferenceManager2
import app.lawnchair.ui.preferences.LocalIsExpandedScreen
import app.lawnchair.ui.preferences.LocalNavController
import app.lawnchair.ui.preferences.components.controls.ClickablePreference
import app.lawnchair.ui.preferences.components.controls.ListPreference
import app.lawnchair.ui.preferences.components.controls.ListPreferenceEntry
import app.lawnchair.ui.preferences.components.controls.SwitchPreference
import app.lawnchair.ui.preferences.components.controls.WarningPreference
import app.lawnchair.ui.preferences.components.layout.ExpandAndShrink
import app.lawnchair.ui.preferences.components.layout.PreferenceGroup
import app.lawnchair.ui.preferences.components.layout.PreferenceLayout
import app.lawnchair.ui.preferences.components.layout.PreferenceTemplate
import app.lawnchair.ui.preferences.navigation.NeuralExpressive
import app.lawnchair.util.isGestureNavContractCompatible
import com.android.launcher3.R
import com.android.launcher3.Utilities
import com.google.android.msdl.data.model.FeedbackLevel

@Composable
fun ExperimentalFeaturesPreferences(
    modifier: Modifier = Modifier,
) {
    val prefs = preferenceManager()
    val prefs2 = preferenceManager2()
    val navController = LocalNavController.current

    PreferenceLayout(
        label = stringResource(id = R.string.experimental_features_label),
        backArrowVisible = !LocalIsExpandedScreen.current,
        modifier = modifier,
    ) {
        val context = LocalContext.current
        val mochiPrefs = remember(context) { MochiPreferences.getInstance(context) }
        val neuralEnabled by mochiPrefs.neuralExpressiveEnabled.collectAsState()
        val liquidNeuralEnabled by mochiPrefs.experimentalLiquidNeuralEnabled.collectAsState()
        val glassIntensity by mochiPrefs.liquidGlassIntensity.collectAsState()
        val haptics = LocalHapticFeedback.current
        var lastHapticStep by remember { mutableIntStateOf((glassIntensity * 20).roundToInt()) }

        PreferenceGroup(
            modifier = Modifier,
            heading = stringResource(R.string.mochi_neural_section_title),
        ) {
            SwitchPreference(
                checked = neuralEnabled,
                onCheckedChange = {
                    MochiSoundManager.playPop(context)
                    mochiPrefs.setNeuralExpressiveEnabled(it)
                },
                label = stringResource(R.string.mochi_neural_master_toggle),
                description = stringResource(R.string.mochi_neural_master_summary),
            )
            ExpandAndShrink(visible = neuralEnabled) {
                ClickablePreference(
                    label = stringResource(R.string.mochi_neural_configure_label),
                    subtitle = stringResource(R.string.mochi_neural_configure_summary),
                    onClick = { navController.navigate(NeuralExpressive) },
                )
            }
        }

        PreferenceGroup(
            heading = stringResource(R.string.liquid_neural_mode_title),
            description = stringResource(R.string.liquid_neural_mode_summary),
        ) {
            SwitchPreference(
                checked = liquidNeuralEnabled,
                onCheckedChange = {
                    mochiPrefs.setExperimentalLiquidNeuralEnabled(it)
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    MochiSoundManager.playPop(context)
                },
                label = stringResource(R.string.liquid_neural_mode_toggle),
                description = stringResource(R.string.liquid_neural_mode_toggle_summary),
            )
            ExpandAndShrink(visible = liquidNeuralEnabled) {
                PreferenceTemplate(
                    title = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.liquid_neural_glass_intensity),
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = "${(glassIntensity * 100).toInt()}%",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    description = {
                        Slider(
                            value = glassIntensity,
                            onValueChange = { value ->
                                mochiPrefs.setLiquidGlassIntensity(value)
                                val hapticStep = (value * 20).roundToInt()
                                if (hapticStep != lastHapticStep) {
                                    lastHapticStep = hapticStep
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            },
                            valueRange = 0f..1f,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    },
                )
            }
        }

        val folderIconShapeAdapter = prefs2.folderShape.getAdapter()
        val folderIconShapeSubtitle = iconShapeEntries(context)
            .firstOrNull { it.value == folderIconShapeAdapter.state.value }
            ?.label?.invoke()
            ?: stringResource(id = R.string.custom)

        PreferenceGroup(
            modifier = Modifier,
            heading = stringResource(R.string.workspace_label),
        ) {
            SwitchPreference(
                adapter = prefs2.enableFontSelection.getAdapter(),
                label = stringResource(id = R.string.font_picker_label),
                description = stringResource(id = R.string.font_picker_description),
            )
            SwitchPreference(
                adapter = prefs.workspaceIncreaseMaxGridSize.getAdapter(),
                label = stringResource(id = R.string.workspace_increase_max_grid_size_label),
                description = stringResource(id = R.string.workspace_increase_max_grid_size_description),
            )
            SwitchPreference(
                adapter = prefs2.showDeckLayout.getAdapter(),
                label = stringResource(R.string.show_deck_layout),
                description = stringResource(R.string.show_deck_layout_description),
            )

            /* TODO: Make this stable in the next version of Lawnchair 16 */
            ListPreference(
                adapter = prefs2.folderAnimationSpeed.getAdapter(),
                entries = FolderAnimationSpeed.entries(),
                label = stringResource(R.string.folder_animation_speed_label),
            )

            // Promote when we found a more permanent place for this feature.
            SwitchPreference(
                adapter = prefs2.alwaysUseDefaultHomePage.getAdapter(),
                label = stringResource(id = R.string.always_use_default_home_page_label),
                description = stringResource(id = R.string.always_use_default_home_page_description),
            )
        }

        val enableGncAdapter = prefs.enableGnc.getAdapter()
        val vibrationFeedbackLevelAdapter = prefs.vibrationFeedbackLevel.getAdapter()

        PreferenceGroup(
            modifier = Modifier,
            heading = stringResource(R.string.internal_label),
            description = stringResource(R.string.internal_description),
        ) {
            SwitchPreference(
                adapter = enableGncAdapter,
                label = stringResource(id = R.string.gesturenavcontract_label),
                description = stringResource(id = R.string.gesturenavcontract_description),
                enabled = Utilities.ATLEAST_Q,
            )
            ExpandAndShrink(visible = enableGncAdapter.state.value && !isGestureNavContractCompatible) {
                WarningPreference(stringResource(R.string.gesturenavcontract_warning_incompatibility))
            }
            ListPreference(
                adapter = vibrationFeedbackLevelAdapter,
                entries = listOf(
                    ListPreferenceEntry(FeedbackLevel.NO_FEEDBACK.ordinal) {
                        stringResource(R.string.vibration_feedback_no_feedback_choice)
                    },
                    ListPreferenceEntry(FeedbackLevel.MINIMAL.ordinal) {
                        stringResource(R.string.vibration_feedback_minimal_choice)
                    },
                    ListPreferenceEntry(FeedbackLevel.DEFAULT.ordinal) {
                        stringResource(R.string.vibration_feedback_default_choice)
                    },
                    ListPreferenceEntry(FeedbackLevel.EXPRESSIVE.ordinal) {
                        stringResource(R.string.vibration_feedback_expressive_choice)
                    },
                ),
                label = stringResource(R.string.vibration_feedback_level_label),
            )
        }
    }
}
