#!/bin/sh
# Builds a signed .apks (APK set) from an Android App Bundle with Google's bundletool.
#
#   sh scripts/build-apks.sh app/build/outputs/bundle/release/app-release.aab DhizukuF-v2.1.0.apks
#
# The set is signed with the same key as the APK: keystore/r0s.properties when it exists (release secrets),
# otherwise keystore/debug.properties - the same choice app/build.gradle.kts makes.
# The set holds every variant bundletool makes for the bundle (base 23+, plus the variants for Android 10 and
# 12L), so one file installs on any device from Android 6.0:
#
#   java -jar bundletool.jar install-apks --apks=DhizukuF-v2.1.0.apks          (a device on adb)
#   java -jar bundletool.jar build-apks --mode=universal ...                    (one universal APK instead)
set -eu

BUNDLETOOL_VERSION="1.18.3"
BUNDLETOOL_SHA256="a099cfa1543f55593bc2ed16a70a7c67fe54b1747bb7301f37fdfd6d91028e29"

if [ "$#" -ne 2 ]; then
  echo "usage: $0 <bundle.aab> <output.apks>" >&2
  exit 2
fi
bundle="$1"
output="$2"
root="$(cd "$(dirname "$0")/.." && pwd)"

[ -f "$bundle" ] || { echo "::error::bundle not found: $bundle" >&2; exit 1; }

# ---- signing key (same rule as app/build.gradle.kts)
props=""
for name in r0s.properties debug.properties; do
  if [ -f "$root/keystore/$name" ]; then props="$root/keystore/$name"; break; fi
done
[ -n "$props" ] || { echo "::error::no keystore properties in keystore/" >&2; exit 1; }
prop() { sed -n "s/^$1=//p" "$props" | head -n 1 | tr -d '\r'; }
store_file="$root/keystore/$(prop storeFile)"
store_pass="$(prop storePassword)"
key_alias="$(prop keyAlias)"
key_pass="$(prop keyPassword)"
[ -f "$store_file" ] || { echo "::error::keystore file not found: $store_file" >&2; exit 1; }

# passwords go through files, not the command line (they would show up in the process list)
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT INT TERM
printf '%s' "$store_pass" > "$tmp/store.pass"
printf '%s' "$key_pass" > "$tmp/key.pass"

# ---- bundletool (pinned version, checked against its SHA-256)
tools="$root/build/tools"
jar="$tools/bundletool-$BUNDLETOOL_VERSION.jar"
mkdir -p "$tools"
if [ ! -f "$jar" ]; then
  echo "Downloading bundletool $BUNDLETOOL_VERSION"
  curl -sSL --fail-with-body --retry 3 \
    "https://github.com/google/bundletool/releases/download/$BUNDLETOOL_VERSION/bundletool-all-$BUNDLETOOL_VERSION.jar" \
    -o "$jar.part"
  mv "$jar.part" "$jar"
fi
echo "$BUNDLETOOL_SHA256  $jar" | sha256sum -c - >/dev/null \
  || { rm -f "$jar"; echo "::error::bundletool checksum mismatch" >&2; exit 1; }

# ---- build
java -jar "$jar" build-apks \
  --bundle="$bundle" \
  --output="$output" \
  --overwrite \
  --ks="$store_file" \
  --ks-pass="file:$tmp/store.pass" \
  --ks-key-alias="$key_alias" \
  --key-pass="file:$tmp/key.pass"

# ---- check the result: a table of contents and the base APK must be inside
listing="$(unzip -l "$output")"
for needed in toc.pb 'splits/base-master.apk'; do
  echo "$listing" | grep -q "$needed" || { echo "::error::$output has no $needed" >&2; exit 1; }
done
variants="$(echo "$listing" | grep -c 'splits/base-master.apk' || true)"
echo "OK: $output ($(du -h "$output" | cut -f1), $(unzip -Z1 "$output" | grep -c '\.apk$') APKs, $variants base variant(s))"
