# TagArena AR

A real-room augmented-reality tag shooter for Android, engineered by **Shahriar Hasan**.

Point your phone camera at your room, aim with the crosshair, and tag your opponent —
in the same room, or from far away online. **No account and no database:** players connect
directly phone-to-phone with a room code or invite code, and nothing is stored on a server.

## Features

- **18 weapons**, each with distinct behaviour: Pistol, Revolver, SMG, Assault Rifle, LMG,
  Shotgun (pellet spread), Sniper (scope zoom), DMR, Crossbow, Bow, Grenade Launcher,
  **lock-on homing Missile Launcher**, Minigun (spin-up), Railgun (charge shot), Laser Gun,
  Freeze Gun, Flamethrower and Knife melee. Weapon wheel, 2-weapon loadout, reloads,
  recoil, tracers, synthesized sound and vibration.
- **Low-life cover finder:** when health drops, arrows and distances point to the nearest
  hiding place, cover glows, medkits highlight first, and a one-tap deployable shield,
  crouch and peek help you survive.
- **Modes:** solo Practice against 1–3 hologram bots (3 difficulties), Team Elimination
  (best of 3), Deathmatch, scoreboard, MVP and rematch.
- **Auto Public:** one tap searches for an open public room and auto-joins it, or hosts
  publicly and auto-starts when someone joins. Public rooms are announced ephemerally
  (seconds only, then they expire) — still no account and no database. Nickname and
  quick-chat only.
- **Night Mode:** night vision for dark rooms — AUTO darkness detection from the camera
  preview, brightness/gamma lift with green NV tint, Camera2 exposure/ISO boost where the
  device allows, real torch/flashlight control, glowing enemies/pickups/cover, and an
  optional dim-red HUD. Toggle from the HUD, Pause or Settings; state is saved.
- **HUD layout editor:** drag every gameplay button anywhere, resize and set opacity per
  button, left-handed preset, reset to default. Saved on the phone; hit areas follow the
  layout exactly.
- **Ammo that never dead-ends:** scan-floor guarantees ammo when basic ammo is low, reserve
  refills, emergency ammo arrives at zero, and the knife always works. Special ammo
  (missiles etc.) stays scarce but obtainable.
- **Multiplayer without a database:** same-room LAN host/join by room code; far-online play
  by 6-character room code (ephemeral signaling + peer-to-peer) or a manual invite code that
  needs no server at all. Opponent hologram avatar, synced hits/state/chat/ping, ping display
  and reconnect with real error reasons.
- **Pickups:** scan the floor for ammo, missiles, medkits, armour and grenades.
- **Extras:** killstreaks (UAV radar, shield, missile rain), perks, frag/smoke/flash
  grenades, decoy hologram, ping markers, quick-chat, weapon colours, flashlight/night mode.
- **Settings:** Bangla/English, sensitivity, gyro aim, auto-fire, aim assist, crosshair
  style/colour, HUD size/opacity, left-handed mode, volumes, vibration power, FPS counter,
  colourblind mode, damage numbers and graphics quality.
- Local stats only — profile, settings and scores stay on the phone.

## Download

Get the APK from the [Releases](../../releases) page. Requires Android 8.0 or newer.
The whole game is about 93 KB: native Android with zero external dependencies.

## Build

```bash
./build.sh
```

Requires a JDK and the Android SDK (`ANDROID_SDK_ROOT` or the default toolchain paths in
`build.sh`). Logic tests live in `tests/` and run on the JVM.

## Honest status

Camera person-detection (beta heuristic, can be switched off), far-online and Auto Public
peer-to-peer on real mobile networks, LAN discovery, gyro feel, torch and real dark-room
night-vision performance still need confirmation on real phones. Some mobile networks (symmetric NAT) may block direct peer-to-peer; the game shows
the reason and offers WiFi/manual-invite fallbacks. Roadmap: QR join, voice chat, up to
8 players, team revive, TURN fallback, ML-Kit pose detection and ARCore anchoring.

## Safety

Clear your play space first and watch where you walk — this is a camera game.

Engineered by Shahriar Hasan.
