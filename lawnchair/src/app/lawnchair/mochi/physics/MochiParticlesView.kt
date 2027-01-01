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

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.core.animation.doOnEnd
import app.lawnchair.mochi.MochiPreferences
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * One-shot celebratory pastel confetti & soft stars burst when merging two icons
 * into a new folder. Automatically stops animating when the burst completes to save battery.
 */
class MochiParticlesView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private data class Particle(
        val originX: Float,
        val originY: Float,
        val vx: Float,
        val vy: Float,
        val size: Float,
        val color: Int,
        val isStar: Boolean,
        val spin: Float,
    )

    private val palette = intArrayOf(
        0xFFFFB7C5.toInt(), // Sakura
        0xFFB5EAD7.toInt(), // Matcha
        0xFFC7CEEA.toInt(), // Lavender
        0xFFA8D8EA.toInt(), // Blueberry
        0xFFFFE5B4.toInt(), // Cream peach
    )

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val starPath = Path()
    private val particles = mutableListOf<Particle>()
    private var progress = 0f
    private var animator: ValueAnimator? = null

    fun burst(centerX: Float, centerY: Float, count: Int = 18) {
        if (!MochiPreferences.getInstance(context).celebratoryParticlesEnabled.value) return
        animator?.cancel()
        particles.clear()
        val density = resources.displayMetrics.density
        repeat(count) { i ->
            val angle = (2.0 * PI * i / count) + (Random.nextFloat() - 0.5f) * 0.35f
            val speed = (68f + Random.nextFloat() * 72f) * density
            particles += Particle(
                originX = centerX,
                originY = centerY,
                vx = cos(angle).toFloat() * speed,
                vy = sin(angle).toFloat() * speed - 24f * density,
                size = (4f + Random.nextFloat() * 4.5f) * density,
                color = palette[i % palette.size],
                isStar = i % 2 == 0,
                spin = (Random.nextFloat() - 0.5f) * 260f,
            )
        }
        visibility = VISIBLE
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 650L
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                progress = it.animatedValue as Float
                invalidate()
            }
            doOnEnd {
                particles.clear()
                visibility = GONE
            }
            start()
        }
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        particles.clear()
        visibility = GONE
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (particles.isEmpty()) return
        val gravity = 140f * resources.displayMetrics.density * progress * progress
        val alpha = ((1f - progress) * 255f).toInt().coerceIn(0, 255)
        for (p in particles) {
            val x = p.originX + p.vx * progress
            val y = p.originY + p.vy * progress + gravity
            paint.color = (p.color and 0x00FFFFFF) or (alpha shl 24)
            canvas.save()
            canvas.translate(x, y)
            canvas.rotate(p.spin * progress)
            if (p.isStar) {
                val r = p.size
                starPath.reset()
                starPath.moveTo(0f, -r)
                starPath.quadTo(0f, 0f, r, 0f)
                starPath.quadTo(0f, 0f, 0f, r)
                starPath.quadTo(0f, 0f, -r, 0f)
                starPath.quadTo(0f, 0f, 0f, -r)
                starPath.close()
                canvas.drawPath(starPath, paint)
            } else {
                canvas.drawCircle(0f, 0f, p.size * 0.65f, paint)
            }
            canvas.restore()
        }
    }
}
