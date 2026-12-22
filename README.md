# Nodexa

Nodexa is a native, multiplatform peer-to-peer messenger built on the Tox
protocol: one Kotlin codebase for Android and Desktop with the same goal and
the same feature set as the original Nodexa app (direct messages, file
transfers, voice/video calls, invite groups, Social Hub stories/posts and 24-hour statuses).
BVMDebu maintains the Nodexa application.

## Architecture decision

- **Everything is 100% Kotlin** (Kotlin Multiplatform + Compose Multiplatform):
  UI, application logic, storage, calls UX.
- **Single exception — the Tox protocol area**: `c-toxcore` is linked as a
  black-box C library behind a thin Kotlin API (`core` module). No protocol
  logic is reimplemented; no C code is written by this project, only the
  interop boundary.
- The old Java fork (`nodexa-legacy/`) is kept as a reference only. Nothing is
  reused from it.

## Modules

| Module       | Purpose                                                                    |
|--------------|----------------------------------------------------------------------------|
| `core`       | Shared domain: models, `ToxClient` API, repositories, platform bindings    |
| `composeApp` | Shared Compose UI + per-platform entrypoints (Android/Desktop)             |

## Targets

- Android (minSdk 31 = Android 12, applicationId `com.bvmdebu.nodexa`)
- Desktop JVM (Windows/macOS/Linux)
- iOS targets are intentionally removed for now; re-adding them is a three
  line change in each module's `build.gradle.kts` plus an `iosMain` source set.

## Feature surface (v0.2)

Modern adaptive UI (Compose Multiplatform, Inter typography, Material Rounded
icons, light and dark appearance, layered aurora background) with full legacy
feature parity on the shared `ToxClient` interface:

- **Chats**: direct and group messages with delivery states, typing
  indicators, reply-to quotes, long messages,
  reactions, pin/mute/archive/block/clear, in-chat search, image/media viewer,
  voice recording and playback, file transfers with pause/resume/cancel.
- **People & groups**: Tox ID copy + QR pattern, friend requests
  (accept/decline), address book, friend info, invite-only owner-managed
  private groups (create, rename, invite, remove, roles, max 8 members),
  group invites, group voice/video calls.
- **Calls**: direct voice/video calls (ring/answer/decline/mute/speaker/
  camera/end), standalone conferences up to 21 participants, group calls,
  minimize-to-bar, recent call history with filters, call-back and
  delete/clear.
- **Social Hub**: friends-only feed (lifetime "story/post" mode with any
  file type or size: Photo/Video/Voice/File + trim/markup editor), audience
  selection, likes, comments, views, delete own posts, reposts, My Posts
  strip, post activity inbox, hide/unhide authors and private replies saved as
  chat drafts. The Status area supports text, photo, video and voice; video
  and voice are capped at 3 minutes and every unsaved status expires after
  24 hours for both sender and receivers, while saved/downloaded statuses stay.
  Backups include nothing from Social Hub unless the opt-in Settings toggle is
  on, and then only your own posts, reposts and statuses.
- **Profile, settings & security**: avatar/name/status editing, stats,
  Appearance (System/Light/Dark, persisted), General/Notifications/Data &
  privacy/Privacy & security/Battery/Network settings (incl. bootstrap node
  list), password-encrypted backup archive export/restore (strong passphrase,
  never a PIN), About, mandatory first-run onboarding (profile + 4-digit PIN +
  AES-256-GCM encrypted local database, optional biometric unlock, or restore
  from an encrypted backup archive).
- **Theme**: System/Light/Dark + app-wide theme backdrop (Aurora, Midnight,
  Ocean, Forest) applied to the aurora background and chat gradient — both
  live in General settings (no separate Appearance section).
- **Calls settings**: audio quality (8/20/64 kbps), video quality preset,
  start video with camera off, inline call-event rows in chats.
- **Navigation & gestures**: bottom bar Home/Social/Calls, Home hero shortcuts
  (Requests combining friend + group invites, Groups, Chats, Archived),
  unified Recents feed (messages, calls, requests; entries clear when visited
  or via Clear all), Chats page (1:1 only) with a Chat+ button opening the
  all-contacts page, back stack with Android back button and left-edge
  swipe-to-go-back, swipe-right on a chat bubble to reply, bottom-anchored
  chat scroll (newest at the composer), swipe chat rows left to archive /
  right to pin, double-tap a bubble to react.
- **Native backend (desktop preview)**: real c-toxcore + ToxAV bridge via JNA
  for identity, DHT bootstrap, friends, messaging, read receipts, file
  transfers and call signalling; verified by a two-instance P2P test. Android
  JNI bindings and ToxAV media transport are the next backend milestones.
- **Settings / network**: 8 bundled community bootstrap nodes + cached
  `nodes.tox.chat` refresh + JSON import + show-all, proxy (SOCKS5/HTTP, UDP
  auto-off), connection health (UDP/TCP per friend + relays), timeouts,
  Wi-Fi-only, font size, accent colour, language picker, confirm call/quit and
  maintenance tools (cache, vacuum/stats, test notification/ringtone).
- **Social Hub**: posts with Photo/Video/Voice/File attachments, trim + markup
  editor, hash-verified badges, reposts, My Posts strip, post activity inbox,
  hide/unhide authors, private replies saved as chat drafts, and per-post
  audience caps.
- **Groups**: topic, description, greeting and avatar (owner-edited),
  moderator/observer roles with member actions (role change, kick, private
  message), system-message toggle, offline peer-list caching and hash-verified
  resumable file transfers.
