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

package app.lawnchair.views

import android.content.Context
import android.content.res.Configuration
import android.util.AttributeSet
import android.widget.FrameLayout
import app.lawnchair.mochi.blur.MochiGlassRenderer
import app.lawnchair.mochi.physics.MochiSpringPhysics

/**
 * Translucent pill-shaped floating dock container with Material 3 Expressive glassmorphism
 * (`Milk Cloud` / `Dark Mochi` 70%), adaptive tablet/foldable corner radii (`sw600dp`/`sw720dp`),
 * and optional native Liquid Glass refraction.
 */
class FloatingDockView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : FrameLayout(context, attrs, defStyleAttr) {

    private var currentCornerRadiusDp: Float = computeAdaptiveCornerRadiusDp(context)

    init {
        val density = context.resources.displayMetrics.density
        elevation = 6f * density
        val padH = (16f * density).toInt()
        val padV = (10f * density).toInt()
        setPadding(padH, padV, padH, padV)
        applyGlassAppearance()
    }

    fun applyGlassAppearance(scrollVelX: Float = 0f, scrollVelY: Float = 0f) {
        val isDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        currentCornerRadiusDp = computeAdaptiveCornerRadiusDp(context)
        MochiGlassRenderer.applyToView(
            view = this,
            isDark = isDark,
            cornerRadiusDp = currentCornerRadiusDp,
            scrollVelX = scrollVelX,
            scrollVelY = scrollVelY,
        )
    }

    fun animateFocusPulse() {
        MochiSpringPhysics.animatePopScale(this, fromScale = 0.96f, toScale = 1.0f)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        applyGlassAppearance()
    }

    companion object {
        /** Scales floating dock pill curvature cleanly across phones, foldables (sw600dp) and tablets (sw720dp). */
        fun computeAdaptiveCornerRadiusDp(context: Context): Float {
            val sw = context.resources.configuration.smallestScreenWidthDp
            return when {
                sw >= 720 -> 40f
                sw >= 600 -> 36f
                else -> 34f
            }
        }
    }
}
