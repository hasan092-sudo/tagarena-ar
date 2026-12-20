# TagArena AR v2.7.1 — Build Report (2026-12-20)

APK: `TagArenaAR-v2.7.1.apk` — 15,815,726 bytes (~15.1 MB), package
`com.shahriar.tagarena`, version 2.7.1 (code 13, aapt2 badging verified in
build.sh), min Android 8.0 (API 26), target API 34, landscape.
SHA-256: `9ed7845e45822ab38bbab1315f8fb4a8916ff98c6fea835a30fc819a66ddaf42`.
Same signing certificate as v1.0–v2.7.0 (`b0fa828b…a6e5e`, verified identical
on v2.7.0/v2.7.1; v2+v3 verify) — installs over v2.7.0 keeping data.
Keystore/password local only. NOT uploaded to GitHub by the builder — parent
publishes v2.7.1 and deletes v2.7.0. Old APK/intermediates deleted.

## Shahriar's bugs — root causes + fixes
1. **Update loop (old version name shown, asked to update again).** Root
   cause: `UpdateLogic.CURRENT_VERSION` was hardcoded "2.5.1" and never
   bumped for v2.6/v2.7, so the menu/settings/update screen showed 2.5.1 and
   the check compared GitHub latest against 2.5.1 forever. Fix: version read
   from installed PackageInfo (versionName/versionCode) at startup, used
   everywhere (menu, settings UPDATE label, update screen, User-Agent);
   `UpdateLogic.decide()`: installed >= latest => "You have the latest
   version", never re-prompt; manifest + build.sh carry 2.7.1/13 and build
   fails if APK badging mismatches. Tests: decide table (older/equal/newer,
   v-prefix), cache expiry.
2. **Mic not working properly.** Defects found: (a) permission granted after
   call start left no audio track — mic dead until live-room restart;
   (b) empty audio constraints, default ADM (no hardware AEC/NS, wrong
   source); (c) no AudioManager communication mode/speaker routing;
   (d) remote audio track ignored (not enabled/volume); (e) MIC LIVE could
   claim live before connection; (f) no speaking indicator or mic test.
   Fix: `ensureMic()` adds track + renegotiates; VOICE_COMMUNICATION source,
   hardware AEC/NS, echo/noise/gain constraints; MODE_IN_COMMUNICATION +
   loudspeaker (headset wins), restored after; remote audio enabled at full
   volume; `VoiceLogic` state machine drives label/MIC LIVE truthfully;
   speaking indicators both sides from ADM sample levels; Settings > More
   Options MIC TEST (5s level meter + plain verdict + retry);
   MODIFY_AUDIO_SETTINGS permission. Tests: state machine, level RMS,
   smoothing, routing, constraints.

Tests: 4,837 JVM checks pass, 0 fail (was 4,824); no-dead-options 191
actions, none missing.

Honest untested: update loop gone + mic end-to-end (permission timing,
echo, loudspeaker/headset routing, opponent hears you) on Shahriar's phone
+ second phone; mic test verdict on his device. Nothing claimed fixed
until he confirms.

---

# TagArena AR v2.7.0 — Build Report (2026-12-20)

APK: `TagArenaAR-v2.7.apk` — 15,811,630 bytes (~15.1 MB), package
`com.shahriar.tagarena`, version 2.7.0 (code 12), min Android 8.0 (API 26),
target API 34, landscape.
SHA-256: `8f2201f033b12be721edd4c15aef8cc8aea1628c88db021b46cc9b0448b39e47`.
Same signing certificate as v1.0–v2.6.0 (SHA-256 `b0fa828b…a6e5e`, verified
identical on v2.6.0/v2.7.0 APKs; v2+v3 schemes verify) — installs over v2.6.0
keeping data. Keystore/password local only, never uploaded/printed. NOT
uploaded to GitHub by the builder — parent publishes v2.7.0 and deletes
v2.6.0. Old APK/intermediates deleted; only the v2.7 APK is kept.

## Shahriar's v2.6 landscape screenshot — root causes + fixes
1. **Camera rotated 90 degrees + stretched/long in landscape.** Root cause:
   `configurePreviewTransform()` only centre-crop SCALED the TextureView and
   never rotated for sensor orientation + display rotation. Fix: full
   Camera2 transform (`SceneLogic.previewRotationDeg/swapBufferAspect/
   mirrorPreview`): swapped bufferRect for sideways sensors, aspect-fill
   scale (true aspect, no stretch), postRotate by sensor+display rotation,
   front camera mirrored; applied to back preview and front PiP. Live-room
   WebRTC feed already carries rotation metadata + SCALE_ASPECT_FILL.
2. **Blue stick-figure bots, weapon floating detached.** Root cause: the
   enemy sprite sheet art is a stick figure and the held-weapon sprite was
   drawn large beside the body. Fix: detailed vector hologram soldier
   (helmet/visor, armoured vest/plates/belt/pouches, shoulder pads, arms
   bent to the grip, thigh/shin legs, knee pads, boots; walk swing, shooting
   lean, hit flash, slowed, death fall), weapon gripped at the chest anchor
   with category length (`SceneLogic.weaponLengthU/gripOffsetU`), hands drawn
   over the grip, muzzle flash at the tip, reload tilt.
