# Mochi Launcher — Guía de Handoff para el Siguiente Agente

Documento operativo con el estado exacto del repositorio, las tareas pendientes de las Fases 1, 2 y 3, los archivos clave que debe editar el siguiente agente y el checklist de verificación/publicación.

> [!IMPORTANT]
> Antes de empezar, inspecciona `git status` y verifica el estado de la compilación Gradle en `/home/antigravity/mochi-launcher`. No rehagas el módulo nativo Rust ni el rebrand base: ya están escritos y probados.

## 1. Contexto y Estado Actual

- **Proyecto:** Mochi Launcher (Lawnchair Kawaii Edition), fork de `LawnchairLauncher/lawnchair` (rama `16-dev`, licencia Apache 2.0).
- **Ruta local del repo:** `/home/antigravity/mochi-launcher` (rama `kawaii-main`, remoto `upstream` apuntando a Lawnchair).
- **Submódulo:** `platform_frameworks_libs_systemui` inicializado (`--depth 1`).
- **GitHub del usuario:** `luissoto13256-creator` (aún **no** existe el repo remoto `mochi-launcher`).
- **Entorno instalado en la VM:** JDK 21, Rust 1.100.0 (`aarch64-linux-android`, `armv7-linux-androideabi`), `cargo-ndk v4.1.2`, Android SDK `platforms;android-37.2`, `build-tools;37.0.0`, NDK `28.2.13676358`.
- **Diferencias clave frente a la especificación original:**
  - Lawnchair `16-dev` usa `build.gradle` (Groovy) en la raíz, **no** `lawnchair/build.gradle.kts`.
  - Tiene 3 dimensiones de flavors: `lawnWithQuickstepGithub`, `lawnWithQuickstepNightly`, `lawnWithQuickstepPlay`.
  - Ya incluía `googlesansflex_variable.ttf` con eje variable `ROND` (0–100) y `ExtendedFontVariation.round()`.
  - No existe `lawnchair/src/app/lawnchair/widgets/`; se usa `smartspace/` y `mochi/widget/`.
  - En esta VM `repo.maven.apache.org` devuelve HTTP 429; se configuró un mirror temporal en `~/.gradle/init.d/maven-mirror.gradle` (Google Maven Central Mirror) sin modificar el `settings.gradle` del repositorio.

## 2. Lo que YA Está Implementado

| Área | Archivos creados / modificados | Estado |
| --- | --- | --- |
| Identidad y licencias | `build.gradle`, `NOTICE`, `lawnchair/AndroidManifest.xml`, `lawnchair/res/values/mochi_strings.xml`, `lawnchair/res/values-es/mochi_strings.xml`, `MOCHI_LAUNCHER.md` | Completo (`com.proyecto.mochilauncher`) |
| Iconos adaptativos | `lawnchair/res/drawable/ic_mochi_background.xml`, `ic_mochi_foreground.xml`, `ic_mochi_monochrome.xml`, `lawnchair/res/mipmap-anydpi-v26/ic_launcher_home*.xml` | Completo |
| Motor nativo Rust | `native/mochi_blur_rs/Cargo.toml`, `native/mochi_blur_rs/src/lib.rs`, `lawnchair/jniLibs/arm64-v8a/libmochi_blur_rs.so` (344 KB), `lawnchair/jniLibs/armeabi-v7a/libmochi_blur_rs.so` (249 KB) | 4/4 `cargo test` OK, `.so` compilados |
| Preferencias y tema | `lawnchair/src/app/lawnchair/mochi/MochiPreferences.kt`, `lawnchair/src/app/lawnchair/theme/ExpressiveThemeOverrides.kt`, `lawnchair/src/app/lawnchair/ui/theme/Shape.kt`, `Theme.kt`, `MochiTypography.kt` | Completo (Monet + 4 presets + eje `ROND`) |
| Blur y Liquid Glass | `lawnchair/src/app/lawnchair/mochi/blur/MochiNativeBlur.kt`, `MochiGlassRenderer.kt`, hook en `lawnchair/src/app/lawnchair/views/ComposeBottomSheet.kt` | Módulos listos; falta conectar en popups/dock/drawer |
| Widget, stickers y vistas | `lawnchair/src/app/lawnchair/mochi/widget/MochiCompanionWidget.kt`, `lawnchair/res/layout/mochi_companion_widget.xml`, `lawnchair/res/xml/mochi_companion_widget_info.xml`, `mochi/icons/MochiStickerProcessor.kt`, `views/FloatingDockView.kt`, `views/MochiFolderArcHelper.kt` | Módulos listos; falta cablear en vistas de Lawnchair |
| Física, partículas y audio | `mochi/physics/MochiSpringPhysics.kt`, `MochiParticlesView.kt`, `mochi/audio/MochiSoundManager.kt` (*pop/chime*, `default = false`) | Módulos listos; falta disparar desde eventos reales |
| UI Compose y CI/CD | `MochiStudioPreferences.kt`, `PreferenceRoutes.kt`, `PreferenceNavigation.kt`, `PreferencesDashboard.kt`, `.github/workflows/build-release.yml` | Completo (deep-link `mochi://settings/mochi-studio`) |
| Tests JVM | `lawnchair/tests/app/lawnchair/mochi/MochiLauncherCoreTest.kt` | Creado; verificar inclusión en `sourceSets.test` |

