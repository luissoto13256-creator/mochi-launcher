# Mochi Launcher

<div align="center">

**Un launcher Android de alto rendimiento con QuickSwitch nativo y Liquid Glass.**

[![Build & Release](https://img.shields.io/github/actions/workflow/status/luissoto13256-creator/mochi-launcher/build-release.yml?style=flat-square&logo=github)](https://github.com/luissoto13256-creator/mochi-launcher/actions)
[![Latest Release](https://img.shields.io/github/v/release/luissoto13256-creator/mochi-launcher?style=flat-square&color=blue)](https://github.com/luissoto13256-creator/mochi-launcher/releases)
[![License](https://img.shields.io/badge/License-Apache_2.0-blue.svg?style=flat-square)](LICENSE.txt)
[![Rust Core](https://img.shields.io/badge/Rust-Liquid_Glass_Core-orange.svg?style=flat-square&logo=rust)](native/mochi_blur_rs/)

</div>

## Vision general

Mochi Launcher parte de Lawnchair 16 y Launcher3 AOSP y conserva su base Apache 2.0,
Material You y Quickstep. La rama `kawaii-main` agrega:

- Identidad propia con `com.proyecto.mochilauncher`.
- Material 3 Expressive, tonos Monet y presets Mochi.
- Liquid Glass con Dual Kawase, refraccion SDF y degradacion energetica.
- Sticker mode, mascota Mochi, spring physics, particulas y audio opcional.
- Modo APK convencional sin root y modo QuickSwitch privilegiado con root.
- Actualizaciones desde GitHub Releases y firma persistente en CI.

## Instalacion

### APK sin root

Descarga el APK debug o release desde
[GitHub Releases](https://github.com/luissoto13256-creator/mochi-launcher/releases).
Instala el APK normal y utiliza el fallback Launcher3/Quickstep disponible en el dispositivo.

### QuickSwitch privilegiado

QuickSwitch depende de soporte del framework y de permisos privilegiados. La integracion root
esta en validacion; por ahora no se publica un ZIP flasheable de Magisk/KernelSU. No instales el
APK como aplicacion de sistema manualmente ni otorgues permisos privilegiados sin una imagen
compatible y pruebas especificas para el dispositivo.

## Compilacion

Requisitos:

- JDK 21
- Android SDK Platform 37.2 y Build Tools 37.0.0
- Android NDK 28.2.13676358
- Rust con objetivos `aarch64-linux-android` y `armv7-linux-androideabi`
- `cargo-ndk`

```bash
cd native/mochi_blur_rs
cargo test
cargo ndk -t arm64-v8a -t armeabi-v7a \
  -o ../../lawnchair/jniLibs build --release

cd ../..
./gradlew assembleLawnWithQuickstepGithubDebug --no-configuration-cache
```

## Arquitectura

- `native/mochi_blur_rs/`: pipeline Rust/JNI Dual Kawase y Liquid Glass.
- `lawnchair/src/app/lawnchair/mochi/`: preferencias y componentes Mochi.
- `lawnchair/src/app/lawnchair/theme/`: tema Expressive y presets.
- `quickstep/` y `src/com/android/launcher3/`: integracion Launcher3/Quickstep.
- `.github/workflows/build-release.yml`: build, firma y GitHub Release.

## Licencia y atribucion

Mochi Launcher es un fork derivado de [Lawnchair](https://github.com/LawnchairLauncher/lawnchair)
y AOSP Launcher3. El codigo conserva la licencia Apache 2.0. Consulta `NOTICE` y
`LICENSE.txt` para el texto y las atribuciones completas.

## Desarrollo

- Abre un issue con el modelo, API de Android, arquitectura y modo de instalacion.
- Ejecuta `cargo test`, `./gradlew spotlessCheck` y el build Github debug.
- Conserva el mismo `applicationId` y certificado release entre actualizaciones.
