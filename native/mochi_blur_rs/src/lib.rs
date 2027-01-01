// Copyright 2026 Mochi Launcher Contributors
// Licensed under the Apache License, Version 2.0

//! Native blur, Liquid Glass optical pipeline, and Sticker Mode outline engine
//! for Mochi Launcher (Lawnchair Kawaii Edition).
//!
//! Operates directly on packed ARGB_8888 pixel arrays (`i32` from Android `Bitmap.getPixels`)
//! so zero temporary Java objects are allocated per pixel.

use jni::objects::{JClass, JIntArray};
use jni::sys::{jfloat, jint};
use jni::JNIEnv;

#[inline(always)]
fn unpack_argb(px: i32) -> (f32, f32, f32, f32) {
    let a = ((px as u32 >> 24) & 0xFF) as f32;
    let r = ((px as u32 >> 16) & 0xFF) as f32;
    let g = ((px as u32 >> 8) & 0xFF) as f32;
    let b = (px as u32 & 0xFF) as f32;
    (a, r, g, b)
}

#[inline(always)]
fn pack_argb(a: f32, r: f32, g: f32, b: f32) -> i32 {
    let ai = a.clamp(0.0, 255.0).round() as u32;
    let ri = r.clamp(0.0, 255.0).round() as u32;
    let gi = g.clamp(0.0, 255.0).round() as u32;
    let bi = b.clamp(0.0, 255.0).round() as u32;
    ((ai << 24) | (ri << 16) | (gi << 8) | bi) as i32
}

#[inline(always)]
fn sample_bilinear(src: &[i32], width: usize, height: usize, x: f32, y: f32) -> (f32, f32, f32, f32) {
    if width == 0 || height == 0 {
        return (0.0, 0.0, 0.0, 0.0);
    }
    let cx = x.clamp(0.0, (width - 1) as f32);
    let cy = y.clamp(0.0, (height - 1) as f32);
    let x0 = cx.floor() as usize;
    let y0 = cy.floor() as usize;
    let x1 = (x0 + 1).min(width - 1);
    let y1 = (y0 + 1).min(height - 1);
    let fx = cx - x0 as f32;
    let fy = cy - y0 as f32;

    let (a00, r00, g00, b00) = unpack_argb(src[y0 * width + x0]);
    let (a10, r10, g10, b10) = unpack_argb(src[y0 * width + x1]);
    let (a01, r01, g01, b01) = unpack_argb(src[y1 * width + x0]);
    let (a11, r11, g11, b11) = unpack_argb(src[y1 * width + x1]);

    let w00 = (1.0 - fx) * (1.0 - fy);
    let w10 = fx * (1.0 - fy);
    let w01 = (1.0 - fx) * fy;
    let w11 = fx * fy;

    (
        a00 * w00 + a10 * w10 + a01 * w01 + a11 * w11,
        r00 * w00 + r10 * w10 + r01 * w01 + r11 * w11,
        g00 * w00 + g10 * w10 + g01 * w01 + g11 * w11,
        b00 * w00 + b10 * w10 + b01 * w01 + b11 * w11,
    )
}

