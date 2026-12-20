# TagArena AR

![TagArena AR logo](logo.png)

A real-room augmented-reality tag shooter for Android, engineered by **Shahriar Hasan**.

Point your phone camera at your room, aim with the crosshair, and tag your opponent —
in the same room, or from far away online. **No account and no database:** direct
phone-to-phone first, with an automatic ephemeral relay backup when a network blocks
direct connection. Nothing is stored on a server.

**Which mode needs what:**
- **Practice vs Bots — OFFLINE, no internet.**
- **Same Room — no internet needed:** one phone's hotspot, the other joins that WiFi,
  then host/join by room code on the local network (mobile data can be off).
- **Friend Online Far + Auto Public — ONLINE:** internet required; the game shows a clear
  no-internet state with retry instead of hanging.

## What's new in v2.7.1 — update loop + mic fix
- **No more update loop:** the version shown everywhere is read from the
  installed package itself; if you already have the latest version the game
  says so and never asks to update again.
- **Mic fixed end-to-end:** permission granted after joining now adds the mic
  and renegotiates (before it stayed dead), echo cancellation + noise
  suppression + auto gain, loudspeaker routing (headset wins), opponent voice
  plays at full volume, truthful MIC LIVE + speaking indicators, and a
  **MIC TEST** with level meter in Settings > More Options.

## What's new in v2.7.0 — landscape camera upright, real soldier
- **Camera upright in landscape:** preview rotation now uses the sensor
  orientation + display rotation (front mirrored), true aspect, no stretch —
  the room no longer appears rotated 90 degrees or long/stretched.
- **Detailed hologram soldier:** helmet/visor, armoured torso, arms bent to
  the weapon, legs/boots — not a stick figure. Weapon gripped in the hands
  at category scale, muzzle flash at the tip.
- **One ground plane:** bots, cover, rings and pickups share perspective
  ground anchoring; rings sized to the feet, cover sits on the ground.
- **Labels clear:** name/HP/weapon plates are resolved together below the
  top banner and never overlap each other.

## What's new in v2.6.0 — camera, bots and spectator fixed
- **Real room, natural colour:** widest back camera chosen (no telephoto zoom),
  preview aspect matched to your screen, no stretch, tint only in Night Mode.
- **One solid hologram soldier** with one clean name/HP/weapon label; solid
  shaded crate/barrel/pillar/barrier cover.
- **Bots really fight:** in Spectator mode bots damage, kill and respawn each
  other; **JOIN FIGHT** jumps in as a player, **NEXT CAMERA** watches another
  bot. No dead FIRE button. Practice shooting hits and kills verified by tests.
- **All modes audited** (Friend Far, Auto Public, Same Room, Practice,
  Spectator): opponent-death, bot respawn, ready-before-connect, public-join
  retry and connection-lost warning fixed.

## What's new in v2.5.1 — Live Room camera toggle fix
- **Fixed:** in the Friend Far / Public lobby, tapping **LIVE ROOM CAMERA** before
  your friend joins now turns it **ON** (label shows "ON — waiting for friend")
  instead of wrongly showing the Same Room message. Consent is sent when your
  friend connects, and streaming starts only when both of you have it ON.
  Same Room and Practice keep the honest explanation.
- Toast messages now appear in a top banner that never covers lobby buttons;
  lobby rows re-spaced so note text never sits on a button.

## What's new in v2.5.0 — WALK-AROUND viewpoint, everything visible, realistic reloads
- **Everything visible:** shield bubble with HP around the player, grenade arcs/bounce
  seen by both players, opponent's held weapon + name, weapon switch, reload, muzzle
  flash/tracer, crouch/peek/cover/decoy states — all synced.
- **Voice chat** (explicit mic toggle + MIC LIVE indicator), **in-game QR camera scan**
  for friend profiles, **spectator mode** (watch bots fight), **killcam replay**,
  **match history + achievements**, **8 emotes/quick signals**.
- **123 weapons** (added boomerang, chakram, whip, stun baton, sai, blowgun, atlatl,
  harpoon, flare gun, air rifle, paintball, net launcher).
- **Realistic reload animation, sound and time per weapon family** — magazine/bolt/
  lever/pump/cylinder/bow/launcher/belt manual-of-arms stages studied from real reload
  references and recreated as original animation + synthesized sound (no copied
  footage/audio); reload durations match real family times (black-powder scaled for
  gameplay). Honest: realistic approximation, not recordings or motion capture.
- **Turn + walk HERE, look around HIS room:** in Live Room, your gyro heading and your
  walking steps (accelerometer step detection) move your viewpoint around your friend's
  live room — walking forward zooms in, walking sideways parallaxes near/far objects,
  and the opponent/cover hit zones follow, so you shoot from where you walked to. He
  does the same around your room, independently. MORE > WALK-AROUND / RECENTRE VIEW /
  WALK SENS (LOW/NORMAL/HIGH), also in Settings. **Watch your real surroundings while
  walking!** Honest limit: his cameras are fixed, so walking shifts your viewpoint
  inside what they captured — it cannot see behind furniture or walls, and the side
  gaps stay hatched. Sensors run low-rate only during a live match.

## What's new in v2.4.0 — LIVE ROOM, lobby, dual camera
- **Live Room (Friend Far / Auto Public):** with BOTH players' explicit consent you see
  your opponent's **actual room live** (WebRTC video, phone-to-phone, signalling over the
  existing ephemeral relay — nothing stored, no database), and he sees yours. He can prop
  his phone still: back/ultrawide camera = his front/sides, front camera = behind him.
  **Turn your own phone (gyro) or drag to look around** his place; a compass shows which
  direction you face and honest hatched **gaps** at the sides (front+back are opposite —
  seamless 360 needs a 360 camera). Persistent "YOUR CAMERA IS LIVE" indicator, one-tap
  CAMERA OFF, never streams outside a lobby/match you joined. If NAT/network blocks video:
  clear reason + retry + hologram fallback — never a fake live room.
