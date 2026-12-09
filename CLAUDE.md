# SpeedDeck — working notes

GPS speedometer for Android, sideloaded only (updated with adb). Kotlin, Compose, single activity.

## Rules
- One branch, `main`. Commit directly. No pull requests, **no GitHub Actions**; everything builds locally.
- No keys in git. Signing values live in the git-ignored `android/local.properties`; never print or log them.
- Install with adb only. No Play Store, no update server.
- No `INTERNET` and no `ACCESS_BACKGROUND_LOCATION` permission.
- `speed/`, trip statistics and the exporters stay pure Kotlin (no Android imports) so they run as JVM tests.
- GPX and CSV format numbers with `Locale.ROOT` (en-ZA writes decimal commas).
- No hard-coded UI text outside the shared About code; add strings to `values/` and `values-af/`.
- `about/` is the shared About section: edit only `AboutConfig`, the changelog, the libraries list and `AboutPalette`.

## Build
- Tests: `cd android && ./gradlew :app:testDebugUnitTest`
- Signed APK: `scripts/build-apk.sh` (add `--install` to install on the connected phone)
- versionName is in `android/app/build.gradle.kts`; versionCode is the git commit count
  (override with `SPEEDDECK_VERSION_CODE`).

## Release checklist (from the About export, section 7)
- [ ] `versionCode` and `versionName` bumped.
- [ ] New `Release` at the top of the changelog, with the credit line (who asked for or reported it) and plain-language bullets.
- [ ] Libraries list still matches the release build.
- [ ] Other-apps list matches the other apps (new app added, descriptions current).
- [ ] APK named `<App name> <version>.apk` (the build script puts it in `releases/android/`).