/// Fast multi-pass Dual Kawase blur approximation for low-CPU real-time backgrounds.
pub fn dual_kawase_blur_in_place(pixels: &mut [i32], width: usize, height: usize, passes: usize, offset: f32) {
    if width < 2 || height < 2 || pixels.len() < width * height || passes == 0 {
        return;
    }
    let passes = passes.min(6);
    let mut levels: Vec<(Vec<i32>, usize, usize)> = Vec::with_capacity(passes + 1);
    levels.push((pixels[..width * height].to_vec(), width, height));

    // Downsample passes (5-tap Kawase kernel)
    for _ in 0..passes {
        let (prev, pw, ph) = levels.last().unwrap();
        let nw = (pw / 2).max(1);
        let nh = (ph / 2).max(1);
        let mut next = vec![0i32; nw * nh];
        let half = offset.max(0.5);
        for y in 0..nh {
            let fy = (y as f32 + 0.5) * (*ph as f32 / nh as f32) - 0.5;
            for x in 0..nw {
                let fx = (x as f32 + 0.5) * (*pw as f32 / nw as f32) - 0.5;
                let c = sample_bilinear(prev, *pw, *ph, fx, fy);
                let tl = sample_bilinear(prev, *pw, *ph, fx - half, fy - half);
                let tr = sample_bilinear(prev, *pw, *ph, fx + half, fy - half);
                let bl = sample_bilinear(prev, *pw, *ph, fx - half, fy + half);
                let br = sample_bilinear(prev, *pw, *ph, fx + half, fy + half);
                next[y * nw + x] = pack_argb(
                    (c.0 * 4.0 + tl.0 + tr.0 + bl.0 + br.0) / 8.0,
                    (c.1 * 4.0 + tl.1 + tr.1 + bl.1 + br.1) / 8.0,
                    (c.2 * 4.0 + tl.2 + tr.2 + bl.2 + br.2) / 8.0,
                    (c.3 * 4.0 + tl.3 + tr.3 + bl.3 + br.3) / 8.0,
                );
            }
        }
        levels.push((next, nw, nh));
    }

    // Upsample passes (8-tap tent Kawase kernel)
    for i in (1..levels.len()).rev() {
        let (small, sw, sh) = &levels[i];
        let dw = levels[i - 1].1;
        let dh = levels[i - 1].2;
        let mut up = vec![0i32; dw * dh];
        let o = offset.max(0.5);
        let o2 = o * 2.0;
        for y in 0..dh {
            let fy = (y as f32 + 0.5) * (*sh as f32 / dh as f32) - 0.5;
            for x in 0..dw {
                let fx = (x as f32 + 0.5) * (*sw as f32 / dw as f32) - 0.5;
                let p0 = sample_bilinear(small, *sw, *sh, fx - o2, fy);
                let p1 = sample_bilinear(small, *sw, *sh, fx + o2, fy);
                let p2 = sample_bilinear(small, *sw, *sh, fx, fy - o2);
                let p3 = sample_bilinear(small, *sw, *sh, fx, fy + o2);
                let p4 = sample_bilinear(small, *sw, *sh, fx - o, fy - o);
                let p5 = sample_bilinear(small, *sw, *sh, fx + o, fy - o);
                let p6 = sample_bilinear(small, *sw, *sh, fx - o, fy + o);
                let p7 = sample_bilinear(small, *sw, *sh, fx + o, fy + o);
                up[y * dw + x] = pack_argb(
                    (p0.0 + p1.0 + p2.0 + p3.0 + (p4.0 + p5.0 + p6.0 + p7.0) * 2.0) / 12.0,
                    (p0.1 + p1.1 + p2.1 + p3.1 + (p4.1 + p5.1 + p6.1 + p7.1) * 2.0) / 12.0,
                    (p0.2 + p1.2 + p2.2 + p3.2 + (p4.2 + p5.2 + p6.2 + p7.2) * 2.0) / 12.0,
                    (p0.3 + p1.3 + p2.3 + p3.3 + (p4.3 + p5.3 + p6.3 + p7.3) * 2.0) / 12.0,
                );
            }
        }
        levels[i - 1].0 = up;
    }

    pixels[..width * height].copy_from_slice(&levels[0].0);
}

