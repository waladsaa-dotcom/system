#!/usr/bin/env bash
# راجع (Raje3) — build script: compiles the resources, the java, the dex, packs
# assets, aligns and signs with the existing key.
#
# Everything can be overridden with env vars; the defaults are the paths used on
# the machine the app was built on.
set -e
HERE="$(cd "$(dirname "$0")" && pwd)"

JAVA_HOME="${JAVA_HOME:-/workspace/raje3/jdk}"
BUILD_TOOLS="${BUILD_TOOLS:-/workspace/raje3/sdk/android-14}"   # dir with aapt2 / d8 / zipalign / apksigner
ANDROID_JAR="${ANDROID_JAR:-/workspace/raje3/sdk/android-36/android.jar}"
KS="${KS:-/workspace/raje3/raje3.keystore}"                    # MUST be the original key
KS_PASS="${KS_PASS:-raje3pass}"
KS_ALIAS="${KS_ALIAS:-raje3}"
VERSION_CODE="${VERSION_CODE:-33}"
OUT="${OUT:-/workspace/raje3/raje3-v${VERSION_CODE}.apk}"

export JAVA_HOME
export PATH="$JAVA_HOME/bin:$PATH"
BT="$BUILD_TOOLS"
AJ="$ANDROID_JAR"

cd "$HERE"
rm -rf build && mkdir -p build/classes build/dex
"$BT/aapt2" compile --dir res -o build/res.zip
"$BT/aapt2" link -o build/base.apk -I "$AJ" --manifest AndroidManifest.xml -R build/res.zip --java build/gen \
  --min-sdk-version 21 --target-sdk-version 34 -A assets --auto-add-overlay
javac -encoding UTF-8 -source 8 -target 8 -classpath "$AJ" -d build/classes \
  $(find java -name '*.java') $(find build/gen -name 'R.java') 2>&1 | grep -v 'bootstrap class path' || true
"$BT/d8" --lib "$AJ" --min-api 21 --output build/dex $(find build/classes -name '*.class')
cd build/dex && python3 -c "
import zipfile, shutil
shutil.copy('../base.apk','../withdex.apk')
z = zipfile.ZipFile('../withdex.apk','a',zipfile.ZIP_DEFLATED)
z.write('classes.dex','classes.dex'); z.close()
print('dex added')
"
cd "$HERE"
"$BT/zipalign" -f 4 build/withdex.apk build/aligned.apk
if [ ! -f "$KS" ]; then
  echo "!! keystore not found at $KS — a new key would make the APK a different app" >&2
  echo "!! on his phone (he would lose his data on install). Put the original keystore there." >&2
  exit 1
fi
"$BT/apksigner" sign --ks "$KS" --ks-pass "pass:$KS_PASS" --key-pass "pass:$KS_PASS" \
  --out "$OUT" build/aligned.apk
"$BT/apksigner" verify --print-certs "$OUT" | head -3
ls -la "$OUT"
