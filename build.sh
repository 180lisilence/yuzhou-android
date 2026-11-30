#!/usr/bin/env bash
# 手工构建：aapt2 link + javac + d8 + zipalign + apksigner（不依赖 Gradle）
set -e

SDK=/home/user/Doubao/chats/38457639661472258/sdk
BT=$SDK/bt/android-14
PLATFORM=$SDK/platforms/android-34/android.jar
PROJ="$(cd "$(dirname "$0")" && pwd)"
OUT=$PROJ/build
rm -rf "$OUT"; mkdir -p "$OUT/compiled" "$OUT/gen" "$OUT/classes" "$OUT/dex"

echo "[1/6] aapt2 compile"
"$BT/aapt2" compile --dir "$PROJ/res" -o "$OUT/compiled/res.zip"

echo "[2/6] aapt2 link"
"$BT/aapt2" link -o "$OUT/base.apk" \
  -I "$PLATFORM" \
  --manifest "$PROJ/AndroidManifest.xml" \
  -R "$OUT/compiled/res.zip" \
  --java "$OUT/gen" \
  --auto-add-overlay

echo "[3/6] javac"
find "$PROJ/java" -name '*.java' > "$OUT/sources.txt"
find "$OUT/gen" -name 'R.java' >> "$OUT/sources.txt"
javac -source 8 -target 8 -encoding UTF-8 -nowarn \
  -bootclasspath "$PLATFORM" \
  -d "$OUT/classes" \
  @"$OUT/sources.txt" 2>&1 | grep -v "bootstrap class path" || true

echo "[4/6] d8"
find "$OUT/classes" -name '*.class' > "$OUT/classes.txt"
"$BT/d8" --min-api 21 --lib "$PLATFORM" --output "$OUT/dex" @"$OUT/classes.txt"

echo "[5/6] 打包 classes.dex"
cd "$OUT/dex" && zip -q "$OUT/base.apk" classes.dex && cd "$PROJ"

echo "[6/6] zipalign + 签名"
KS=$PROJ/keystore/doubao.jks
if [ ! -f "$KS" ]; then
  mkdir -p "$PROJ/keystore"
  keytool -genkeypair -keystore "$KS" -storepass doubao123 -keypass doubao123 \
    -alias doubao -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=doubao-clone, OU=demo, O=demo, L=Beijing, C=CN" >/dev/null 2>&1
fi
"$BT/zipalign" -f 4 "$OUT/base.apk" "$OUT/aligned.apk"
"$BT/apksigner" sign --ks "$KS" --ks-pass pass:doubao123 --key-pass pass:doubao123 \
  --out "$PROJ/豆包UI复刻.apk" "$OUT/aligned.apk"
"$BT/apksigner" verify --print-certs "$PROJ/豆包UI复刻.apk" | head -3

echo "产物: $PROJ/豆包UI复刻.apk"
ls -lh "$PROJ/豆包UI复刻.apk"
