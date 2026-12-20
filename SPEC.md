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

## v1.1 fix order 2026-12-19 (Shahriar's phone verdict on v1.0)
Bugs he reported after playing:
1. After the victory screen, exiting back leaves the screen shaking/vibrating continuously.
   Fix root cause: trauma/shake, heartbeat and vibrator must fully stop/reset on match end,
   victory/defeat, pause and exit to menu. Add a regression test for shake state reset.
2. When ammo runs out it never comes back. Fix: basic ammo can never permanently dead-end —
   scan-floor always yields ammo when low (guaranteed, not random), reserve refills, slow
   emergency refill if magazine+reserve hit zero, clear HUD prompt, melee always available.
   Special ammo (missiles etc.) stays scarce but obtainable via scan/pickups.
3. Game screen has many problems; HUD elements cannot be arranged his way.
   Add a HUD layout editor: drag every button (fire, aim, crouch, shield, scan, grenade,
   weapon switch/wheel, reload, jump/dodge if present) anywhere, resize + opacity per
   button or global, save on phone, reset-to-default, left-handed preset. Hit areas must
   follow the saved layout exactly; nothing overlaps the health/ammo readouts by default.
4. Fix UI/interface/animation quality: smooth screen transitions, button press feedback,
   animated menus/victory, weapon-wheel animation, damage pops, no jitter/stutter; audit
   landscape safe areas and overlaps on a phone-sized screen.
5. NEW: Auto Public mode — anyone can tap one button and enter public matchmaking:
   search for an open public room and auto-join it; if none, become the public host and
   auto-start when someone joins. Still NO database/account: ephemeral public lobby
   announcements only (e.g. public MQTT topic, non-retained), nickname + quick-chat only,
   show searching/hosting state with cancel, real error reasons, never fail silently.
   Public room list (name/mode) if feasible alongside auto-join.
- Ship as v1.1.0, same signing key, only latest APK kept locally; after GitHub upload of
  v1.1.0 delete the v1.0.0 release (cleanup rule). Phone-only paths still labelled untested
  until he confirms; public matchmaking end-to-end needs two phones/networks.

- Night mode (added 2026-12-19): when the room light is off, the player must still see.
  Real implementation, nothing fake: torch/flashlight control, camera exposure/ISO boost
  where Camera2 allows, night-vision view (brightness/gamma lift + green NV tint + noise
  reduction feel), auto-detect darkness from preview luminance and offer/auto-enable,
  glowing hologram enemies/pickups/cover markers in the dark, dim red HUD option.
  Toggle in HUD + settings; state saved. Label real darkness performance untested until
  his phone confirms in a dark room.
- Professional and original throughout (his order): polished original UI/art/sounds/names,
  no copied assets, no fake/demo anything; every shown feature genuinely works.

## v2.0 overhaul order 2026-12-19 late night (Shahriar's v1.1 phone verdict — many problems)
He reported, and every item must be root-cause fixed and regression-tested:
1. Gyro OFF but aim still moves by itself. Gyro off = zero sensor aim, no drift, crosshair
   stays exactly where the player puts it. Sensor listener must not run when off.
2. Not a single bullet hits. Fix hit registration end-to-end: generous/correct hitboxes,
   coordinate transforms verified at multiple aspect ratios, tracer goes to the crosshair,
   hitmarker + damage number on every real hit, aim assist that actually helps.
3. Online mode does not work. Make it work: direct P2P preferred, but automatic fallback
   transport over the ephemeral MQTT relay (still no database/account, nothing stored) when
   UDP hole-punching/NAT blocks direct connection, multiple broker fallbacks, clear status.
   Friend mode and Auto Public are ONLINE (internet); Practice is offline. Say so in-game.
4. Text overlaps other text; game screen is cluttered ("ghinchi"). Full professional HUD/UI
   redesign: minimal, clean typography/spacing, no overlapping text anywhere at any aspect
   ratio, secondary info hidden until needed, premium original look and animation — as if
   made by a top professional game studio's best developers/designers/UI makers.
5. Barrier/hide makes BOTH sides unable to hit each other. Shield blocks incoming fire from
   the front only, owner can always shoot out, shield has HP and can be destroyed/flanked,
   cover/crouch reduce damage, never full immunity, never blocks your own shots.
6. Ammo far too little, runs out fast. Much bigger magazines/reserves across weapons.
7. Deathmatch time limit far too short. Default long (10 min) + selectable 5/10/15/unlimited.
   Friend/Public matches: no short time limit (duel rounds / long deathmatch, selectable).
8. On any kill, BOTH players' ammo refills to full.
9. Duel (1v1): the moment one player dies, BOTH players fully reset immediately
   (health/armour/ammo/position/effects), next round starts at once.
10. Add everything that makes it better: UI/UX, animation, effects, sound, gun/enemy visuals,
    feedback — professional and original, nothing fake, no dead options.
