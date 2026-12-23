#!/usr/bin/env bash
set -euo pipefail

# Verify the signed Release APK against the version declared in app/build.gradle.
# Works with the Android command-line build-tools (Linux/macOS and Git Bash).

cd "$(dirname "$0")/.."

if [ "$#" -gt 0 ]; then
  apks=("$@")
else
  apks=(
    "app/build/outputs/apk/full/release/app-full-release.apk"
    "app/build/outputs/apk/carLite/release/app-carLite-release.apk"
  )
fi

sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [ -z "$sdk" ] || [ ! -d "$sdk" ]; then
  echo "ERROR: ANDROID_HOME or ANDROID_SDK_ROOT is not set to an existing Android SDK" >&2
  exit 1
fi
bt="$sdk/build-tools/35.0.0"
if [ ! -d "$bt" ]; then
  bt="$(find "$sdk/build-tools" -mindepth 1 -maxdepth 1 -type d 2>/dev/null | sort -V | tail -n1)"
fi
if [ -z "$bt" ] || [ ! -d "$bt" ]; then
  echo "ERROR: no Android build-tools installation found under $sdk/build-tools" >&2
  exit 1
fi

pick_tool() {
  local name="$1" candidate
  for candidate in "$bt/$name" "$bt/$name.exe" "$bt/$name.bat"; do
    if [ -f "$candidate" ]; then
      printf '%s\n' "$candidate"
      return 0
    fi
  done
  return 1
}

aapt="$(pick_tool aapt || true)"
apksigner="$(pick_tool apksigner || true)"
zipalign="$(pick_tool zipalign || true)"
if [ -z "$aapt" ] || [ -z "$apksigner" ] || [ -z "$zipalign" ]; then
  echo "ERROR: aapt/apksigner/zipalign are missing in $bt" >&2
  exit 1
fi

expected_app_id="$(sed -n "s/^[[:space:]]*applicationId[[:space:]]*'\([^']*\)'.*/\1/p" app/build.gradle | head -n1 | tr -d '\r')"
expected_version_name="$(sed -n "s/^[[:space:]]*versionName[[:space:]]*'\([^']*\)'.*/\1/p" app/build.gradle | head -n1 | tr -d '\r')"
expected_version_code="$(sed -n "s/^[[:space:]]*versionCode[[:space:]]*\([0-9][0-9]*\).*/\1/p" app/build.gradle | head -n1 | tr -d '\r')"
expected_cert_sha256="C9C61071EB86F8D3BF6087319088E88A3D37A389E1DC4472D6A5D02317197F0B"
if [ -z "$expected_app_id" ] || [ -z "$expected_version_name" ] || [ -z "$expected_version_code" ]; then
  echo "ERROR: failed to read applicationId/versionName/versionCode from app/build.gradle" >&2
  exit 1
fi

verify_apk() {
  local apk="$1"
  if [ ! -s "$apk" ]; then
    echo "ERROR: APK not found or empty: $apk" >&2
    return 1
  fi

  local badging sig
  badging="$("$aapt" dump badging "$apk" 2>&1 | tr -d '\r')"
  printf '%s\n' "$badging" | grep -E '^(package:|sdkVersion:|targetSdkVersion:|application-label:)' || true

  if printf '%s\n' "$badging" | grep -q '^application-debuggable'; then
    echo "ERROR: release APK is marked application-debuggable: $apk" >&2
    return 1
  fi
  if ! printf '%s\n' "$badging" | grep -Fq "package: name='${expected_app_id}' versionCode='${expected_version_code}' versionName='${expected_version_name}'"; then
    echo "ERROR: APK package/version does not match app/build.gradle (expected ${expected_app_id} / ${expected_version_code} / ${expected_version_name}): $apk" >&2
    return 1
  fi
  echo "Package/version OK: ${expected_app_id} versionCode=${expected_version_code} versionName=${expected_version_name}"

  sig="$("$apksigner" verify --verbose --print-certs "$apk" 2>&1 | tr -d '\r')"
  printf '%s\n' "$sig" | grep -E '^(Verifies|Verified using v[123]|Number of signers:|Signer #1 certificate DN:|Signer #1 certificate SHA-256 digest:)' || true
  if ! printf '%s\n' "$sig" | grep -qx 'Verifies'; then
    echo "ERROR: apksigner verification failed: $apk" >&2
    return 1
  fi
  if printf '%s\n' "$sig" | grep -q 'CN=Android Debug'; then
    echo "ERROR: APK is signed with the Android Debug certificate: $apk" >&2
    return 1
  fi
  local actual_cert_sha256
  actual_cert_sha256="$(printf '%s\n' "$sig" | sed -n 's/^Signer #1 certificate SHA-256 digest:[[:space:]]*//p' | head -n1 | tr -d '[:space:]:' | tr '[:lower:]' '[:upper:]')"
  if [ "$actual_cert_sha256" != "$expected_cert_sha256" ]; then
    echo "ERROR: APK signing certificate does not match the established LCL Sound Release certificate: $apk" >&2
    echo "Expected SHA-256: $expected_cert_sha256" >&2
    echo "Actual SHA-256:   ${actual_cert_sha256:-unavailable}" >&2
    return 1
  fi
  echo "Established LCL Sound Release certificate verified: $actual_cert_sha256"

  if ! "$zipalign" -c -P 16 4 "$apk" >/dev/null 2>&1; then
    echo "ERROR: zipalign verification failed: $apk" >&2
    return 1
  fi
  echo "zipalign OK: $apk"

  if command -v sha256sum >/dev/null 2>&1; then
    sha256sum "$apk"
  else
    shasum -a 256 "$apk"
  fi
  echo "Verification OK: $apk"
}

for apk in "${apks[@]}"; do
  verify_apk "$apk"
done
