# SpeedDeck

A big, clear GPS speedometer for the car, with trip recording.

## Description
SpeedDeck shows your speed from the phone's GPS in a large dash layout, or mirrored as a windscreen HUD. It warns you when you go over a limit you set, and records trips with the screen off so you can export them as GPX or CSV. It is a free app for drivers. English and Afrikaans, no internet permission and no ads.

## Download
- [SpeedDeck-1.0.1.apk](https://github.com/hardbouw/speeddeck/releases/download/v1.0.1/SpeedDeck-1.0.1.apk) (2 MB), from the [latest release](https://github.com/hardbouw/speeddeck/releases/latest). Sideload it (see Deployment notes).

## Features
- **Speedometer:** speed in km/h, mph or knots, with GPS accuracy and state (waiting, stale, no fix, permission or location off). Shows 0 below a threshold you choose. Drag up or down on the speed to set the screen brightness.
- **Layouts:** a dash layout for landscape and a HUD mode with a mirrored display (vertical or horizontal flip) for the windscreen; double-tap to leave HUD. Option to start in HUD mode.
- **Over-speed warning:** red digits and a beep over your music when above your speed limit.
- **Trips:** start and stop a trip, recorded by a foreground service so it keeps going with the screen off. Each trip lists date, duration, distance and top speed, and has a detail view with start and end, moving time, average moving speed, point count, status (recording, complete or interrupted) and a speed-over-time chart.
- **Export:** save or share a trip as a GPX route or a CSV file; delete trips.
- **Location source:** the GPS provider by default, with Google Play services fused location as a fallback for phones with no GPS provider.
- **Settings:** units, zero threshold, over-speed warning and limit, start in HUD, HUD flip, language (system, English or Afrikaans).
- **Permissions:** precise location, foreground service (location), wake lock and notifications (a running trip shows a notification with a Stop button). No `INTERNET` and no background location permission.

On Samsung phones, if trips stop early with the screen off, open Settings, Apps, SpeedDeck, Battery and choose Unrestricted.

## Screenshots
<img src="docs/readme-images/01-speed.png" alt="Speed screen while recording a trip" width="270"> <img src="docs/readme-images/02-trip.png" alt="Trip details with GPX and CSV export" width="270">

Captured on the Android emulator with a simulated drive.

## Project structure
```
speeddeck/
├── android/                 # Gradle project, one module (app)
│   └── app/
│       ├── build.gradle.kts # versions, signing, dependencies
│       ├── schemas/         # Room schema exports
│       └── src/
│           ├── main/java/za/co/hbit/speeddeck/
│           │   ├── speed/     # pure Kotlin: smoothing, units, over-speed, tracker
│           │   ├── location/  # GPS and fused location sources
│           │   ├── service/   # trip foreground service, speed engine, beeper
│           │   ├── trips/     # Room database, repository, statistics, chart data
│           │   ├── export/    # GPX and CSV writers (pure Kotlin)
│           │   ├── settings/  # DataStore
│           │   ├── about/     # About section shared with my other apps
│           │   └── ui/        # Compose screens and popups
│           └── test/          # JVM unit tests, including a fake drive replay
├── releases/android/        # committed, signed release APKs
├── scripts/
│   ├── build-apk.sh         # builds the signed APK, optionally installs it
│   └── make-icon.swift      # draws the 96 px icon for the About section
└── CLAUDE.md                # working notes
```

## Tech stack
- Kotlin 2.4.21, Android Gradle Plugin 9.5.1, Gradle 9.9.0
- Jetpack Compose (BOM 2026.09.00), Material 3, single activity
- Google Play services location 21.4.0 (fallback source)
- Room 2.8.5 (KSP), DataStore Preferences 1.3.0
- minSdk 26 (Android 8), targetSdk and compileSdk 37

## Build & run locally
Prerequisites: the Android SDK (API 37), a full JDK 17 to 21 (with `jlink`), and a phone with USB debugging for installing. The first build downloads Gradle and the libraries.

The release key is never in the repo. It is read from `android/local.properties` (git-ignored) or from environment variables of the same names: `TOOLIFY_ANDROID_KEYSTORE_FILE`, `TOOLIFY_ANDROID_KEYSTORE_PASSWORD`, `TOOLIFY_ANDROID_KEY_ALIAS` and `TOOLIFY_ANDROID_KEY_PASSWORD`. A release build fails with a clear message if they are missing.

Build the signed release APK (also copies it to `releases/android/SpeedDeck <version>.apk`):

```bash
scripts/build-apk.sh
```

Build and install on the phone connected over USB (`adb -d install -r --user current`):

```bash
scripts/build-apk.sh --install
```

The script wraps `cd android && ./gradlew --no-daemon assembleRelease`, which writes `android/app/build/outputs/apk/release/app-release.apk`.

Run the JVM unit tests:

```bash
cd android && ./gradlew :app:testDebugUnitTest
```

`versionCode` is the git commit count (override with `SPEEDDECK_VERSION_CODE`); `versionName` is set in `android/app/build.gradle.kts`.

## Deployment notes
Sideloaded only: there is no Play Store listing and no update server. Allow installing from unknown sources on the phone and open the APK from `releases/android/`, or install it with `adb install -r --user current "releases/android/SpeedDeck <version>.apk"`.

## About
SpeedDeck is a free app by Hardus Bouwer. If SpeedDeck kept you on the right side of the limit, a small gift keeps these apps free.

- **Support my work:** a small gift keeps these apps free. Pay any amount with PayShap (ShapID `0723755590@fnb`), or e-mail for bank details.
- **Get in touch:** [apps@hbit.co.za](mailto:apps@hbit.co.za) · [hbit.co.za](https://hbit.co.za). Questions, ideas or a bug? No sign-up, it goes straight to me.
- **Built with Claude:** designed and directed by Hardus Bouwer; the code was written with Claude Code by Anthropic.
- **More apps:** Free: [Disk Scout](https://github.com/hardbouw/diskscout), [DroidDeck](https://github.com/hardbouw/droiddeck), [Photo Measure](https://github.com/hardbouw/photo-measure), [ImagePrinter](https://github.com/hardbouw/ImagePrinter), [PhotoMark](https://github.com/hardbouw/photomark), [ReaderDeck](https://github.com/hardbouw/readerdeck), [Sonoff Dashboard](https://github.com/hardbouw/sonoff-dashboard), [ScanDeck](https://github.com/hardbouw/scandeck), [CodeDeck](https://github.com/hardbouw/codedeck), [SpeedDeck](https://github.com/hardbouw/speeddeck), [Keyboard Cleaner](https://github.com/hardbouw/keyboard-cleaner), WatchDesk, YoutubeDeck. For businesses: ServiceDeck, Toolify, MailDeck.
- **Need a custom app?** [E-mail me](mailto:apps@hbit.co.za?subject=I%20need%20a%20custom%20app).
- **Changelog:** latest version 1.0.1 (December 2026).
  - The About page links to my other free apps and their source code on GitHub.
  - A big GPS speedometer in km/h, mph or knots, with accuracy and satellites.
  - A dash layout for landscape and a mirrored HUD mode for the windscreen.
  - An over-speed warning: red digits and a beep over your music.
  - Trips record with the screen off and can be saved or shared as a GPX route or a CSV file.

## Licence
[MIT](LICENSE). The open-source libraries it uses keep their own licences, listed in the app's About section.

## Author
Hardus Bouwer ([hardbouw](https://github.com/hardbouw)).
