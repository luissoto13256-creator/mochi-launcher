/*
 * MIT License
 *
 * Copyright (c) 2026 Rikin Marfatia (Rahkeen/MaterialGlass)
 * Modifications Copyright (c) 2026 Mochi Launcher Contributors
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package app.lawnchair.mochi.materialglass

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp

/**
 * The appearance knobs for MaterialGlass: how wide the beveled edge is, how
 * far the glass is extruded off the background, how hard that bevel bends
 * the light passing through it, how far the color channels split apart
 * (chromatic aberration, in px at full refraction), and how much the backdrop
 * is blurred before it's refracted (0 = sharp). Set on a [GlassScope], or per
 * glass element to override it.
 */
data class GlassAppearance(
    val bevelWidth: Dp = 20.dp,
    val extrusion: Dp = 6.dp,
    val strength: Float = 100f,
    val aberration: Float = 32f,
    val blurRadius: Dp = 2.dp,
) {
    companion object {
        /**
         * Derives a balanced [GlassAppearance] from a normalized [intensity] slider (`0f..1f`).
         */
        fun fromIntensity(intensity: Float, blurRadiusDp: Float = 2f): GlassAppearance {
            val t = intensity.coerceIn(0f, 1f)
            return GlassAppearance(
                bevelWidth = (10f + 12f * t).dp,
                extrusion = (2.5f + 5.5f * t).dp,
                strength = 20f + 100f * t,
                aberration = 6f + 34f * t,
                blurRadius = blurRadiusDp.coerceIn(0f, 24f).dp,
            )
        }
    }
}

private val SizedAnchors = listOf(
    Triple(32.dp, 6.dp, 2.5.dp),
    Triple(40.dp, 8.dp, 3.dp),
    Triple(56.dp, 12.dp, 4.dp),
    Triple(96.dp, 20.dp, 6.dp),
)

/**
 * This appearance with the bevel and extrusion scaled for glass [height] tall,
 * so every component's edge takes a consistent share of it.
 */
fun GlassAppearance.sizedFor(height: Dp): GlassAppearance {
    val anchors = SizedAnchors
    val (lo, hi) = when {
        height <= anchors.first().first -> {
            return copy(bevelWidth = anchors.first().second, extrusion = anchors.first().third)
        }

        height >= anchors.last().first -> anchors[anchors.size - 2] to anchors.last()

        else -> anchors.zipWithNext().first { (_, b) -> height <= b.first }
    }
    val t = (height - lo.first) / (hi.first - lo.first)
    return copy(
        bevelWidth = lerp(lo.second, hi.second, t),
        extrusion = lerp(lo.third, hi.third, t),
    )
}
