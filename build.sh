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
javac -encoding UTF-8 -cp libs/zxing-core.jar -d build/test-classes src/com/shahriar/tagarena/Weapons.java src/com/shahriar/tagarena/GameLogic.java \
  src/com/shahriar/tagarena/UiLayout.java src/com/shahriar/tagarena/HudLayout.java \
  src/com/shahriar/tagarena/PublicLobby.java src/com/shahriar/tagarena/NightMode.java src/com/shahriar/tagarena/NetPeer.java src/com/shahriar/tagarena/ProfileSocial.java src/com/shahriar/tagarena/UpdateLogic.java src/com/shahriar/tagarena/SocialSync.java src/com/shahriar/tagarena/QrCode.java src/com/shahriar/tagarena/MatchLobby.java src/com/shahriar/tagarena/CameraLogic.java src/com/shahriar/tagarena/LiveRoomLogic.java src/com/shahriar/tagarena/BatteryLogic.java src/com/shahriar/tagarena/SurroundLogic.java src/com/shahriar/tagarena/ViewpointLogic.java src/com/shahriar/tagarena/VisibleLogic.java src/com/shahriar/tagarena/AnimLogic.java src/com/shahriar/tagarena/WeaponRealism.java src/com/shahriar/tagarena/BotLogic.java src/com/shahriar/tagarena/SceneLogic.java src/com/shahriar/tagarena/VoiceLogic.java tests/TestMain.java
java -cp build/test-classes:libs/zxing-core.jar com.shahriar.tagarena.TestMain | tee build/test-output.txt
echo "== no-dead-options: every UiLayout action handled in MainActivity =="
python3 - <<'PY'
import re,sys,pathlib
ui=pathlib.Path("src/com/shahriar/tagarena/UiLayout.java").read_text()
main=pathlib.Path("src/com/shahriar/tagarena/MainActivity.java").read_text()
actions=set(re.findall(r'new Btn\("([a-z_]+)"',ui))
missing=[a for a in sorted(actions) if f'"{a}"' not in main and not a.startswith("weapon_") and not a.startswith("public_join_") and not a.startswith("hudctl_") and not a.startswith("picker_") and not a.startswith("friend_invite_") and not a.startswith("friend_remove_") and not a.startswith("friend_chat_") and not a.startswith("chat_open_")]
# weapon_* handled via startsWith; in-game actions:
ingame=["mic_test","live_room","cam_off","walk_toggle","walk_recentre","walk_sens","set_walk","set_walk_sens","join_fight","spectate_next","emote","voice","qr_scan","spectate","killcam","dual_cam","quality","lobby_botfill","lobby_autostart","lobby_ready","lobby_start","more","camera_retry","fire","aim","reload","switch","wheel","grenade","grenade_type","scan","pickup","chat","pause","joystick","cover","crouch","shield","decoy","ping_marker","auto_public","public_refresh","public_host_now","hud_editor","hud_done","night","night_toggle","set_night_mode","set_night_red","set_torch","hud_reset","hud_left","dm_time","help_page","profile","friends","update_check","chat_list","chat_back","back_profile","profile_qr","qr_share","chat_invite","chat_remove","update_now","update_install","name_enter","name_skip","profile_name","profile_avatar_icon","profile_avatar_color","profile_share","profile_copy","profile_import","friend_add","friend_share_mine","set_sensitivity","picker_close","picker_minus","picker_plus"]
missing+= [a for a in ingame if f'"{a}"' not in main]
print("actions checked:",len(actions)+len(ingame),"missing:",missing)
sys.exit(1 if missing else 0)
PY
echo "== compile app =="
# WebRTC (io.github.webrtc-sdk:android 144.7559.15, Maven Central) — ARM libs only
mkdir -p build/webrtc && cd build/webrtc && unzip -oq ../../libs/webrtc.aar classes.jar \
  "jni/arm64-v8a/*" "jni/armeabi-v7a/*" && cd ../..
javac -encoding UTF-8 -source 8 -target 8 -cp "$AJAR:build/webrtc/classes.jar:libs/zxing-core.jar" -d build/classes src/com/shahriar/tagarena/*.java
$BT/d8 --min-api 26 --lib "$AJAR" --output build/dex build/classes/com/shahriar/tagarena/*.class build/webrtc/classes.jar libs/zxing-core.jar
$BT/aapt2 compile --dir res -o build/res.zip
$BT/aapt2 link -o build/unsigned.apk -I "$AJAR" --manifest AndroidManifest.xml -A assets build/res.zip \
  --min-sdk-version 26 --target-sdk-version 34 --version-code 13 --version-name 2.7.1
cd build/dex && zip -q ../unsigned.apk classes*.dex && cd ../..
mkdir -p build/lib/arm64-v8a build/lib/armeabi-v7a
cp build/webrtc/jni/arm64-v8a/*.so build/lib/arm64-v8a/
cp build/webrtc/jni/armeabi-v7a/*.so build/lib/armeabi-v7a/
cd build && zip -q unsigned.apk lib/arm64-v8a/*.so lib/armeabi-v7a/*.so && cd ..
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
  --out TagArenaAR-v2.7.1.apk build/aligned.apk
$BT/apksigner verify --verbose TagArenaAR-v2.7.1.apk | head -5
BADGE=$($BT/aapt2 dump badging TagArenaAR-v2.7.1.apk | head -1); echo "$BADGE"
echo "$BADGE" | grep -q "versionCode='13' versionName='2.7.1'" || { echo "VERSION MISMATCH in APK"; exit 1; }
cp build/test-output.txt test-output.txt
rm -rf build
ls -lh TagArenaAR-v2.7.1.apk