3. **Floating cover, huge misplaced rings, ring over JOIN FIGHT.** Root
   cause: bots/cover/rings each used unrelated y/scale. Fix: one perspective
   ground plane (`SceneLogic.groundY/groundScale`): cover bottom sits on
   groundY(depth) sized by groundScale, soldier feet + shadow + ring share
   the contact point, ring radii sized to the feet (flat ellipse).
4. **Viper/Ghost labels overlapping the top banner.** Root cause: plates were
   placed per-target with no banner/overlap resolution. Fix: all plates
   resolved together each frame (`SceneLogic.placeLabels`): clamped on
   screen, below the score/spectator banner, pushed apart so they never
   overlap each other; spectator HUD otherwise unchanged (JOIN FIGHT /
   NEXT CAMERA working, no dead FIRE).

## Tests
`./build.sh` — **4,824 JVM checks pass, 0 fail** (was 4,788; +36 v2.7:
rotation table all 4 display rotations x sensor 0/90/180/270 + front/back
tables, swap/mirror, ground-plane monotonicity/anchoring, ring size, weapon
length/grip, label banner/overlap resolution incl. six stacked plates).
No-dead-options audit: 189 actions, none missing. Overlap audits pass.

## Skills (named proof)
Applied: `gamedev-camera-systems`, `gamedev-game-visuals`,
`gamedev-game-ui-ux`, `ui-ux-pro-max`, `ui_design_impeccable`,
`mobile-design-android`, `android-emulator-testing`,
`android_app_release_acceptance_gate`. No download needed.

## Honest untested (Shahriar's phone verdict needed)
Landscape camera upright/true aspect on his iQOO Neo10 (both landscape
directions), front PiP mirror/orientation, soldier look/animation, weapon
grip per category, ground anchoring vs his real room, label placement with
many bots, live-room feed orientation on two phones, FPS/battery. JVM tests
prove the transform/geometry logic only — not claimed fixed until he
confirms on his phone.

---

# TagArena AR v2.6.0 — Build Report (2026-12-20)

APK: `TagArenaAR-v2.6.apk` — 15,807,534 bytes (~15.1 MB), package
`com.shahriar.tagarena`, version 2.6.0 (code 11), min Android 8.0 (API 26),
target API 34, landscape.
SHA-256: `3b36bdf30d4bcc6dd84e4b8d8ec33572a898e9851be2adc0f131b9c6d6fb39f7`.
Same signing certificate as v1.0–v2.5.1 (SHA-256 `b0fa828b…a6e5e`, verified
identical on v2.5.1/v2.6.0 APKs; v2+v3 schemes verify) — installs over v2.5.1
keeping data. Keystore/password local only, never uploaded/printed. NOT
uploaded to GitHub by the builder — parent publishes v2.6.0 and deletes the
previous release. Old APK/intermediates deleted; only the v2.6 APK is kept.

## Shahriar's v2.5.0 gameplay video — root causes + fixes
1. **Camera stretched/zoomed, pink-red tint, bed fills screen.** Root causes:
   (a) the FIRST back camera was opened — on many phones that is a
   telephoto/macro/depth lens, so the room was zoomed; (b) a fixed 1280x720
   buffer on a ~20:9 phone mismatched the view aspect; (c) AE compensation /
   night tint state could leak into day/practice. Fixes: widest sensible back
   camera chosen by FOV score (telephoto/depth-only avoided), preview size
   chosen from the HAL list aspect-matched to the view, centre-crop transform
   from the real buffer size, zoom locked 1.0 + full active-array crop region,
   auto white balance + fast colour correction + scene mode off, AE
   compensation forced 0 outside Night Mode, RenderEffect tint cleared on
   preview start/resume/match start and allowed ONLY when Night Mode is truly
   effective (`CameraLogic.tintAllowed`).
2. **Duplicated wireframe robots, overlapping labels.** Root cause: the enemy
   sprite sheet AND a wireframe body were both drawn, offset. Now ONE solid
   hologram soldier (sprite with walk/shoot/hit/slowed frames + muzzle flash,
   or a solid shaded fallback body — never both), and ONE label plate above
   the head with name+HP, HP bar, weapon in stacked rows.
3. **Cover wireframe boxes.** Crate diagonal cross removed; solid shaded
   crate (top/side faces, battens), barrel, pillar, barrier; no labels inside.
4. **Nobody could be killed.** Root cause: bots only ever shot at the PLAYER;
   in spectator mode `damagePlayer()` returned early, so bot shots were
   "Missed you!" or silently swallowed, HP stayed full, spectator FIRE did
   nothing. Fixes (`BotLogic`): spectator bots genuinely target, damage, kill
   and respawn EACH OTHER (tracers, muzzle, feed, score progresses, deathmatch
   respawn 2.5 s, at least 3 bots); spectator FIRE removed and replaced by
   working **JOIN FIGHT** (become a player in the same match) + **NEXT
   CAMERA** (watch another living bot, highlighted); spectator HUD decluttered
   (no gun/HP/ammo/joystick/scan clutter); one SPECTATING banner drawn once.
   Normal Practice shooting hit/kill regression-tested at 4:3/16:9/20:9 and
   for every gun (finite shots-to-kill).
