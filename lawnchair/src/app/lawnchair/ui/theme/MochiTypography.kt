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

package app.lawnchair.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.android.launcher3.R

/**
 * Builds a subtly kawaii Expressive Typography scale powered by the bundled
 * `googlesansflex_variable.ttf` variable font with configurable `ROND` axis (0..100).
 */
@OptIn(ExperimentalTextApi::class)
fun buildMochiTypography(roundness: Int = 80): Typography {
    val safeRound = roundness.coerceIn(0, 100)
    fun gsf(weight: Int, opticalSp: Float, width: Float = 100f): FontFamily = FontFamily(
        Font(
            resId = R.font.googlesansflex_variable,
            weight = FontWeight(weight),
            variationSettings = FontVariation.Settings(
                FontVariation.weight(weight),
                FontVariation.width(width),
                FontVariation.grade(0),
                ExtendedFontVariation.round(safeRound),
                FontVariation.opticalSizing(opticalSp.sp),
            ),
        ),
    )

    val base = Typography()
    return Typography(
        displayLarge = base.displayLarge.copy(fontFamily = gsf(600, 57f)),
        displayMedium = base.displayMedium.copy(fontFamily = gsf(600, 45f)),
        displaySmall = base.displaySmall.copy(fontFamily = gsf(500, 36f)),
        headlineLarge = base.headlineLarge.copy(fontFamily = gsf(600, 32f)),
        headlineMedium = base.headlineMedium.copy(fontFamily = gsf(600, 28f)),
        headlineSmall = base.headlineSmall.copy(fontFamily = gsf(500, 24f)),
        titleLarge = base.titleLarge.copy(fontFamily = gsf(600, 22f)),
        titleMedium = base.titleMedium.copy(fontFamily = gsf(600, 16f)),
        titleSmall = base.titleSmall.copy(fontFamily = gsf(500, 14f)),
        bodyLarge = base.bodyLarge.copy(fontFamily = gsf(400, 16f), letterSpacing = 0.sp),
        bodyMedium = base.bodyMedium.copy(fontFamily = gsf(400, 14f), letterSpacing = 0.1.sp),
        bodySmall = base.bodySmall.copy(fontFamily = gsf(400, 12f)),
        labelLarge = base.labelLarge.copy(fontFamily = gsf(600, 14f)),
        labelMedium = base.labelMedium.copy(fontFamily = gsf(500, 12f)),
        labelSmall = base.labelSmall.copy(fontFamily = gsf(500, 11f)),
    )
}

@Composable
fun rememberMochiTypography(roundness: Int): Typography = remember(roundness) {
    buildMochiTypography(roundness)
}