## 3. Instrucciones Paso a Paso para el Siguiente Agente

### Paso 1 — Cerrar Fase 1 (Compilación verificada ✅)

1. ✅ `./gradlew assembleLawnWithQuickstepGithubDebug --no-configuration-cache` completado con **`BUILD SUCCESSFUL` in 8m** (643 tareas, 0 errores).
2. ✅ APK generado y verificado (51 MB): `build/outputs/apk/lawnWithQuickstepGithub/debug/Lawnchair.16.Dev.(a64f523).github.debug.apk`.
   - `package: name='com.proyecto.mochilauncher.debug'`
   - `application-label:'Mochi Launcher (Debug)'`
   - `lib/arm64-v8a/libmochi_blur_rs.so` (351,968 bytes) y `lib/armeabi-v7a/libmochi_blur_rs.so` (254,320 bytes) empaquetados dentro del APK.
3. Pendiente menor de Fase 1: renombrar el prefijo del nombre de archivo APK de `Lawnchair` a `MochiLauncher` en `build.gradle` (`androidComponents.onVariants`) y registrar `lawnchair/tests` en el `sourceSet` de pruebas unitarias para correr `MochiLauncherCoreTest.kt`.

### Paso 2 — Completar Fase 2 (Integración Profunda en Launcher3 / Lawnchair)

Conectar los módulos ya creados dentro de los archivos reales del launcher con cambios quirúrgicos (manteniendo cabeceras Apache 2.0 y comentarios explicando la modificación de Mochi Launcher):

| Funcionalidad | Archivo destino | Qué debe hacer el agente |
| --- | --- | --- |
| **Sticker Mode** | `lawnchair/src/app/lawnchair/icons/LawnchairIconProvider.kt` | Pasar el `Drawable` final por `MochiStickerProcessor.processIfEnabled(context, key, drawable, sizePx)` cuando `MochiPreferences.stickerModeEnabled` sea `true`. Limpiar caché (`MochiStickerProcessor.clearCache()`) al cambiar icono/tema/borde. |
| **Mascota Mochi en At a Glance** | `lawnchair/src/app/lawnchair/smartspace/SmartspaceViewContainer.kt` | Insertar `MochiCompanionView` de forma opcional junto al encabezado cuando `MochiPreferences.companionEnabled` esté activo. Asegurar que no haya loops en `onDraw()`. |
| **Dock flotante en píldora** | `src/com/android/launcher3/Hotseat.java` | Aplicar `MochiGlassRenderer.applyToView(...)` y radios adaptativos de `FloatingDockView.computeAdaptiveCornerRadiusDp(context)` (`34dp` / `36dp` / `40dp`) respetando `sw600dp` y `sw720dp`. |
| **Carpetas Glass + Arco/Abanico** | `src/com/android/launcher3/folder/FolderIcon.java` y `Folder.java` | Aplicar `MochiGlassRenderer.applyToView(...)` al fondo de carpeta abierta/cerrada y ofrecer distribución con `MochiFolderArcHelper.computeArcPositions(...)` cuando `folderArcLayoutEnabled` esté activo. |
| **Blur universal en menús** | `src/com/android/launcher3/popup/PopupContainerWithArrow.java` | Invocar `MochiGlassRenderer.applyToView(...)` sobre el contenedor del menú contextual long-press, y `applyToDialog(...)` en diálogos modales del launcher. |
| **Ajustes Compose M3 Expressive** | `lawnchair/src/app/lawnchair/ui/preferences/destinations/` | Opcionalmente unificar tarjetas de las pantallas principales con `MochiExpressiveCard` / radios `24dp` y verificar que *Acerca de* preserve licencias Apache 2.0 de Lawnchair y Launcher3. |
| **Tipografía global en Views XML** | `lawnchair/src/app/lawnchair/font/GoogleSansFlexVariableFont.kt` | Permitir que el eje `ROND` de `GoogleSansFlexVariableFont.axesFor()` lea `MochiPreferences.fontRoundness` (por defecto `80f`) para coherencia visual entre Views y Compose. |