5. **Banner text distorted/double.** Spectating float-text spam removed;
   banner/feed single-drawn in their zones.

## All-mode audit (Friend Far / Auto Public / Same Room / Practice / Spectator)
Audited lobby join/ready/host-start, live-room consent/toggle/fallback,
camera per mode, shooting/hit/kill/death/respawn/rematch, shield/grenade/
weapon sync, chat/voice, disconnect/reconnect, error/retry, HUD per mode.
Defects found + fixed:
- `DEAD` net message was ignored — round could never end if the opponent
  died by burn/bot. Now marks the opponent tagged out, refills, win check.
- Online bot-fill bots never respawned in Elimination (stayed dead forever).
  Multiplayer bots now respawn; Practice Elimination keeps its win condition.
- READY tapped before connecting was reset on connect. It now survives and
  is re-sent on connect.
- Public join failure left the player stuck in the lobby. It now returns to
  Auto Public search (failed room excluded) with retry.
- No peer-silence detection: 20 s without any peer message now warns
  "Connection lost — reconnecting" once (relay reconnects automatically).
- Spectator camera/colour/HUD fixes above apply to every mode's camera.
Regression tests per mode path: lobby join/ready/auto-start/rematch/leave,
public select/own-excluded/expired/failed-excluded, live-room allowed modes
(Friend/Public yes, Same Room/Practice no), peer timeout, bot-vs-bot kill
simulation, practice kill geometry.

## Tests / skills
- **4,788 JVM checks pass, 0 fail** (was 4,758; +30 v2.6 camera/bot/spectator/
  mode-audit checks). No-dead-options audit: 189 actions, none missing.
- Skills (named proof): `gamedev-camera-systems` (aspect/FOV/centre-crop),
  `gamedev-game-ai` (bot target selection), `gamedev-fps-shooter` (hit/kill
  verification), `gamedev-game-ui-ux` + `ui-ux-pro-max` +
  `ui_design_impeccable` + `mobile-design-android` (spectator HUD, label
  plate), `gamedev-game-visuals` (solid soldier/cover shading),
  `android-emulator-testing`, `android_app_release_acceptance_gate`
  (phone-only paths labelled untested). No download needed.
- UNTESTED on real phones: camera aspect/colour/FOV on his iQOO Neo10 in
  Practice/Spectator/Friend/Public/Same Room, bot-vs-bot spectator fight +
  JOIN FIGHT/NEXT CAMERA feel, enemy/cover look, Friend Far + Auto Public
  end-to-end with a second phone (lobby/ready/start, live-room stream,
  shield/grenade/weapon sync, chat/voice, disconnect/reconnect, rematch),
  Same Room LAN person detection, update v2.5.1→v2.6.0 data preservation.
  JVM tests prove logic only; nothing claimed fixed until Shahriar confirms.

---
# TagArena AR v2.5.1 — Build Report (2026-12-20)

APK: `TagArenaAR-v2.5.1.apk` — 15,803,438 bytes (~15.1 MB), package
`com.shahriar.tagarena`, version 2.5.1 (code 10), min Android 8.0 (API 26),
target API 34, landscape.
SHA-256: `5306f0302b968b94704c02a0c6f43e8fc245d509a734a995fd1c89aa4b0aa869`.
Same signing certificate as v1.0–v2.5.0 (SHA-256 `b0fa828b…a6e5e`, verified
identical on v2.5.0/v2.5.1 APKs; v2+v3 schemes verify) — installs over v2.5.0
keeping data. Keystore/password local only, never uploaded/printed. NOT
uploaded to GitHub by the builder — parent publishes v2.5.1 and deletes v2.5.0.
Old APK/intermediates deleted; only the v2.5.1 APK is kept locally.

## Bug (Shahriar screenshot, FRIEND LOBBY — ONLINE) + root cause
Tapping LIVE ROOM CAMERA: OFF repeatedly only showed toast "Live room is for
Friend Far / Public — Same Room already shows the real p…" although he WAS in
the Friend Far online lobby. Root cause: `liveRoomAllowed()` was
`multi && !connectKind.equals("lan")`, and `multi` only becomes true when the
peer connects — a host waiting for his friend (or a guest still connecting)
failed the guard and got the Same Room message. Permission must depend on the
selected mode, not connection state.

## Fix
- `LiveRoomLogic.allowedForMode(connectKind, publicMode, practice)`: online /
  manual / public allowed before anyone joins; LAN (Same Room) and Practice
  blocked, and a stale public flag cannot unlock Same Room.
  `allowedForEntry(...)` names every entry path for tests: host friend, join
  friend, invite friend, public host, public join, manual host/join, rematch
  (online/manual/public) allowed; same_room/practice blocked.
- Entry paths audited + flags normalised: host/join/manual clear stale
  practice flag; Same Room/Friend Far/manual menu choices and Practice clear
  stale public flags; goMenu clears stale multi/practice; on connect, consent
  is re-sent (already existed) and Same Room force-resets consent; CAMCONSENT
  from a peer is ignored outside Friend Far/Public/manual.
- Toggle state machine (`toggleConsent` + `buttonLabel`): OFF → ON — waiting
  for friend → ON — waiting for friend consent → CONNECTING → LIVE ✓; FAILED
  label offers TAP RETRY and tapping retries instead of toggling off; peer
  turning off returns to waiting. Streaming still requires both consents in a
  joined lobby/match (`canStream` unchanged) — nothing streams pre-join.
