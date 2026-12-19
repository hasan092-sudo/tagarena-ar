# TagArena AR v1.1.0 — Build Report (2026-12-19)

APK: `TagArenaAR-v1.1.apk` — 94,709 bytes (~93 KB), package `com.shahriar.tagarena`,
version 1.1.0 (code 2), min Android 8.0 (API 26), target API 34, landscape.
Signed with the SAME dedicated release key as v1.0 (certificate SHA-256 digest verified
identical on both APKs), so it installs over v1.0. Keystore + password stay local beside
the APK (chmod 600), never uploaded, never printed. Not uploaded to GitHub by the builder —
parent publishes v1.1.0 and deletes the v1.0.0 release. Old v1 APK and intermediates deleted;
only the v1.1 APK is kept locally.

## Skills used (named proof)
- `gamedev-router` — kept the native Android Java + Camera2 + Canvas stack; single-activity
  refinement, no engine migration.
- `gamedev-fps-shooter` — weapons-as-data retained; ammo economy redesigned so basic ammo
  can never dead-end while special ammo stays scarce (grant/cooldown/emergency rules tested).
- `gamedev-game-ui-ux` — safe-area insets applied to menus/HUD, anchored readouts, screen
  stack (menu/public/editor/settings/pause/result), default HUD overlap audit at 4:3, 16:9
  and 20:9, draggable HUD with hit areas following the saved layout.
- `gamedev-game-feel` — trauma shake now has one owner (`EffectsState`), smooth sine shake
  (no per-frame random jitter), decay to exactly zero, full stop on victory/defeat/pause/
  menu/activity-pause; button press feedback, eased screen/weapon-wheel/result animation.
- `ui_design_impeccable` — audit/polish pass: contrast, spacing, label fitting (text shrinks
  to button width), no clipped prompts, consistent original hologram UI, no copied assets.
- `android-emulator-testing` — no KVM/emulator in this VM (not retried); JVM logic +
  tap-through tests here, hardware paths labelled untested for Shahriar's phone.
- No external dependencies; all art is original Canvas drawing, all sounds/music are
  synthesized in code, no copied assets, no fake/demo features.

## v1.1 fixes and features
1. **Screen shaking after victory → exit: root-caused and fixed.** Trauma only decayed
   inside active gameplay but shake was drawn on every screen, so the last trauma value
   froze forever on result/menu. Now `GameLogic.EffectsState` owns trauma/recoil/low-HP
   pulse/heartbeat/vibration; `frame()` ticks it every frame and force-resets it whenever
   gameplay is not active; victory/defeat, pause, quit, cancel, back, touch-cancel and
   activity-pause all call `stopEffects()` which also cancels the vibrator. No victory
   vibration. Shake is drawn only during active gameplay, with smooth summed sines.
   Delayed round/respawn callbacks are generation-guarded so quitting mid-delay cannot
   resurrect a match. Regression tests prove zero state after victory/inactive tick.
2. **Ammo never dead-ends.** Scan-floor guarantees ammo when basic ammo is low/empty (even
   at low HP) and guarantees missiles/special ammo when empty; ammo crates grant ≥2 magazines
   when low and top every basic weapon's reserve up to at least one magazine; emergency
   ammo (half magazine) arrives automatically at zero basic ammo and reloads; scan cooldown
   drops to 1.2 s when empty; a waiting pickup crate auto-collects after 8 s and the SCAN
   button collects it instead of doing nothing; clear LOW/NO AMMO HUD prompts; knife always
   available. Special ammo (missile/grenade-launcher/railgun/sniper) stays scarce.
3. **HUD layout editor** (Settings, More Options, and Pause): drag all 17 gameplay controls
   (fire, aim, reload, switch, weapons, grenade, grenade type, cover, crouch, shield, decoy,
   ping, chat, pause, night, joystick, scan) anywhere in a preview with mock HP/score/ammo
   readouts, per-button size + opacity, left-handed preset, reset-to-default, saved on phone.
   Hit-testing uses the exact saved rectangles; drag is clamped to the safe area.
   Default layout audited: zero pairwise overlaps at 4:3/16:9/20:9, ammo/HP/score readouts
   clear of buttons, feed/chat/pause/streak no longer collide.
4. **UI/interface/animation polish:** eased screen transitions, button press shrink/highlight,
   animated menu, weapon-wheel stagger, victory pop + confetti, animated public-lobby pulse,
   pickup pulse, label auto-fit, safe-area-aware layout, deterministic smooth shake.
