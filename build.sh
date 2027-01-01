#!/bin/bash
# Merakit PY-OBD tanpa Gradle. Perlu: aapt2, dalvik-exchange (atau d8), zipalign, apksigner, JDK, dan android.jar API 34.
set -euo pipefail
cd "$(dirname "$0")"
# Di GitHub Actions dipakai Android SDK; di tempat lain paket Debian + sdk/android-34.jar.
SDK="${ANDROID_HOME:-}"
if [ -z "${ANDROID_JAR:-}" ] && [ -n "$SDK" ] && [ -f "$SDK/platforms/android-34/android.jar" ]; then
  ANDROID_JAR="$SDK/platforms/android-34/android.jar"; export PATH="$(ls -d "$SDK"/build-tools/* | sort -V | tail -1):$PATH"
fi
JAR=${ANDROID_JAR:-sdk/android-34.jar}
V=$(tr -d ' \n' < VERSION); IFS=. read -r a b c <<< "$V"; KODE=$((a*10000+b*100+c))
rm -rf out && mkdir -p out/kelas out/gen out/dex
printf 'package id.periyadi.pyobd;\nfinal class BuildInfo { static final String VERSI = "%s"; }\n' "$V" > out/gen/BuildInfo.java
aapt2 compile --dir res -o out/res.zip
aapt2 link -o out/a.apk -I "$JAR" --manifest AndroidManifest.xml --version-code "$KODE" --version-name "$V" -A assets -0 woff2 --java out/gen out/res.zip
javac -nowarn -Xlint:-options -source 8 -target 8 -bootclasspath "$JAR" -encoding UTF-8 -d out/kelas $(find out/gen java -name '*.java') 2> >(grep -vE 'Picked up|^Note' >&2)
if command -v d8 >/dev/null; then d8 --release --min-api 21 --lib "$JAR" --output out/dex $(find out/kelas -name '*.class')
else dalvik-exchange --dex --min-sdk-version=21 --output=out/dex/classes.dex out/kelas 2> >(grep -v 'Picked up' >&2); fi
(cd out/dex && zip -q ../a.apk classes.dex)
zipalign -p -f 4 out/a.apk out/b.apk
if [ -n "${PY_KEYSTORE:-}" ]; then KS="$PY_KEYSTORE"; export KP="$PY_SIGN_PASS"; APK="PY-OBD-$V.apk"
else
  KS=kunci-uji.p12; export KP=pyobd-uji; APK="PY-OBD-$V-uji.apk"
  [ -f "$KS" ] || keytool -genkeypair -keystore "$KS" -storetype PKCS12 -storepass "$KP" -alias uji -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=PY-OBD Uji" 2>/dev/null
fi
apksigner sign --ks "$KS" --ks-pass env:KP --min-sdk-version 21 --out "$APK" out/b.apk 2> >(grep -v 'Picked up' >&2)
apksigner verify --min-sdk-version 21 --print-certs "$APK" 2>/dev/null | sed -n 1,2p
rm -f "$APK.idsig"; ls -la "$APK"