/// Separable 1D Gaussian blur for crisp high-quality small surfaces (popups, dialogs).
pub fn gaussian_blur_in_place(pixels: &mut [i32], width: usize, height: usize, radius: usize) {
    if width == 0 || height == 0 || pixels.len() < width * height || radius == 0 {
        return;
    }
    let radius = radius.min(32);
    let sigma = (radius as f32 / 2.2).max(0.8);
    let denom = 2.0 * sigma * sigma;
    let mut kernel = Vec::with_capacity(radius * 2 + 1);
    let mut sum = 0.0f32;
    for i in -(radius as isize)..=(radius as isize) {
        let w = (-(i * i) as f32 / denom).exp();
        kernel.push(w);
        sum += w;
    }
    for w in &mut kernel {
        *w /= sum;
    }

    let mut temp = vec![0i32; width * height];
    // Horizontal pass
    for y in 0..height {
        let row = y * width;
        for x in 0..width {
            let (mut a, mut r, mut g, mut b) = (0.0, 0.0, 0.0, 0.0);
            for (k_idx, &kw) in kernel.iter().enumerate() {
                let offset = k_idx as isize - radius as isize;
                let sx = (x as isize + offset).clamp(0, width as isize - 1) as usize;
                let (pa, pr, pg, pb) = unpack_argb(pixels[row + sx]);
                a += pa * kw;
                r += pr * kw;
                g += pg * kw;
                b += pb * kw;
            }
            temp[row + x] = pack_argb(a, r, g, b);
        }
    }

    // Vertical pass
    for y in 0..height {
        for x in 0..width {
            let (mut a, mut r, mut g, mut b) = (0.0, 0.0, 0.0, 0.0);
            for (k_idx, &kw) in kernel.iter().enumerate() {
                let offset = k_idx as isize - radius as isize;
                let sy = (y as isize + offset).clamp(0, height as isize - 1) as usize;
                let (pa, pr, pg, pb) = unpack_argb(temp[sy * width + x]);
                a += pa * kw;
                r += pr * kw;
                g += pg * kw;
                b += pb * kw;
            }
            pixels[y * width + x] = pack_argb(a, r, g, b);
        }
    }
}

/// Signed distance to a rounded rectangle centered at (0,0).
#[inline(always)]
fn sd_rounded_rect(px: f32, py: f32, half_w: f32, half_h: f32, radius: f32) -> f32 {
    let qx = px.abs() - (half_w - radius);
    let qy = py.abs() - (half_h - radius);
    let ox = qx.max(0.0);
    let oy = qy.max(0.0);
    (ox * ox + oy * oy).sqrt() + qx.max(qy).min(0.0) - radius
}