- Toast: Android toast replaced by an in-app top banner (`UiLayout.toastZone`)
  disjoint from every lobby button; lobby right column re-spaced (host live
  row y .60, start .675–.76, paste .775–.83; guest live .64–.70), explanation
  shortened to two lines in the free band, bottom note moved below the buttons
  (screenshot had note text crossing LIVE ROOM CAMERA), camera-ON indicator
  line under the controls. Label shrink-to-fit keeps the full state readable.
- Tests: **4,758 JVM checks pass, 0 fail** (was 4,689; +69: mode/entry-path
  matrix, toggle/label/retry state machine, toast-zone disjoint from all lobby
  buttons, lobby rows fit ≤0.90 height, live/start disjoint, note band).
  No-dead-options audit: 187 actions, none missing.
- Skills (named proof): `gamedev-game-ui-ux`, `mobile-design-android`,
  `android-emulator-testing`, `android_app_release_acceptance_gate` (JVM audits
  here, phone-only paths labelled untested). No download needed.
- UNTESTED on real phones: Friend Far lobby toggle ON pre-join on his iQOO
  Neo10, consent exchange + live stream start when friend joins/consents,
  Public/manual/rematch lobby toggles, banner readability, lobby layout at his
  aspect, v2.5.0→v2.5.1 update data preservation. JVM tests prove logic only;
  nothing claimed fixed until Shahriar confirms.

---
# TagArena AR v2.5.0 — Build Report (2026-12-20)

APK: `TagArenaAR-v2.5.apk` — 15,803,438 bytes (~15.1 MB, real WebRTC native library,
ARM only), package `com.shahriar.tagarena`, version 2.5.0 (code 9), min Android 8.0
(API 26), target API 34, landscape.
SHA-256: `6760986e34f6d33fe4497e2bd0110cd968983f68a37fff6d9155c80cde5714ce`.
Same signing certificate as v1.0–v2.4 (SHA-256 `b0fa828b…a6e5e`, verified identical on
v2.4/v2.5 APKs; v2+v3 schemes verify) — installs over v2.3.0 keeping data (v2.4.0 was
built but never released; this amends it before publish).
Keystore/password local only, never uploaded/printed. NOT uploaded to GitHub by the
builder — parent publishes v2.5.0 and deletes v2.3.0. Old APK/intermediates deleted.

## v2.5 walk-around viewpoint (Shahriar's clarification)
"ami phone nia ghurle ar hatle friend ar room ar charpas phone a dekhte parbo — ami
aikhane hatle or ase pase ki ase dekhbo, ar oi hatle ghurle amar ase pase dekhbe ar
marte parbe." Turning AND walking HERE moves YOUR viewpoint around the friend's live
room; his turning/walking does the same around yours, independently, and shooting
works from that viewpoint.
- `ViewpointLogic` (pure Java): gyro heading/pitch (deadzone vs drift, pitch clamped)
  + accelerometer step detection (gravity-baseline peak, refractory/re-arm) with
  dead-reckoning (0.65 m stride, viewpoint clamped to a 3 m radius). Frame-rate-
  independent exponential smoothing (gamedev-camera-systems rule).
- One transform drives everything: live feed pan/zoom (walking forward zooms into his
  room), opponent avatar/person hit zones, cover objects + tap rects + cover-finder
  arrows, radar viewpoint dot, hit test + effective depth — so hits register from the
  current viewpoint, near objects parallax more than far ones.
- MORE cluster: WALK-AROUND ON/OFF, RECENTRE VIEW, WALK SENS LOW/NORMAL/HIGH; same
  options as tap-to-change pickers in Settings > More Options. Recentre also on live
  start and duel reset. Safety notice on first live match + status line + help page.
- Honest limit in-game: his cameras are fixed — walking shifts the viewpoint inside
  what they captured, cannot reveal behind furniture/walls, side gaps stay hatched,
  pixels never invented. ARCore pose NOT used (no ARCore dependency in this build;
  gyro+steps are the real sensors) — stated here, not claimed in-game.
- Battery: gyro/accelerometer at SENSOR_DELAY_UI, only in a live match with
  walk-around on; unregistered on pause/outside match.
- Tests: 4,512 JVM checks pass, 0 fail (was 4,361); no-dead-options 179 actions.
  New: heading/steps -> pan/zoom/parallax, radius clamp, recentre, hit-zone transform
  (hit at transformed centre, miss at old centre), toggle identity, sensitivity
  scaling, step detector (still=0, 5 footfalls=5), smoothing fps-independence,
  sensor gating, independent viewpoints.
- Skills (named proof): `gamedev-camera-systems` (exp smoothing, deadzone, clamped
  view/pitch), `gamedev-input-systems` (named actions, deadzone), plus v2.4 set below;
  `android_app_release_acceptance_gate` (phone-only paths labelled untested).
  No genuinely better motion-tracking skill in catalog search, so no download.
- UNTESTED on real phones: walking viewpoint feel/accuracy, step detection on his
  iQOO Neo10, gyro heading drift, feed pan/zoom while walking, hit registration from
  a walked viewpoint, battery drain with sensors on. JVM tests prove logic only.

