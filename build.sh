#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
SDK="${REPLYBANNER_SDK:-${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/root/android}}}"
if [ -d "$SDK/build-tools" ]; then
    BUILD_TOOLS="$(ls -d "$SDK"/build-tools/* 2>/dev/null | sort -V | tail -1)"
else
    BUILD_TOOLS="$SDK/android-16"
fi
if [ -d "$SDK/platforms/android-36" ]; then
    PLATFORM="$SDK/platforms/android-36"
else
    PLATFORM="$SDK/android-36"
fi
API_JAR="${REPLYBANNER_API_JAR:-$SDK/api-82.jar}"
OUT="$ROOT/build"

for tool in javac keytool zip; do
    if ! command -v "$tool" >/dev/null 2>&1; then
        echo "missing tool: $tool" >&2
        exit 1
    fi
done

for file in "$BUILD_TOOLS/aapt2" "$BUILD_TOOLS/d8" "$BUILD_TOOLS/zipalign" \
    "$BUILD_TOOLS/apksigner" "$PLATFORM/android.jar" "$API_JAR"; do
    if [ ! -e "$file" ]; then
        echo "missing: $file" >&2
        exit 1
    fi
done

rm -rf "$OUT"
mkdir -p "$OUT/res" "$OUT/gen" "$OUT/classes" "$OUT/dex"

echo "== aapt2 compile =="
"$BUILD_TOOLS/aapt2" compile --dir "$ROOT/res" -o "$OUT/res.zip"

echo "== aapt2 link =="
"$BUILD_TOOLS/aapt2" link \
    -I "$PLATFORM/android.jar" \
    -A "$ROOT/assets" \
    --manifest "$ROOT/AndroidManifest.xml" \
    --java "$OUT/gen" \
    -o "$OUT/unsigned.apk" \
    --auto-add-overlay \
    -R "$OUT/res.zip"

echo "== javac =="
find "$ROOT/src" "$OUT/gen" -name '*.java' | sort > "$OUT/sources.txt"
javac -source 8 -target 8 -encoding UTF-8 \
    -bootclasspath "$PLATFORM/android.jar" \
    -classpath "$API_JAR" \
    -d "$OUT/classes" \
    @"$OUT/sources.txt"

echo "== d8 =="
find "$OUT/classes" -name '*.class' -print0 \
    | xargs -0 "$BUILD_TOOLS/d8" \
        --lib "$PLATFORM/android.jar" \
        --min-api 29 \
        --output "$OUT/dex"

echo "== package =="
(cd "$OUT/dex" && zip -q "$OUT/unsigned.apk" classes.dex)
"$BUILD_TOOLS/zipalign" -f -p 4 "$OUT/unsigned.apk" "$OUT/aligned.apk"

KS="${REPLYBANNER_KEYSTORE:-$ROOT/keystore/replybanner.keystore}"
KS_PASS="${REPLYBANNER_KEYSTORE_PASS:-replybanner}"
KEY_ALIAS="${REPLYBANNER_KEY_ALIAS:-replybanner}"
KEY_PASS="${REPLYBANNER_KEY_PASS:-$KS_PASS}"
if [ ! -f "$KS" ]; then
    echo "== generating local debug keystore =="
    mkdir -p "$(dirname "$KS")"
    keytool -genkeypair -keystore "$KS" -alias "$KEY_ALIAS" \
        -storepass "$KS_PASS" -keypass "$KEY_PASS" -keyalg RSA -keysize 2048 \
        -validity 10000 -dname "CN=ReplyBanner Local Build" >/dev/null 2>&1
fi

echo "== sign =="
"$BUILD_TOOLS/apksigner" sign \
    --ks "$KS" --ks-pass "pass:$KS_PASS" \
    --ks-key-alias "$KEY_ALIAS" --key-pass "pass:$KEY_PASS" \
    --out "$OUT/ReplyBanner.apk" "$OUT/aligned.apk"
"$BUILD_TOOLS/apksigner" verify "$OUT/ReplyBanner.apk"
ls -l "$OUT/ReplyBanner.apk"
echo "APK_OK"
