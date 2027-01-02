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

package app.lawnchair.mochi.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.BatteryManager
import android.util.AttributeSet
import android.view.View
import android.widget.RemoteViews
import app.lawnchair.mochi.MochiPreferences
import com.android.launcher3.R
import java.util.Calendar

enum class MochiMood(val labelRes: Int) {
    HAPPY(R.string.mochi_mood_happy),
    CALM(R.string.mochi_mood_calm),
    SLEEPY(R.string.mochi_mood_sleepy),
    CHARGING(R.string.mochi_mood_charging),
    NIGHT(R.string.mochi_mood_night),
}

data class MochiCompanionState(
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val hourOfDay: Int = 12,
) {
    val mood: MochiMood
        get() = when {
            isCharging -> MochiMood.CHARGING
            hourOfDay >= 22 || hourOfDay < 6 -> MochiMood.NIGHT
            batteryPercent >= 80 -> MochiMood.HAPPY
            batteryPercent >= 20 -> MochiMood.CALM
            else -> MochiMood.SLEEPY
        }

    companion object {
        fun readFromSystem(context: Context): MochiCompanionState {
            val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 100) ?: 100
            val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100)?.coerceAtLeast(1) ?: 100
            val pct = (level * 100 / scale).coerceIn(0, 100)
            val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            return MochiCompanionState(batteryPercent = pct, isCharging = charging, hourOfDay = hour)
        }
    }
}

/**
 * Pure vector Canvas renderer for the Mochi companion mascot.
 * Drawn strictly on state change (never in a continuous `onDraw()` loop).
 */
object MochiMascotRenderer {