## v2.5 additions — everything visible, completeness, realistic animation/sound/reload
- **Everything visible + synced** (`VisibleLogic`, STATE extended backward-compatibly):
  shield bubble around own view + opponent with HP/decay, SHIELDUP/DECOYUP events;
  grenade/throwable arcs with bounce + ground shadow + name label seen by BOTH players
  (GRENADE event, visual-only on receiver to avoid double damage); opponent held weapon
  sprite in hands + nameplate "weapon name", weapon switch feed, RELOADING label,
  muzzle flash + tracer from opponent position (SHOT event, 90 ms throttle), shot sound;
  CROUCHED/PEEKING/IN COVER labels, remote decoy hologram, dodge movement. Bots show
  held weapon + nameplate too.
- **Completeness:** voice chat over existing WebRTC (RECORD_AUDIO, explicit VOICE toggle
  consent, mic track muted until toggled, MIC LIVE indicator, honest toast if live room
  must restart); in-game QR camera scan (ZXing core 3.5.3 from Maven Central, audited:
  332 entries classes/META-INF only, no hooks/settings/js; JVM encode->decode roundtrip
  test); spectator mode (Practice SPECTATE BOTS — bots fight, player cannot fire/be hit);
  killcam replay (4 s snapshot ring, Result KILLCAM panel, killer name/weapon); match
  history (last 10 local, profile shows recent 3); achievements (local thresholds);
  8 emotes/quick signals synced with speech bubbles both sides.
- **123 weapons** (was 111): added boomerang, chakram, battle whip, stun baton, twin sai,
  blowgun, atlatl, harpoon gun, flare gun, air rifle, paintball marker, net launcher.
  Sprite sheet regenerated from Weapons.java (123 ids).
- **Realistic animation** (`AnimLogic`, families MAGAZINE/BOLT/LEVER/PUMP/CYLINDER/BOW/
  LAUNCHER/MELEE/BELT/ENERGY): reload pose driven by real reload progress (mag/cylinder/
  cell out then in, bolt/lever cycle, pump shell-by-shell pulses, bow draw, launcher
  breech, belt cover), switch holster/draw 420 ms, throw swing 480 ms, shield deploy
  overshoot, ADS blend to centre, recoil kick/decay, hit flinch, death fall, victory
  bounce. Interrupt rule: switching weapon cancels reload, ammo untouched. Opponent sees
  reload/switch/muzzle states via STATE/SHOT.
- **Reference-informed reload stages** (YouTube/manual study of real reloads per family —
  manual of arms, stage order, timing — reference study ONLY; no footage/audio/assets
  copied; original animation recreates the stages):
  - MAGAZINE: Mag release + drop -> Fresh mag indexed -> Seat + pull-test -> Bolt release.
  - CYLINDER: Cylinder out -> Ejector strike -> Speedloader in -> Cylinder closed.
  - BOLT: Bolt lift + back -> Fresh mag/round -> Bolt forward -> Handle down, locked.
  - LEVER: Lever down, eject -> Gate-load tube -> Lever up, chamber -> Locked.
  - PUMP: Chamber shell -> Tube shell-by-shell -> Pump forward -> Ready.
  - BOW: Nock arrow -> Draw -> Anchor -> Loose. LAUNCHER: Assemble round -> Insert +
    twist lock -> Cock + safety off -> Ready. BELT: Feed cover open -> Belt in tray ->
    Cover closed -> Charge handle. ENERGY: Cell out -> swap -> in -> Charged.
    MELEE: Grip -> Swing -> Recover -> Ready. Musket-class: prime pan, powder+ball,
    ramrod seat, return rod + cock (real 15-30 s scaled for gameplay, see below).
  Stage timing bounds per family (eject fast/speedloader slow, tube loading dominates,
  belt lay-in dominates, launcher assembly dominates); stage label shown near gun;
  stage sounds click/lock at stage boundaries.
- **Realistic sound + reload time** (`WeaponRealism`): per-weapon sound character matched
  to real type/calibre/action, original synthesis only (no copied recordings, incl. no
  audio extracted from reference videos — character/stage timing studied, audio recreated).
  New synthesized families: revolver crack, bolt deep boom, suppressed thump, musket
  rolling boom, crossbow clack, plus pistol/shotgun/sniper/heavy/auto/laser/plasma/rail/
  freeze/flame/bow/slash/taser/throw/launch; pitch by calibre (heavy/anti-materiel and
  musket lowest, pistol/SMG higher). Reload durations = realistic family times: pistol
  1.8 s, revolver 3.4 s (speedloader), derringer 2.8 s, SMG 2.2 s, rifle 2.4 s, battle/
  lever/hunting/air 2.8 s, bolt sniper/anti-materiel 3.4 s, other snipers 2.7 s, pump/
  lever/sawed/slug shotgun 4.6 s shell-by-shell, double barrel 2.7 s, belt LMG 5.8 s,
  minigun/gatling/HMG 7.0 s, launcher 4.2 s, mortar 5.0 s, missile/ATGM/MANPADS 5.5 s,
  crossbow 3.6 s, bow/slingshot/blowgun/atlatl/harpoon 1.6 s, throwables 1.1 s, future
  cell 2.0 s, historical 3.0 s, musket 6.0 s / flintlock-class 5.0 s (scaled down from
  real 15-30 s black-powder loading for gameplay — stated honestly). Balance compensated
  by generous magazines/reserves/damage/kill-refill; TTK tests pass.
  Honest wording: realistic approximation, original synthesis not recordings, animation
  follows the manual of arms for the full reload duration — not motion capture.
