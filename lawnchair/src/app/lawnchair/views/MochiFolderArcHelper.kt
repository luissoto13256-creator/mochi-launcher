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

import android.graphics.PointF
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Computes arc / fan positions for icons inside expanded Mochi folders
 * as an alternative to the classic 3x3 grid layout.
 */
object MochiFolderArcHelper {

    fun computeArcPositions(
        count: Int,
        centerX: Float,
        centerY: Float,
        radiusPx: Float,
        startAngleDeg: Float = -150f,
        sweepAngleDeg: Float = 120f,
    ): List<PointF> {
        if (count <= 0) return emptyList()
        if (count == 1) return listOf(PointF(centerX, centerY - radiusPx * 0.5f))

        return List(count) { i ->
            val ring = i / 5
            val indexInRing = i % 5
            val countInRing = minOf(5, count - ring * 5)
            val fraction = if (countInRing == 1) 0.5f else indexInRing.toFloat() / (countInRing - 1)
            val angleRad = Math.toRadians((startAngleDeg + sweepAngleDeg * fraction).toDouble())
            val ringRadius = radiusPx * (1f + ring * 0.58f)
            PointF(
                centerX + (cos(angleRad) * ringRadius).toFloat(),
                centerY + (sin(angleRad) * ringRadius).toFloat(),
            )
        }
    }

    /** Computes standard 3x3 centered folder cell positions. */
    fun computeGridPositions(
        count: Int,
        columns: Int = 3,
        cellSizePx: Float,
        spacingPx: Float,
    ): List<PointF> {
        if (count <= 0) return emptyList()
        val safeCols = columns.coerceAtLeast(1)
        val totalStep = cellSizePx + spacingPx
        return List(count) { i ->
            val col = i % safeCols
            val row = i / safeCols
            PointF(col * totalStep, row * totalStep)
        }
    }
}
