# TagArena AR v2.0.0 — Build Report (2026-12-19)

APK: `TagArenaAR-v2.0.apk` — 218,112 bytes (~213 KB), package `com.shahriar.tagarena`,
version 2.0.0 (code 3), min Android 8.0 (API 26), target API 34, landscape.
SHA-256: `b1d059ab5ef7f5e9ed4bc84114c07f2d8a4cd857ccdde7b96abd79086540217c`.
Signed with the SAME key as v1.0/v1.1 (certificate SHA-256 digest
`b0fa828b…a6e5e` verified identical on v1.1 and v2.0 APKs), installs over v1.1.
Keystore + password stay local (chmod 600), never uploaded, never printed.
Not uploaded to GitHub by the builder — parent publishes v2.0.0 and deletes v1.1.0.
Old APK and intermediates deleted; only the v2.0 APK is kept locally.

## Skills used (named proof)
Searched the installed catalog first (gamedev, UI/UX, MQTT/networking, sensors/camera,
audio, release testing). All relevant best skills were already installed — **no download
was needed**, so nothing external had to be audited/installed:
- `gamedev-router` — kept native Android Java + Camera2 + Canvas, no engine migration.
- `gamedev-fps-shooter` — hit registration end-to-end, weapons-as-data, TTK table in tests,
  fire-time aim-assist magnetism, tracer-to-crosshair.
- `gamedev-game-ui-ux` + `ui-ux-pro-max` + `ui-ux-design-system` + `mobile-design-android`
  + `ui_design_impeccable` + `canvas-design` — premium decluttered HUD/UI redesign, type/
  spacing system, safe areas, automated text/button overlap audits, original logo/splash.
- `gamedev-game-feel` + `gamedev-game-visuals` + `gamedev-camera-systems` — effects lifecycle,
  detailed original gun/hologram-enemy visuals, particles, animation easing.
- `gamedev-audio-design` — synthesized SFX set expanded (shield block, refill, round,
  connect, headshot), per-play pitch variation, music pause on background.
- `android-emulator-testing` + `android_app_release_acceptance_gate` — acceptance checklist
  below built from every reported defect; JVM tests + tap-through here, phone-only paths
  labelled untested (no KVM/emulator in this VM, not retried).
- Zero external dependencies; all art is original vector/Canvas drawing, all sound is
  synthesized, no copied assets, no fake/demo features.

## Root causes + fixes (Shahriar's v1.1 verdict)
1. **Gyro OFF but aim auto-moved.** Two causes: (a) aim-assist magnetism pulled the
   crosshair toward enemies every frame regardless of gyro; (b) gyro offsets were retained
   when toggled off. Fix: assist is now fire-time hitbox magnetism only and never moves the
   crosshair; `AimState.setGyro(false)` zeroes offsets, sensor listener is unregistered
   when off (and on pause), `aimX/aimY` ignore gyro when off. Gyro toggle also in Pause.
2. **Not a single bullet hits.** Hitbox and drawn enemy used different geometry (zoom
   scaling, aspect), assist fought the player, no tracer feedback. Fix: one aspect-correct
   geometry (`GameLogic.hitbox/hitTest`) shared by drawing and hit tests, 1.30× generous
   padding, correct head circle, fire-time assist snap, tracer line to the exact shot
   point, hitmarker + damage number + hit sound on every real hit. Simulated shots at
   centre/edge/head hit and clear misses miss at 4:3, 16:9 and 20:9 (tested).
3. **Online did not work.** Direct UDP hole-punching alone fails on symmetric-NAT/mobile
   networks. Fix: direct P2P still preferred, plus **automatic game-data relay over
   ephemeral MQTT topics** (QoS0, non-retained, nothing stored, no account/database) that
   starts alongside signaling for Friend Online + Auto Public; 6 broker endpoints incl.
   TLS 8883 fallbacks; unique message ids + de-duplication so direct+relay never
   double-apply; transport (DIRECT/RELAY/LAN) shown in HUD; clear status/reasons,
   reconnect, mid-match internet-loss notice. Friend/Public labelled ONLINE, Practice
   OFFLINE, Same Room "no internet needed" (hotspot instructions in UI).