- **Tests:** 4,689 JVM checks pass, 0 fail; no-dead-options 187 actions, none missing.
  New coverage: viewpoint math, visible STATE sync/back-compat, grenade arc/bounce,
  shield alpha, emotes, killcam ring, history cap, achievements, animation families/
  stages/poses/interrupt, realism reload/sound/pitch for all 123, QR decode roundtrip.
- **Roadmap (no dead buttons):** online spectator (needs multi-subscriber relay),
  teammate revive in true team modes, more than 2 online humans, TURN fallback,
  ML-Kit pose, ARCore anchoring/depth, fuller Bangla strings.
- **UNTESTED on real phones:** live opponent room + dual camera + surround gaps,
  walk-around turning/walking viewpoint + step detection + gyro drift + hit registration
  from walked viewpoint, lobby player-count/ready/host-start, voice chat consent/mute/
  quality, QR camera scan on a real profile QR, shield/grenade/weapon/reload/muzzle/
  crouch/peek/decoy/emote visibility on both phones, reload animation/sound/timing
  realism per family, switch/throw/shield/hit/death/victory feel, spectator/killcam/
  history/achievements, name sync + chat delivery, update v2.3->v2.5 data preservation,
  UI/HUD overlap, FPS, battery/thermal, Night Mode/torch. Nothing claimed fixed until
  Shahriar confirms on his iQOO Neo10 (+ second phone for online paths).

---
## v2.4 skills used (named proof)
`gamedev-game-ui-ux`, `ui-ux-pro-max`, `ui_design_impeccable`, `mobile-design-android`
(HUD declutter/MORE cluster, lobby, overlap audits); `gamedev-camera-systems`,
`gamedev-godot-multiplayer` (camera/lobby patterns); `android-emulator-testing`,
`android_app_release_acceptance_gate` (JVM audits here — no KVM in VM — phone-only
paths labelled untested). Downloaded: WebRTC Android library
`io.github.webrtc-sdk:android:144.7559.15` from Maven Central (official WebRTC SDK
packaging) — audited contents (classes.jar + jni .so only, no agent-config/hooks),
ARM ABIs only shipped. No genuinely better camera/AR/lobby *skill* was found in the
installed catalog search, so no skill download.

## Flat-green room — root cause and fix
v2.3 `drawGame()` painted two OPAQUE green rectangles with PorterDuff SCREEN over the
whole GameView canvas. SCREEN only blends inside that canvas; the camera TextureView
is a separate view behind it, so opaque green simply covered the real room (night
AUTO triggered it in a dim room). Fix: night overlay alpha hard-capped translucent
(`CameraLogic.MAX_NIGHT_OVERLAY_ALPHA=64`, tested), tint via preview RenderEffect,
transparent GameView, centre-crop preview transform, real frame callbacks, honest
camera-off reason + RETRY CAMERA + labelled fallback. Live camera is the background
in Practice / Same Room / Friend Far / Public.

## Lobby + player count
Host selects 2/4/6/8 TOTAL players. Honest architecture: transport is 1v1 humans, so
online = 2 humans + host-simulated bot-fill (BOTSTATE/HITBOT sync), practice = you +
1–7 bots; selector is never dead, larger online-human counts are roadmap and labelled
in the lobby. Teams, bot-fill toggle, ready states, host START, auto-start toggle
default OFF (joining alone never starts — state machine unit-tested), invite/share +
paste-reply from lobby, rematch returns to lobby. Working Friend Far relay / friend
add / rematch / kill-refill / duel-reset / victory paths preserved + regression tests.

## Live Room (opponent's real room) + surround + dual camera + battery
WebRTC video-only (no mic), signalling chunked over existing ephemeral relay/direct
channel, STUN only; NAT failure = clear reason + retry + hologram fallback, never fake.
Explicit per-match consent BOTH sides, persistent "YOUR CAMERA IS LIVE" indicator,
one-tap CAMERA OFF, streams only in joined lobby/match, paused in background.
Surround: widest back lens (ultrawide when present) + front camera concurrently where
Camera2 concurrent sets allow (else clear single-camera message); viewer gyro/drag
look-around, compass with coverage %, hatched honest side gaps, front sector =
behind him fullscreen. Person-detection hit zones run on the feed (low-rate analysis).
Battery: start 640x360@15/400kbps, adaptive step up/down by battery/thermal/charging
with notice, QUALITY picker AUTO/SAVER/BALANCED/MAX, hardware encoding, front PiP
640x360@15, no camera/encoder outside match/background. Honest note in lobby/HUD.

## HUD/visuals
Primary FIRE/AIM/dodge/RELOAD/SWITCH/WEAPONS/COVER/SHIELD/SCAN/GRENADE/CHAT/PAUSE/MORE;
secondary CROUCH/DECOY/PING/NIGHT/TYPE/DUAL CAM/QUALITY/LIVE ROOM/CAMERA OFF in MORE
cluster. Single-line deduped feed in its own zone, score/timer/banner disjoint zones
(tested), dynamic scoreboard rows (up to 7 bots), shaded 3D-look crate/barrel/pillar/
barrier (no wireframe labels), hologram soldier with ground ring, person overlay with
name/HP on real opponent/feed.

