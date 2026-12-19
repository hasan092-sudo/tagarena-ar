# TagArena AR v2.1.0 — Build Report (2026-12-19)

APK: `TagArenaAR-v2.1.apk` — 238,592 bytes (~233 KB), package `com.shahriar.tagarena`,
version 2.1.0 (code 4), min Android 8.0 (API 26), target API 34, landscape.
SHA-256: `dd41013d4b0411ab285b8af22546ae566ab39b10c9a02f440cabc8069df5ac25`.
Signed with the SAME key as v1.0/v1.1/v2.0 (certificate SHA-256 digest `b0fa828b…a6e5e`
verified identical on v2.0 and v2.1 APKs), installs over v2.0 keeping all data.
Keystore + password stay local, never uploaded, never printed.
Not uploaded to GitHub by the builder — parent publishes v2.1.0 and deletes v2.0.0.
Old APK and intermediates deleted; only the v2.1 APK is kept locally.

## Skills used (named proof)
Searched the catalog first (animation, profile/social/QR, in-app update): no genuinely
better missing skill — in-app-update hits were Expo/Firebase-specific, social hits were
marketing/profiling, animation hits were Three.js/Remotion. Nothing downloaded, so
nothing external needed auditing. Applied, already installed:
- `gamedev-router`, `gamedev-fps-shooter` — kept native Java/Camera2/Canvas; gameplay untouched.
- `gamedev-game-ui-ux`, `ui-ux-pro-max`, `ui-ux-design-system`, `ui_design_impeccable`,
  `mobile-design-android`, `canvas-design` — v2.1 premium redesign: hero identity menu,
  design tokens (deep navy/cyan/gold), gradient cards with accent bars + shadows,
  staggered entrances, aurora/star/grid animated background, picker-sheet component,
  profile/friends/update screens, overlap audits.
- `gamedev-game-feel`, `gamedev-game-visuals` — eased transitions, press states, picker
  slide-up, animated background; gun/enemy visuals kept from v2.0.
- `android-emulator-testing`, `android_app_release_acceptance_gate` — acceptance checklist
  below from every reported defect; JVM tests + tap-through here, phone-only labelled.
- Zero external dependencies; original art/sound only; nothing fake/demo.

## What shipped (Shahriar's v2.1 order)
1. **In-game UPDATE CHECK** (menu UPDATE + Settings row): queries GitHub
   `repos/hasan092-sudo/tagarena-ar/releases/latest`, compares versions, shows new
   version + release notes, downloads the APK with progress bar, opens the Android
   installer via a content-provider URI (install-unknown-apps permission flow handled
   with explanation + settings deep link). Latest = clear "You are on the latest
   version ✓". Offline/HTTP/parse/download errors show the real reason + retry.
   Honest: full signed APK installed over the old version by Android (data preserved);
   no byte-delta patching is claimed.
2. **Own player name:** first-run name prompt (type own name or generated name),
   editable in Profile/Settings; the old forced "Shahriar" default is gone for everyone
   (credit line "Engineered by Shahriar Hasan" remains). Name used in HUD, matches,
   public rooms, friends and chat.
3. **Shareable profile:** profile screen with avatar icon (8) + colour (8) pickers,
   level/XP bar, wins/tags/matches/accuracy/favourite weapon (shots/hits/kills now
   tracked per weapon), SHARE MY PROFILE (generated profile-card image + text + code via
   system share sheet), COPY PROFILE CODE, IMPORT A PROFILE CODE. Codes are
   checksum-protected snapshots; invalid/tampered codes rejected with a reason.
   QR generation not included (manual code + share sheet always work) — roadmap.
4. **Add Friend:** local friends list (avatar/name/level/stats), ADD FRIEND by pasting
   a profile/friend code, SHARE MY CODE, INVITE (creates online room, share invite),
   REMOVE, empty-state guidance, self-add blocked, duplicates refresh instead of duping.
   Stable per-install player ID; no server/database/account.
