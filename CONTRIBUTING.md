# Contributing to Mochi Launcher

Thank you for helping improve Mochi Launcher.

## Before opening an issue

- Check existing [issues](https://github.com/luissoto13256-creator/mochi-launcher/issues).
- For bugs, include the launcher version, Android version, device/SoC and install mode.
- Do not post private keys, account data or unredacted logs containing personal information.

## Code contributions

1. Create a branch from `kawaii-main`.
2. Keep changes focused and preserve the upstream Apache 2.0 notices.
3. Run `cargo test`, `./gradlew spotlessCheck`, and
   `./gradlew assembleLawnWithQuickstepGithubDebug --no-configuration-cache`.
4. For native changes, build and verify both `arm64-v8a` and `armeabi-v7a`.
5. Complete the pull request verification checklist.

Do not commit signing keystores, passwords, `local.properties`, or generated build outputs.
Release changes must retain the existing application ID and persistent release certificate.

For questions and design discussion, use
[GitHub Discussions](https://github.com/luissoto13256-creator/mochi-launcher/discussions).
