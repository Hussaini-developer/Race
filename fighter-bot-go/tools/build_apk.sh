#!/bin/bash
# Manual APK build: aapt2 -> javac -> d8 -> zip -> zipalign -> apksigner
set -e
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TOOLS=/workspace/android-tools
BUILD="$ROOT/app/build"
export JAVA_HOME="$TOOLS/jdk-21.0.5+11"
export PATH="$JAVA_HOME/bin:$PATH"

BT="$TOOLS/bt/android-14"
PLATFORM="$TOOLS/platform/android-34/android.jar"

rm -rf "$BUILD"
mkdir -p "$BUILD/gen" "$BUILD/obj" "$BUILD/apk" "$BUILD/dex"

echo "== aapt2 compile =="
"$BT/aapt2" compile --dir "$ROOT/app/src/main/res" -o "$BUILD/res.zip"

echo "== aapt2 link =="
"$BT/aapt2" link \
  -o "$BUILD/apk/base.apk" \
  -I "$PLATFORM" \
  --manifest "$ROOT/app/src/main/AndroidManifest.xml" \
  --java "$BUILD/gen" \
  --auto-add-overlay \
  "$BUILD/res.zip"

echo "== javac =="
find "$ROOT/app/src/main/java" "$BUILD/gen" -name "*.java" > "$BUILD/sources.txt"
javac --release 11 -classpath "$PLATFORM" \
  -d "$BUILD/obj" @"$BUILD/sources.txt" 2>&1 | grep -v "^Note:" || true

echo "== d8 =="
jar cf "$BUILD/obj.jar" -C "$BUILD/obj" .
java -cp "$TOOLS/r8.jar" com.android.tools.r8.D8 \
  --release \
  --lib "$PLATFORM" \
  --output "$BUILD/dex" \
  "$BUILD/obj.jar"

echo "== package =="
cd "$BUILD/apk"
unzip -qo base.apk -d unpacked
cp "$BUILD/dex/classes.dex" unpacked/
mkdir -p unpacked/assets
cp -r "$ROOT/app/src/main/assets/"* unpacked/assets/
cd unpacked && zip -qr ../unsigned.apk . && cd ..

echo "== zipalign =="
"$BT/zipalign" -f 4 unsigned.apk aligned.apk

echo "== keystore =="
if [ ! -f "$BUILD/debug.keystore" ]; then
  keytool -genkeypair -keystore "$BUILD/debug.keystore" -alias fighterbot \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass fighterbot -keypass fighterbot \
    -dname "CN=Fighter Bot Go, OU=Game, O=Indie, L=Net, S=Net, C=US"
fi

mkdir -p "$ROOT/dist"

echo "== sign =="
"$BT/apksigner" sign \
  --v1-signing-enabled true \
  --v2-signing-enabled true \
  --v3-signing-enabled true \
  --min-sdk-version 21 \
  --ks "$BUILD/debug.keystore" \
  --ks-key-alias fighterbot \
  --ks-pass pass:fighterbot \
  --key-pass pass:fighterbot \
  --out "$ROOT/dist/fighterbotgo-1.0.1-debug.apk" \
  aligned.apk

"$BT/apksigner" verify --verbose "$ROOT/dist/fighterbotgo-1.0.1-debug.apk" | head -8
echo "== OK: $ROOT/dist/fighterbotgo-1.0.1-debug.apk =="
ls -la "$ROOT/dist/"
