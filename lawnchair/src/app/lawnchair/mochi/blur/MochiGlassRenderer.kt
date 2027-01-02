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

import android.app.Dialog
import android.content.Context
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.View
import android.view.WindowManager
import android.widget.PopupWindow
import androidx.annotation.RequiresApi
import java.util.WeakHashMap
import app.lawnchair.mochi.MochiPreferences

/**
 * Unified Glassmorphism & Native Liquid Glass renderer for Mochi Launcher.
 *
 * Applies real-time blur systematically to popups, long-press menus, dialogs, bottom sheets,
 * and floating folders (`Milk Cloud` / `Dark Mochi` at 70% opacity, `25f` radius default).
 */
object MochiGlassRenderer {

    const val MILK_CLOUD_70: Int = 0xB3FFF8F4.toInt()
    const val DARK_MOCHI_70: Int = 0xB3241F26.toInt()

    private data class RegisteredViewStyle(
        val isDark: Boolean,
        val cornerRadiusDp: Float,
        val scrollVelX: Float,
        val scrollVelY: Float,
    )

    private val registeredViews = WeakHashMap<View, RegisteredViewStyle>()

    // AGSL Liquid Glass shader for Android 13+ (API 33+)
    private const val LIQUID_GLASS_AGSL = """
        uniform shader contents;
        uniform float2 resolution;
        uniform float cornerRadius;
        uniform float2 scrollVelocity;
        uniform float4 tintColor;

        float sdRoundedBox(float2 p, float2 b, float r) {
            float2 q = abs(p) - b + r;
            return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
        }

        half4 main(float2 fragCoord) {
            float2 halfRes = resolution * 0.5;
            float2 p = fragCoord - halfRes;
            float r = clamp(cornerRadius, 4.0, min(halfRes.x, halfRes.y));
            float d = sdRoundedBox(p, halfRes, r);
            float bezel = max(r * 0.85, 10.0);
            float edgeT = clamp((d + bezel) / bezel, 0.0, 1.0);

            float eps = 1.5;
            float dx = sdRoundedBox(p + float2(eps, 0.0), halfRes, r) - sdRoundedBox(p - float2(eps, 0.0), halfRes, r);
            float dy = sdRoundedBox(p + float2(0.0, eps), halfRes, r) - sdRoundedBox(p - float2(0.0, eps), halfRes, r);
            float2 n = normalize(float2(dx, dy) + 0.0001);

            float refraction = edgeT * edgeT * 6.0;
            float ca = edgeT * 1.4;
            float2 uv = fragCoord - n * refraction;

            half4 baseG = contents.eval(uv);
            half4 baseR = contents.eval(uv - n * ca);
            half4 baseB = contents.eval(uv + n * ca);
            half3 refracted = half3(baseR.r, baseG.g, baseB.b);

            float2 lightDir = normalize(float2(-0.55, -0.78) - scrollVelocity * 0.08);
            float spec = pow(max(dot(n, lightDir), 0.0), 3.0) * 0.28 * edgeT;
            float rim = clamp(1.0 - abs(d + 1.0) * 0.5, 0.0, 1.0) * 0.16;

            half3 tinted = mix(refracted, half3(tintColor.rgb), half(tintColor.a * 0.35));
            half3 finalRgb = clamp(tinted + half(spec + rim), half3(0.0), half3(1.0));
            return half4(finalRgb, baseG.a);
        }
    """

