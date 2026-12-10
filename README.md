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

The GPS provider (`LocationManager.GPS_PROVIDER`) by default. On the test emulator, with the speed
fed at exactly 80 km/h, Fused location skipped about one fix in six, delivered at 1–1.5 s intervals
and reported 68–89 km/h; the GPS provider gave 80 every time, once a second. Fused location (Google
Play services) stays behind the same `LocationSource` interface for a phone without a GPS provider.