11. Skills: search installed skills first and use ALL relevant best ones; if a needed best
    skill is missing, download it fully (GitHub or wherever), audit it (AI-Hulud rules:
    no hooks/installers, check agent-config), then use it. Report named proof.
- Ship v2.0.0, same signing key/package, only latest APK kept; publish to GitHub and delete
  the v1.1.0 release after. Online end-to-end and phone feel labelled untested until his
  phone (and a second phone for online) confirms — never claim fixed before that.

- Zero-defect QA gate (his order 2026-12-19): nothing left out, no error or flaw remaining.
  Exhaustive audit before delivery: every screen, mode, weapon, setting, button, text,
  animation, sound, pickup, perk, killstreak, grenade, night mode, HUD editor, online flow
  state (searching/hosting/joining/failed/reconnect), pause/resume/back/exit paths, rotation/
  aspect ratios, low-battery/permission-denied/no-camera/no-internet edge cases, rapid tapping,
  long sessions. Every previously reported bug gets a named regression test. A written QA
  checklist in BUILD-REPORT.md with pass/fail per item; anything failing is fixed or removed,
  never shipped broken or hidden. Honest limit remains: phone-only paths are only proven on
  his phone, so report exactly those instead of claiming perfection.

## v2.1 order 2026-12-19 late night (Shahriar)
1. In-game UPDATE CHECK option: tap -> checks GitHub releases for a newer version; if found,
   downloads and installs the update in-game (only the update is applied, profile/settings/
   friends/stats preserved); if already latest, says so clearly. Progress + real errors,
   never silent. (APK is small; Android installs over the old version keeping data — do not
   claim byte-level delta patching that does not exist.)
2. Player name: currently shows Shahriar's name for everyone — each player sets their OWN
   name (first-run prompt + editable in profile), used in matches/public/friends.
3. Own profile for everyone, shareable: profile screen (name, avatar colour/icon, level,
   stats, favourite weapon), share via profile card/code/QR + system share sheet; importing
   a shared profile code adds that player. All local, no database/account.
4. Add Friend option: friends list on phone, add by friend code/QR/profile share, see list,
   invite a friend straight into a match (host room + share code/invite), remove friend.
5. ALL options become tap-to-change selectors like date-of-birth / male-female pickers:
   every setting is a tappable row opening a clean picker (list/wheel/segmented choices),
   no fiddly sliders-only controls; current value shown on the row.
6. UI/interface/animation/design still not good enough (his verdict, with 😭): another full
   professional redesign pass — premium studio look, smooth purposeful animation everywhere,
   clean layout, no clutter/overlap, original. Use best UI/UX skills, download if needed.
- Ship v2.1.0 same key/package, only latest APK; publish GitHub, delete v2.0.0 release after.
  Update-check must point at hasan092-sudo/tagarena-ar releases. Phone-only paths labelled
  untested until he confirms; never claim UI is fixed before his verdict.

## v2.2 order 2026-12-19 late night (Shahriar)
1. Name auto-sync: if a player changes their name (or avatar/profile), it auto-updates in
   the friend list of everyone who has them added. No database: profile updates propagate
   via ephemeral relay topics keyed by friend code + in-match/public sync; a friend who is
   offline updates next time both are online — say this honestly in-game, never fake it.
2. Chat: in-game free-text chat (type your own message, keyboard), AND the same chat outside
   the game as a separate chat section (friend DMs + match chat), history stored only on the
   phones, delivery via ephemeral relay (no database/account), unread badges, timestamps.
3. Every profile has its own QR code (display + share as image; scan-to-add if feasible,
   manual code always works).
- Fold into v2.2.0 (supersedes unpublished v2.1.0 release), same key/package, only latest
  APK; publish GitHub, delete v2.0.0 release after. Phone-only paths labelled untested.

## v2.2.1 fix 2026-12-20 (Shahriar's screenshot)
1. Menu mode buttons: title text overlaps subtitle text (AUTO PUBLIC / "Anyone can join",
   PRACTICE vs BOTS / "Hologram bots") on his phone. Fix button title+subtitle layout with
   real text metrics and spacing; audit EVERY button/card with title+subtitle on all screens
   at phone aspect ratios — zero overlap, verified by layout tests using actual font metrics
   assumptions + generous line spacing. His screenshot is the reference; match that layout.
2. Auto-generated player names must never be the same for anyone: generated name includes a
   high-entropy unique suffix (e.g. codename + random code) so collisions are practically
   impossible; if a duplicate name appears in the same room/public match, auto-append a
   distinguishing suffix in that match. Honest note: without a database there is no global
   name registry, so uniqueness comes from the random suffix, not a server check.
- Ship v2.2.1 same key/package, only latest APK; publish GitHub, delete v2.2.0 after.
  In-game update check must find v2.2.1 from v2.2.0.