4. **Text overlap + cluttered screen.** Full HUD/UI redesign: compact score/mode/timer
   panel, feed capped at 2 short lines clear of buttons, smaller secondary controls,
   right-side cluster, help split into 2 pages (was overflowing the screen), result/public/
   connect layouts re-spaced. Automated audits: every screen's buttons pairwise
   non-overlapping and on-screen; HUD defaults (right + left-handed) non-overlapping at
   4:3/16:9/20:9 × 3 HUD sizes. Detailed original gun (barrel/magazine/grip/vents/sight)
   and hologram enemy (visor, armour, core, shadow, gradient).
5. **Barrier/hide blocked both sides.** Cover blocked the owner's own fire; shield was a
   flat timed reduction. Fix: own fire is **never** blocked; shield is front-only with
   320 HP, 85% frontal block, flank/rear bypass, destructible, 8 s, HP bar shown;
   cover 55%/peek 30%/crouch 25% — reduction only, never immunity. Direction tests pass.
6. **Ammo far too little.** Magazines/reserves roughly 2–5× (AR 40/400, SMG 45/450,
   LMG 100/600, Minigun 200/1000, Sniper 6/60, Missile 2/12…); every weapon reserve ≥5
   magazines; bigger scan/emergency grants.
7. **Deathmatch time too short.** Default **10 min**, selectable 5/10/15/Unlimited in
   Practice, Connect and Auto Public; timer in HUD; most tags at time-up wins. No
   first-to-5 cutoff. Friend/Public use the same selectable time (host's choice syncs).
8. **Kill refills both.** Any kill refills **both** players' ammo to full (local +
   `REFILL` message), grenades topped up, on-screen confirmation.
9. **Duel instant reset.** On any death both players reset fully (HP/armour/ammo/
   grenades/position/cover/shield/effects/projectiles) and the next round starts at once.
10. **Logo.** Final approved design (`logo-game.webp`, Shahriar previewed the options and
    approved this game-icon version with "Done"): hologram soldier locked in a premium
    cyan crosshair+tag, red target dot, metallic sheen, deep navy. Embedded as bitmap so
    launcher icon (adaptive foreground padded into safe zone + round icon), splash,
    main-menu lockup and README `logo.png` (512 px) all match exactly; verified
    crisp/recognisable at 48 px (soldier + red dot + crosshair readable). Previous
    logo-final and old magenta logos removed everywhere; all other logo files deleted,
    only `logo-game.webp` kept as source. Menu background matched to the logo's deep navy.
11. **No internet.** Public/Friend show clear NO INTERNET state with retry (SEARCH AGAIN /
    HOST PUBLIC NOW / re-tap HOST/JOIN), never hang silently; Practice fully offline;
    Same Room works with zero internet via one phone's hotspot + LAN room code
    (discovery announcement encode/parse unit-tested). Every mode labelled
    Online / Offline / No-internet on the menu and setup screens.

All v1.1 features kept working: 18 weapons, cover finder, HUD editor (layout version
bumped to TAHUD2 so the new decluttered defaults apply), Auto Public, Night Mode,
killstreaks/perks/grenades/decoy/quick-chat, full settings, LAN + manual invite.

## Tests (test-output.txt)
- **1,522 JVM checks PASS, 0 fail** (was 225): all prior suites plus v2 regressions —
  gyro-off zero drift over 100 samples; hitbox centre/edge/head/miss/assist at 3 aspects;
  relay topics, message dedupe bounds, broker/TLS list; LAN hotspot announcement
  roundtrip/rejection; every-screen button overlap + on-screen audit; HUD overlap audit
  (both handedness × 3 aspects × 3 sizes); shield front/flank/rear/destroy/expire,
  own-fire-never-blocked; ammo sizes + full-refill; DM time options/clock; every weapon
  sane + damaging; dm_time/help_page/gyro-pause/menu-label presence.
