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

package app.lawnchair.mochi.physics

import android.view.View
import androidx.dynamicanimation.animation.DynamicAnimation
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce
import app.lawnchair.mochi.MochiPreferences
import app.lawnchair.theme.ExpressiveThemeOverrides

/**
 * Spring physics helpers replacing linear / FastOutSlowIn animations with
 * `SpringForce(DAMPING_RATIO_MEDIUM_BOUNCY, STIFFNESS_LOW)` across folders,
 * long-press shortcuts, and app drawer overscroll bounce.
 */
object MochiSpringPhysics {

    fun createSpringForce(finalPosition: Float): SpringForce = SpringForce(finalPosition)
        .setDampingRatio(ExpressiveThemeOverrides.SPRING_DAMPING_RATIO)
        .setStiffness(ExpressiveThemeOverrides.SPRING_STIFFNESS)

    fun animatePopScale(view: View, fromScale: Float = 0.88f, toScale: Float = 1f) {
        val preferences = MochiPreferences.getInstance(view.context)
        val springActive = preferences.springPhysicsEnabled.value ||
            preferences.neuralExpressiveEnabled.value ||
            preferences.liquidNeuralEnabled.value
        if (!springActive) {
            view.scaleX = toScale
            view.scaleY = toScale
            return
        }
        view.scaleX = fromScale
        view.scaleY = fromScale
        SpringAnimation(view, DynamicAnimation.SCALE_X).apply {
            spring = createSpringForce(toScale)
            start()
        }
        SpringAnimation(view, DynamicAnimation.SCALE_Y).apply {
            spring = createSpringForce(toScale)
            start()
        }
    }

    fun animateOverscrollBounce(view: View, offsetPx: Float) {
        val preferences = MochiPreferences.getInstance(view.context)
        val springActive = preferences.springPhysicsEnabled.value ||
            preferences.neuralExpressiveEnabled.value ||
            preferences.liquidNeuralEnabled.value
        if (!springActive) {
            view.translationY = 0f
            return
        }
        view.translationY = offsetPx
        SpringAnimation(view, DynamicAnimation.TRANSLATION_Y).apply {
            spring = createSpringForce(0f)
            start()
        }
    }

    @JvmOverloads
    fun animateFolderOpen(view: View, originX: Float, originY: Float, fromScale: Float = 0.72f) {
        view.pivotX = originX
        view.pivotY = originY
        animatePopScale(view, fromScale = fromScale, toScale = 1f)
    }
}
