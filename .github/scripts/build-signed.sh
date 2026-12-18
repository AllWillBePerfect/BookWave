#!/usr/bin/env bash
set -euo pipefail
umask 077

case "${1:-}" in
  debug) tasks=(:app:assembleDebug) ;;
  release) tasks=(:app:assembleRelease :app:bundleRelease) ;;
  *) echo "Expected debug or release" >&2; exit 2 ;;
esac
variant=$1
prefix=${variant^^}
for suffix in KEYSTORE_BASE64 STORE_PASSWORD KEY_ALIAS KEY_PASSWORD; do
  name="${prefix}_$suffix"
  if [[ -z "${!name:-}" ]]; then
    echo "Missing secret: $name" >&2
    exit 1
  fi
done

keystore=$(mktemp "${RUNNER_TEMP:?}/bookwave-$variant.XXXXXXXX")
trap 'rm -f -- "$keystore"' EXIT
encoded="${prefix}_KEYSTORE_BASE64"
printf '%s' "${!encoded}" | tr -d '[:space:]' | base64 --decode > "$keystore"
unset "$encoded"
export "${prefix}_KEYSTORE_FILE=$keystore"

alias_var="${prefix}_KEY_ALIAS"
expected=$(keytool -exportcert -storetype PKCS12 -keystore "$keystore" \
  -alias "${!alias_var}" -storepass:env "${prefix}_STORE_PASSWORD" | sha256sum | cut -d' ' -f1)

./gradlew --no-daemon "${tasks[@]}"

apk="app/build/outputs/apk/$variant/app-$variant.apk"
signer="$ANDROID_HOME/build-tools/36.0.0/apksigner"
actual=$("$signer" verify --print-certs "$apk" | awk '/^Signer #1 certificate SHA-256 digest:/ {print $NF}')
if [[ "$actual" != "$expected" ]]; then
  echo "APK signing certificate mismatch" >&2
  exit 1
fi

if [[ "$variant" == release ]]; then
  bundle=app/build/outputs/bundle/release/app-release.aab
  jarsigner -verify "$bundle"
  bundle_cert=$(keytool -J-Duser.language=en -printcert -jarfile "$bundle" | \
    awk '/SHA256:/ && !seen++ {print $2}' | tr -d ':' | tr '[:upper:]' '[:lower:]')
  if [[ "$bundle_cert" != "$expected" ]]; then
    echo "AAB signing certificate mismatch" >&2
    exit 1
  fi
fi