- **Dual camera + battery:** front+back concurrently where the phone supports it
  (front = player PiP + stream), clear single-camera fallback otherwise. Adaptive
  quality (starts 640x360@15, steps up only on good battery/thermal, steps down with a
  notice on low battery/heat), hardware encoding, QUALITY picker (AUTO/SAVER/BALANCED/MAX),
  no camera/encoder in background. Dual camera + video still drain more than hologram mode.
- **Lobby + player count:** host picks 2/4/6/8 total players (2 online + bot-fill,
  practice = you + bots), teams shown, ready states, host START — joining alone never
  starts (auto-start optional, default OFF). Rematch returns to the lobby.
- **Real camera everywhere:** live preview is the background in all modes; night vision
  only tints it. Decluttered HUD (MORE cluster), single-line feed, no overlapping
  timer/banner/scoreboard, realistic shaded cover objects.

## Features

- **123 weapons** — every weapon family and era: historical melee (katana, axe, spear,
  mace, halberd…), bows/crossbows/slingshot, musket/flintlock/blunderbuss, pistols and
  revolvers, SMGs and PDWs, assault/battle rifles and carbines, DMRs and snipers
  (incl. anti-materiel), pump/semi/auto/double-barrel shotguns, LMG/GPMG/HMG/minigun,
  grenade/rocket/missile/mortar launchers, flamethrower, railgun/laser/plasma/freeze/
  EMP/tesla, frag/smoke/flash/incendiary/EMP grenades, throwing knives, shuriken and
  taser. Each has distinct stats, effects (burn/stun/EMP/knockback/slow/smoke/flash),
  sound and artwork. Categorised weapon browser + wheel with search and paging,
  2-weapon loadout, reloads, recoil, tracers and vibration.
- **Low-life cover finder:** when health drops, arrows and distances point to the nearest
  hiding place, cover glows, medkits highlight first, and a one-tap deployable shield,
  crouch and peek help you survive.
- **Modes:** solo Practice against 1–3 hologram bots (3 difficulties, offline), Duel /
  Elimination (best of 3, both players reset instantly on every tag), Deathmatch with
  selectable 5 / 10 / 15 minute or unlimited time (default 10), scoreboard, MVP, rematch.
  Any kill refills **both** players' ammo to full; magazines and reserves are generous.
- **Shield & cover:** deployable shield blocks frontal fire only, has HP, can be flanked
  or destroyed, and you always shoot out freely. Cover/crouch reduce damage, never block
  your shots, never grant immunity.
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
- **Your own profile:** set your own player name (first-run prompt, editable anytime),
  avatar icon/colour, level/XP, wins/tags/matches/accuracy/favourite weapon. Share your
  profile card + code through the system share sheet; anyone can import the code to add you.
- **Friends:** local friends list, add by profile/friend code, invite a friend straight
  into an online match room, remove friends. No account, no database — codes carry the
  profile snapshot, the list stays on your phone.
- **Name/profile auto-sync:** change your name or avatar and it auto-updates in the friend
  list of everyone who added you, over ephemeral relay topics authenticated by a secret
  that only exists inside the code you exchanged. It updates when both phones are online
  (the game says so honestly); nothing is stored on any server.
- **Chat in-game and outside:** free-text typing with the real keyboard inside a match
  (plus quick messages), and a separate CHAT section with friend DMs and match chat that
  continues after the match. Unread badges, timestamps, delivered/queued states, offline
  queueing, and history stored only on the phones. Removing a friend stops their chat.
- **Profile QR code:** every profile has its own QR code (PROFILE → MY PROFILE QR CODE),
  shareable as an image; friends scan it with any QR app and paste the code, or add by
  manual code. In-game QR scanning works too (FRIENDS → SCAN FRIEND QR).
- **In-game update check:** UPDATE on the menu (or in Settings) checks GitHub Releases,
  shows what is new, downloads with progress and opens the Android installer. Android
  installs over the old version, so profile, friends, settings and stats are preserved.
- **Settings as pickers:** every option is a tap-to-change row opening a clean picker
  sheet (like date-of-birth / male-female selectors) — current value shown, applies and
  saves instantly. Sensitivity uses −/+ steppers. Bangla/English, gyro aim, auto-fire,
  aim assist, crosshair, HUD, volumes, night vision and more.
- Local stats only — profile, friends, settings and scores stay on the phone.

## Download

Get the APK from the [Releases](../../releases) page. Requires Android 8.0 or newer.
The game is about 15 MB of genuine content: original arena artwork, enemy and
weapon art, stereo music and sound effects, bundled fonts, and the WebRTC native
library for Live Room video/voice — no filler bytes.

## Build

```bash
./build.sh
```

Requires a JDK and the Android SDK (`ANDROID_SDK_ROOT` or the default toolchain paths in
`build.sh`). Logic tests live in `tests/` and run on the JVM.

## Honest status

Camera person-detection (beta heuristic, can be switched off), far-online and Auto Public
peer-to-peer on real mobile networks, name auto-sync and chat delivery between two real
phones, LAN discovery, gyro feel, torch and real dark-room night-vision performance still
need confirmation on real phones. Some mobile networks (symmetric NAT) may block direct
peer-to-peer; the game shows the reason and offers WiFi/manual-invite fallbacks, and chat
queues safely while offline. Roadmap: online spectator, more than 2 online humans,
team revive, TURN fallback, ML-Kit pose detection and ARCore anchoring.

## Safety

Clear your play space first and watch where you walk — this is a camera game.

Engineered by Shahriar Hasan.
