# TagArena AR — Shahriar's AR shooter game (ordered 2026-12-19)

Reference video: two players in a real room, phone camera view, gun overlay bottom-right,
AIM + FIRE buttons, health 500, ammo 17/17, "Scan floor for ammo" -> +1 magazine pickup,
damage numbers (-17), "TAGGED OUT!", VICTORY/DEFEAT, Team Elimination, 2 players.

Shahriar's orders:
- Like the reference, but with MANY more features.
- Playable online from far away.
- NO database. Players add/connect by another way (room code / QR / invite), nothing stored on a server.
- Many weapon types: missile launcher, shotgun, and every weapon type there is.

## Modes
1. Same-Room AR (reference mode): camera view, real opponent in the room, crosshair on the
   opponent's body = hit, head zone = headshot bonus. Person/pose detection if dependency allows;
   otherwise honest fallback, never fake a hit.
2. Online Far AR: opponent appears as a hologram avatar in your room; their real movement /
   dodge controls move the avatar. Shoot the avatar.
3. Practice (offline, solo): moving hologram targets/bots in camera view, fully playable alone
   (also makes the game testable without a second phone).

## Connection — no database, no account
- Host creates a room -> short room code + QR + invite text. Friend joins by code/QR.
- Signaling is ephemeral only (public relay/broker or manual invite code); game data and voice
  go peer-to-peer (WebRTC data channel + optional voice track). Nothing is stored anywhere.
- Profile, settings, scores, friend codes: on the phone only.
- LAN/hotspot direct join as fallback. Honest limit: some mobile networks need a TURN relay;
  if direct P2P fails, show the real reason + retry, never fail silently.

## Weapons (all functional, data-driven: damage, fire rate, magazine, reload, spread, recoil,
range falloff, hitscan vs projectile, splash, ammo type)
Pistol, Revolver, SMG, Assault Rifle, LMG, Shotgun (pellet spread), Sniper (scope zoom),
DMR, Crossbow (projectile), Bow, Grenade Launcher (arc + splash), Rocket/Missile Launcher
(lock-on homing missile, big splash, slow reload, scarce ammo), Minigun (spin-up),
Railgun (charge shot, piercing), Laser Gun, Freeze Gun (slows opponent), Flamethrower
(short range cone), Melee/Knife (close range).
- Weapon wheel + 2-weapon loadout, switch button, per-weapon HUD/ammo, recoil + muzzle flash +
  tracer/projectile visuals, synthesized or bundled sounds, vibration.
- Pickups by scanning the floor (reference feature): ammo, missiles, medkit, armor/shield, grenade.

## Match features
Health + armor/shield, headshot multiplier, hitmarker, damage numbers, hit-direction indicator,
kill feed, rounds (best-of), Team Elimination + Deathmatch + Free-for-All, up to 8 players
(host authoritative), radar/minimap, voice chat toggle, quick-chat/emotes, ADS zoom,
gyro aim option, sensitivity + left/right fire-button settings, low-health vignette,
victory/defeat screen with scoreboard, rematch button.

## Rules (Shahriar's standing rules)
- No dead options: every button wired to real behaviour and tap-through tested; anything not
  working in v1 is not shown as an option.
- Honest status: camera person-detection, far-online P2P and voice are phone-only paths —
  labelled untested until Shahriar confirms on his phone (iQOO Neo10). Practice mode and all
  weapon/HUD logic must be verified here (unit/logic tests + screenshots where possible).
- Cleanup: only the latest APK/version kept; intermediates deleted.
- Safety note in-game: clear play space, watch where you walk (camera game).
- Working name "TagArena AR" until Shahriar picks a name. Android first.

## Added 2026-12-19 (Shahriar, follow-up)
- Low-life cover finder: when health drops low, the game shows nearby hiding places —
  directional arrows + distance markers to the nearest cover (virtual cover points/crates in
  practice & online-hologram mode; in same-room mode a direction prompt toward walls/furniture
  side + one-tap deployable shield), red edge pulse + heartbeat, medkit pickup highlighted first.
- Cover system: crouch (tilt phone / button), peek, deployable shield/barricade (limited count),
  damage reduction while behind cover.
- More options (all must work, none dead): graphics quality, FPS counter, crosshair style/colour/
  size, HUD button size/opacity, gyro aim, auto-fire, aim-assist strength, damage numbers on/off,
  colourblind mode, Bangla/English language, music/SFX volume, vibration intensity, left-handed mode.
- More features to include where feasible in v1, rest as roadmap (never shown as dead buttons):
  killstreak rewards (UAV radar reveal, missile rain, extra shield), perks (fast reload, extra
  armour, silent), weapon/character colours, emotes, MVP + local stats/achievements (phone-only,
  no database), smoke/flash/frag grenades, decoy hologram, ping markers, ping display + reconnect,
  flashlight/night mode, teammate revive in team modes.
