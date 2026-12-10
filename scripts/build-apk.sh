#!/usr/bin/env bash
# Build the signed SpeedDeck release APK, copy it to releases/android/ and
# (optionally) install it with `adb install -r --user current`.
#
#   scripts/build-apk.sh            build and copy to releases/android/
#   scripts/build-apk.sh --install  …and install on the connected phone
#
# Signing uses the Toolify keystore: put these in the git-ignored
# android/local.properties (or the environment):
#   TOOLIFY_ANDROID_KEYSTORE_FILE=/Users/<you>/Documents/AndroidKeys/toolify-release.jks
#   TOOLIFY_ANDROID_KEYSTORE_PASSWORD=…
#   TOOLIFY_ANDROID_KEY_ALIAS=…
#   TOOLIFY_ANDROID_KEY_PASSWORD=…
# The keystore never goes in this repo.
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT/android"

# Gradle needs a full JDK 17–21 (with jlink).
if [[ -z "${JAVA_HOME:-}" || ! -x "${JAVA_HOME}/bin/jlink" ]]; then
  for c in "$(/usr/libexec/java_home -v 21 2>/dev/null || true)" \
    /opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home; do
    if [[ -x "$c/bin/jlink" ]]; then export JAVA_HOME="$c"; break; fi
  done
fi
[[ -x "${JAVA_HOME:-/nonexistent}/bin/jlink" ]] || { echo "Need a JDK 17/21 with jlink" >&2; exit 1; }

SDK="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
if [[ ! -f local.properties ]] || ! grep -q '^sdk.dir=' local.properties; then
  echo "sdk.dir=$SDK" >> local.properties
fi
if ! grep -q '^TOOLIFY_ANDROID_KEYSTORE_FILE=' local.properties && [[ -z "${TOOLIFY_ANDROID_KEYSTORE_FILE:-}" ]]; then
  echo "Signing not configured: add TOOLIFY_ANDROID_KEYSTORE_FILE/PASSWORD/KEY_ALIAS/KEY_PASSWORD to android/local.properties" >&2
  exit 1
fi

# Version code = commit count; version name comes from build.gradle.kts.
export SPEEDDECK_VERSION_CODE="${SPEEDDECK_VERSION_CODE:-$(git -C "$ROOT" rev-list --count HEAD)}"
VERSION="$(sed -n 's/^ *versionName = "\(.*\)"/\1/p' app/build.gradle.kts | head -1)"

./gradlew --no-daemon assembleRelease

APK="$ROOT/android/app/build/outputs/apk/release/app-release.apk"
APKSIGNER="$SDK/build-tools/$(ls "$SDK/build-tools" | sort -V | tail -1)/apksigner"
# Fails the build if the APK is unsigned; prints the certificate it was signed with.
CERTS="$("$APKSIGNER" verify --print-certs "$APK")"
printf '%s\n' "$CERTS" | grep -E 'certificate (DN|SHA-256)'

OUT="$ROOT/releases/android/SpeedDeck $VERSION.apk"
mkdir -p "$ROOT/releases/android"
cp "$APK" "$OUT"
echo "Built $OUT (versionName $VERSION, versionCode $SPEEDDECK_VERSION_CODE)"

if [[ "${1:-}" == "--install" ]]; then
  ADB=("$SDK/platform-tools/adb")
  command -v adb >/dev/null && ADB=(adb)
  # -d: the phone on USB, never an emulator that happens to be running.
  phone() { "$@" -d get-state >/dev/null 2>&1; }
  # While DroidDeck runs it holds the USB interface with its own adb server on port 5038.
  DROIDDECK_ADB="$HOME/Documents/Coding Projects/DroidDeck/vendor/platform-tools/adb"
  if ! phone "${ADB[@]}" && [[ -x "$DROIDDECK_ADB" ]] && nc -z 127.0.0.1 5038 2>/dev/null; then
    ADB=("$DROIDDECK_ADB" -P 5038)
  fi
  phone "${ADB[@]}" || { echo "No phone on USB (adb -d finds none)." >&2; exit 1; }
  # `--user current` keeps Samsung's Dual Messenger profile from getting a copy.
  "${ADB[@]}" -d install -r --user current "$APK"
fi