    /** Builds a Milk Cloud (light) or Dark Mochi (dark) glassmorphism pill/rounded background. */
    fun createGlassBackground(
        context: Context,
        isDark: Boolean,
        cornerRadiusDp: Float = 30f,
    ): GradientDrawable {
        val density = context.resources.displayMetrics.density
        val prefs = MochiPreferences.getInstance(context)
        val liquidNeural = prefs.experimentalLiquidNeuralEnabled.value
        val intensity = prefs.liquidGlassIntensity.value
        val alpha = if (liquidNeural) {
            (0.12f + intensity * 0.70f).coerceIn(0.12f, 0.82f)
        } else {
            0.70f
        }
        val strokeColor = if (liquidNeural) {
            0x33000000
        } else {
            val strokeAlpha = if (prefs.liquidGlassEnabled.value) 0xCC else 0x66
            (strokeAlpha shl 24) or 0xFFFFFF
        }
        val baseColor = if (isDark) DARK_MOCHI_70 else MILK_CLOUD_70
        val colorWithAlpha = (baseColor and 0x00FFFFFF) or ((alpha * 255).toInt() shl 24)
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = cornerRadiusDp * density
            setColor(colorWithAlpha)
            setStroke((1.2f * density).toInt().coerceAtLeast(1), strokeColor)
        }
    }

    /**
     * Creates a backdrop-blurring [GlassDrawable] configured by [MochiPreferences] when supported
     * (API 29+) and universal blur is enabled, or falls back to a flat translucent [GradientDrawable].
     *
     * Unlike `View.setRenderEffect`, [GlassDrawable] blurs **behind** the view via SurfaceFlinger /
     * `RenderNode` backdrop replay, keeping child icons and text razor sharp.
     */
    @JvmStatic
    @JvmOverloads
    fun createGlassDrawable(
        context: Context,
        isDark: Boolean,
        cornerRadiusDp: Float = 30f,
        blurWindowContent: Boolean = true,
        homeBackdrop: Boolean = false,
    ): GradientDrawable {
        val prefs = MochiPreferences.getInstance(context)
        val liquidNeural = prefs.experimentalLiquidNeuralEnabled.value
        val base = createGlassBackground(context, isDark, cornerRadiusDp)
        if ((!prefs.universalBlurEnabled.value && !liquidNeural) || !app.lawnchair.blur.isGlassBlurSupported) {
            return base
        }
        val intensity = prefs.liquidGlassIntensity.value
        val config = app.lawnchair.blur.GlassBlurConfig(
            radiusDp = if (liquidNeural) {
                (8f + intensity * 24f).toInt().coerceIn(4, 48)
            } else {
                prefs.blurRadiusDp.value.toInt().coerceIn(4, 48)
            },
            maxOpacity = if (liquidNeural) 0.12f + intensity * 0.70f else 0.70f,
            liquidGlass = prefs.liquidGlassEnabled.value || liquidNeural,
            textureIntensity = 0f,
        )
        return app.lawnchair.theme.blur.GlassDrawable(config, context.resources.displayMetrics.density).apply {
            copyShapeFrom(base)
            setBlurWindowContent(blurWindowContent)
            setUseHomeBackdrop(homeBackdrop)
        }
    }

    /**
     * Applies real-time backdrop blur (or Liquid Glass) to a floating container [view] such as
     * a folder, dock, popup, or bottom sheet without blurring its child icons or text.
     */
    @JvmStatic
    @JvmOverloads
    fun applyToView(
        view: View,
        isDark: Boolean,
        cornerRadiusDp: Float = 30f,
        scrollVelX: Float = 0f,
        scrollVelY: Float = 0f,
    ) {
        synchronized(registeredViews) {
            registeredViews[view] = RegisteredViewStyle(isDark, cornerRadiusDp, scrollVelX, scrollVelY)
        }
        val drawable = createGlassDrawable(
            context = view.context,
            isDark = isDark,
            cornerRadiusDp = cornerRadiusDp,
            blurWindowContent = true,
            homeBackdrop = false,
        )
        drawable.callback = view
        view.background = drawable
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // Never apply RenderEffect directly on container views that hold text/icons.
            view.setRenderEffect(null)
        }
    }

    /** Recreates live view surfaces after the experimental switch or intensity changes. */
    @JvmStatic
    fun refreshRegisteredViews() {
        val views = synchronized(registeredViews) {
            registeredViews.entries.map { it.key to it.value }
        }
        views.forEach { (view, style) ->
            view.post {
                applyToView(
                    view = view,
                    isDark = style.isDark,
                    cornerRadiusDp = style.cornerRadiusDp,
                    scrollVelX = style.scrollVelX,
                    scrollVelY = style.scrollVelY,
                )
            }
        }
    }

    /**
     * Applies direct `RenderEffect` blur + optional AGSL Liquid Glass shader onto a dedicated
     * **leaf backdrop view** (a sibling layer behind content, containing no text or icons).
     */
    @JvmStatic
    @JvmOverloads
    fun applyEffectToBackdropLayer(
        backdropView: View,
        isDark: Boolean,
        cornerRadiusDp: Float = 30f,
        scrollVelX: Float = 0f,
        scrollVelY: Float = 0f,
    ) {
        val prefs = MochiPreferences.getInstance(backdropView.context)
        val liquidNeural = prefs.experimentalLiquidNeuralEnabled.value
        backdropView.background = createGlassBackground(backdropView.context, isDark, cornerRadiusDp)
        if (!prefs.universalBlurEnabled.value && !liquidNeural) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                backdropView.setRenderEffect(null)
            }
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val blurRadiusDp = if (liquidNeural) {
                8f + prefs.liquidGlassIntensity.value * 24f
            } else {
                prefs.blurRadiusDp.value
            }
            val radiusPx = blurRadiusDp * backdropView.resources.displayMetrics.density
            val blurEffect = RenderEffect.createBlurEffect(radiusPx, radiusPx, Shader.TileMode.CLAMP)
            if ((prefs.liquidGlassEnabled.value || liquidNeural) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val liquidEffect = createLiquidGlassEffect(backdropView, cornerRadiusDp, isDark, scrollVelX, scrollVelY)
                if (liquidEffect != null) {
                    backdropView.setRenderEffect(RenderEffect.createChainEffect(liquidEffect, blurEffect))
                    return
                }
            }
            backdropView.setRenderEffect(blurEffect)
        }
    }

    /** Applies universal behind-window blur to any Android [Dialog] (settings dialogs, modals). */
    @JvmStatic
    @JvmOverloads
    fun applyToDialog(dialog: Dialog, isDark: Boolean = false) {
        val prefs = MochiPreferences.getInstance(dialog.context)
        val liquidNeural = prefs.experimentalLiquidNeuralEnabled.value
        val window = dialog.window ?: return
        window.setBackgroundDrawable(createGlassBackground(dialog.context, isDark, 32f))
        if (!prefs.universalBlurEnabled.value && !liquidNeural) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val radiusDp = if (liquidNeural) {
                8f + prefs.liquidGlassIntensity.value * 24f
            } else {
                prefs.blurRadiusDp.value
            }
            val radiusPx = (radiusDp * dialog.context.resources.displayMetrics.density).toInt()
            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            window.attributes = window.attributes.apply {
                blurBehindRadius = radiusPx
            }
        }
    }

    /** Applies universal backdrop blur styling to any [PopupWindow] (context menus, dropdowns). */
    @JvmStatic
    @JvmOverloads
    fun applyToPopup(popup: PopupWindow, context: Context, isDark: Boolean = false) {
        popup.setBackgroundDrawable(createGlassDrawable(context, isDark, 24f, blurWindowContent = true, homeBackdrop = false))
        popup.contentView?.let { content ->
            applyToView(content, isDark, 24f)
        }
    }

    /** Returns true when system night mode is currently active for [context]. */
    @JvmStatic
    fun isDarkTheme(context: Context): Boolean =
        (context.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun createLiquidGlassEffect(
        view: View,
        cornerRadiusDp: Float,
        isDark: Boolean,
        scrollVelX: Float,
        scrollVelY: Float,
    ): RenderEffect? = try {
        val shader = RuntimeShader(LIQUID_GLASS_AGSL)
        val density = view.resources.displayMetrics.density
        val w = view.width.coerceAtLeast(1).toFloat()
        val h = view.height.coerceAtLeast(1).toFloat()
        shader.setFloatUniform("resolution", w, h)
        shader.setFloatUniform("cornerRadius", cornerRadiusDp * density)
        shader.setFloatUniform("scrollVelocity", scrollVelX, scrollVelY)
        if (isDark) {
            shader.setFloatUniform("tintColor", 0.14f, 0.12f, 0.15f, 0.70f)
        } else {
            shader.setFloatUniform("tintColor", 1.0f, 0.97f, 0.96f, 0.70f)
        }
        RenderEffect.createRuntimeShaderEffect(shader, "contents")
    } catch (_: Throwable) {
        null
    }
}
