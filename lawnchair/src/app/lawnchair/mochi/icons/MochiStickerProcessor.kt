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

package app.lawnchair.mochi.icons

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import app.lawnchair.mochi.MochiPreferences
import app.lawnchair.mochi.blur.MochiNativeBlur
import app.lawnchair.theme.ExpressiveThemeOverrides

/**
 * Memory-efficient Sticker Mode icon processor backed by [LruCache].
 * Only caches visible grid icons to stay well within launcher RAM budgets.
 * Adds a crisp `2dp` white or warm cream die-cut outline around any icon with transparent alpha.
 */
object MochiStickerProcessor {

    private const val MAX_CACHE_BYTES = 16 * 1024 * 1024 // 16 MiB cap

    private val cache = object : LruCache<String, Bitmap>(MAX_CACHE_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun clearCache() {
        cache.evictAll()
    }

    /**
     * Returns a sticker-outlined version of [drawable] when Sticker Mode is enabled,
     * otherwise returns [drawable] unchanged.
     */
    fun processIfEnabled(context: Context, key: String, drawable: Drawable, sizePx: Int): Drawable {
        val prefs = MochiPreferences.getInstance(context)
        if (!prefs.stickerModeEnabled.value) return drawable
        val cream = prefs.stickerCreamBorder.value
        val outlineColor = if (cream) {
            ExpressiveThemeOverrides.STICKER_CREAM_ARGB
        } else {
            ExpressiveThemeOverrides.STICKER_WHITE_ARGB
        }
        val cacheKey = "$key|${sizePx}|$outlineColor"
        cache.get(cacheKey)?.let { cached ->
            return BitmapDrawable(context.resources, cached)
        }
        val rendered = renderStickerBitmap(context, drawable, sizePx, outlineColor)
        cache.put(cacheKey, rendered)
        return BitmapDrawable(context.resources, rendered)
    }

    fun renderStickerBitmap(
        context: Context,
        drawable: Drawable,
        sizePx: Int,
        outlineArgb: Int = ExpressiveThemeOverrides.STICKER_CREAM_ARGB,
    ): Bitmap {
        val density = context.resources.displayMetrics.density
        val strokePx = (2f * density).coerceIn(2f, 10f)
        val safeSize = sizePx.coerceIn(32, 256)
        val pad = strokePx.toInt() + 2
        val base = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(base)
        val oldBounds = android.graphics.Rect(drawable.bounds)
        drawable.setBounds(pad, pad, safeSize - pad, safeSize - pad)
        drawable.draw(canvas)
        drawable.bounds = oldBounds
        return MochiNativeBlur.applyStickerOutline(base, strokePx, outlineArgb)
    }
}
