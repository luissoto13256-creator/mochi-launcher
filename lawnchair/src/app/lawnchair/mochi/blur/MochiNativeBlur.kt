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

package app.lawnchair.mochi.blur

import android.graphics.Bitmap
import android.graphics.Color
import android.util.Log
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * JNI bridge to `native/mochi_blur_rs` (`libmochi_blur_rs.so`).
 * Automatically falls back to pure-Kotlin implementations if the native library
 * is unavailable on the current ABI or unit-test JVM.
 */
object MochiNativeBlur {

    private const val TAG = "MochiNativeBlur"

    val isNativeLoaded: Boolean = try {
        System.loadLibrary("mochi_blur_rs")
        true
    } catch (t: UnsatisfiedLinkError) {
        Log.w(TAG, "libmochi_blur_rs unavailable, using Kotlin fallback: ${t.message}")
        false
    }

    @JvmStatic
    private external fun nativeDualKawaseBlur(pixels: IntArray, width: Int, height: Int, passes: Int, offset: Float)

    @JvmStatic
    private external fun nativeGaussianBlur(pixels: IntArray, width: Int, height: Int, radius: Int)

    @JvmStatic
    private external fun nativeLiquidGlass(
        pixels: IntArray,
        width: Int,
        height: Int,
        cornerRadiusPx: Float,
        refractionStrength: Float,
        chromaticAberration: Float,
        scrollVelX: Float,
        scrollVelY: Float,
        tintArgb: Int,
        tintAlpha: Float,
    )

    @JvmStatic
    private external fun nativeStickerOutline(pixels: IntArray, width: Int, height: Int, strokePx: Float, outlineArgb: Int)

    fun applyDualKawaseBlur(bitmap: Bitmap, passes: Int = 3, offset: Float = 1.25f): Bitmap {
        val target = bitmap.toMutableArgb()
        val w = target.width
        val h = target.height
        val pixels = IntArray(w * h)
        target.getPixels(pixels, 0, w, 0, 0, w, h)
        if (isNativeLoaded) {
            nativeDualKawaseBlur(pixels, w, h, passes.coerceIn(1, 6), offset)
        } else {
            kotlinBoxBlur(pixels, w, h, (passes * 2).coerceIn(1, 12))
        }
        target.setPixels(pixels, 0, w, 0, 0, w, h)
        return target
    }

    fun applyGaussianBlur(bitmap: Bitmap, radius: Int = 12): Bitmap {
        val target = bitmap.toMutableArgb()
        val w = target.width
        val h = target.height
        val pixels = IntArray(w * h)
        target.getPixels(pixels, 0, w, 0, 0, w, h)
        if (isNativeLoaded) {
            nativeGaussianBlur(pixels, w, h, radius.coerceIn(1, 32))
        } else {
            kotlinBoxBlur(pixels, w, h, radius.coerceIn(1, 12))
        }
        target.setPixels(pixels, 0, w, 0, 0, w, h)
        return target
    }

    fun applyLiquidGlass(
        bitmap: Bitmap,
        cornerRadiusPx: Float,
        refractionStrength: Float = 6f,
        chromaticAberration: Float = 1.6f,
        scrollVelX: Float = 0f,
        scrollVelY: Float = 0f,
        tintArgb: Int = 0xFFFFF8F4.toInt(),
        tintAlpha: Float = 0.28f,
    ): Bitmap {
        val target = bitmap.toMutableArgb()
        val w = target.width
        val h = target.height
        val pixels = IntArray(w * h)
        target.getPixels(pixels, 0, w, 0, 0, w, h)
        if (isNativeLoaded) {
            nativeDualKawaseBlur(pixels, w, h, 2, 1.25f)
            nativeLiquidGlass(
                pixels,
                w,
                h,
                cornerRadiusPx,
                refractionStrength,
                chromaticAberration,
                scrollVelX,
                scrollVelY,
                tintArgb,
                tintAlpha,
            )
        } else {
            kotlinBoxBlur(pixels, w, h, 4)
            kotlinTintOverlay(pixels, tintArgb, tintAlpha)
        }
        target.setPixels(pixels, 0, w, 0, 0, w, h)
        return target
    }

    fun applyStickerOutline(bitmap: Bitmap, strokePx: Float, outlineArgb: Int): Bitmap {
        val target = bitmap.toMutableArgb()
        val w = target.width
        val h = target.height
        val pixels = IntArray(w * h)
        target.getPixels(pixels, 0, w, 0, 0, w, h)
        if (isNativeLoaded) {
            nativeStickerOutline(pixels, w, h, strokePx, outlineArgb)
        } else {
            kotlinStickerOutline(pixels, w, h, strokePx, outlineArgb)
        }
        target.setPixels(pixels, 0, w, 0, 0, w, h)
        return target
    }