5. **All settings = tap-to-change pickers:** every settings row shows its current value
   with a › chevron and opens a clean picker sheet (list options with ✓ on current,
   slide-up animation, applies + saves instantly). Sensitivity is a −/+ stepper picker.
   Also picker-ised: match time, perk, weapon colour, avatar icon/colour, pause-menu
   gyro/night/torch. No slider-only controls remain.
6. **UI/interface/animation/design redesign (headline):** new premium menu (hero
   identity panel with logo/avatar/name/level/XP + mode cards + bottom nav), animated
   aurora/star/grid background, gradient buttons with accent bars/shadows/staggered
   entrance, consistent headers, picker sheets, profile/friends/update card screens,
   cleaner settings. Automated overlap audits over every screen incl. new ones/pickers.

All v2.0 features kept: 18 weapons, gyro-off stillness, hit registration, online relay
fallback, Auto Public, Same Room hotspot, Night Mode, HUD editor, cover finder, shield
rules, ammo economy, kill-refill, duel reset, long deathmatch times, approved logo.

## Tests (test-output.txt)
- **2,685 JVM checks PASS, 0 fail** (was 1,522): all prior suites plus v2.1 —
  version comparison (newer/equal/older/v-prefix), GitHub release JSON parsing fixtures
  (APK asset pick, size, notes, no-APK/garbage rejection), profile/friend code
  roundtrips, tamper/garbage rejection, name sanitizing, XP/level, add-friend
  add/refresh/self-block, friends serialize roundtrip, picker layouts, new-screen
  presence, and pairwise no-overlap + on-screen audits for EVERY screen (incl. menu,
  profile, friends, name setup, pickers at 8/4 options + stepper).
- Tap-through: every button on every screen hit-tests at its centre (in the 2,685).
- Build-time no-dead-options check: **138 actions** verified handled in MainActivity.
- APK: apksigner v2+v3 valid, badging v2.1.0/code 4, certificate identical to v2.0.
- Screenshots: not possible here (no emulator/KVM; Canvas cannot render on JVM).
  Layout is coordinate/overlap-tested; his phone is the visual check — UI is NOT
  claimed fixed until his verdict.

## Zero-defect QA checklist (pass = verified here, phone = needs his phone)
| Area | Result |
|---|---|
| Update check: newer/latest/offline/error states | PASS (logic+fixtures) / phone install |
| Update download progress + installer + permission flow | PASS (code paths) / **PHONE ONLY** |
| First-run name prompt, generated name, rename | PASS (logic) / phone |
| Profile screen, avatar pickers, level/XP/stats | PASS (logic) / phone visual |
| Share profile card/code, copy, import valid/invalid | PASS (logic) / phone share sheet |
| Friends add/refresh/self-block/remove/invite | PASS (logic) / phone + 2nd phone invite |
| Every setting via picker sheet + stepper | PASS (tap-through + handlers) / phone feel |
| Menu/profile/friends/update/name screens overlap | PASS (automated audits) / phone visual |
| All v2.0 regressions (gyro/hits/online logic/shield/ammo/duel/DM) | PASS (in suite) / phone |
| Pause/back/exit, rapid tap, picker modal blocking | PASS (logic) |
| Aspect ratios / on-screen bounds, all screens | PASS |

## Honest untested list (only his phone can prove — not claimed fixed)
- Update install end-to-end on his iQOO Neo10 (download, unknown-apps permission,
  installer, data preserved after update).
- UI/animation/design quality and feel — his verdict decides; share-sheet/profile-card
  rendering, friend invite with a second phone, online end-to-end, camera/person
  detection, dark-room Night Mode, gyro/sound/vibration/FPS, launcher icon.
- QR code join/share not included; manual codes + share sheet are the working path.

## Roadmap (not shown as buttons — no dead options)
QR profile/friend join, voice chat, up to 8 players / FFA / team revive, ML-Kit pose
detection, ARCore anchoring, full Bangla translation.
