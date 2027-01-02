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

    // AGSL MaterialGlass / Liquid Glass shader for Android 13+ (API 33+)
    private const val LIQUID_GLASS_AGSL = """
        uniform shader contents;
        uniform float2 resolution;
        uniform float cornerRadius;
        uniform float2 scrollVelocity;
        uniform float4 tintColor;
        uniform float refractionStrength;
        uniform float aberrationStrength;

        float sdRoundedBox(float2 p, float2 b, float r) {
            float2 q = abs(p) - b + r;
            return -(length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r);
        }

        float heightAt(float2 p, float2 halfRes, float r, float bevel) {
            float d = sdRoundedBox(p, halfRes, r);
            float t = clamp(d / bevel, 0.0, 1.0);
            return sqrt(1.0 - (1.0 - t) * (1.0 - t));
        }

        half4 main(float2 fragCoord) {
            float2 halfRes = resolution * 0.5;
            float2 p = fragCoord - halfRes;
            float r = clamp(cornerRadius, 4.0, min(halfRes.x, halfRes.y));
            float d = sdRoundedBox(p, halfRes, r);
            if (d < -1.0) {
                return half4(0.0);
            }
            float bevel = max(min(halfRes.x, halfRes.y) * 0.22, 10.0);
            float eps = 2.0;

            float hL = heightAt(p - float2(eps, 0.0), halfRes, r, bevel);
            float hR = heightAt(p + float2(eps, 0.0), halfRes, r, bevel);
            float hD = heightAt(p - float2(0.0, eps), halfRes, r, bevel);
            float hU = heightAt(p + float2(0.0, eps), halfRes, r, bevel);
            float3 n = normalize(float3((hL - hR) * 8.0, (hD - hU) * 8.0, 2.0 * eps));

            float3 viewDir = float3(0.0, 0.0, 1.0);
            float3 refracted = refract(viewDir, n, 1.0 / 1.5);
            float2 offset = refracted.xy * refractionStrength;
            float2 abOffset = refracted.xy * aberrationStrength;

            half rCol = contents.eval(fragCoord + offset + abOffset).r;
            half4 baseG = contents.eval(fragCoord + offset);
            half bCol = contents.eval(fragCoord + offset - abOffset).b;
            half3 refractedColor = half3(rCol, baseG.g, bCol);

            half3 tinted = mix(refractedColor, half3(tintColor.rgb), half(tintColor.a * 0.45));

            // Mirrored directional MaterialGlass rim light
            float fresnel = clamp(1.0 - dot(n, viewDir), 0.0, 1.0);
            float2 lightDir = normalize(float2(0.707, 0.707) - scrollVelocity * 0.08);
            float2 rimDir = normalize(n.xy + float2(1e-5, 0.0));
            float directional = pow(abs(dot(rimDir, lightDir)), 4.0);
            float rim = fresnel * (0.15 + 0.85 * directional) * 0.65;
            half3 finalRgb = clamp(tinted + half3(rim), half3(0.0), half3(1.0));
            float mask = smoothstep(-1.0, 1.0, d);
            return mix(half4(0.0), half4(finalRgb, baseG.a), half(mask));
        }
    """

    private data class RegisteredViewStyle(
        val isDark: Boolean,
        val cornerRadiusDp: Float,
        val scrollVelX: Float,
        val scrollVelY: Float,
    )

    private val registeredViews = java.util.WeakHashMap<View, RegisteredViewStyle>()

    /** Builds a Milk Cloud (light) or Dark Mochi (dark) glassmorphism pill/rounded background. */
    fun createGlassBackground(
        context: Context,
        isDark: Boolean,
        cornerRadiusDp: Float = 30f,
    ): GradientDrawable {
        val density = context.resources.displayMetrics.density
        val prefs = MochiPreferences.getInstance(context)
        val glassActive = prefs.materialGlassEnabled.value ||
            prefs.liquidGlassEnabled.value ||
            prefs.liquidNeuralEnabled.value
        val intensity = if (prefs.materialGlassEnabled.value) {
            prefs.materialGlassIntensity.value
        } else {
            prefs.liquidGlassIntensity.value
        }
        val strokeAlpha = if (glassActive) (0x66 + (intensity * 0x66).toInt()).coerceIn(0x66, 0xCC) else 0x4D
        val strokeColor = ((strokeAlpha shl 24) or 0xFFFFFF)
        val baseColor = if (isDark) DARK_MOCHI_70 else MILK_CLOUD_70
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = cornerRadiusDp * density
            setColor(baseColor)
            setStroke((1.15f * density).toInt().coerceAtLeast(1), strokeColor)
        }
    }

    /**
     * Creates a backdrop-blurring [GlassDrawable] configured by [MochiPreferences] when supported
     * (API 29+) and glass/blur is enabled, or falls back to a flat translucent [GradientDrawable].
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
        val materialGlass = prefs.materialGlassEnabled.value
        val liquidNeural = prefs.liquidNeuralEnabled.value
        val active = prefs.universalBlurEnabled.value || materialGlass || liquidNeural
        val base = createGlassBackground(context, isDark, cornerRadiusDp)
        if (!active || !app.lawnchair.blur.isGlassBlurSupported) {
            return base
        }
        val intensity = if (materialGlass) prefs.materialGlassIntensity.value else prefs.liquidGlassIntensity.value
        val radiusDp = when {
            materialGlass -> (6f + intensity * 18f).toInt().coerceIn(4, 48)
            liquidNeural -> (8f + intensity * 24f).toInt().coerceIn(4, 48)
            else -> prefs.blurRadiusDp.value.toInt().coerceIn(4, 48)
        }
        val maxOpacity = when {
            materialGlass -> (0.48f + intensity * 0.28f).coerceIn(0.4f, 0.85f)
            liquidNeural -> (0.12f + intensity * 0.70f).coerceIn(0.12f, 0.85f)
            else -> 0.70f
        }
        val config = app.lawnchair.blur.GlassBlurConfig(
            radiusDp = radiusDp,
            maxOpacity = maxOpacity,
            liquidGlass = prefs.liquidGlassEnabled.value || materialGlass || liquidNeural,
            textureIntensity = 0f,
        )
        return app.lawnchair.theme.blur.GlassDrawable(config, context.resources.displayMetrics.density).apply {
            copyShapeFrom(base)
            setBlurWindowContent(blurWindowContent)
            setUseHomeBackdrop(homeBackdrop)
        }
    }

    /**
     * Applies real-time backdrop blur (or MaterialGlass / Liquid Glass) to a floating container
     * [view] such as a folder, dock, popup, or bottom sheet without blurring its child icons or text.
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
            view.setRenderEffect(null)
        }
    }

    /** Recreates live view surfaces after a MaterialGlass, Liquid Neural, or blur preference changes. */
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
     * Applies direct `RenderEffect` blur + optional AGSL MaterialGlass shader onto a dedicated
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
        val materialGlass = prefs.materialGlassEnabled.value
        val liquidNeural = prefs.liquidNeuralEnabled.value
        backdropView.background = createGlassBackground(backdropView.context, isDark, cornerRadiusDp)
        if (!prefs.universalBlurEnabled.value && !materialGlass && !liquidNeural) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                backdropView.setRenderEffect(null)
            }
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intensity = if (materialGlass) prefs.materialGlassIntensity.value else prefs.liquidGlassIntensity.value
            val blurRadiusDp = when {
                materialGlass -> 2f + intensity * 10f
                liquidNeural -> 8f + intensity * 24f
                else -> prefs.blurRadiusDp.value
            }
            val radiusPx = blurRadiusDp * backdropView.resources.displayMetrics.density
            val blurEffect = RenderEffect.createBlurEffect(radiusPx, radiusPx, Shader.TileMode.CLAMP)
            val useShader = (prefs.liquidGlassEnabled.value || materialGlass || liquidNeural) &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
            if (useShader) {
                val liquidEffect = createLiquidGlassEffect(
                    view = backdropView,
                    cornerRadiusDp = cornerRadiusDp,
                    isDark = isDark,
                    scrollVelX = scrollVelX,
                    scrollVelY = scrollVelY,
                    intensity = intensity,
                )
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
        val materialGlass = prefs.materialGlassEnabled.value
        val liquidNeural = prefs.liquidNeuralEnabled.value
        val window = dialog.window ?: return
        window.setBackgroundDrawable(createGlassBackground(dialog.context, isDark, 32f))
        if (!prefs.universalBlurEnabled.value && !materialGlass && !liquidNeural) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val radiusDp = when {
                materialGlass -> 8f + prefs.materialGlassIntensity.value * 18f
                liquidNeural -> 8f + prefs.liquidGlassIntensity.value * 24f
                else -> prefs.blurRadiusDp.value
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
    fun isDarkTheme(context: Context): Boolean = (context.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
        android.content.res.Configuration.UI_MODE_NIGHT_YES

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun createLiquidGlassEffect(
        view: View,
        cornerRadiusDp: Float,
        isDark: Boolean,
        scrollVelX: Float,
        scrollVelY: Float,
        intensity: Float,
    ): RenderEffect? = try {
        val shader = RuntimeShader(LIQUID_GLASS_AGSL)
        val density = view.resources.displayMetrics.density
        val w = view.width.coerceAtLeast(1).toFloat()
        val h = view.height.coerceAtLeast(1).toFloat()
        val clamped = intensity.coerceIn(0f, 1f)
        shader.setFloatUniform("resolution", w, h)
        shader.setFloatUniform("cornerRadius", cornerRadiusDp * density)
        shader.setFloatUniform("scrollVelocity", scrollVelX, scrollVelY)
        shader.setFloatUniform("refractionStrength", 16f + clamped * 44f)
        shader.setFloatUniform("aberrationStrength", 4f + clamped * 16f)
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
