#!/usr/bin/env bash
set -euo pipefail

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SDK="${ANDROID_HOME:-/opt/android-sdk}"
BUILD_TOOLS="$SDK/build-tools/35.0.0"
PLATFORM_JAR="$SDK/platforms/android-35/android.jar"

BUILD_DIR="$PROJECT_DIR/build"
KEYSTORE="$PROJECT_DIR/release-debug.jks"
OUT_APK="$PROJECT_DIR/ControlCenter-iOS27-LiquidGlass.apk"

rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR/compiled" "$BUILD_DIR/gen" "$BUILD_DIR/classes" "$BUILD_DIR/dex"

echo "[1/7] Compilando recursos (aapt2 compile)..."
"$BUILD_TOOLS/aapt2" compile --dir "$PROJECT_DIR/res" -o "$BUILD_DIR/compiled.zip"

echo "[2/7] Empacotando recursos e assets (aapt2 link)..."
"$BUILD_TOOLS/aapt2" link \
  -o "$BUILD_DIR/unsigned.apk" \
  -I "$PLATFORM_JAR" \
  --manifest "$PROJECT_DIR/AndroidManifest.xml" \
  -A "$PROJECT_DIR/assets" \
  --java "$BUILD_DIR/gen" \
  --auto-add-overlay \
  "$BUILD_DIR/compiled.zip"

echo "[3/7] Compilando Java (javac)..."
find "$BUILD_DIR/gen" "$PROJECT_DIR/src" -name "*.java" > "$BUILD_DIR/sources.txt"
javac --release 11 \
  -classpath "$PLATFORM_JAR" \
  -d "$BUILD_DIR/classes" \
  @"$BUILD_DIR/sources.txt"

echo "[4/7] Gerando DEX (d8)..."
find "$BUILD_DIR/classes" -name "*.class" > "$BUILD_DIR/classes.txt"
"$BUILD_TOOLS/d8" \
  --release \
  --min-api 24 \
  --lib "$PLATFORM_JAR" \
  --output "$BUILD_DIR/dex" \
  $(cat "$BUILD_DIR/classes.txt")

echo "[5/7] Adicionando classes.dex ao APK (sem compressão)..."
(cd "$BUILD_DIR/dex" && zip -0 -q -j "$BUILD_DIR/unsigned.apk" classes.dex)

echo "[6/7] Alinhando APK (zipalign)..."
"$BUILD_TOOLS/zipalign" -p -f 4 "$BUILD_DIR/unsigned.apk" "$BUILD_DIR/aligned.apk"

echo "[7/7] Assinando APK (apksigner v1+v2+v3)..."
if [ ! -f "$KEYSTORE" ]; then
  keytool -genkeypair -v \
    -keystore "$KEYSTORE" \
    -storepass android123 \
    -keypass android123 \
    -alias liquidglass \
    -keyalg RSA \
    -keysize 2048 \
    -validity 10000 \
    -dname "CN=Control Center Liquid Glass,O=LiquidGlass,C=BR" >/dev/null 2>&1
fi

"$BUILD_TOOLS/apksigner" sign \
  --ks "$KEYSTORE" \
  --ks-pass pass:android123 \
  --key-pass pass:android123 \
  --ks-key-alias liquidglass \
  --v1-signing-enabled true \
  --v2-signing-enabled true \
  --v3-signing-enabled true \
  --out "$OUT_APK" \
  "$BUILD_DIR/aligned.apk"

echo "Verificando assinatura..."
"$BUILD_TOOLS/apksigner" verify --verbose "$OUT_APK"
ls -lh "$OUT_APK"
