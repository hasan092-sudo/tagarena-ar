# TagArena AR v1 — Build Report (2026-12-19)

APK: `TagArenaAR-v1.apk` — 78,325 bytes (~77 KB), package `com.shahriar.tagarena`,
version 1.0 (code 1), min Android 8.0 (API 26), target API 34, landscape.
Signed with a dedicated release key (`tagarena.keystore` beside the APK; password in
`.keystore-pass`, chmod 600 — keep both for future updates, never share).
Not uploaded/published anywhere. Only this one APK kept; intermediates deleted.

## Skills used (named proof)
- `gamedev-router` — stack choice: native Android Java + Camera2 + custom Canvas HUD
  (deliverable/testable here; no engine dependency).
- `gamedev-fps-shooter` — weapons as data, TTK table generated in tests and used to
  balance (pistol/shotgun/crossbow/bow/laser/flame/freeze retuned from the table),
  scheduled fire-rate clock, headshot multipliers, range falloff, ADS zoom scaling.
- `gamedev-game-ui-ux` — anchored HUD corners, safe margins, screen stack
  (menu/setup/connect/settings/loadout/help/game/pause/result), size/opacity options.
- `gamedev-game-feel` — trauma screen shake, recoil kick, muzzle flash, hitmarker,
  damage-number pops, low-HP pulse; shake can be turned off in settings.
- `android-emulator-testing` — no KVM/emulator in this VM (not retried); JVM logic +
  tap-through tests here, hardware paths labelled untested for Shahriar's phone.
- No external dependencies downloaded (nothing to audit for poisoned agent config/hooks);
  all networking/audio is hand-written standard protocol code.

## What works in v1 (implemented + logic-tested)
- Practice solo: 1–3 hologram bots that move, telegraph and shoot back; Easy/Normal/Hard;
  Team Elimination (best of 3) and Deathmatch (first to 5 tags); rounds, scoreboard,
  MVP, rematch, local stats (matches/wins/tags/best streak, phone-only).
- Camera view (Camera2) with graceful hologram-room fallback if camera denied/absent.
- ALL 18 weapons functional with distinct behaviour: Pistol, Revolver, SMG, Assault Rifle,
  LMG, Shotgun (8 pellets), Sniper (scope), DMR, Crossbow + Bow (projectiles),
  Grenade Launcher (arc+splash), Missile Launcher (lock-on homing + big splash),
  Minigun (spin-up), Railgun (hold-to-charge piercing), Laser (beam), Freeze (beam+slow),
  Flamethrower (cone), Knife (close-range melee). Weapon wheel, 2-weapon loadout + switch,
  reload, recoil/muzzle flash/tracers/particles, synthesized sounds + music, vibration.
- Scan-floor pickups: ammo, missiles, medkit, armor, grenades (tap crate to collect).
- Low-life cover finder (Shahriar's follow-up): below 170 HP — red edge pulse + heartbeat,
  green arrows + distance (m) to nearest 2 cover points, cover crates glow, scan-floor
  gives medkit first and the medkit crate is enlarged/highlighted. Same-room mode:
  direction prompt to wall/furniture side + one-tap deployable shield.
- Cover system: tap crate or COVER button (-70% damage, hold AIM to peek -35% and fire),
  CROUCH (-30%), deployable SHIELD (-80%, 6 s, limited count).
- Killstreaks (3=UAV reveal+assist, 5=extra armour/shield, 7=missile rain), perks
  (Fast Reload / Extra Armour / Silent / Swift Dodge / Medic), grenade types
  (frag/smoke/flash), decoy hologram, ping markers, quick-chat, weapon colour choice,
  flashlight/night mode (camera torch when available, brightening fallback).
- Same-room LAN: host room code, friend joins by code on same WiFi/hotspot
  (UDP broadcast discovery, direct UDP P2P). Share-invite via Android share sheet.
- Online far, NO database/account: 6-char room code; ephemeral signaling only via public
  MQTT relay topics (QoS0, nothing stored) + STUN public-address discovery + UDP
  hole-punching, then direct peer-to-peer game packets. Manual invite-code mode needs
  no server at all (share code via any app, paste reply). Opponent = hologram avatar
  driven by their dodge joystick; hits/state/chat/ping/flash/smoke/markers synced;
  ping (ms) shown; reconnect button in pause. Failures show the real reason + retry path.
- Settings (all wired, saved on phone): name, aim sensitivity slider, fire-button side
  (left-handed), sound, vibration + power, shake, gyro aim, person-detect beta,
  language Bangla/English (main menus/HUD translated), crosshair style/colour,
  HUD size/opacity, auto-fire, aim-assist strength, SFX/music volume, FPS counter,
  colourblind mode, damage numbers on/off, graphics quality (particle density).

## Tests run here (results in test-output.txt)
- 137 JVM unit/logic checks PASS, 0 fail: 18 weapons unique/kinds, damage/headshot/
  falloff/splash, armor absorb, ammo/reload, TTK table for every weapon, round/match
  winner, room-code generation/validation (500 codes), invite encode/decode roundtrip,
  pickup bias, MQTT packet encoding, STUN XOR-MAPPED-ADDRESS parsing (synthetic packet),
  cover-reduction values, killstreak rewards, perk factor.
- Tap-through: all 62 UI actions across every screen hit-test at button centre
  (58 layout buttons + weapon grid), and build script verifies every action has a
  handler in MainActivity (no dead options check).
- APK verified: apksigner v2+v3 signatures valid; aapt2 badging package/version/permissions.
- Screenshots: not possible here (no emulator/KVM, Android Canvas cannot render on JVM);
  HUD layout is coordinate-tested only. First phone run is the visual check.

## Honest untested list (until Shahriar's iQOO Neo10 + a second phone confirm)
- Camera preview orientation/quality and person-detection hit accuracy (skin-tone
  heuristic, labelled beta in-game; can be turned off for hologram-avatar mode).
- Far-online P2P end-to-end (this VM blocks UDP entirely — even loopback — and cannot
  reach STUN/MQTT relays, so transport is protocol-implemented but NOT live-tested here).
  Some mobile networks (symmetric NAT) will block direct P2P; game then shows the reason
  and suggests WiFi/manual invite. A TURN relay would fix those networks (roadmap).
- LAN discovery on real WiFi/hotspot, gyro aim feel, camera torch, music/sound balance,
  vibration strength, Bangla font rendering, performance/FPS on the phone.

## Roadmap (not shown as buttons in v1 — no dead options)
QR-code join (invite text/code works now), voice chat, up to 8 players / FFA / team
revive (v1 multiplayer is 1v1), TURN relay fallback for blocked networks, full Bangla
translation of every string, character skins, achievements screen, ML-Kit pose-based
person detection upgrade, ARCore plane-anchored cover/avatar.
