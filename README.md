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
The whole game is about 77 KB: native Android with zero external dependencies.

## Build

```bash
./build.sh
```

Requires a JDK and the Android SDK (`ANDROID_SDK_ROOT` or the default toolchain paths in
`build.sh`). Logic tests live in `tests/` and run on the JVM.

## Honest status

Camera person-detection (beta heuristic, can be switched off), far-online peer-to-peer on
real mobile networks, LAN discovery, gyro feel and torch still need confirmation on real
phones. Some mobile networks (symmetric NAT) may block direct peer-to-peer; the game shows
the reason and offers WiFi/manual-invite fallbacks. Roadmap: QR join, voice chat, up to
8 players, team revive, TURN fallback, ML-Kit pose detection and ARCore anchoring.

## Safety

Clear your play space first and watch where you walk — this is a camera game.

Engineered by Shahriar Hasan.
