#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
bt="${ANDROID_HOME:?}/build-tools/35.0.0"
api="$ANDROID_HOME/platforms/android-35/android.jar"
out=build
rm -rf "$out"
mkdir -p "$out"/{java,classes}
"$bt/aapt2" compile --dir res -o "$out/res.zip"
"$bt/aapt2" link -I "$api" --java "$out/java" --manifest AndroidManifest.xml -A assets -o "$out/raw.apk" "$out/res.zip"
if [[ -n "${ECJ:-}" ]]; then compiler=(java -jar "$ECJ" -proc:none); else compiler=(javac); fi
"${compiler[@]}" -source 8 -target 8 -encoding UTF-8 -classpath "$api" -d "$out/classes" $(find src "$out/java" -name '*.java')
(cd "$out/classes" && zip -qr ../code.jar .)
"$bt/d8" --min-api 29 --lib "$api" --output "$out" "$out/code.jar"
(cd "$out" && zip -q raw.apk classes.dex)
"$bt/zipalign" -f -p 4 "$out/raw.apk" "$out/aligned.apk"
"$bt/apksigner" sign --ks "${LUMI_KEYS:-$HOME/.lumitube}/key.p12" --ks-pass "file:${LUMI_KEYS:-$HOME/.lumitube}/pass" --out "$out/LumiTube.apk" "$out/aligned.apk"
"$bt/apksigner" verify --verbose "$out/LumiTube.apk"
"$bt/zipalign" -c 4 "$out/LumiTube.apk"
