# Mochi Launcher - Development Handoff

## Repository status

- Repository: `luissoto13256-creator/mochi-launcher`
- Development branch: `kawaii-main`
- Android application ID: `com.proyecto.mochilauncher`
- Upstream code attribution and Apache 2.0 notices are retained in `NOTICE` and About.
- Launcher-facing identity and launcher icons use Mochi branding.

## Build and test

```bash
cd native/mochi_blur_rs
cargo test
cargo ndk -t arm64-v8a -t armeabi-v7a \
  -o ../../lawnchair/jniLibs build --release

cd ../..
./gradlew assembleLawnWithQuickstepGithubDebug --no-configuration-cache
./gradlew spotlessCheck
```

Initialize the SystemUI submodule before building:

```bash
git submodule update --init --recursive
```

## Release requirements

- Release builds require `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD`.
- The keystore must remain persistent between releases; never publish a release signed with a
  debug key or replace the existing signing certificate.
- Version codes start after the published Lawnchair 16-derived code and increment by CI run.
- Tags matching `v*` build and publish the signed APK.
- QuickSwitch privileged integration is explicitly excluded from this distribution. Do not add a
  Magisk/KernelSU module, system permission allowlist, or privileged installation steps.
- Verify the release APK and update path on a device before calling it stable.

## Remaining device-only verification

- Test fallback launcher and Recents gestures without root.
- Profile Liquid Glass, power-save degradation, and lifecycle suspension.
- Verify upgrade installation and data preservation from the last published APK.
