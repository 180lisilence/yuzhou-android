#!/usr/bin/env bash
# CI 构建：与 build.sh 相同的六步手工链，SDK 路径由环境变量提供
# 用法：SDK_ROOT=/opt/android-sdk bash build-ci.sh
set -e

SDK_ROOT=${SDK_ROOT:-/opt/android-sdk}
BT=$SDK_ROOT/build-tools/35.0.0
PLATFORM=$SDK_ROOT/platforms/android-35/android.jar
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
  --auto-add-overlay

echo "[3/6] javac"
find "$PROJ/java" -name '*.java' > "$OUT/sources.txt"
find "$OUT/gen" -name 'R.java' >> "$OUT/sources.txt" || true
javac -source 8 -target 8 -encoding UTF-8 -nowarn \
  -bootclasspath "$PLATFORM" \
  -d "$OUT/classes" \
  @"$OUT/sources.txt"

echo "[4/6] d8"
find "$OUT/classes" -name '*.class' > "$OUT/classes.txt"
"$BT/d8" --min-api 21 --lib "$PLATFORM" --output "$OUT/dex" @"$OUT/classes.txt"

echo "[5/6] 打包 classes.dex"
cd "$OUT/dex" && zip -q "$OUT/base.apk" classes.dex && cd "$PROJ"

echo "[6/6] zipalign + 签名"
KS=${KEYSTORE_PATH:-$PROJ/keystore/doubao.jks}
if [ ! -f "$KS" ]; then
  echo "缺少 keystore：$KS（CI 里用 secrets 还原）"; exit 1
fi
"$BT/zipalign" -f 4 "$OUT/base.apk" "$OUT/aligned.apk"
"$BT/apksigner" sign --ks "$KS" --ks-pass "pass:${KEYSTORE_PASS:-doubao123}" \
  --key-pass "pass:${KEY_PASS:-doubao123}" --out "$OUT/yuzhou.apk" "$OUT/aligned.apk"
"$BT/apksigner" verify "$OUT/yuzhou.apk"

echo "产物: $OUT/yuzhou.apk"; ls -l "$OUT/yuzhou.apk"
