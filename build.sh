#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
BT="${BT:-${ANDROID_HOME:-}/build-tools/35.0.0}"
SDK="${SDK:-${ANDROID_HOME:-}/platforms/android-35/android.jar}"
mkdir -p out
T=$(mktemp -d)
trap 'rm -rf "$T"' EXIT
mkdir "$T/classes"
"$BT/aapt2" compile --dir res -o "$T/res.zip"
"$BT/aapt2" link -I "$SDK" --manifest AndroidManifest.xml -o "$T/app.apk" "$T/res.zip"
if [ -n "${ECJ:-}" ]; then
 java -jar "$ECJ" -1.8 -proc:none -bootclasspath "$SDK:$BT/core-lambda-stubs.jar" -d "$T/classes" src/*.java
else
 javac --release 11 -encoding UTF-8 -cp "$SDK" -d "$T/classes" src/*.java
fi
"$BT/d8" --min-api 29 --lib "$SDK" --output "$T" "$T"/classes/*/*/*/*.class
zip -qj "$T/app.apk" "$T/classes.dex"
"$BT/zipalign" -f 4 "$T/app.apk" "$T/aligned.apk"
umask 077
KEY="${KEY:-out/test.p12}"
if [ ! -e "$KEY" ]; then
 if [ "$KEY" != out/test.p12 ]; then echo "Keystore fehlt"; exit 1; fi
 keytool -genkeypair -keystore "$KEY" -alias nexatest -keyalg RSA -keysize 3072 -validity 3650 -dname "CN=NexaStore Test" -storepass:env STOREPASS
fi
APK=out/NexaStore-0.11.apk
"$BT/apksigner" sign --ks "$KEY" --ks-pass env:STOREPASS --out "$APK" "$T/aligned.apk"
"$BT/apksigner" verify --verbose --print-certs "$APK"
sha256sum "$APK"
