# Nodexa — Remaining work (whole project)

Status as of 2026-12-20. Frontend parity, adaptive light/dark glass UI,
encrypted PIN + AES-256-GCM database, `.ndxbkp` backup/restore, built-in NCS
ringtones (5 x 30s WAV with attribution), local picked-media storage/preview
(profile photo, chat photos, Status/Story photo previews), desktop P2P backend
slice (c-toxcore + ToxAV signalling + Social Hub/status metadata sync), Android
arm64 backend and the reorganized Settings screen are complete. Verified with
`:core:jvmTest` (112 tests), all Kotlin targets compile, Android debug APK and
desktop uber jar contain the ringtone assets.

## 1. Backend
- **ToxAV real media transport**: AUDIO media frames are wired end-to-end —
  bridge receive/send callbacks, JNA/JNI, NativeToxClient `callAudioFrames`
  flow + `sendCallAudioFrame`, and CallScreen streams 20 ms 16 kHz mono PCM
  through platform `startCallAudio` (Desktop TargetDataLine/SourceDataLine,
  Android AudioRecord with VOICE_COMMUNICATION source → platform AEC/NS/AGC /
  AudioTrack). Video frames are decoded to Compose bitmaps and shown full-screen
  + local camera stream rendered in the draggable PiP (Android Camera2
  ImageReader YUV_420_888 capture, throttled to 5 fps). Remaining: desktop
  webcam capture, DSP echo cancellation on desktop, and real two-device A/V
  verification.
- **Android native backend**: DONE — NDK r27 installed, libsodium/opus/
  libvpx/c-toxcore cross-compiled, JNI bridge (`native/bridge/nodexa_tox_jni.c`
  -> `libnodexa_tox.so` + `libopus.so` in
  `composeApp/src/androidMain/jniLibs/{arm64-v8a,armeabi-v7a,x86_64}/`),
  `JniToxEngine` + Android `NativeToxClient`, `ToxClientFactory.android`
  selects it when the library loads. Remaining: on-device verification. An API
  35 x86_64 emulator (`~/Android/Sdk/emulator`, AVD `nodexa35`) is installed;
  launch with `-gpu off -no-window` in this sandbox (SwiftShader segfaults).
- **NGC groups & conferences**: native foundation is in place — bridge
  `ntox_group_*` create/join/leave/invite/invite-accept/send-message/query/
  topic/role/kick plus callbacks (message, invite, join/exit, self-join, name),
  JNA + JNI bindings, and `NativeToxClient` wiring for create/invite/accept/
  send/receive/leave/profile topic/roles/kick. Group file chunks, group calls
  and a two-node delivery test still need completion; local-discovery loopback
  created/accepted the invite but did not deliver a group message (group DHT
  announce likely needs bootstrap/relay connectivity).
- **Hub/status media bytes**: wire sync still transports post/status metadata
  only (text, media label, file name, trim, markup, hash); local previews
  render picked bytes stored under the attachment name. Bytes still need
  chunked transfer/upload between peers.
- **Real attachment transport**: File attachments now transfer real bytes over
  Tox file transfer (`ntox_file_send_data`, chunk requests copy the registered
  payload; receiving chunks are assembled and saved under
  `~/.nodexa/media` / Android `filesDir/media` using `mediaStorageFileName`),
  verified by `NativeP2PTest` with a 9000-byte payload. Photo/Video chips still
  create metadata messages; voice messages record real mono 16 kHz WAV and play
  locally; camera capture is wired on Android. Remaining: route Photo/Video
  bytes through the file transfer too, and real audio/video capture for calls.
- **Key lifecycle + background service resolution (D2)**: Android foreground
  service and boot receiver now gate on `backgroundKeepAlive` and start as a
  `dataSync` foreground service; verified on an API 35 x86_64 emulator
  (`isForeground=true`, `types=0x1`, no FGS exception).

## 2. Android platform layer
- Biometric unlock is bound to an Android Keystore AES-256-GCM key
  (`nodexa_biometric_token_v1`, auth-required with a 60 s validity window):
  `SecureStorage.enableBiometricUnlock`/`unlockWithBiometric` accept platform
  protect/unprotect callbacks, desktop/wasm are identity. Remaining:
  on-emulator fingerprint-enrolment runtime verification.
- Notifications: channels, MessagingStyle, inline reply, hide-content,
  open-chat tap, test notification, group-message sender titles and
  cancel-on-open are wired. Remaining: per-chat mute behaviour (chat-level mute
  flag currently only gates in-app alerts).
- Foreground keep-alive service + boot receiver: Android 14+ FGS type rules.
- Runtime permissions: notification permission is requested; camera/mic/media
  permissions are declared. Voice recording uses RECORD_AUDIO; camera capture
  is wired in chat and profile avatar dialogs through ACTION_IMAGE_CAPTURE +
  FileProvider (`res/xml/file_paths.xml`), returning JPEG bytes for local
  storage/EXIF stripping. Remaining: camera/mic runtime verification on the
  emulator.
- Picker returns name + MIME + bytes (SAF on Android, AWT FileDialog on
  desktop, capped at 24 MB); profile gallery picker and chat Photo/Video/File
  pickers are wired. Add camera capture and real voice recording.
- Share target + `tox:` deep links prefill Add friend / open chat; non-tox
  text sharing arrives as a draft/compose prefill.
- Crash handler writes `filesDir/crash-last.txt`; add an in-app crash report
  reader + report action.

## 3. Frontend / UI polish
- Status vs Story/Post two-area UI is finalized (Status = 24h text/photo/
  video/voice <=3 min; Stories/Posts = permanent, any file/size). Remaining:
  dedicated Status viewer carousel polish and saved-status gallery screen.
- Real local images render for profile photo, chat photos, Status/Story photo
  previews and the media editor; video thumbnails/playback are still icon
  placeholders.
- Compose/desktop packaging: Flatpak bundle built and launched on the host
  (`composeApp/build/compose/flatpak/Nodexa-0.2.0-x86_64.flatpak`, x11 +
  wayland sockets, bundled JRE/opus/vpx). Android APK installed and launched
  on an API 35 x86_64 emulator (onboarding, encrypted DB setup, Settings,
  background keep-alive service verified).

## 4. Codebase cleanup / reorganization
- `ContactsScreen.kt` still contains Home, Chats and AllContacts; split shared
  components and remove remaining unused imports/warnings.
- Windows/macOS packaging workflow added at
  `.github/workflows/native-build.yml` (matrix: ubuntu/windows/macos; tests
  plus `packageReleaseDistributionForCurrentOS` for exe/dmg, APK/jar/wasm on
  Linux). Needs to run on GitHub or another host; cannot execute locally.
- Keep test fixtures strictly under `core/src/jvmTest` (`SeededStubClient`);
  never re-introduce demo seeds in production code.
- Refresh `docs/ENGINEERING-FOR-JUNIOR.md` architecture tables as backend
  bindings land; update `.kilo/skills/nodexa-tox-backend/SKILL.md` with the
  Android NDK build steps.
- No demo screenshots are committed.

## Explicitly deferred / by design
- Cloud/account services, push notifications, telemetry: none (P2P only).
- Glass theme is always-dark by design; appearance chips follow system or
  choose light/dark explicitly as implemented.
- Decision items D1, D4, D5, D8, D11 remain minor product choices; D3/D6/D7/
  D10/D12 are resolved in the implementation (strong backup passphrase,
  onboarding restore, Status vs Story/post rules, swipe Archive/Pin).
