# SpeedDeck

A GPS speedometer for the car: a big dash layout, a windscreen HUD mode, an over-speed warning
and trip recording with GPX and CSV export. Android 8.0+, built for a Galaxy S25 Ultra.
No internet permission, no ads.

## Build and install

```bash
scripts/build-apk.sh --install
```

Signing needs the `TOOLIFY_ANDROID_*` values in `android/local.properties` (git-ignored).
The APK is also copied to `releases/android/`.

## Samsung: keep trips recording

If trips stop early with the screen off, open **Settings → Apps → SpeedDeck → Battery** and
choose **Unrestricted**.

## Location source

Fused location (Google Play services) by default. `location/` also holds a plain GPS-provider
source behind the same interface, used when Play services are not available.