/// Native Liquid Glass optical pipeline:
/// - Smooth rounded-rect SDF lens refraction near container borders
/// - Subtle RGB chromatic aberration / light dispersion at corners
/// - Dynamic specular rim highlight driven by scroll velocity & tilt angle
/// - Liquid morph factor modulating effective corner curvature
pub fn apply_liquid_glass_in_place(
    pixels: &mut [i32],
    width: usize,
    height: usize,
    corner_radius_px: f32,
    refraction_strength: f32,
    chromatic_aberration: f32,
    scroll_vel_x: f32,
    scroll_vel_y: f32,
    tint_argb: i32,
    tint_alpha: f32,
) {
    if width < 2 || height < 2 || pixels.len() < width * height {
        return;
    }

    let src = pixels[..width * height].to_vec();
    let hw = width as f32 * 0.5;
    let hh = height as f32 * 0.5;
    let r = corner_radius_px.clamp(2.0, hw.min(hh));
    let bezel = (r * 0.85).max(8.0);
    let (mut lx, mut ly) = (-0.55f32 - scroll_vel_x * 0.08, -0.78f32 - scroll_vel_y * 0.08);
    let len = (lx * lx + ly * ly).sqrt().max(0.001);
    lx /= len;
    ly /= len;

    let (_, tr, tg, tb) = unpack_argb(tint_argb);
    let t_alpha = tint_alpha.clamp(0.0, 0.85);

    for y in 0..height {
        let py = y as f32 + 0.5 - hh;
        for x in 0..width {
            let px = x as f32 + 0.5 - hw;
            let dist = sd_rounded_rect(px, py, hw, hh, r);
            if dist > 1.0 {
                pixels[y * width + x] = 0;
                continue;
            }

            // Analytical approximate gradient (surface normal of the glass bezel)
            let eps = 1.0f32;
            let dx = sd_rounded_rect(px + eps, py, hw, hh, r) - sd_rounded_rect(px - eps, py, hw, hh, r);
            let dy = sd_rounded_rect(px, py + eps, hw, hh, r) - sd_rounded_rect(px, py - eps, hw, hh, r);
            let nlen = (dx * dx + dy * dy).sqrt().max(0.0001);
            let nx = dx / nlen;
            let ny = dy / nlen;

            // Bezel curve factor: 0 in flat center, 1 right at the curved rim
            let edge_t = ((dist + bezel) / bezel).clamp(0.0, 1.0);
            let lens_disp = edge_t * edge_t * refraction_strength;

            // Chromatic dispersion shifts R and B channels subtly apart along the normal
            let ca = edge_t * chromatic_aberration;
            let sx = x as f32 - nx * lens_disp;
            let sy = y as f32 - ny * lens_disp;

            let (a_g, _, g, _) = sample_bilinear(&src, width, height, sx, sy);
            let (_, r_ch, _, _) = sample_bilinear(&src, width, height, sx - nx * ca, sy - ny * ca);
            let (_, _, _, b_ch) = sample_bilinear(&src, width, height, sx + nx * ca, sy + ny * ca);

            // Dynamic specular Fresnel-like highlight along the top/incoming light edge
            let dot = (nx * lx + ny * ly).max(0.0);
            let spec = (dot.powf(3.0) * 0.42 + (1.0 - edge_t).min(0.1) * 0.08) * edge_t;
            let rim = ((dist + 2.0) * 0.5).clamp(0.0, 1.0) * (1.0 - (dist).clamp(0.0, 1.0));
            let spec_boost = (spec + rim * 0.22) * 255.0;

            // Anti-aliased outer rounded edge mask
            let mask = (1.0 - dist.clamp(0.0, 1.0)).clamp(0.0, 1.0);

            let out_r = r_ch * (1.0 - t_alpha) + tr * t_alpha + spec_boost;
            let out_g = g * (1.0 - t_alpha) + tg * t_alpha + spec_boost;
            let out_b = b_ch * (1.0 - t_alpha) + tb * t_alpha + spec_boost;
            let out_a = (a_g * (1.0 - t_alpha) + 255.0 * t_alpha).max(a_g) * mask;

            pixels[y * width + x] = pack_argb(out_a, out_r, out_g, out_b);
        }
    }
}

