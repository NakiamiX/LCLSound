#!/usr/bin/env bash
set -euo pipefail

# Build signed full & carLite Release APKs using the committed Gradle Wrapper (8.9).
cd "$(dirname "$0")/.."

missing=0
for name in LCLSOUND_KEYSTORE_FILE LCLSOUND_KEYSTORE_PASSWORD LCLSOUND_KEY_ALIAS LCLSOUND_KEY_PASSWORD; do
  if [ -z "${!name:-}" ]; then
    echo "ERROR: missing signing environment variable: ${name}" >&2
    missing=1
  fi
done
if [ "$missing" -ne 0 ]; then
  exit 1
fi
if [ ! -f "$LCLSOUND_KEYSTORE_FILE" ]; then
  echo "ERROR: keystore file not found: $LCLSOUND_KEYSTORE_FILE" >&2
  exit 1
fi

chmod +x gradlew
./gradlew --no-daemon clean assembleFullRelease assembleCarLiteRelease "$@"

full_apk="app/build/outputs/apk/full/release/app-full-release.apk"
lite_apk="app/build/outputs/apk/carLite/release/app-carLite-release.apk"
for apk in "$full_apk" "$lite_apk"; do
  if [ ! -s "$apk" ]; then
    echo "ERROR: expected release APK was not produced: $apk" >&2
    exit 1
  fi
  echo "Signed release APK built: $apk"
done