## Tests
4,361 JVM checks pass, 0 fail (was 3,772). New: lobby state machine, camera layering,
HUD zones, live-room consent/signalling chunking/pan, battery quality steps,
concurrent-lens selection, surround sector/coverage/gaps. No-dead-options audit:
172 actions, none missing. Overlap audits all screens/aspects/scales pass.

## Honest untested (needs Shahriar's phones)
Real camera/person detection, two-phone WebRTC live room (NAT/bandwidth), dual
front+back concurrent capture, surround look-around, battery drain/thermal behaviour,
lobby with second phone, online bot-fill sync, gyro pan, torch, sound/vibration, FPS —
all untested on his iQOO Neo10 until he confirms. JVM tests prove logic only.

---
# TagArena AR v2.3.0 — Build Report (2026-12-20)

APK: `TagArenaAR-v2.3.apk` — 5,362,158 bytes (~5.1 MB), package `com.shahriar.tagarena`,
version 2.3.0 (code 7), min Android 8.0 (API 26), target API 34, landscape.
SHA-256: `50919ae748f80133e92433ccf9b6d5c1f28ce033f5dae70af39e210456a8b2f3`.
Signed with the SAME key as v1.0–v2.2 (certificate SHA-256 `B0:FA:82:8B:…:9A:6E:5E`
verified identical on v2.2 and v2.3 APKs; v2+v3 signature schemes verify), installs
over v2.2.0 keeping all data. Keystore + password stay local, never uploaded/printed.
Not uploaded to GitHub by the builder — parent publishes v2.3.0 and deletes v2.2.0.
Old APKs/intermediates deleted; only the v2.3 APK is kept locally.

## Skills used (named proof)
Applied already-installed best skills for this topic; no new download was needed:
- `gamedev-game-ui-ux`, `ui-ux-pro-max`, `ui_design_impeccable`, `mobile-design-android`
  — full redesign design system, weapon browser, overlap/clutter audits.
- `gamedev-game-feel`, `gamedev-game-visuals`, `gamedev-fps-shooter` — weapon effects,
  TTK table, hit/kill feedback, enemy/weapon artwork integration.
- `android-emulator-testing`, `android_app_release_acceptance_gate` — JVM tap-through/
  overlap audits here (no KVM in this VM), phone-only paths labelled untested.
Nothing external was downloaded for this build, so no new AI-Hulud audit was required.
All artwork/audio is original, generated by `tools/gen_assets.py` (kept in repo,
not in APK) and every generated file is loaded by the game.

## 1. Screenshot overlap — root cause and fix
Root cause: menu mode-card titles were centred in the card while subtitles were
painted separately at fixed screen-height fractions. On Shahriar's ~20:9 phone the
subtitle ascent crossed the title descent, so "AUTO PUBLIC • ONLINE" overlapped
"Anyone can join • internet needed" (same for PRACTICE).
Fix: `UiLayout.Btn` now carries its subtitle; `UiLayout.stacked()` lays title+subtitle
out as one centred block using realistic font metrics (ascent 0.92em, descent 0.28em,
0.9U gap, shrink-to-fit inside the card). Friend/chat/weapon rows, picker, splash and
hero use the same stacked layout. Bottom-nav label shortened to `UPDATE v2.3.0`
(wide settings row keeps `CHECK FOR UPDATE (v2.3.0)`).
Tests reproduce the old geometry failing, then assert every title+subtitle pair on
every screen is disjoint, inside its card and width-fitting at 4:3, 16:9 and 20:9.

## 2. Unique auto-generated names
Generated name = codename + 8-character suffix from 31 unambiguous symbols via
SecureRandom (~39.6 bits + codename): duplicates are practically impossible.
Existing installs whose name was never chosen (old codename-4digits format or a bare
common default like "hasan") are assigned a unique generated name on update; a name
the player typed themselves is NEVER overwritten (tracked by `nameChosen`).
Duplicate display names inside one room/public match get `(2)`, `(3)`… for that match.
Honest wording in-game: generated names carry a unique random code — there is no
global registry because there is no database. Tested: 100,000 generated names unique,
chosen names untouched, in-room dedupe.

## 3. Real game size — genuine assets only (no padding/junk)
APK grew 249 KB → 5,362,158 bytes purely from assets the game loads:
- Audio OGG (37 files, ~3.30 MB in APK): 3 original stereo music loops
  (menu/battle/night, switches with game state) + 34 layered SFX via SoundPool,
  distinct sound per weapon family/kind/effect; synth only as load-failure fallback.
- Artwork (17 files, ~1.28 MB): menu/splash/arena-day/arena-night/victory/defeat
  scenes, 8-frame enemy animation sheet, 111-weapon sprite sheet (browser cards +
  in-game gun), pickup icons, hero character, logo/launcher art.
- Fonts (~0.62 MB): Noto Sans Display Bold (titles), Noto Sans Bold (body),
  Noto Sans Bengali Bold (Bangla text) — open-licensed, bundled in assets.