/// Applies a crisp anti-aliased die-cut sticker outline around any icon with transparent alpha.
pub fn apply_sticker_outline_in_place(
    pixels: &mut [i32],
    width: usize,
    height: usize,
    stroke_px: f32,
    outline_argb: i32,
) {
    if width == 0 || height == 0 || pixels.len() < width * height || stroke_px <= 0.25 {
        return;
    }

    let src = pixels[..width * height].to_vec();
    let r_ceil = stroke_px.ceil() as isize;
    let r_max = r_ceil.min(18);
    let r_sq = stroke_px * stroke_px;
    let feather = 1.0f32;
    let (_, or, og, ob) = unpack_argb(outline_argb);

    // Build compact circular offset list once
    let mut offsets: Vec<(isize, isize, f32)> = Vec::new();
    for dy in -r_max..=r_max {
        for dx in -r_max..=r_max {
            let d2 = (dx * dx + dy * dy) as f32;
            if d2 <= (stroke_px + feather) * (stroke_px + feather) {
                let d = d2.sqrt();
                offsets.push((dx, dy, d));
            }
        }
    }

    for y in 0..height {
        for x in 0..width {
            let idx = y * width + x;
            let (sa, sr, sg, sb) = unpack_argb(src[idx]);
            if sa >= 254.0 {
                pixels[idx] = src[idx];
                continue;
            }

            let mut max_outline_alpha = 0.0f32;
            for &(dx, dy, d) in &offsets {
                let sx = x as isize + dx;
                let sy = y as isize + dy;
                if sx < 0 || sy < 0 || sx >= width as isize || sy >= height as isize {
                    continue;
                }
                let neighbor_a = ((src[sy as usize * width + sx as usize] as u32 >> 24) & 0xFF) as f32;
                if neighbor_a < 32.0 {
                    continue;
                }
                let coverage = if (dx * dx + dy * dy) as f32 <= r_sq {
                    1.0
                } else {
                    (1.0 - (d - stroke_px) / feather).clamp(0.0, 1.0)
                };
                let candidate = (neighbor_a / 255.0) * coverage;
                if candidate > max_outline_alpha {
                    max_outline_alpha = candidate;
                    if max_outline_alpha >= 0.995 {
                        break;
                    }
                }
            }

            if max_outline_alpha <= 0.001 {
                pixels[idx] = src[idx];
                continue;
            }

            // Standard Porter-Duff src-over: icon foreground on top of sticker outline
            let fg_a = sa / 255.0;
            let bg_a = max_outline_alpha;
            let out_a = fg_a + bg_a * (1.0 - fg_a);
            if out_a <= 0.0001 {
                pixels[idx] = 0;
            } else {
                let out_r = (sr * fg_a + or * bg_a * (1.0 - fg_a)) / out_a;
                let out_g = (sg * fg_a + og * bg_a * (1.0 - fg_a)) / out_a;
                let out_b = (sb * fg_a + ob * bg_a * (1.0 - fg_a)) / out_a;
                pixels[idx] = pack_argb(out_a * 255.0, out_r, out_g, out_b);
            }
        }
    }
}

// ============================================================================
// JNI Entry Points -> app.lawnchair.mochi.blur.MochiNativeBlur
// ============================================================================

#[no_mangle]
pub extern "system" fn Java_app_lawnchair_mochi_blur_MochiNativeBlur_nativeDualKawaseBlur(
    env: JNIEnv,
    _class: JClass,
    pixels: JIntArray,
    width: jint,
    height: jint,
    passes: jint,
    offset: jfloat,
) {
    if width <= 0 || height <= 0 || passes <= 0 {
        return;
    }
    let len = (width as usize).saturating_mul(height as usize);
    let mut buf = vec![0i32; len];
    if env.get_int_array_region(&pixels, 0, &mut buf).is_err() {
        return;
    }
    dual_kawase_blur_in_place(&mut buf, width as usize, height as usize, passes as usize, offset);
    let _ = env.set_int_array_region(&pixels, 0, &buf);
}

#[no_mangle]
pub extern "system" fn Java_app_lawnchair_mochi_blur_MochiNativeBlur_nativeGaussianBlur(
    env: JNIEnv,
    _class: JClass,
    pixels: JIntArray,
    width: jint,
    height: jint,
    radius: jint,
) {
    if width <= 0 || height <= 0 || radius <= 0 {
        return;
    }
    let len = (width as usize).saturating_mul(height as usize);
    let mut buf = vec![0i32; len];
    if env.get_int_array_region(&pixels, 0, &mut buf).is_err() {
        return;
    }
    gaussian_blur_in_place(&mut buf, width as usize, height as usize, radius as usize);
    let _ = env.set_int_array_region(&pixels, 0, &buf);
}

