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

package app.lawnchair.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.dynamicanimation.animation.SpringForce
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.star
import app.lawnchair.mochi.MochiColorPreset

/**
 * Material 3 Expressive visual tokens layered on top of native Material You (Monet).
 *
 * Keeps wallpaper color extraction untouched when [MochiColorPreset.MONET_DYNAMIC] is active,
 * while providing expressive rounded geometry, bouncy spring motion specs, and optional
 * kawaii pastel presets (Sakura Cream, Matcha Latte, Blueberry Milk, Lavender Mist).
 */
object ExpressiveThemeOverrides {

    // Glassmorphism surface tints (70% opacity per spec)
    val MilkCloudTint = Color(0xB3FFF8F4)
    val DarkMochiTint = Color(0xB3241F26)

    // Sticker Mode border tints
    const val STICKER_WHITE_ARGB: Int = 0xFFFFFFFF.toInt()
    const val STICKER_CREAM_ARGB: Int = 0xFFFFF8F0.toInt()

    // Expressive container geometry
    val FolderCornerRadius = 30.dp
    val DialogCornerRadius = 32.dp
    val PreferenceCardCornerRadius = 24.dp
    val DockPillShape: Shape = CircleShape
    val FolderShape: Shape = RoundedCornerShape(FolderCornerRadius)
    val DialogShape: Shape = RoundedCornerShape(DialogCornerRadius)
    val PreferenceCardShape: Shape = RoundedCornerShape(PreferenceCardCornerRadius)

    // Spring motion tokens (DAMPING_RATIO_MEDIUM_BOUNCY, STIFFNESS_LOW)
    const val SPRING_DAMPING_RATIO = SpringForce.DAMPING_RATIO_MEDIUM_BOUNCY
    const val SPRING_STIFFNESS = SpringForce.STIFFNESS_LOW

    val SpatialSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessLow,
    )

    val EffectsSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )

    /**
     * Morphing shape pair between a soft rounded pill/circle and a 4-petal clover
     * for active/selected M3 Expressive badges and buttons.
     */
    fun createPillToCloverMorph(): Morph {
        val pill = RoundedPolygon(
            numVertices = 4,
            rounding = CornerRounding(radius = 0.85f, smoothing = 0.8f),
        )
        val clover = RoundedPolygon.star(
            numVerticesPerRadius = 4,
            innerRadius = 0.65f,
            rounding = CornerRounding(radius = 0.45f, smoothing = 0.7f),
        )
        return Morph(start = pill, end = clover)
    }

    /**
     * Builds a complete WCAG-aware Material 3 [ColorScheme] for a pastel preset.
     * Returns `null` when [preset] is [MochiColorPreset.MONET_DYNAMIC] so the launcher's
     * native Monet dynamic palette stays in full control.
     */
    fun colorSchemeForPreset(preset: MochiColorPreset, isDark: Boolean): ColorScheme? {
        if (preset == MochiColorPreset.MONET_DYNAMIC) return null
        val p = Color(preset.primaryHex)
        val s = Color(preset.secondaryHex)
        val t = Color(preset.tertiaryHex)
        val cream = Color(preset.surfaceTintHex)

        return if (isDark) {
            darkColorScheme(
                primary = p,
                onPrimary = Color(0xFF2B1E29),
                primaryContainer = p.copy(alpha = 0.28f),
                onPrimaryContainer = Color(0xFFFFF5F7),
                secondary = s,
                onSecondary = Color(0xFF261E29),
                secondaryContainer = s.copy(alpha = 0.24f),
                onSecondaryContainer = Color(0xFFF6EEF8),
                tertiary = t,
                onTertiary = Color(0xFF29201E),
                tertiaryContainer = t.copy(alpha = 0.26f),
                onTertiaryContainer = Color(0xFFFFF4EE),
                background = Color(0xFF1A161D),
                onBackground = Color(0xFFF3EBF2),
                surface = Color(0xFF1A161D),
                onSurface = Color(0xFFF3EBF2),
                surfaceVariant = Color(0xFF2F2833),
                onSurfaceVariant = Color(0xFFD7CAD9),
                surfaceContainerLowest = Color(0xFF141117),
                surfaceContainerLow = Color(0xFF201B24),
                surfaceContainer = Color(0xFF251F2A),
                surfaceContainerHigh = Color(0xFF2E2734),
                surfaceContainerHighest = Color(0xFF393140),
                outline = Color(0xFF7B6E82),
                outlineVariant = Color(0xFF473D4D),
            )
        } else {
            lightColorScheme(
                primary = darkenForLightAA(p),
                onPrimary = Color.White,
                primaryContainer = p.copy(alpha = 0.45f),
                onPrimaryContainer = Color(0xFF3A2932),
                secondary = darkenForLightAA(s),
                onSecondary = Color.White,
                secondaryContainer = s.copy(alpha = 0.48f),
                onSecondaryContainer = Color(0xFF2F2A36),
                tertiary = darkenForLightAA(t),
                onTertiary = Color.White,
                tertiaryContainer = t.copy(alpha = 0.48f),
                onTertiaryContainer = Color(0xFF382C26),
                background = cream,
                onBackground = Color(0xFF2E2630),
                surface = cream,
                onSurface = Color(0xFF2E2630),
                surfaceVariant = Color(0xFFF2E7EC),
                onSurfaceVariant = Color(0xFF5A4D5B),
                surfaceContainerLowest = Color.White,
                surfaceContainerLow = cream.copy(alpha = 0.96f),
                surfaceContainer = Color(0xFFF6ECF1),
                surfaceContainerHigh = Color(0xFFEEE2E8),
                surfaceContainerHighest = Color(0xFFE6D8DF),
                outline = Color(0xFF8C7B8E),
                outlineVariant = Color(0xFFD9CBD6),
            )
        }
    }

    /** Relative WCAG 2.1 contrast ratio between two opaque colors (range 1.0..21.0). */
    fun contrastRatio(foreground: Color, background: Color): Float {
        val l1 = relativeLuminance(foreground)
        val l2 = relativeLuminance(background)
        val lighter = maxOf(l1, l2)
        val darker = minOf(l1, l2)
        return ((lighter + 0.05) / (darker + 0.05)).toFloat()
    }

    private fun relativeLuminance(color: Color): Double {
        fun lin(c: Float): Double = if (c <= 0.04045f) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
        return 0.2126 * lin(color.red) + 0.7152 * lin(color.green) + 0.0722 * lin(color.blue)
    }

    /**
     * Scales a light pastel accent down evenly until it satisfies WCAG AA (>= 4.6:1)
     * against both pure white button labels and the light `surfaceContainer` (`#F6ECF1`).
     */
    private fun darkenForLightAA(color: Color): Color {
        val surfaceContainer = Color(0xFFF6ECF1)
        var factor = 0.60f
        while (factor > 0.25f) {
            val candidate = Color(
                red = color.red * factor,
                green = color.green * factor,
                blue = color.blue * factor,
                alpha = 1f,
            )
            if (contrastRatio(Color.White, candidate) >= 4.6f &&
                contrastRatio(candidate, surfaceContainer) >= 4.6f
            ) {
                return candidate
            }
            factor -= 0.02f
        }
        return Color(
            red = color.red * 0.25f,
            green = color.green * 0.25f,
            blue = color.blue * 0.25f,
            alpha = 1f,
        )
    }
}
