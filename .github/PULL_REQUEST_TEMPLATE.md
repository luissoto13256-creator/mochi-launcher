### Description

Summarize the change and link the related issue.

Fixes #(issue)

### Mochi verification

- [ ] `cargo test`
- [ ] `./gradlew spotlessCheck`
- [ ] `./gradlew assembleLawnWithQuickstepGithubDebug --no-configuration-cache`
- [ ] Native libraries compiled for `arm64-v8a`
- [ ] Native libraries compiled for `armeabi-v7a`
- [ ] Tested on an Android device or emulator
- [ ] APK identity and `applicationId` remain `com.proyecto.mochilauncher`
- [ ] Apache NOTICE and upstream attribution remain intact

### Testing

Describe commands run and observed behavior.

### Change type

- [ ] Bug fix
- [ ] New feature
- [ ] Breaking change
- [ ] Refactor
- [ ] Performance
- [ ] Style
- [ ] Documentation
- [ ] Tooling
