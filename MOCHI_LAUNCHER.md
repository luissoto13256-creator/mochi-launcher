# Mochi Launcher (Lawnchair Kawaii Edition)

Fork de **Lawnchair** (`16-dev`, Apache License 2.0) y AOSP Launcher3 con identidad propia (`com.proyecto.mochilauncher`), conservando **Material You (Monet)** nativo y llevando el sistema visual a **Material 3 Expressive**.

## Características Implementadas

- **Identidad y Licenciamiento:**
  - `applicationId`: `com.proyecto.mochilauncher` (canales `github`, `nightly`, `play` con sufijo `.debug` para cohabitación con Lawnchair).
  - Archivo [`NOTICE`](NOTICE) con atribuciones Apache 2.0 a Lawnchair y AOSP Launcher3.
  - Icono adaptativo vectorial Mochi (`ic_launcher_home` / `ic_launcher_home_round`) y cadenas EN/ES (`mochi_strings.xml`).
- **Material 3 Expressive + Tipografía Variable:**
  - `ExpressiveThemeOverrides.kt`: conserva Monet dinámico por defecto e incluye presets opcionales *Sakura Cream*, *Matcha Latte*, *Blueberry Milk* y *Lavender Mist*, radios expresivos (`24dp` tarjetas, `30dp`–`34dp` contenedores, píldora completa) y `Morph` pill→clover.
  - `MochiTypography.kt`: aplica el eje variable `ROND` (0–100, por defecto `80`) sobre `googlesansflex_variable.ttf`.
- **Motor Nativo Rust NDK/JNI (`native/mochi_blur_rs/`):**
  - Dual Kawase Blur y Separable Gaussian Blur ultraoptimizados sobre `ARGB_8888`.
  - Pipeline óptico **Liquid Glass** (SDF de lente redondeada, refracción en bordes, aberración cromática sutil RGB y especularidad reactiva a velocidad de scroll).
  - Generador de contorno troquelado anti-aliased para **Sticker Mode**.
  - Compilado para `arm64-v8a` y `armeabi-v7a` en `lawnchair/jniLibs/`.
- **Componentes Kawaii y Microinteracciones:**
  - `MochiCompanionWidget.kt`: mascota vectorial reactiva a eventos (`ACTION_BATTERY_CHANGED`, carga, noche 22:00–06:00 con gorro y `Zzz`) sin loops en `onDraw()`.
  - `MochiStickerProcessor.kt`: contorno `2dp` blanco/crema con caché `LruCache` (16 MiB).
  - `MochiGlassRenderer.kt`: blur universal (`RenderEffect` Android 12+ / AGSL Liquid Glass Android 13+ / fallback Rust) aplicado a hojas inferiores (`ComposeBottomSheet`), popups, diálogos y dock.
  - `FloatingDockView.kt` y `MochiFolderArcHelper.kt` (rejilla 3×3 y arco/abanico).
  - `MochiSpringPhysics.kt` (`DAMPING_RATIO_MEDIUM_BOUNCY`, `STIFFNESS_LOW`) y `MochiParticlesView.kt`.
  - `MochiSoundManager.kt`: micro-sonidos sintetizados *pop* y *chime* (`default = false`).
- **Mochi Studio (Compose UI):**
  - Accesible desde *Ajustes → Mochi Studio* y deep-link `mochi://settings/mochi-studio`.
- **CI/CD (`.github/workflows/build-release.yml`):**
  - Compila y testea `mochi_blur_rs` con `cargo-ndk`, firma el APK usando secretos `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`, y publica en GitHub Releases con tags `v*`.

## Compilación Local

```bash
# 1. Tests y binarios nativos Rust (arm64-v8a + armeabi-v7a)
cd native/mochi_blur_rs
cargo test
cargo ndk -t arm64-v8a -t armeabi-v7a -o ../../lawnchair/jniLibs build --release
cd ../..

# 2. Compilar APK de depuración
./gradlew assembleLawnWithQuickstepGithubDebug
```