- Code (~0.15 MB dex) + manifest/resources (~0.01 MB).
Bitmaps decode lazily/downsampled (Art.java) so performance stays smooth.

## 4. Arsenal — 111 functional weapons
Honest scope: literally every individual model ever made is not feasible; every
weapon type, era and major model family is represented, with generic/original names
where trademark risk exists. Each weapon has distinct stats, category, effect
(burn/stun/EMP/knockback/slow/smoke/flash), sound and sprite; balanced TTK vs 500 HP;
generous ammo (reserve ≥ 4 magazines); any kill refills ALL 111 weapons for both
players. Categorised browser + in-game wheel: 11 categories + ALL, search by
name/type/effect, paging (12 cards/page, 10 pages), sprite cards, empty state.
Effects apply to bots and (via EFFECT message) to the online opponent; burn ticks
damage over time. Automated tests: every weapon stats/damage/reload/ammo/TTK,
category sums, search/filter/paging, browser zero-overlap, kill-refill all.

- **MELEE (15):** Knife / Melee, Knight Sword, Katana, Battle Axe, War Spear, Spiked Mace, Dagger, War Hammer, Battle Staff, War Club, Rapier, Scimitar, Trident, Nunchaku, Halberd.
- **HISTORICAL (13):** Crossbow, Bow, Slingshot, Musket, Flintlock Pistol, Blunderbuss, Longbow, Hand Cannon, Recurve Bow, Compound Bow, Pistol Crossbow, Repeating Crossbow, Pepperbox Revolver.
- **PISTOLS (8):** Pistol, Revolver, Machine Pistol, Heavy Pistol, Compact Pistol, Burst Pistol, Derringer, Target Pistol.
- **SMGS (7):** SMG, Micro SMG, Tactical SMG, Heavy SMG, PDW, Suppressed SMG, Classic SMG.
- **RIFLES (12):** Assault Rifle, Battle Rifle, Carbine, Burst Rifle, Lever Rifle, Bullpup Rifle, AK-Style Rifle, M16-Style Rifle, G36-Style Rifle, AUG-Style Bullpup, FAMAS-Style Bullpup, SCAR-Style Rifle.
- **SNIPERS (7):** Sniper Rifle, DMR, Anti-Materiel Rifle, Scout Rifle, Hunting Rifle, Bolt-Action Sniper, Semi-Auto Sniper.
- **SHOTGUNS (8):** Shotgun, Pump Shotgun, Auto Shotgun, Double Barrel, Slug Shotgun, Lever Shotgun, Sawed-Off Shotgun, AA-12 Style Auto Shotgun.
- **HEAVY (7):** LMG, Minigun, Flamethrower, Squad Automatic, Gatling Gun, GPMG, Heavy Machine Gun.
- **LAUNCHERS (11):** Grenade Launcher, Missile Launcher, Rocket Launcher, Mortar, Recoilless Rifle, Airburst Launcher, RPG Launcher, Guided AT Missile, MANPADS Launcher, Underbarrel Grenade Launcher, Napalm Launcher.
- **FUTURE (13):** Railgun, Laser Gun, Freeze Gun, Plasma Rifle, Plasma Pistol, EMP Blaster, Tesla Arc Gun, Sonic Blaster, Gravity Cannon, Ion Cannon, Photon Rifle, Cryo Cannon, Acid Sprayer.
- **THROWABLES (10):** Frag Grenades, Smoke Grenades, Flash Grenades, Incendiary Grenades, Throwing Knives, Taser / Stun Gun, Shuriken, Molotov Cocktails, Sticky Grenades, EMP Grenades.

## 5. Full visual redesign
New design system: deep-navy/cyan/gold identity matching the approved logo, bundled
display/body/Bangla typography, glass panels with highlight + shadow, kicker headers
with gradient rule, artwork backgrounds on every menu screen, hero character,
animated entrances/transitions/button press, weapon-wheel stagger, damage/kill
feedback, enemy animation frames, result victory/defeat artwork. Every screen
(menu, profile, QR, friends, chat, weapons, settings, pickers, HUD, pause,
victory/defeat, update, help, HUD editor) uses the same components; automated
overlap/on-screen/tap-through audits pass at 4:3/16:9/20:9.
UI/design verdict is Shahriar's call after seeing it on his phone.

## Tests
`./build.sh`: **3,772 pass, 0 fail** (was 2,878). No-dead-options audit: 156 actions
checked, none missing. Badging: versionCode 7 / versionName 2.3.0. Signature v2+v3
verify, same certificate as v2.2.0, so in-game update check from v2.2.0 finds v2.3.0
and Android installs over it keeping data.

## Honest untested (needs Shahriar's phone / second phone)
Menu/UI/animation look and text fit on his actual phone; gyro-off aim stillness;
bullets hitting; HUD clutter; online/Auto Public/Friend/LAN hotspot with a second
phone; name auto-sync and chat delivery end-to-end; update download/install + data
preservation; camera/person detection; dark-room Night Mode/torch; QR share sheet;
new weapon feel/effects/sounds; enemy animation; music/SFX balance; FPS with the
larger assets; launcher icon/splash/menu artwork on his launcher/display.
Nothing above is claimed fixed until he confirms on his phone.