- Tap-through: every button on every screen hit-tests at its centre (in the 1,522).
- Build-time no-dead-options check: **99 actions** verified handled in MainActivity.
- APK: apksigner v2+v3 valid, badging v2.0.0/code 3, adaptive icon in badging,
  certificate digest identical to v1.1.
- Final logo verified at 512 px and 48 px (crisp, recognisable); APK contents checked
  for logo/launcher resources; no old logo references remain in src/res/README.
- Screenshots of gameplay: not possible here (no emulator/KVM; Android Canvas cannot
  render on JVM). Layout is coordinate/overlap-tested; phone run is the visual check.

## Zero-defect QA checklist (pass = verified here, phone = needs his phone)
| Area | Result |
|---|---|
| Splash → menu, tap-skip, back | PASS (logic) / phone visual |
| Menu mode labels Online/Offline/No-internet | PASS |
| Practice setup (bots/difficulty/mode/time), start | PASS (tap-through) |
| Connect (LAN/online/manual), host/join/cancel/back | PASS (logic) / phone+2nd phone |
| Auto Public searching/hosting/joining/failed/reconnect | PASS (protocol) / phone+2nd phone |
| No-internet states + retry (public/friend), offline practice/LAN | PASS (logic) / phone |
| HUD editor drag/resize/opacity/presets/reset/save | PASS |
| Settings + More Options (every toggle/slider) | PASS (tap-through + handlers) |
| Loadout/perk/colour, weapon wheel, quick-chat | PASS |
| All 18 weapons fire/damage/ammo/reload | PASS (logic) / phone feel |
| Pickups (scan/collect/auto-collect), perks, killstreaks, grenades, decoy, ping | PASS (logic) |
| Cover/crouch/shield directions, low-life finder | PASS (logic) / phone |
| Night Mode detector/exposure/NV/torch logic | PASS (logic) / dark-room phone |
| Pause/resume/restart/quit/rematch/back paths | PASS (logic) |
| Gyro on/off, aim assist, hit registration | PASS (logic) / phone feel |
| Deathmatch timer, duel reset, kill refill | PASS (logic) |
| Rapid tapping guard, connecting guard, dialog guards | PASS (logic) |
| Permission-denied / no-camera fallback room | PASS (logic) / phone |
| Aspect ratios 4:3 / 16:9 / 20:9 overlap audits | PASS |
| Long-session bounds (particles/texts/feed/dedupe) | PASS |
| Sound/music/vibration wiring | PASS (logic) / phone balance |
| Adaptive icon + splash + menu logo | PASS (rendered preview) / launcher phone |
| Online end-to-end (relay + direct), LAN hotspot join | **PHONE ONLY** — see below |

## Honest untested list (only his phone can prove these — not claimed fixed)
- All v1.1-reported bugs on his actual iQOO Neo10: gyro-off aim stillness, bullets
  hitting, online connecting, screen clutter/overlap, shield/cover behaviour, ammo feel.
- Online end-to-end with a second phone/network: MQTT relay transport, direct hole-punch,
  Auto Public matchmaking, LAN hotspot discovery/join on real WiFi.
- Camera preview/person-detection accuracy, dark-room Night Mode/torch/exposure, gyro
  feel, sound/music balance, vibration, FPS, launcher icon rendering on his launcher.
- Relay depends on public MQTT brokers being reachable from his network; if all are
  blocked the game shows the reason and Same Room/manual invite remain.

## Roadmap (not shown as buttons — no dead options)
QR-code join, voice chat, up to 8 players / FFA / team revive (multiplayer is 1v1),
ML-Kit pose detection, ARCore anchoring, full Bangla translation.
