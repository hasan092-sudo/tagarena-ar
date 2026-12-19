# TagArena AR v2.4.0 — Build Report (2026-12-20)

APK: `TagArenaAR-v2.4.apk` — 15,446,740 bytes (~14.7 MB; grew from 5.1 MB because of the
real WebRTC native library, ARM only), package `com.shahriar.tagarena`, version 2.4.0
(code 8), min Android 8.0 (API 26), target API 34, landscape.
SHA-256: `7071e216f5902daaca32927005b1d18345f2ebc2f3b1f0a6ee57b1a2e384a862`.
Same signing certificate as v1.0–v2.3 (SHA-256 `b0fa828b…a6e5e`, verified identical on
v2.3/v2.4 APKs; v2+v3 schemes verify) — installs over v2.3.0 keeping data.
Keystore/password local only, never uploaded/printed. NOT uploaded to GitHub by the
builder — parent publishes v2.4.0 and deletes v2.3.0. Old APK/intermediates deleted.

## Skills used (named proof)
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