### Paso 3 — Completar Fase 3 (Física Spring, Partículas, Audio y Distribución)

1. **Spring Physics:** Invocar `MochiSpringPhysics.animateFolderOpen(...)` en la apertura de `Folder.java`, `animatePopScale(...)` en `PopupContainerWithArrow.java` y `animateOverscrollBounce(...)` al final del scroll en el cajón de aplicaciones (`AllAppsContainerView`).
2. **Partículas Celebratorias:** Añadir una instancia de `MochiParticlesView` sobre el `DragLayer` o dispararla desde `FolderIcon.java` / `Workspace.java` únicamente cuando se fusionan dos iconos para crear una carpeta nueva.
3. **Micro-sonidos (`default = false`):** Disparar `MochiSoundManager.playPop(context)` al pulsar/abrir accesos o carpetas y `playChime(context)` al crear una carpeta nueva.
4. **Control de calidad y rendimiento:** Verificar que no exista ningún `invalidate()` en bucle dentro de `onDraw()` en las vistas nuevas. Confirmar contraste WCAG AA en modo claro y oscuro para los 4 presets (*Sakura Cream*, *Matcha Latte*, *Blueberry Milk*, *Lavender Mist*) y para Monet dinámico.
5. **Publicación en GitHub y CI/CD:**
   - Hacer commit limpio en la rama `kawaii-main` (comprobar antes que `.gitignore` excluye `local.properties`, `keystore.properties`, `*.jks` y `native/mochi_blur_rs/target/`).
   - Crear o hacer fork de `mochi-launcher` bajo `luissoto13256-creator` en GitHub (`gh repo create` o `gh repo fork`) y hacer push de `kawaii-main`.
   - Indicar al usuario que configure los secretos `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` y `KEY_PASSWORD` en Settings → Secrets and variables → Actions.
   - Crear un tag `v0.1.0-alpha` para disparar `.github/workflows/build-release.yml` y verificar que la build en GitHub Actions genera el APK firmado y el Release.

### Paso 4 — Pruebas Finales en Dispositivo Real (Checklist QA)

- [ ] Contraste WCAG AA validado con fondos claros, oscuros y vibrantes bajo Material You + presets.
- [ ] Transición Light / Dark Mode sin parpadeos ni caídas de frames.
- [ ] Escalado coherente en plegables y tablets (`sw600dp` y `sw720dp`).
- [ ] Prueba de batería en reposo durante 8 horas: consumo ≤ 1.5%.
- [ ] Perfilado a 60 / 120 fps sostenidos con blur universal y modo **Liquid Glass** activo.
- [ ] Créditos Apache 2.0 (Lawnchair, AOSP Launcher3, `NOTICE`) visibles y correctos en *Acerca de*.
- [ ] Cohabitación comprobada instalando Mochi Launcher junto a Lawnchair oficial sin conflictos de `applicationId` ni base de datos.

## 4. Comandos Útiles de Referencia

```bash
# Tests unitarios de Rust + compilación de librerías .so Android
cd /home/antigravity/mochi-launcher/native/mochi_blur_rs
cargo test
ANDROID_NDK_HOME=/opt/android-sdk/ndk/28.2.13676358 \
  cargo ndk -t arm64-v8a -t armeabi-v7a -o ../../lawnchair/jniLibs build --release

# Compilación del APK de depuración
cd /home/antigravity/mochi-launcher
./gradlew assembleLawnWithQuickstepGithubDebug --no-configuration-cache

# Verificar inclusión de librerías nativas en el APK
unzip -l build/outputs/apk/lawnWithQuickstepGithub/debug/*.apk | grep mochi_blur_rs

# Inspeccionar cambios pendientes antes de commitear
git status --short
```

## 5. Nota sobre Entorno Cloud / Maven Central

En este entorno Linux remoto, `repo.maven.apache.org` devuelve ocasionalmente **HTTP 429**. Si el build falla al resolver plugins o dependencias desde Maven Central, usa `~/.gradle/init.d/maven-mirror.gradle` apuntando a `https://maven-central.storage-download.googleapis.com/maven2/` (sin alterar el `settings.gradle` del repositorio). En GitHub Actions no es necesario este init script.