- Real app size (Shahriar 2026-12-20): APK in KB looks suspicious/virus-like to people.
  Grow to a believable real-game size ONLY with genuine assets, never fake padding:
  high-resolution logo/splash/menu artwork, rich bundled sound effects + music tracks,
  detailed weapon/enemy/environment artwork and animation frames, quality fonts if licensed.
  Target a natural few-MB APK (roughly 5–15 MB) where every byte is used by the game;
  keep performance smooth and install-over updates working. Report final size + breakdown.

- ALL weapons (Shahriar 2026-12-20): every weapon type in the world, new and old —
  historical melee (sword, katana, axe, spear, mace, dagger, bow, crossbow, slingshot,
  musket, flintlock), pistols/revolvers, SMGs, assault/battle rifles, sniper/DMR,
  shotguns, LMGs/minigun, grenade/rocket/missile launchers, mortars, flamethrower,
  railgun/laser/plasma/freeze/emp futuristic, grenades (frag/smoke/flash/incendiary),
  throwing knives, taser/stun. Target 60+ functional weapons, categorised weapon
  browser/wheel with search, each with distinct stats/effects/sound, all tested firing.

## v2.4 order 2026-12-20 (Shahriar's gameplay video, Friend Far online vs Nova-V3EJSSTZ)
Proof from video: online Friend Far via relay WORKED, friend added, rounds/kill-refill/
duel-reset/victory worked. Problems he reported + visible in frames:
1. Player/environment not REAL: flat green night-vision background replaces the room;
   real person and surroundings not visible in any mode. Reference video shows the real
   room through the camera. Fix: live camera preview is the background in ALL modes;
   night mode only tints/enhances the real camera image, never replaces it with flat
   colour; real opponent visible + person-detection overlay in Same Room; far/public
   opponent hologram stands in your real room; clear camera-permission flow + honest
   fallback only when camera truly unavailable, with reason + retry.
2. Far Friend auto-starts when one player joins; host cannot select how many players.
   Fix: lobby with player-count selector (2/4/6/8 as architecture honestly supports),
   team size, bot-fill option, ready states, host presses START (auto-start optional
   toggle, default off), invite/share from lobby, rematch returns to lobby.
3. Visible in video: HUD clutter (too many buttons), feed text overlapping DODGE/button
   labels and duplicated lines, timer pill covering round banner, scoreboard text
   overlapping, wireframe labelled boxes (Crate/Pillar/Barrier/Barrel) instead of
   realistic cover objects, blocky enemy. Fix: clean minimal HUD (secondary actions in
   a compact expandable cluster), single-line feed clear of controls, realistic cover
   objects, detailed animated hologram soldier, detailed gun viewmodel, clean scoreboard.
- Ship v2.4.0 same key/package, only latest APK; publish GitHub, delete v2.3.0 after.
  Camera/real-person/multiplayer-count phone paths labelled untested until he confirms.

- LIVE opponent room (Shahriar 2026-12-20): in Far Friend, you see the OPPONENT's room
  live where he actually is — his real surroundings — and turning your phone lets you
  look around his surroundings; he sees your room the same way. Implement live camera
  streaming between players (WebRTC video, signalling over existing relay; both players
  consent with clear camera-on indicator + off switch, hologram fallback when camera off
  or stream unavailable). Gyro/touch pans around the live feed. Honest limit in UI:
  a phone camera sees one direction, so you can look around within his camera view and
  more as he moves/turns his phone; true 360° behind him needs a 360 camera.

- Dual camera + low battery (Shahriar 2026-12-20): while playing, ALL cameras on at the
  same time through the app (front + back simultaneously — back shows room/opponent,
  front shows the player), engineered for very low battery drain: adaptive low
  resolution/FPS for streams, hardware encoding, cameras/encoders off outside matches,
  battery-saver quality option, thermal/battery-aware quality step-down, honest battery
  note (dual camera + live streaming always uses more than idle; minimised, not zero).
  If a phone cannot run front+back together, clear message + single-camera fallback.

- Full-surround camera (Shahriar 2026-12-20): front + back (and ultrawide/telephoto as
  the phone offers) combined so the whole surroundings are visible; the friend does NOT
  move his camera — viewer holds his own phone and looks around the friend's place by
  turning it, without walking around. Implement multi-camera capture of every usable
  lens, combined surround view with gyro look-around + touch pan, coverage indicator.
  Honest limit in UI: front+back cover opposite directions; sides between lenses are
  gaps (ultrawide reduces them) — seamless true 360 needs a 360 camera; never fake the
  missing sides. Battery rules from dual-camera order still apply.