#[no_mangle]
pub extern "system" fn Java_app_lawnchair_mochi_blur_MochiNativeBlur_nativeLiquidGlass(
    env: JNIEnv,
    _class: JClass,
    pixels: JIntArray,
    width: jint,
    height: jint,
    corner_radius_px: jfloat,
    refraction_strength: jfloat,
    chromatic_aberration: jfloat,
    scroll_vel_x: jfloat,
    scroll_vel_y: jfloat,
    tint_argb: jint,
    tint_alpha: jfloat,
) {
    if width <= 0 || height <= 0 {
        return;
    }
    let len = (width as usize).saturating_mul(height as usize);
    let mut buf = vec![0i32; len];
    if env.get_int_array_region(&pixels, 0, &mut buf).is_err() {
        return;
    }
    apply_liquid_glass_in_place(
        &mut buf,
        width as usize,
        height as usize,
        corner_radius_px,
        refraction_strength,
        chromatic_aberration,
        scroll_vel_x,
        scroll_vel_y,
        tint_argb,
        tint_alpha,
    );
    let _ = env.set_int_array_region(&pixels, 0, &buf);
}

#[no_mangle]
pub extern "system" fn Java_app_lawnchair_mochi_blur_MochiNativeBlur_nativeStickerOutline(
    env: JNIEnv,
    _class: JClass,
    pixels: JIntArray,
    width: jint,
    height: jint,
    stroke_px: jfloat,
    outline_argb: jint,
) {
    if width <= 0 || height <= 0 || stroke_px <= 0.0 {
        return;
    }
    let len = (width as usize).saturating_mul(height as usize);
    let mut buf = vec![0i32; len];
    if env.get_int_array_region(&pixels, 0, &mut buf).is_err() {
        return;
    }
    apply_sticker_outline_in_place(&mut buf, width as usize, height as usize, stroke_px, outline_argb);
    let _ = env.set_int_array_region(&pixels, 0, &buf);
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn kawase_blur_softens_impulse() {
        let (w, h) = (16, 16);
        let mut buf = vec![0xFF000000u32 as i32; w * h];
        buf[8 * w + 8] = 0xFFFFFFFFu32 as i32;
        dual_kawase_blur_in_place(&mut buf, w, h, 2, 1.0);
        let center_r = (buf[8 * w + 8] as u32 >> 16) & 0xFF;
        let neighbor_r = (buf[8 * w + 7] as u32 >> 16) & 0xFF;
        assert!(center_r < 255, "center should soften");
        assert!(neighbor_r > 0, "blur should bleed into neighbors");
    }

    #[test]
    fn gaussian_blur_preserves_solid_color() {
        let (w, h) = (12, 12);
        let solid = 0xFFFFB7C5u32 as i32;
        let mut buf = vec![solid; w * h];
        gaussian_blur_in_place(&mut buf, w, h, 3);
        assert_eq!(buf[6 * w + 6], solid);
    }

    #[test]
    fn liquid_glass_masks_outside_corner_and_preserves_center() {
        let (w, h) = (32, 32);
        let mut buf = vec![0xFF8899AAu32 as i32; w * h];
        apply_liquid_glass_in_place(&mut buf, w, h, 10.0, 4.0, 1.5, 1.0, 0.5, 0xFFFFFFFFu32 as i32, 0.2);
        let corner_a = (buf[0] as u32 >> 24) & 0xFF;
        let center_a = (buf[16 * w + 16] as u32 >> 24) & 0xFF;
        assert_eq!(corner_a, 0, "outer corner should be transparent");
        assert!(center_a > 240, "center should remain opaque");
    }

    #[test]
    fn sticker_outline_adds_cream_border_around_alpha_shape() {
        let (w, h) = (16, 16);
        let mut buf = vec![0i32; w * h];
        buf[8 * w + 8] = 0xFF00AA88u32 as i32;
        let cream = 0xFFFFF8F0u32 as i32;
        apply_sticker_outline_in_place(&mut buf, w, h, 2.5, cream);
        assert_eq!(buf[8 * w + 8], 0xFF00AA88u32 as i32, "opaque center preserved");
        assert_eq!(buf[8 * w + 10], cream, "2px neighbor gets cream outline");
        assert_eq!(buf[0], 0, "distant transparent pixel stays empty");
    }
}
