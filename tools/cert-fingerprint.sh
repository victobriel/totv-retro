#!/usr/bin/env bash
# Prints the SHA-256 of the signing certificate (64 hex chars) that the Totv admin copies into the
# setting plugin.totv-retro.signature. Prints nothing else; never prints passwords.
#
# Usage:
#   tools/cert-fingerprint.sh path/to/app-release.apk      # from a signed APK (needs apksigner)
#   KEYSTORE=/path/store.jks KEY_ALIAS=alias tools/cert-fingerprint.sh   # from a keystore (needs keytool)
#
# For the keystore form, keytool reads the store password from the environment variable named by
# -storepass:env, so export KEYSTORE_PASSWORD yourself (or let keytool prompt when it is unset and stdin is a tty).
set -euo pipefail

if [ $# -ge 1 ]; then
  APK=$1
  [ -f "$APK" ] || { echo "APK not found: $APK" >&2; exit 2; }
  SDK=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}
  APKSIGNER=$(command -v apksigner || ls -1 "$SDK"/build-tools/*/apksigner 2>/dev/null | sort -V | tail -n1 || true)
  [ -n "$APKSIGNER" ] || { echo "apksigner not found (set ANDROID_HOME)" >&2; exit 2; }
  "$APKSIGNER" verify --print-certs "$APK" | sed -n 's/^Signer #1 certificate SHA-256 digest: //p' | head -n1
  exit 0
fi

: "${KEYSTORE:?set KEYSTORE (or pass an APK path)}"
: "${KEY_ALIAS:?set KEY_ALIAS}"
ARGS=(-list -v -keystore "$KEYSTORE" -alias "$KEY_ALIAS")
[ -n "${KEYSTORE_PASSWORD:-}" ] && ARGS+=(-storepass:env KEYSTORE_PASSWORD)
keytool "${ARGS[@]}" 2>/dev/null | sed -n 's/^[[:space:]]*SHA256:[[:space:]]*//p' | head -n1 | tr -d ':' | tr 'A-F' 'a-f'