    private fun Bitmap.toMutableArgb(): Bitmap = if (isMutable && config == Bitmap.Config.ARGB_8888) {
        this
    } else {
        copy(Bitmap.Config.ARGB_8888, true)
    }

    private fun kotlinBoxBlur(pixels: IntArray, width: Int, height: Int, radius: Int) {
        val temp = IntArray(pixels.size)
        val r = radius.coerceAtLeast(1)
        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                var a = 0
                var red = 0
                var g = 0
                var b = 0
                var count = 0
                for (dx in -r..r) {
                    val sx = (x + dx).coerceIn(0, width - 1)
                    val px = pixels[row + sx]
                    a += Color.alpha(px)
                    red += Color.red(px)
                    g += Color.green(px)
                    b += Color.blue(px)
                    count++
                }
                temp[row + x] = Color.argb(a / count, red / count, g / count, b / count)
            }
        }
        for (y in 0 until height) {
            for (x in 0 until width) {
                var a = 0
                var red = 0
                var g = 0
                var b = 0
                var count = 0
                for (dy in -r..r) {
                    val sy = (y + dy).coerceIn(0, height - 1)
                    val px = temp[sy * width + x]
                    a += Color.alpha(px)
                    red += Color.red(px)
                    g += Color.green(px)
                    b += Color.blue(px)
                    count++
                }
                pixels[y * width + x] = Color.argb(a / count, red / count, g / count, b / count)
            }
        }
    }

    private fun kotlinTintOverlay(pixels: IntArray, tintArgb: Int, tintAlpha: Float) {
        val ta = tintAlpha.coerceIn(0f, 1f)
        val inv = 1f - ta
        val tr = Color.red(tintArgb)
        val tg = Color.green(tintArgb)
        val tb = Color.blue(tintArgb)
        for (i in pixels.indices) {
            val px = pixels[i]
            val r = (Color.red(px) * inv + tr * ta).toInt().coerceIn(0, 255)
            val g = (Color.green(px) * inv + tg * ta).toInt().coerceIn(0, 255)
            val b = (Color.blue(px) * inv + tb * ta).toInt().coerceIn(0, 255)
            pixels[i] = Color.argb(Color.alpha(px), r, g, b)
        }
    }

    private fun kotlinStickerOutline(pixels: IntArray, width: Int, height: Int, strokePx: Float, outlineArgb: Int) {
        val src = pixels.copyOf()
        val r = strokePx.toInt().coerceIn(1, 14)
        val rSq = strokePx * strokePx
        val or = Color.red(outlineArgb)
        val og = Color.green(outlineArgb)
        val ob = Color.blue(outlineArgb)
        for (y in 0 until height) {
            for (x in 0 until width) {
                val idx = y * width + x
                val px = src[idx]
                if (Color.alpha(px) >= 254) continue
                var found = false
                for (dy in -r..r) {
                    if (found) break
                    val sy = y + dy
                    if (sy < 0 || sy >= height) continue
                    for (dx in -r..r) {
                        if (dx * dx + dy * dy > rSq) continue
                        val sx = x + dx
                        if (sx < 0 || sx >= width) continue
                        if (Color.alpha(src[sy * width + sx]) > 32) {
                            found = true
                            break
                        }
                    }
                }
                if (found) {
                    val fa = Color.alpha(px) / 255f
                    val outR = (Color.red(px) * fa + or * (1f - fa)).toInt().coerceIn(0, 255)
                    val outG = (Color.green(px) * fa + og * (1f - fa)).toInt().coerceIn(0, 255)
                    val outB = (Color.blue(px) * fa + ob * (1f - fa)).toInt().coerceIn(0, 255)
                    pixels[idx] = Color.argb(255, outR, outG, outB)
                }
            }
        }
    }

    /** Utility exposed for Liquid Glass SDF corner distance checks in tests/views. */
    fun signedRoundedRectDistance(px: Float, py: Float, halfW: Float, halfH: Float, radius: Float): Float {
        val qx = abs(px) - (halfW - radius)
        val qy = abs(py) - (halfH - radius)
        val ox = max(qx, 0f)
        val oy = max(qy, 0f)
        return sqrt(ox * ox + oy * oy) + min(max(qx, qy), 0f) - radius
    }
}
