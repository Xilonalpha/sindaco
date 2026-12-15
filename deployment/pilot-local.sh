#!/usr/bin/env bash
# Build and collect the pilot APK on a machine with Android SDK and Java 21.
set -euo pipefail
cd "$(dirname "$0")/.."
: "${ANDROID_HOME:=${ANDROID_SDK_ROOT:-}}"
if [[ -z "$ANDROID_HOME" ]]; then echo 'Android SDK non configurato' >&2; exit 1; fi
export ANDROID_HOME
if [[ ! -f debug.keystore ]]; then echo 'Copiare il keystore autorizzato in debug.keystore prima della compilazione.' >&2; exit 1; fi
bash gradlew assembleDebug
apk=app/build/outputs/apk/debug/app-debug.apk
signer="$ANDROID_HOME/build-tools/36.0.0/apksigner"
"$signer" verify --print-certs "$apk"
mkdir -p pilot-output
cp "$apk" pilot-output/XILON-CIVITAS-pilot.apk
(cd pilot-output && sha256sum XILON-CIVITAS-pilot.apk > SHA256SUMS.txt)
python3 deployment/check-google-signing.py "$apk" --apksigner "$signer" || echo 'ATTENZIONE: OAuth non verificato.' >&2
bash gradlew --continue testDebugUnitTest lintDebug