- Walk-around viewpoint (Shahriar 2026-12-20, clarifying): "ami phone nia ghurle ar
  hatle friend ar room ar charpas phone a dekhte parbo — ami aikhane hatle or ase pase
  ki ase dekhbo, ar oi hatle ghurle amar ase pase dekhbe ar marte parbe." My turning AND
  walking here moves my viewpoint around the friend's room on my phone; his turning/
  walking does the same around my room, and shooting works from that viewpoint.
  Implement motion-tracked viewpoint: gyro heading + step/position estimation (and
  ARCore pose where available) maps to virtual position around the opponent's live
  surround feed — pan/zoom/parallax shift, opponent position/hit zones follow viewpoint,
  recentre button, movement sensitivity picker, safety warning to watch real surroundings.
  Honest limit in UI: his cameras are fixed, so walking shifts viewpoint within what his
  cameras captured; it cannot reveal things hidden behind furniture/walls — true
  walk-behind needs depth/3D scanning. Never fake unseen areas.

- Visible actions + completeness (Shahriar 2026-12-20): when someone takes shield/safety
  or throws a grenade, it must be SEEN; who is holding what, what they are shooting with
  — everything visible. Any missing weapon add it; any missing feature add it; he must
  not have to say again that this/that is missing — everything needed or beneficial, give
  all. Implement: shield bubble/barrier visibly around player in live feed + hologram,
  grenade projectile arc + explosion visible to both, opponent held-weapon viewmodel/
  nameplate + weapon-switch/reload/muzzle visible, completeness audit against SPEC and
  roadmap, add every genuinely feasible beneficial feature (e.g. voice chat toggle on
  the WebRTC link, in-game QR scan, spectator, killcam, emotes) with no dead options;
  anything not feasible labelled roadmap honestly in report, never a dead button.

## v2.5.1 fix 2026-12-20 (Shahriar screenshot, Friend Lobby ONLINE)
LIVE ROOM CAMERA: OFF button in Friend Far lobby: repeated taps only show toast
"Live room is for Friend Far / Public — Same Room already shows the real p..." even
though he IS in Friend Far online lobby. Root-cause the mode flag/guard, fix so the
toggle works in Friend Far/Public lobby (consent flow, ON state clear, streams when
opponent joins), toast never covers the button, button label/state always readable.
Regression test: Friend Far lobby -> toggle ON succeeds; Same Room -> honest message.
Ship v2.5.1 same key, only latest; publish GitHub delete v2.5.0.

## v2.6 fix 2026-12-20 (Shahriar gameplay video v2.5.0 practice/spectator)
Visible: camera preview stretched/zoomed, pink-red tinted, bed fills screen — aspect
and colour wrong; bots are duplicated wireframe robots with overlapping name/HP/weapon
labels; "SPECTATING — bots are fighting" text distorted/overlapping itself; cover still
wireframe boxes/barrels; HUD clutter; nobody can be killed (spectator FIRE does
nothing, bots never damage/kill each other, HP stays full, "Missed you" forever).
Fix: correct camera aspect/FOV/centre-crop with natural colour (tint only in Night
Mode), solid detailed hologram soldier (single, no duplicate ghost), clean labels,
realistic cover objects, spectator clearly labelled with FIRE replaced by JOIN FIGHT /
camera-switch controls (no dead FIRE), bots genuinely damage/kill/respawn each other,
normal practice shooting hits and kills verified by tests, no distorted/overlapping
banner text. Ship v2.6.0 same key, only latest; publish, delete previous.

## v2.7 fix 2026-12-20 (Shahriar screenshot v2.6 spectator, landscape)
Camera image rotated 90° (ground vertical, trees sideways) and stretched/long in
landscape — sensor-orientation transform wrong. Bots are blue stick figures, weapon
sprites float detached from hands, name/HP labels overlap top banner, ground rings
oversized/misplaced, cover floats, JOIN FIGHT ring overlaps button. Fix: correct
camera rotation for landscape/portrait (sensor orientation + display rotation),
true aspect no stretch, detailed solid hologram soldier (not stick figure), weapon
attached in hands, labels clear of banner/each other, ground-anchored perspective
scaling for bots/cover/rings, clean HUD. Test orientation math all rotations.
Ship v2.7.0 same key, only latest; publish, delete v2.6.0.

## v2.7.1 fix 2026-12-20 (Shahriar)
After updating, app still shows old version name and asks to update again (update loop);
mic does not work properly. Fix: version shown everywhere from installed package
versionName/versionCode (single source), update check compares installed vs GitHub
latest correctly (equal/newer = "latest", never re-prompt), after install-over the new
version is recognised; audit manifest versionName/versionCode in shipped APK.
Mic: voice chat end-to-end — permission flow, mic capture/routing, mute/unmute state,
speaking indicator, echo cancellation, opponent hears you / you hear opponent, clear
error+retry, mic test in settings. Ship v2.7.1 same key, only latest; publish, delete v2.7.0.