5. **Auto Public mode:** one tap from the menu. Searches ephemeral public-room announcements
   (non-retained MQTT topic, 10 s expiry, nickname/mode/room code only), shows the open-room
   list, auto-joins the first suitable room after a short grace window (tap any room to join
   it directly), otherwise hosts publicly, republishes its announcement every 3 s and
   auto-starts when someone joins. Searching/hosting UI with elapsed time, mode toggle,
   SEARCH AGAIN, HOST PUBLIC NOW and CANCEL; failed rooms are excluded on retry; real error
   reasons with retry/manual fallbacks; reconnect via Pause. Still no database/account —
   game data remains direct peer-to-peer after signaling.
6. **Night Mode (real, nothing fake):** NIGHT HUD button + Pause + Settings toggle
   (OFF/AUTO/ON, saved; default AUTO). Darkness is detected from sampled preview luminance
   with EMA smoothing, sustained-dark/bright timing and hysteresis; AUTO enables night
   vision in a dark room, OFF shows a "tap NIGHT" prompt. Night vision = GPU preview colour
   transform (API 31+) plus screen-blend brightness/gamma lift, green NV tint, scanlines and
   vignette; Camera2 AE exposure compensation boost, and manual ISO + exposure-time boost
   where the device exposes manual sensor control (clamped to device ranges, disabled while
   torch is on to avoid blow-out); real torch/flashlight control with honest fallback message
   and screen glow if no flash unit; glowing hologram enemies, pickups and cover markers;
   optional dim-red HUD; live light-level readout. State saved on phone.

Everything from v1.0 remains: practice bots, 18 weapons, low-life cover finder, LAN +
room-code/manual-invite P2P, killstreaks/perks/grenades/decoy/quick-chat, full settings.

## Tests run here (results in test-output.txt)
- **225 JVM checks PASS, 0 fail** (was 137): all v1.0 weapon/TTK/room/invite/MQTT/STUN/
  cover/killstreak checks, plus v1.1 regressions — effects zero after victory/inactive tick,
  trauma decays to exactly zero; ammo guarantees over 200 randomized scans, grant/emergency/
  cooldown rules, 30 drain→scan→reload cycles never dead-end; HUD defaults overlap-free at
  three aspect ratios, dragged-button hit-testing, safe-area clamping, size/opacity clamps,
  serialize/parse roundtrip, left-handed preset, reset; Auto Public announcement
  encode/decode/expiry/closed/bad-payload, room selection (expired/own excluded, dedupe,
  mode preference, failed-room exclusion); Night Mode mode-state logic, darkness detector
  sustain/hysteresis/flicker rejection, exposure/ISO/exposure-time clamping, NV pixel lift,
  red-HUD palette.
- Tap-through: **96 UI buttons** across every screen (menu, public lobby, HUD editor,
  practice, connect, host-wait, settings ×2, loadout, weapon grid, pause, result, help)
  hit-test at centre with no overlap stealing the tap.
- Build-time no-dead-options check: **95 actions** verified handled in MainActivity,
  including dynamic `weapon_*`, `quickchat_*`, `cover_*`, `public_join_*`, `hudctl_*`.
- APK verified: apksigner v2+v3 valid; aapt2 badging package/versionCode 2/versionName
  1.1.0/permissions; signing certificate digest identical to v1.0.
- Screenshots: not possible here (no emulator/KVM; Android Canvas cannot render on JVM).
  Layout is coordinate/overlap-tested; first phone run is the visual check.

## Honest untested list (until Shahriar's iQOO Neo10 + a second phone confirm)
- The three phone-reported v1.0 bugs on his actual device (shake-after-victory, ammo refill,
  HUD arrangement) — logic-fixed and regression-tested here, phone verdict still needed.
- Auto Public end-to-end matchmaking (needs two phones/networks; this VM blocks UDP and
  cannot reach MQTT/STUN relays, so transport is protocol-implemented and unit-tested, not
  live-tested). Some mobile networks (symmetric NAT) may block direct P2P; the game shows
  the reason and offers retry/WiFi/manual invite. TURN relay remains roadmap.
- Real dark-room night-vision performance: darkness thresholds, exposure/ISO boost, torch
  brightness and NV visibility on his phone in a lights-off room.
- Camera preview/person-detection accuracy, LAN discovery on real WiFi/hotspot, gyro feel,
  music/sound balance, vibration strength, Bangla rendering, FPS on the phone.

## Roadmap (not shown as buttons — no dead options)
QR-code join, voice chat, up to 8 players / FFA / team revive (multiplayer is 1v1),
TURN relay fallback, full Bangla translation, ML-Kit pose detection, ARCore anchoring.
