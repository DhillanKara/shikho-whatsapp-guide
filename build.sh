#!/bin/zsh
set -eu
cd "${0:A:h}"
SDK="${ANDROID_HOME:-/opt/homebrew/share/android-commandlinetools}"
BT="${ANDROID_BUILD_TOOLS:-$SDK/build-tools/34.0.0}"
JAVA="${JAVA_HOME:-/opt/homebrew/opt/openjdk@17}"
export JAVA_HOME="$JAVA"
mkdir -p assets build/classes build/dex
"$BT/aapt" package -f -m -0 mp3 -J build -M AndroidManifest.xml -S res -A assets -I "$SDK/platforms/android-34/android.jar" -F build/resources.apk
find src build/net -name '*.java' > build/sources.txt
"$JAVA/bin/javac" -encoding UTF-8 -source 8 -target 8 -classpath "$SDK/platforms/android-34/android.jar" -d build/classes @build/sources.txt
find build/classes -name '*.class' -print0 | xargs -0 "$BT/d8" --lib "$SDK/platforms/android-34/android.jar" --min-api 26 --output build/dex
cp build/resources.apk build/unsigned.apk
(cd build/dex && zip -q -j ../unsigned.apk classes.dex)
"$BT/zipalign" -f 4 build/unsigned.apk build/aligned.apk
if [[ ! -f build/coach.keystore ]]; then
 "$JAVA/bin/keytool" -genkeypair -keystore build/coach.keystore -storepass android -keypass android -alias coach -dname 'CN=Family WhatsApp Coach' -keyalg RSA -keysize 2048 -validity 10000 >/dev/null 2>&1
fi
"$BT/apksigner" sign --ks build/coach.keystore --ks-key-alias coach --ks-pass pass:android --key-pass pass:android --out build/WhatsAppGuide.apk build/aligned.apk
"$BT/apksigner" verify build/WhatsAppGuide.apk