    private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFFFFF8F4.toInt()
    }
    private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = 0xFFF4B6C2.toInt()
    }
    private val blushPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xBFFF9EB5.toInt()
    }
    private val facePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = 0xFF4A3F4B.toInt()
    }
    private val faceStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = 0xFF4A3F4B.toInt()
    }
    private val leafPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFF8FD9B6.toInt()
    }
    private val sparklePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFFFFD166.toInt()
    }
    private val sweatPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFF90D5FF.toInt()
    }
    private val hatPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xFFB8C0FF.toInt()
    }
    private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0xB3FFFFFF.toInt()
    }
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x45E2B8C6 }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF7B6E82.toInt()
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }

    fun renderBitmap(state: MochiCompanionState, sizePx: Int): Bitmap {
        val safeSize = sizePx.coerceIn(64, 512)
        val bitmap = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
        draw(Canvas(bitmap), safeSize.toFloat(), safeSize.toFloat(), state)
        return bitmap
    }

    fun draw(canvas: Canvas, width: Float, height: Float, state: MochiCompanionState) {
        val s = minOf(width, height) / 100f
        canvas.save()
        canvas.translate((width - 100f * s) * 0.5f, (height - 100f * s) * 0.5f)
        canvas.scale(s, s)

        val mood = state.mood

        // Soft shadow
        canvas.drawOval(RectF(22f, 75f, 78f, 84f), shadowPaint)

        // Mochi body path
        val body = Path().apply {
            moveTo(20f, 62f)
            cubicTo(20f, 40f, 34f, 28f, 50f, 28f)
            cubicTo(66f, 28f, 80f, 40f, 80f, 62f)
            cubicTo(80f, 75f, 69f, 80f, 50f, 80f)
            cubicTo(31f, 80f, 20f, 75f, 20f, 62f)
            close()
        }
        canvas.drawPath(body, bodyPaint)
        outlinePaint.strokeWidth = 2.6f
        canvas.drawPath(body, outlinePaint)

        // Glossy top highlight
        canvas.drawOval(RectF(36f, 33f, 56f, 40f), highlightPaint)

        // Top accessory: nightcap at night, matcha leaf otherwise
        if (mood == MochiMood.NIGHT) {
            val cap = Path().apply {
                moveTo(31f, 36f)
                quadTo(50f, 10f, 72f, 24f)
                quadTo(78f, 28f, 82f, 34f)
                quadTo(66f, 30f, 50f, 33f)
                quadTo(38f, 35f, 31f, 36f)
                close()
            }
            canvas.drawPath(cap, hatPaint)
            canvas.drawCircle(83f, 35f, 4.5f, highlightPaint)
            textPaint.textSize = 11f
            canvas.drawText("Zzz", 78f, 18f, textPaint)
        } else {
            val leaf = Path().apply {
                moveTo(50f, 29f)
                cubicTo(50f, 20f, 58f, 16f, 64f, 19f)
                cubicTo(62f, 26f, 56f, 29f, 50f, 29f)
                close()
            }
            canvas.drawPath(leaf, leafPaint)
        }

        // Cheeks
        canvas.drawOval(RectF(27f, 57f, 38f, 64f), blushPaint)
        canvas.drawOval(RectF(62f, 57f, 73f, 64f), blushPaint)

        // Eyes & mouth per mood
        faceStrokePaint.strokeWidth = 2.6f
        when (mood) {
            MochiMood.HAPPY -> {
                // Smiling curved eyes ^ ^
                val leftEye = Path().apply {
                    moveTo(36f, 53f)
                    quadTo(40f, 47f, 44f, 53f)
                }
                val rightEye = Path().apply {
                    moveTo(56f, 53f)
                    quadTo(60f, 47f, 64f, 53f)
                }
                canvas.drawPath(leftEye, faceStrokePaint)
                canvas.drawPath(rightEye, faceStrokePaint)
                val smile = Path().apply {
                    moveTo(44f, 59f)
                    quadTo(47f, 63f, 50f, 59f)
                    quadTo(53f, 63f, 56f, 59f)
                }
                canvas.drawPath(smile, faceStrokePaint)
            }

            MochiMood.CHARGING -> {
                canvas.drawCircle(40f, 52f, 3.6f, facePaint)
                canvas.drawCircle(60f, 52f, 3.6f, facePaint)
                canvas.drawCircle(39f, 50.6f, 1.3f, highlightPaint)
                canvas.drawCircle(59f, 50.6f, 1.3f, highlightPaint)
                val smile = Path().apply {
                    moveTo(44f, 58f)
                    quadTo(50f, 66f, 56f, 58f)
                }
                canvas.drawPath(smile, faceStrokePaint)
                // Sparkles
                drawSparkle(canvas, 18f, 32f, 5.5f)
                drawSparkle(canvas, 82f, 28f, 6f)
                drawSparkle(canvas, 86f, 48f, 3.8f)
            }

            MochiMood.CALM -> {
                canvas.drawOval(RectF(37f, 48f, 43f, 56f), facePaint)
                canvas.drawOval(RectF(57f, 48f, 63f, 56f), facePaint)
                canvas.drawCircle(39f, 50.4f, 1.2f, highlightPaint)
                canvas.drawCircle(59f, 50.4f, 1.2f, highlightPaint)
                val smile = Path().apply {
                    moveTo(46f, 59f)
                    quadTo(50f, 62f, 54f, 59f)
                }
                canvas.drawPath(smile, faceStrokePaint)
            }

            MochiMood.SLEEPY -> {
                canvas.drawLine(36f, 53f, 44f, 54f, faceStrokePaint)
                canvas.drawLine(56f, 54f, 64f, 53f, faceStrokePaint)
                canvas.drawCircle(50f, 61f, 2.2f, faceStrokePaint)
                // Anime sweat drop
                val drop = Path().apply {
                    moveTo(74f, 40f)
                    quadTo(79f, 48f, 74f, 51f)
                    quadTo(69f, 48f, 74f, 40f)
                    close()
                }
                canvas.drawPath(drop, sweatPaint)
            }

            MochiMood.NIGHT -> {
                val leftClosed = Path().apply {
                    moveTo(36f, 52f)
                    quadTo(40f, 56f, 44f, 52f)
                }
                val rightClosed = Path().apply {
                    moveTo(56f, 52f)
                    quadTo(60f, 56f, 64f, 52f)
                }
                canvas.drawPath(leftClosed, faceStrokePaint)
                canvas.drawPath(rightClosed, faceStrokePaint)
                canvas.drawCircle(50f, 60f, 1.8f, faceStrokePaint)
            }
        }

        canvas.restore()
    }

    private fun drawSparkle(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        val p = Path().apply {
            moveTo(cx, cy - r)
            quadTo(cx, cy, cx + r, cy)
            quadTo(cx, cy, cx, cy + r)
            quadTo(cx, cy, cx - r, cy)
            quadTo(cx, cy, cx, cy - r)
            close()
        }
        canvas.drawPath(p, sparklePaint)
    }
}

