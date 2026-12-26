# Build Instructions — PROJECT J.A.R.V.I.S.

## 1. Mobile-Only Automated Build (Recommended — GitHub Actions)
1. Push repository changes to GitHub (`main` branch).
2. GitHub Actions automatically runs `.github/workflows/android-ci.yml`:
   - Sets up JDK 17 (`temurin`) and Android SDK (`platforms;android-36`, `build-tools;35.0.0`).
   - Runs `./gradlew :core:domain:test :ai:orchestrator:test testDebugUnitTest --stacktrace`.
   - Builds `./gradlew assembleDebug --stacktrace`.
   - Uploads `app/build/outputs/apk/debug/app-debug.apk` as the downloadable `jarvis-debug-apk` artifact.
3. On your Infinix GT 30 browser, open the GitHub repository -> **Actions** tab -> latest green workflow run -> download `jarvis-debug-apk`.

## 2. Local / Remote Linux CLI Build
Prerequisites:
- JDK 17 or JDK 21
- Android SDK with `platforms;android-36` and `build-tools;35.0.0`
- Gradle 8.13 (via `./gradlew` wrapper)

Commands:
```bash
./gradlew :core:domain:test :ai:orchestrator:test testDebugUnitTest
./gradlew assembleDebug
```
Output APK:
`app/build/outputs/apk/debug/app-debug.apk`

## 3. Release Signing (Phase 8 / Optional)
Configure signing secrets via environment variables or GitHub Actions Encrypted Secrets (never commit `.jks` or passwords):
- `JARVIS_KEYSTORE_BASE64`
- `JARVIS_KEYSTORE_PASSWORD`
- `JARVIS_KEY_ALIAS`
- `JARVIS_KEY_PASSWORD`
