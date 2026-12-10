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
- The About page comes from the shared AboutKit project (`../AboutKit`, its own repo), built in as the
  `:about` module. This app only fills in `about/AppAbout.kt` (name, glyph, support line, changelog,
  libraries) and describes itself to the other apps in `about-app.json` + `about-icon.png` at the
  repo root. The page takes its colours from the app's MaterialTheme. To change anything else on
  the About page (wording, contact details, layout), work in `../AboutKit` (see its CLAUDE.md);
  never copy its code into this app.

## Build
- Tests: `cd android && ./gradlew :app:testDebugUnitTest`
- Signed APK: `scripts/build-apk.sh` (add `--install` to install on the connected phone)
- versionName is in `android/app/build.gradle.kts`; versionCode is the git commit count
  (override with `SPEEDDECK_VERSION_CODE`).

## Release checklist (from the About export, section 7)
- [ ] `versionCode` and `versionName` bumped.
- [ ] New `Release` at the top of the changelog, with the credit line (who asked for or reported it) and plain-language bullets.
- [ ] Libraries list still matches the release build.
- [ ] `about-app.json` still describes this app (it's shown in all the other apps).
- [ ] APK named `<App name> <version>.apk` (the build script puts it in `releases/android/`).