/**
 * Event-driven Mochi Companion view suitable for At a Glance headers or floating widgets.
 * Subscribes to `ACTION_BATTERY_CHANGED`, `ACTION_POWER_CONNECTED/DISCONNECTED`, `ACTION_TIME_TICK`,
 * and automatically unregisters when detached or when the screen turns off.
 */
class MochiCompanionView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    var state: MochiCompanionState = MochiCompanionState.readFromSystem(context)
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    var onVisibilityPreferenceChanged: ((Boolean) -> Unit)? = null

    private var registered = false

    private val eventReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> visibility = GONE

                Intent.ACTION_SCREEN_ON -> {
                    syncVisibilityFromPrefs()
                    refreshFromSystem()
                }

                else -> refreshFromSystem()
            }
        }
    }

    fun syncVisibilityFromPrefs() {
        val enabled = MochiPreferences.getInstance(context).companionEnabled.value
        val next = if (enabled) VISIBLE else GONE
        if (visibility != next) {
            visibility = next
        }
        onVisibilityPreferenceChanged?.invoke(enabled)
    }

    fun refreshFromSystem() {
        state = MochiCompanionState.readFromSystem(context)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!registered) {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_BATTERY_CHANGED)
                addAction(Intent.ACTION_POWER_CONNECTED)
                addAction(Intent.ACTION_POWER_DISCONNECTED)
                addAction(Intent.ACTION_TIME_TICK)
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
            }
            androidx.core.content.ContextCompat.registerReceiver(
                context,
                eventReceiver,
                filter,
                androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            registered = true
        }
        syncVisibilityFromPrefs()
        refreshFromSystem()
    }

    override fun onDetachedFromWindow() {
        if (registered) {
            runCatching { context.unregisterReceiver(eventReceiver) }
            registered = false
        }
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (!MochiPreferences.getInstance(context).companionEnabled.value) return
        MochiMascotRenderer.draw(canvas, width.toFloat(), height.toFloat(), state)
    }
}

/** Home screen AppWidgetProvider displaying the event-driven Mochi Companion mascot. */
class MochiCompanionWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val state = MochiCompanionState.readFromSystem(context)
        val mascotBitmap = MochiMascotRenderer.renderBitmap(state, 192)
        val statusText = context.getString(state.mood.labelRes)
        val batteryText = "${state.batteryPercent}%" + if (state.isCharging) " ⚡" else ""

        appWidgetIds.forEach { widgetId ->
            val views = RemoteViews(context.packageName, R.layout.mochi_companion_widget).apply {
                setImageViewBitmap(R.id.mochi_widget_image, mascotBitmap)
                setTextViewText(R.id.mochi_widget_status, statusText)
                setTextViewText(R.id.mochi_widget_battery, batteryText)
            }
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            Intent.ACTION_POWER_CONNECTED,
            Intent.ACTION_POWER_DISCONNECTED,
            -> {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, MochiCompanionWidgetProvider::class.java))
                if (ids.isNotEmpty()) {
                    onUpdate(context, manager, ids)
                }
            }
        }
    }
}
