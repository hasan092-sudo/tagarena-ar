# TagArena AR v2.2.0 — Build Report (2026-12-19)

APK: `TagArenaAR-v2.2.apk` — 254,976 bytes (~249 KB), package `com.shahriar.tagarena`,
version 2.2.0 (code 5), min Android 8.0 (API 26), target API 34, landscape.
SHA-256: `808f6cf6cc446f6d1d7b975a16b3125ec223ef7b1e9f284a0bb08464776ecf0d`.
Signed with the SAME key as v1.0–v2.1 (certificate SHA-256 digest `b0fa828b…a6e5e`
verified identical on v2.1 and v2.2 APKs), installs over v2.0/v2.1 keeping all data.
Keystore + password stay local, never uploaded, never printed.
v2.2.0 supersedes the unpublished v2.1.0 release and keeps every v2.1 feature.
Not uploaded to GitHub by the builder — parent publishes v2.2.0 and deletes v2.0.0.
Old APKs and intermediates deleted; only the v2.2 APK is kept locally.

## Skills used (named proof)
Searched the catalog first (QR generation/scanning, in-game chat/messaging UI, MQTT
realtime sync): no genuinely better missing skill — hits were accessibility scanning,
Three.js/Expo UI, and generic Android testing. Nothing downloaded, so nothing external
needed AI-Hulud auditing. Applied, already installed:
- `gamedev-router`, `gamedev-fps-shooter` — kept native Java/Camera2/Canvas stack.
- `gamedev-game-ui-ux`, `ui-ux-pro-max`, `ui-ux-design-system`, `ui_design_impeccable`,
  `mobile-design-android` — chat list/thread, profile QR screen, menu CHAT nav + unread
  badge, friends CHAT buttons, sync-status labelling, overlap audits.
- `gamedev-game-feel`, `gamedev-game-visuals` — chat overlay, badges, existing animation.
- `android-emulator-testing`, `android_app_release_acceptance_gate` — QA checklist below;
  JVM tests + tap-through here, phone-only paths labelled, never claimed fixed.
- Zero external dependencies in the app; original art/sound/code only; nothing fake/demo.
  (OpenCV/segno were installed under /tmp ONLY to independently decode-verify the QR
  encoder during development; they are not in the APK.)

## What shipped (Shahriar's v2.2 order, on top of all v2.1 features)
1. **Name/profile auto-sync:** profile/friend codes are now v2 and carry a per-player
   sync secret (only inside the exchanged code) + updated-at timestamp. Changing name or
   avatar publishes a signed profile update (SHA-256 auth over the secret) to the
   ephemeral MQTT topic `tagarena/profile/v1/<playerId>` on change, on app open/resume,
   every 45 s while online, and in-match over the game transport. Friends subscribe to
   each other's profile topics; only authenticated, newest updates merge (spoofed,
   tampered, stale/replayed and unknown-player updates are rejected — unit-tested).
   Public opponents' current names also show in-match. UI states honestly:
   "Names auto-update when both of you are online" + live social-relay status.
   No database/account; topics are QoS0 non-retained, nothing stored by any server.
   Friends added with old v1 codes keep working; re-adding with a new code enables sync.
2. **Chat in-game + outside:** free-text typing with the real keyboard (input bar) inside
   a match plus the existing quick messages, recent messages shown in the chat overlay;
   separate CHAT section (menu nav with unread badge) listing friend DMs and match chat
   that continues after the match. DM delivery on deterministic pair topics, match chat
   over game transport + room topic, unique message ids with de-duplication across
   transports, ordering, timestamps, unread badges (menu/friends/list), delivered acks,
   offline pending queue with clear queued/sent/delivered states and auto-retry.
   History is stored only on the phones (local preferences, capped per thread).
   Non-friend DMs are ignored; removing a friend deletes/stops their chat.
