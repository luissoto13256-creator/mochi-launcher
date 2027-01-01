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

import app.lawnchair.mochi.blur.MochiNativeBlur
import app.lawnchair.mochi.widget.MochiCompanionState
import app.lawnchair.mochi.widget.MochiMood
import app.lawnchair.theme.ExpressiveThemeOverrides
import app.lawnchair.views.MochiFolderArcHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MochiLauncherCoreTest {

    @Test
    fun companionMood_reactsToBatteryChargingAndNight() {
        assertEquals(MochiMood.HAPPY, MochiCompanionState(batteryPercent = 95, isCharging = false, hourOfDay = 12).mood)
        assertEquals(MochiMood.CALM, MochiCompanionState(batteryPercent = 50, isCharging = false, hourOfDay = 14).mood)
        assertEquals(MochiMood.SLEEPY, MochiCompanionState(batteryPercent = 12, isCharging = false, hourOfDay = 14).mood)
        assertEquals(MochiMood.CHARGING, MochiCompanionState(batteryPercent = 15, isCharging = true, hourOfDay = 23).mood)
        assertEquals(MochiMood.NIGHT, MochiCompanionState(batteryPercent = 85, isCharging = false, hourOfDay = 23).mood)
        assertEquals(MochiMood.NIGHT, MochiCompanionState(batteryPercent = 90, isCharging = false, hourOfDay = 3).mood)
    }

    @Test
    fun expressiveThemeOverrides_preservesMonetAndProvidesPastelPresets() {
        assertNull(ExpressiveThemeOverrides.colorSchemeForPreset(MochiColorPreset.MONET_DYNAMIC, isDark = false))
        assertNull(ExpressiveThemeOverrides.colorSchemeForPreset(MochiColorPreset.MONET_DYNAMIC, isDark = true))
        for (preset in listOf(
            MochiColorPreset.SAKURA_CREAM,
            MochiColorPreset.MATCHA_LATTE,
            MochiColorPreset.BLUEBERRY_MILK,
            MochiColorPreset.LAVENDER_MIST,
        )) {
            assertNotNull(ExpressiveThemeOverrides.colorSchemeForPreset(preset, isDark = false))
            assertNotNull(ExpressiveThemeOverrides.colorSchemeForPreset(preset, isDark = true))
        }
    }

    @Test
    fun liquidGlassSdf_negativeInsidePositiveOutsideCorner() {
        val inside = MochiNativeBlur.signedRoundedRectDistance(0f, 0f, 50f, 50f, 16f)
        val outsideCorner = MochiNativeBlur.signedRoundedRectDistance(49f, 49f, 50f, 50f, 16f)
        assertTrue("center must be inside SDF", inside < 0f)
        assertTrue("sharp corner outside rounded radius must be positive", outsideCorner > 0f)
    }

    @Test
    fun folderArcHelper_computesOrderedArcPositions() {
        val points = MochiFolderArcHelper.computeArcPositions(count = 5, centerX = 100f, centerY = 100f, radiusPx = 80f)
        assertEquals(5, points.size)
        assertTrue("leftmost icon should be left of rightmost icon", points.first().x < points.last().x)
    }

    @Test
    fun pastelPresets_meetWcagAaContrast() {
        for (preset in listOf(
            MochiColorPreset.SAKURA_CREAM,
            MochiColorPreset.MATCHA_LATTE,
            MochiColorPreset.BLUEBERRY_MILK,
            MochiColorPreset.LAVENDER_MIST,
        )) {
            for (isDark in listOf(false, true)) {
                val scheme = ExpressiveThemeOverrides.colorSchemeForPreset(preset, isDark = isDark)!!
                val label = "${preset.id} (dark=$isDark)"
                assertTrue(
                    "$label onPrimary/primary",
                    ExpressiveThemeOverrides.contrastRatio(scheme.onPrimary, scheme.primary) >= 4.5f,
                )
                assertTrue(
                    "$label onSecondary/secondary",
                    ExpressiveThemeOverrides.contrastRatio(scheme.onSecondary, scheme.secondary) >= 4.5f,
                )
                assertTrue(
                    "$label onTertiary/tertiary",
                    ExpressiveThemeOverrides.contrastRatio(scheme.onTertiary, scheme.tertiary) >= 4.5f,
                )
                assertTrue(
                    "$label onSurface/surface",
                    ExpressiveThemeOverrides.contrastRatio(scheme.onSurface, scheme.surface) >= 4.5f,
                )
                assertTrue(
                    "$label onSurfaceVariant/surfaceContainer",
                    ExpressiveThemeOverrides.contrastRatio(scheme.onSurfaceVariant, scheme.surfaceContainer) >= 4.5f,
                )
                assertTrue(
                    "$label primary/surfaceContainer",
                    ExpressiveThemeOverrides.contrastRatio(scheme.primary, scheme.surfaceContainer) >= 4.5f,
                )
            }
        }
    }

    @Test
    fun variableFontAxes_respectMochiRoundness() {
        val axesDefault = app.lawnchair.font.GoogleSansFlexVariableFont.axesFor("variable-title-large")
        assertNotNull(axesDefault)
        assertEquals(80f, axesDefault!![app.lawnchair.font.FontAxes.ROUNDNESS]!!, 0.01f)

        val axesCustom = app.lawnchair.font.GoogleSansFlexVariableFont.axesFor("variable-body-medium", 65f)
        assertNotNull(axesCustom)
        assertEquals(65f, axesCustom!![app.lawnchair.font.FontAxes.ROUNDNESS]!!, 0.01f)

        val axesClamped = app.lawnchair.font.GoogleSansFlexVariableFont.axesFor("variable-label-large", 150f)
        assertNotNull(axesClamped)
        assertEquals(100f, axesClamped!![app.lawnchair.font.FontAxes.ROUNDNESS]!!, 0.01f)
    }
}
