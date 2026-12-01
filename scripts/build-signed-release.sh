#!/usr/bin/env bash
set -euo pipefail

KEYSTORE_FILE="/mnt/c/Users/CTD-103/android-keystores/qambulance/android-keystoresqambulanceqambulance-release-key.jks"
KEYSTORE_ALIAS="qambulance-android-keystore"

if [[ ! -f "$KEYSTORE_FILE" ]]; then
    printf 'Release keystore not found: %s\n' "$KEYSTORE_FILE" >&2
    exit 1
fi

read -r -s -p "Keystore password: " KEYSTORE_PASSWORD
printf '\n'
read -r -s -p "Key password: " KEYSTORE_CREDENTIAL_PASSWORD
printf '\n'
export KEYSTORE_FILE KEYSTORE_ALIAS KEYSTORE_PASSWORD KEYSTORE_CREDENTIAL_PASSWORD
trap 'unset KEYSTORE_PASSWORD KEYSTORE_CREDENTIAL_PASSWORD' EXIT

if command -v cmd.exe >/dev/null 2>&1; then
    export WSLENV="${WSLENV:+$WSLENV:}KEYSTORE_FILE/p:KEYSTORE_ALIAS/u:KEYSTORE_PASSWORD/u:KEYSTORE_CREDENTIAL_PASSWORD/u"
    cmd.exe /c gradlew.bat --no-daemon :app:assembleRelease :app:bundleRelease
else
    ./gradlew --no-daemon :app:assembleRelease :app:bundleRelease
fi

printf '\nSigned APK: app/build/outputs/apk/release/app-release.apk\n'
printf 'Signed AAB: app/build/outputs/bundle/release/app-release.aab\n'