3. **Profile QR code:** original QR encoder (`QrCode.java`, byte mode, ECC level M,
   versions 1–10, Reed-Solomon + interleaving + mask selection + BCH format/version
   info — no dependency, no fake pattern). PROFILE → MY PROFILE QR CODE shows the QR
   big and clear with avatar/name/level; SHARE QR IMAGE sends a branded QR image + code
   via the share sheet; copy-code and paste-code add always work. Friends can scan with
   any QR app and paste the code. In-game camera QR scanning is NOT included (labelled
   roadmap in-game, no dead scan button) rather than shipping an unreliable scanner.

All v2.1/v2.0 features kept: update check, own name, shareable profile, friends+invite,
tap-to-change pickers, premium UI, 18 weapons, gyro-off stillness, hit registration,
online relay fallback, Auto Public, Same Room hotspot, Night Mode, HUD editor, cover
finder, shield rules, ammo economy, kill-refill, duel reset, long deathmatch, logo.

## Tests (test-output.txt)
- **2,878 JVM checks PASS, 0 fail** (was 2,685): all prior suites plus v2.2 —
  v2 code secret roundtrips, name-change auto-sync merge, stale/spoofed/tampered/unknown
  update rejection, DM topic determinism, chat encode/decode roundtrip + garbage/length
  rejection, dedupe, time ordering, unread/mark-read, pending queue, ack→delivered,
  history serialize roundtrip + corrupt-line skipping, remove-thread, MQTT multi-topic
  subscribe packet, QR version sizing/matrix/finder/timing/dark-module/determinism/
  too-long rejection, menu/profile/chat screen actions, and the existing pairwise
  no-overlap + on-screen audits now covering chat list/thread and profile QR screens.
- **QR independent decode verification (development):** matrices rendered for payloads of
  5/25/86/75/150/210 chars (versions 1/2/6/5/8/10, incl. profile-code size) were decoded
  back to the exact strings by OpenCV's QRCodeDetector — all 6 DECODE OK.
- Tap-through: every button on every screen hit-tests at its centre (in the 2,878).
- Build-time no-dead-options check: **152 actions** verified handled in MainActivity.
- APK: apksigner v2+v3 valid, badging v2.2.0/code 5, certificate identical to v2.1.
- Screenshots: not possible here (no emulator/KVM; Canvas cannot render on JVM).
  Layout is coordinate/overlap-tested; his phone is the visual check.

## Zero-defect QA checklist (pass = verified here, phone = needs his phone)
| Area | Result |
|---|---|
| Name/avatar change → signed update encode/merge | PASS (logic) / 2 phones live |
| Spoof/tamper/stale/unknown sync rejection | PASS |
| Chat encode/decode/dedupe/order/unread/ack/queue | PASS (logic) / 2 phones live |
| Chat history local serialize + corrupt-line safety | PASS |
| Remove friend stops chat; non-friend DM ignored | PASS (logic) |
| QR encode structure + independent decode (V1–V10) | PASS (OpenCV-verified) |
| QR share image / share sheet | PASS (code paths) / **PHONE ONLY** |
| Chat/profile-QR/menu screens overlap + tap-through | PASS (automated audits) / phone visual |
| All v2.1/v2.0 regressions (update/profile/pickers/gyro/hits/online logic) | PASS (in suite) / phone |
| Pause/back/exit incl. chat screens, rapid tap | PASS (logic) |

## Honest untested list (only real phones can prove — not claimed fixed)
- Name/profile auto-sync and chat delivery end-to-end between two real phones/networks
  (relay reachability, latency, offline-queue flush, ack timing).
- In-game keyboard/chat overlay feel, share-sheet QR/profile-card rendering, launcher
  icon, UI/animation/design verdict — his call.
- Update install end-to-end, friend invite + online/Auto Public/LAN hotspot with a
  second phone, camera/person-detection, dark-room Night Mode/torch, gyro/sound/
  vibration/FPS.
- In-game QR camera scanning not included; scan with any QR app + paste code, or manual
  code — both work today.

## Roadmap (not shown as buttons — no dead options)
In-game QR scanning, voice chat, up to 8 players / FFA / team revive, ML-Kit pose
detection, ARCore anchoring, full Bangla translation.
