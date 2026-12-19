#!/bin/bash
set -e
cd "$(dirname "$0")"
export JAVA_HOME=$HOME/workspace/toolchain/jdk
export PATH=$JAVA_HOME/bin:$PATH
SDK=$HOME/workspace/toolchain/android-sdk
BT=$SDK/build-tools/34.0.0
AJAR=$SDK/platforms/android-34/android.jar
rm -rf build && mkdir -p build/classes build/dex build/res
echo "== unit tests =="
javac -encoding UTF-8 -d build/test-classes src/com/shahriar/tagarena/Weapons.java src/com/shahriar/tagarena/GameLogic.java \
  src/com/shahriar/tagarena/UiLayout.java src/com/shahriar/tagarena/NetPeer.java tests/TestMain.java
java -cp build/test-classes com.shahriar.tagarena.TestMain | tee build/test-output.txt
echo "== no-dead-options: every UiLayout action handled in MainActivity =="
python3 - <<'PY'
import re,sys,pathlib
ui=pathlib.Path("src/com/shahriar/tagarena/UiLayout.java").read_text()
main=pathlib.Path("src/com/shahriar/tagarena/MainActivity.java").read_text()
actions=set(re.findall(r'new Btn\("([a-z_]+)"',ui))
missing=[a for a in sorted(actions) if f'"{a}"' not in main and not a.startswith("weapon_")]
# weapon_* handled via startsWith; in-game actions:
ingame=["fire","aim","reload","switch","wheel","grenade","scan","pickup","chat","pause","joystick"]
missing+= [a for a in ingame if f'"{a}"' not in main]
print("actions checked:",len(actions)+len(ingame),"missing:",missing)
sys.exit(1 if missing else 0)
PY
echo "== compile app =="
javac -encoding UTF-8 -source 8 -target 8 -cp "$AJAR" -d build/classes src/com/shahriar/tagarena/*.java
$BT/d8 --lib "$AJAR" --output build/dex build/classes/com/shahriar/tagarena/*.class
$BT/aapt2 compile --dir res -o build/res.zip
$BT/aapt2 link -o build/unsigned.apk -I "$AJAR" --manifest AndroidManifest.xml build/res.zip \
  --min-sdk-version 26 --target-sdk-version 34 --version-code 1 --version-name 1.0
cd build/dex && zip -q ../unsigned.apk classes.dex && cd ../..
$BT/zipalign -f 4 build/unsigned.apk build/aligned.apk
if [ ! -f tagarena.keystore ]; then
  PASS=$(head -c 24 /dev/urandom | base64 | tr -dc 'A-Za-z0-9' | head -c 20)
  printf '%s' "$PASS" > .keystore-pass && chmod 600 .keystore-pass
  keytool -genkeypair -keystore tagarena.keystore -alias tagarena -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass "$PASS" -keypass "$PASS" -dname "CN=TagArena AR, O=Shahriar" >/dev/null 2>&1
  echo "created signing keystore"
fi
PASS=$(cat .keystore-pass)
$BT/apksigner sign --ks tagarena.keystore --ks-pass "pass:$PASS" --key-pass "pass:$PASS" \
  --out TagArenaAR-v1.apk build/aligned.apk
$BT/apksigner verify --verbose TagArenaAR-v1.apk | head -5
cp build/test-output.txt test-output.txt
rm -rf build
ls -lh TagArenaAR-v1.apk