- **Calls**: five bundled 30-second NCS ringtones (On & On, Heroes Tonight,
  Invincible, My Heart, Sky High) with artist attribution, quick replies for
  declining incoming calls (editable list in Settings), 30s ring timeout with
  a waiting screen for offline friends, ringback/end sound hooks, draggable
  PiP self-view, live call stats overlay (codec/bitrate/fps/VU) and audio
  routing (earpiece/speaker/headset/Bluetooth).
- **Identity**: Online/Away/Busy presence with auto-away, avatar presets,
  device photo or camera-captured avatar and identicon fallback, nospam rotation (new Tox ID without losing friends),
  QR share/scan (clipboard-simulated until the camera layer), password-
  encrypted `.tox` save export/import, up to 5 local profiles, friend aliases,
  favorites and remove-with-history.
- **Chat**: camera capture chip (Android) plus `/me` action messages, linkified URLs/`tox:` ids, greentext,
  deterministic group sender colours, long-message Show more/Show less,
  older-message paging, Text/JSON chat export, Photo/Video/File picking with
  real local previews for photos, media viewer Save/Share/Open (stubbed
  platform actions), transfer speed/ETA, auto-numbered duplicate attachments,
  offline queue with pulsing "Sending…", voice waveform + discard, and an
  Auto-accept media policy (None/Images/All).
- **Network**: dedicated Bootstrap nodes page — community nodes can only be
  switched off together ("Disable Community Nodes"), users can add/remove
  multiple custom nodes with automatic fallback; local discovery toggle.
- **Privacy extras**: incognito keyboard, strip EXIF metadata from outgoing
  photos (preference persisted; byte-level stripping pending real upload
  pipeline).
- **Settings**: grouped into General, Notifications, Calls, Groups, Privacy &
  security, Battery, Network and Maintenance; settings search is not needed
  for this single scroll.
- **Persistence**: SQLDelight storage on Android/Desktop so everything
  survives restarts; picked media bytes are cached in the app's private media
  directory keyed by attachment/avatar name.

The desktop JVM backend runs real **c-toxcore + ToxAV** through a JNA bridge
(`native/bridge/nodexa_tox_bridge.c`, `NativeToxClient`): DHT bootstrap,
friends, messaging, read receipts, file transfers, call signalling and
Social Hub/status sync. Android uses the same c-toxcore engine through a JNI bridge
(`native/bridge/nodexa_tox_jni.c`, bundled `libnodexa_tox.so` + `libopus.so`
for arm64-v8a, armeabi-v7a and x86_64); the internal wasm render target keeps
the shared `ToxClient` seam on `StubToxClient` for visual verification only. The
app ships with no demo data; the app stays serverless — Tox DHT/bootstrap
nodes are the only external touchpoint. See `docs/ENGINEERING-FOR-JUNIOR.md`
for the architecture map and `docs/REMAINING.md` for the open work.

## Screenshots

No demo screenshots are bundled. Render any screen on demand with the wasm
preview (`node scripts/serve-wasm.mjs` after
`./gradlew :composeApp:wasmJsBrowserDistribution`) — the recipe is in
`docs/ENGINEERING-FOR-JUNIOR.md`.

## Status / roadmap

- [x] v0.1 — Project skeleton, shared UI shell, `ToxClient` API with stub
- [x] v0.2 — Full legacy feature surface on the stub backend, adaptive
      light/dark UI, Linux Flatpak packaging
- [ ] v0.3 — Real Tox backend: c-toxcore bindings (JNI Android arm64 + JNA
      Desktop done for identity/friends/messages/files/call signalling;
      ToxAV media, NGC groups and on-device verification pending)
- [ ] v0.4 — Media pipeline: local picker/preview for photos is done; camera
      capture, audio recording, remote media-byte sync and EXIF stripping on
      real outgoing bytes remain
- [ ] v0.5 — ToxAV calls, conferences and media transport over the real stack

## Building

A JDK 17+ is required (21 recommended). On this machine, first run
`source ~/tools/env.sh`, then from this directory:

```bash
./gradlew :composeApp:run          # desktop app
./gradlew :composeApp:assembleDebug    # Android APK (needs ANDROID_HOME)
./gradlew build                    # everything + unit tests

# Linux Flatpak bundle (x86_64) with a bundled Java runtime and app icon.
# Requires flatpak-builder + org.freedesktop.Sdk//24.08 + openjdk21 extension
# (host can also run flatpak-builder via org.flatpak.Builder):
./gradlew :composeApp:buildFlatpak
# -> composeApp/build/compose/flatpak/Nodexa-0.2.0-x86_64.flatpak (built & verified)

# Install the bundle (user scope):
flatpak install --user composeApp/build/compose/flatpak/Nodexa-0.2.0-x86_64.flatpak
flatpak run com.bvmdebu.nodexa
```

Flatpak is the chosen Linux distribution format. The manifest
`packaging/flatpak/com.bvmdebu.nodexa.yml` (runtime `org.freedesktop.Platform//24.08`,
`org.freedesktop.Sdk.Extension.openjdk21//24.08`) installs the desktop uber jar,
a bundled JRE, the launcher, AppStream metadata, icon and `libopus.so.0`/`libvpx.so.12`
for the native Tox bridge. It requests `--share=network` (DHT/local discovery),
Wayland/X11 and `xdg-download`. Building the bundle requires `flatpak-builder`
on the host — it is not available inside this sandboxed development runtime, so
the Gradle task prepares everything and invokes `packaging/flatpak/build-flatpak.sh`.
The icon and `.desktop` assets under `packaging/linux/` are reused for the
Flatpak and the desktop window (`Main.kt`).
