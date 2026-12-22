# Nodexa - Engineering Notes for the Team

This document is the map. Read it before your first commit.

## What Nodexa is

A native, multiplatform P2P messenger built on the Tox protocol: one shared
Kotlin codebase (Kotlin Multiplatform + Compose Multiplatform) rendering to
Android, Desktop, and WebAssembly. No servers, no accounts, end-to-end
encrypted by design.

- App: `nodexa-global/nodexa/` — this repo is the only place you commit.
- `nodexa-global/nodexa-legacy/` — the old Java/TRIfA fork. **Reference only,
  never import from it.**
- `nodexa-global/ToxAndroidRefImpl`, `Antox`, `aTox` — upstream reference
  clones. Read-only.

## Architecture

```
composeApp/            UI + platform entrypoints (Android/Desktop/Wasm)
core/                  Domain, models, ToxClient API, storage, platform bindings
  tox/ToxClient.kt     THE seam: the entire app talks through this interface
  tox/StubToxClient.kt Full simulation of protocol behaviour + persistence
  store/               SQLDelight schema, NodexaStorage (SQL or in-memory)
```

Rules:

1. UI never touches platform code — only `ToxClient` + `createToxClient()`.
2. When the real c-toxcore bindings land (v0.3), only the factory actuals
   change. If you find yourself editing UI to swap backends, the abstraction
   has leaked — fix the abstraction instead.
3. c-toxcore is the only C dependency, always a black box. Never hand-roll
   crypto, never edit c-toxcore.

## Toolchain and build

Installed portably (no system package manager on this box):

- JDK 21 `~/tools/jdk`, Gradle 8.9 `~/tools/gradle`, Android SDK 35
  (`platform-tools`, `build-tools;35.0.0`) `~/Android/Sdk`.

```bash
source ~/tools/env.sh      # sets JAVA_HOME, ANDROID_HOME, GRADLE_OPTS
cd ~/Projects/Nodexa/nodexa-global/nodexa

./gradlew build                          # everything + unit tests
./gradlew :core:jvmTest                  # fast backend test loop
./gradlew :composeApp:assembleDebug      # APK -> composeApp/build/outputs/apk/debug/
./gradlew :composeApp:packageUberJarForCurrentOS
./gradlew :composeApp:run                # desktop app
./gradlew :composeApp:wasmJsBrowserDistribution   # web render build
./gradlew :composeApp:buildFlatpak      # Flatpak bundle -> composeApp/build/compose/flatpak/
```

The `buildFlatpak` task depends on `packageUberJarForCurrentOS` and calls
`packaging/flatpak/build-flatpak.sh`, which copies the uber jar into the
manifest directory and runs `flatpak-builder` against
`packaging/flatpak/com.bvmdebu.nodexa.yml` (runtime org.freedesktop.Platform
24.08 + openjdk21 SDK extension). The manifest bundles the jar, JRE, launcher,
desktop/AppStream metadata, icon and `libopus.so.0`/`libvpx.so.12`. The icon
lives at `packaging/linux/nodexa.svg`
(source) and `nodexa.png` (rendered 512px), and is copied into
`composeApp/src/commonMain/composeResources/drawable/nodexa.png` for the
desktop window icon, and `composeApp/src/androidMain/res/drawable/ic_launcher_nodexa.png`
for the Android launcher (declared in `AndroidManifest.xml`).

## Rendering screenshots (no device needed)

The UI compiles to WebAssembly, so screens render in a headless browser.

1. `./gradlew :composeApp:wasmJsBrowserDistribution`
2. Serve `composeApp/build/dist/wasmJs/productionExecutable/` over HTTP with
   `application/wasm` for `.wasm` files:
   `node scripts/serve-wasm.mjs` (listens on `http://localhost:8080`).
3. Deep links: `#<screen>` for `contacts, add, requests, groups, recents,
   newconference, hub, storyeditor, archive, blocked, profile, settings,
   backup, about, bootstrap, lock, onboarding, chats, allcontacts`. Add
   `?x=<unique>` to force a reload (hash-only changes do not reload). Demo-id
   routes (`chat`, `group`, `groupinfo`, `friendinfo`) and auto-call/incoming
   hooks were removed with the demo data.
4. Light/dark: the app follows the system appearance by default. In
   Playwright set the page `colorScheme: 'dark'` or `'light'` (Wasm
   `isSystemInDarkTheme()` reads `prefers-color-scheme`), or use the in-app
   Settings -> Appearance chips. Capture both modes with Playwright chromium
   (headless, `--no-sandbox --enable-unsafe-swiftshader`), then **verify
   uniqueness** (md5 or pixel sampling) — identical images mean a stale bundle.
6. No demo screenshots are committed any more. Capture screens on demand
   into a temporary directory for visual review; the app starts empty until
   real contacts/messages exist.

## Traps this repo has already fallen into

1. **Same-document navigation**: URLs differing only by hash do NOT reload the
   page, so every screenshot showed the first screen. Always add a unique
   query param per capture.
2. **Kotlin changes never hot-reload** in `wasmJsBrowserDevelopmentRun` —
   restart the dev server or build a fresh distribution.
3. **`/tmp` is a 793 MB tmpfs on this machine.** Gradle temp is redirected to
   `~/tools/tmp` via `GRADLE_OPTS` in `env.sh`. Watch disk during big builds.
4. **Wasm-incompatible Kotlin in shared code**: no `String.format`, no
   `@JvmInline`, no `asDynamic`. Keep shared code wasm-safe.
5. **SQLDelight in-memory driver needs its schema**:
   `JdbcSqliteDriver(url, schema = NodexaDb.Schema)` or you get
   "no such table".
6. **Renaming/moving the project folder** leaves stale Gradle caches that
   fail dexing — `./gradlew clean` + delete `.gradle` dirs.
7. **JVM target mismatch**: Kotlin `jvmTarget` and Java `compileOptions`
   must both be 17, or the build fails.
8. **JDBC does not exist in wasm** — persistence is real on Android/Desktop,
   in-memory on the render target (by design; see `NodexaStorage`).

## UI system (adaptive glass)

### Navigation & gestures
- Back stack lives in `App.kt` (`backStack`, `go`, `goBack`); top-level tabs
  (Home, Social Hub, Calls) reset the stack, every other destination pushes.
- `PlatformBackHandler` (expect/actual) wires Android's system back button to
  `goBack()`; a 28dp left-edge horizontal drag does the same on every target.
- Home = hero shortcuts (Requests [friend + group invites combined], Groups,
  Chats, Archived) + unified Recents feed (messages from chats/groups, call
  events, upcoming requests) + Friend+ FAB. `ChatsScreen` lists conversations
  and its Chat+ FAB opens `AllContactsScreen` (full address book).
- Gestures: swipe-right a chat bubble to quote it, long-press menus on
  bubbles, press-scale on buttons/tiles, animated screen transitions.
- Drawer keeps the long tail of features (Profile, Settings, Backup & restore,
  About, Blocked, ...) so the hero/bottom bar/settings don't repeat them.
- Chat timeline merges messages and (when `callEventsInChat` is on) inline
  call-event rows; call preferences live in the Calls settings group
  (`callAudioQuality`, `callVideoQuality`, `videoStartCameraOff`), plus
  `stripExif` (privacy) and `localDiscovery` (network).
- Recents seen/dismiss marks are persisted in settings (`recentsClearAllAt`,
  `recentsCallsSeenAt`, `recentsRequestsSeenAt`, `recentsChatSeen` via
  `encodeChatSeenMarks`/`decodeChatSeenMarks`) so they survive restarts and
  clear from any entry point. Drawer back closes the drawer; edge-swipe back
  is a 16dp strip; chat follows new messages only near the bottom (otherwise
  a "New messages" pill appears); double-tap a bubble to love-react; tapping
  the active bottom-bar tab scrolls Home to top; swipe conversation rows
  left = Archive, right = Pin/Unpin (`SwipeChatRow` on Home Recents and the
  Chats page, revealed hint layer + spring-back); Esc = back (desktop/hardware
  keyboard), Ctrl/Cmd+F toggles in-chat search. Chat drafts persist per chat
  (settings `chatDrafts`, `encodeChatDrafts`/`decodeChatDrafts`) with "Draft:"
  previews in lists. Multi-select mode (long-press -> Select) offers
  copy/delete/forward with a recipient picker dialog; message long-press menu
  also has an Info dialog (type, status, time, attachment, reply, reaction,
  sender, and EXIF-strip state for own photos).
- Chat rendering batch: `/me ` messages render as italic action lines
  (`isActionMessage`/`actionMessageBody`); URLs and `tox:` ids are linkified
  (`LinkAnnotation`, tox ids copy to clipboard with a toast-style notice);
  `>` lines are tinted greentext (theme-aware green); long messages (>520
  chars or 10+ lines) collapse behind Show more/Show less; received group
  bubbles show a deterministic sender colour from `senderId` (`stableHash`
  into dark/light palettes, persisted in `ChatMessage.senderId/senderName` via
  migration `3.sqm`). Timeline paging keeps the newest 30 rows
  (`PAGE_SIZE`), auto-loads older pages when the reverse layout reaches the
  top, and shows a "Load N older messages" chip. The chat menu has Export chat
  (Text/JSON preview, copied to clipboard via `exportChatAsText`/
  `exportChatAsJson`); picked media bytes are stored under the attachment name
in the app media directory and photos render via `LocalMediaImage` (video
thumbnails/playback remain placeholders); the media viewer has Save/Share/Open stub actions and
  deterministic thumbnail gradients; file bubbles show live speed/ETA
  (`transferStats`); duplicate attachment names are auto-numbered
  (`uniqueFileName`); messages/transfers composed while a peer is offline stay
  `SENDING` with a pulsing "Sending…" label and flush when the peer reconnects
  (`StubToxClient` queue + `unblockContact`/`start` flush); the recording
  banner has an animated waveform and a discard button. Settings replace the
  old auto-download toggle with `autoAcceptPolicy` (None/Images/All,
  `AutoAcceptPolicy` + `shouldAutoAccept`); legacy `autoDownloadMedia`
  snapshots migrate to `All`.
- Identity & profile batch: presence (`Presence`: Online/Away/Busy, saved as
  `settings.myPresence`) with auto-away after 5 min idle
  (`Presence.shouldAutoAway`, `StubToxClient` ticker + `touchActivity`, any
  send/profile action revives an auto-away presence); avatar presets
  (`AvatarPresets`/`avatarBrush` in Ui.kt) with identicon fallback, profile
  picker dialog, friends' `Contact.avatarKey` (seeded, persisted in SQL
  migration `4.sqm` + snapshot codec); nospam rotation (`ToxId.withNospam`,
  `checksum`, `randomNospam`, `regenerateNospam`) changes the ID/QR while
  keeping the public key; QR save/share actions (platform-layer notice, `tox:` link
  copied) and a Scan QR dialog that simulates a scan from the clipboard
  (camera arrives with the platform layer); encrypted `.tox` save
  export/import (`exportToxSave`/`importToxSave`, `NODEXA-TOX-SAVE-1:` +
  PBKDF2/AES-GCM via `NodexaCrypto`, payload via `encodeToxSavePayload`/
  `decodeToxSavePayload`); multi-profile identities (`profilesData`/
  `activeProfileId` settings, `profiles` flow, create/switch/deleteProfile,
  max 5); friend alias (`Contact.alias`, `displayName`), favorites
  (`Contact.favorite`, star badge, sort priority after pinned), remove-friend
  dialog "Keep chat history" (`removeContact(keepHistory)`), accepted requests
  inject the greeting as the first chat message and unread=1; request message
  capped at 300 chars + 50 pending requests (`addContact` returns clear
  errors).
- Calls batch: quick replies (`settings.quickCallReplies`, `decodeQuickReplies`/
  `encodeQuickReplies`, max 6 × 120 chars, editor dialog in Settings → Calls)
  offered on incoming calls via `declineCallWithMessage` (declines, logs a
  missed call, sends the reply in chat); outgoing calls to OFFLINE friends set
  `CallInfo.waiting` and show a 30s waiting screen (`StubToxClient.ringTimeoutMs`,
  default `RING_TIMEOUT_MS = 30_000`) that logs a missed call without
  auto-answering, incoming ringing calls also time out after 30s; ringback /
  ringtone / end cues go through `app/platform/CallPlatform.kt` expect/actual
  `playCallTone` stubs; draggable picture-in-picture self-view (`SelfViewPip`)
  on video calls; call stats overlay toggled from the top bar (codec, bitrate,
  fps, resolution from `callQualityProfile(callAudioQuality, callVideoQuality)`,
  route, transport, animated VU meter); audio routing (`AudioRoutes`:
  Earpiece/Speaker/Headset/Bluetooth, `ToxClient.audioRoute` + `setAudioRoute`,
  video defaults to Speaker, `speakerOn` mirrors Speaker) with a chip picker
  above the controls; proximity screen-off hook (`setProximityScreenOff`)
  engaged for active earpiece voice calls.
- Groups batch: group metadata `Contact.topic`/`greeting` (+ `avatarKey`
  presets) persisted via migration `5.sqm`; owner-only
  `updateGroupProfile` and the Edit group dialog (name/topic/description/
  greeting/avatar); roles via `GroupRoles` (owner/moderator/member/observer,
  seeded g1/g2) with `setGroupMemberRole`, moderator-aware `removeGroupMember`
  and the member actions dialog (role chips, Message privately, Kick);
  `openPrivateChat` creates a direct contact for non-friend members and
  navigates to that chat; inviting posts a system note and the group greeting;
  `MessageKind.SYSTEM` notes render as centred pills in chat and can be hidden
  with `settings.groupSystemMessages` (Settings → Groups); `persistGroupPeerlist`
  controls whether `snapshot()` caches `groupMembers` (Settings → Groups);
  group file transfers carry a `sha256` (`fileTransferHash`), stay resumable
  after pause and are marked `verified` on completion.
- Social Hub batch: hub posts and stories carry attachment metadata
  (`attachmentName`, `trimMs`, `markup`, `mediaSha256`, `HubPost.repostOfAuthor`)
  persisted via SQL migration `6.sqm` + snapshot codec; composer has
  Photo/Video/Voice/File chips opening `MediaEditorDialog` (file name, 1–120s
  trim slider for video/voice, markup overlay text for photo/video) and shows
  an attachment summary chip; `MediaEditorDialog` is reused by the story
  editor (Photo/Video/Voice) and both previews show trim/markup/sha; posts
  show markup overlay, attachment label, and a `SHA …` verified badge;
  `repostHubPost` creates a repost with "Reposted from X" header (own posts
  cannot be reposted); feed has a "MY POSTS" strip (tap to filter), All/My
  posts chips, per-post hide-author (eye-off) writing
  `settings.hiddenHubAuthors` with a hidden-authors banner (Show/Hide/Unhide);
  post activity bell opens `PostActivityDialog` fed by `buildPostActivity`
  (likes/comments/views on own posts); private reply saves a chat draft via
  `decodeChatDrafts`/`encodeChatDrafts` and optionally opens the chat; audience
  capped at `MAX_POST_AUDIENCE` (12) with clear errors, plus text caps
  `MAX_POST_LENGTH` (1000), `MAX_COMMENT_LENGTH` (300), `MAX_STORY_LENGTH`
  (300); hub media hashes use `hubMediaHash`. Story + Status two-area redesign
  awaits open decisions D7/D10.
- Settings / network / maintenance batch: hybrid bootstrap (§0) —
  `CommunityBootstrapNodes` expanded to 8 curated nodes, `parseNodesJson`
  validates nodes.tox.chat JSON, `refreshCommunityNodes()` fetches via
  `core/platform/HttpFetch` (real HTTPS on Android/Desktop, null on wasm →
  silent fallback) and caches `fetchedCommunityNodes` +
  `communityNodesRefreshedAt`; fallback order custom → fresh community →
  bundled static (`activeBootstrapNodes(settings)`), `bootstrapAttemptBatch`
  picks deterministic shuffled batches of ~5; Bootstrap screen shows top 5 +
  "Show all N", Refresh list and Import JSON (manual list merges into custom);
  proxy dialog (None/SOCKS5/HTTP, host/port validation via
  `validateProxyConfig`) and UDP auto-off (`effectiveUdpEnabled`); Network
  settings add Re-bootstrap timeout, Battery timeout, Wi-Fi only, Connection
  health dialog (per-friend UDP/TCP/latency from `peerHealth`, relay list from
  `relays`, Reconnect now → `reconnect()`); Maintenance dialog (stats via
  `databaseStats`, `clearAppCache`, `vacuumDatabase`, test notification/ringtone
  through platform hooks); display prefs: `fontSize` (FontSizes.scale applied
  in `NodexaTheme`), `accentColor` (`accentColorFor` overrides primary),
  `language` (`localizeLabel` for bottom-nav + Settings title; full catalogue
  pending); `confirmCall` gates call starts in FriendInfo/ChatScreen, `confirmQuit`
  gates the root back button through `platform/Exit.kt`; proxy/font/accent/etc
  persisted in both storage and snapshot codecs.
- Android native backend: NDK r27 cross-compiles libsodium, opus, libvpx and
  c-toxcore for arm64-v8a into `libnodexa_tox.so` (+ `libopus.so`, script
  `native/build-android.sh`). `native/bridge/nodexa_tox_jni.c` exposes the flat
  bridge through JNI; `JniToxEngine` wraps it and the Android copy of
  `NativeToxClient` (androidMain) mirrors the desktop one (savedata under
  `filesDir/nodexa/tox_savedata.bin`, Social Hub/status wire sync, real
  friends/messages/files/ToxAV signalling). `ToxClientFactory.android` picks
  it whenever `System.loadLibrary("nodexa_tox")` succeeds.
- Native desktop backend (v0.3 first slice, real c-toxcore):
  `native/bridge/nodexa_tox_bridge.c` (flat C API over c-toxcore v0.2.19 +
  toxav: identity/savedata/nospam, bootstrap & TCP relays, friends,
  connection status, messages + read receipts, file send/recv with chunk
  requests, ToxAV call signalling; callbacks are queued as events) is linked
  with libsodium + system opus/vpx into
  `core/src/jvmMain/resources/native/linux-x86_64/libnodexa_tox.so`
  (`native/build-desktop.sh` documents the full rebuild from source).
  `ToxCoreBridge` (JNA) loads/extracts the library and wraps the event queue;
  `NativeToxClient` extends `StubToxClient` and overrides the real network
  operations (start/stop with savedata under `dataDir/tox_savedata.bin`,
  identity sync, add/accept/remove friends, send/receive messages, read
  receipts, file transfers, ToxAV call start/answer/end) while keeping the
  shared state flows; `ToxClientFactory.jvm` selects it whenever the bridge
  loads (desktop + Android arm64 run native c-toxcore; wasm preview stays on
  the stub for visual verification).
  `NativeP2PTest` proves two real toxcore instances exchange a friend request,
  messages, read receipts and a verified file transfer over LAN discovery
  (no stub protocol, no server). Not yet covered natively: ToxAV media
  codecs/capture (audio/video frames are not sent — signalling only), NGC
  groups/conferences, hub sync, Android JNI bindings, and the web preview.
- Status & backup rules (product spec): the Status area supports text,
  photo, video and voice; video/voice are capped at `MAX_STATUS_MEDIA_MS`
  (3 minutes, optional trim) and unsaved statuses expire after
  `STATUS_TTL_MS` (24h) for both sender and receivers; `Story.saved` (via
  `setStorySaved`) keeps a saved/downloaded status permanently and
  `purgeExpiredStatuses()` removes expired unsaved ones. Story/post mode
  (`HubPost`) is permanent with any media type/size (trim is only a composer
  helper). Backups use a real `NDXBKP1:` archive (`exportBackup` /
  `restoreBackup(password, archive)`, transactional, PBKDF2 + AES-GCM, strong
  passphrase policy `validateBackupPassword`: 8+ chars, not digits-only), with
  native toxcore savedata bundled for the desktop backend; Social Hub content
  is excluded from backups unless `settings.backupSocialHubSelf` is enabled,
  and then only the user's own posts (incl. reposts) and own statuses are
  included (`socialBackupContent`). The app ships without demo data: stub
  `StubToxClient` starts empty, has no auto-replies or simulator, the Settings
  Demo section and wasm auto-call/incoming hooks are gone; test fixtures live
  only in `SeededStubClient` under jvmTest. Onboarding offers "Restore from
  backup" before PIN setup.
- Onboarding collects name +
  status message, warns about no PIN recovery; lock screen has a "Forgot PIN?"
  explainer dialog.
- Chats page lists 1:1 conversations only (groups live on the Groups page).
  Home Recents entries auto-clear when read/visited from anywhere (chat opens,
  calls list, requests screen — tracked by `RecentsUiState` timestamps) and
  can be cleared with "Clear all"; newer activity re-appears automatically.
- Chats open bottom-anchored (`LazyColumn(reverseLayout = true)`, newest at
  index 0 above the composer) so messages grow upward over time.
- Network -> Bootstrap nodes opens `BootstrapNodesScreen`: community nodes can
  only be disabled together via "Disable Community Nodes" (never removed
  individually), custom nodes are stored in
  `NodexaSettings.customBootstrapNodes`, always active, removed individually,
  and tried with automatic fallback (`activeBootstrapNodes` in core).

### First-run onboarding & mandatory security
- On persistent platforms a fresh install (or legacy plaintext DB) must
  complete `OnboardingScreen`: welcome -> profile name -> 4-digit PIN (set +
  confirm) -> optional biometric unlock. PIN lock and the AES-256-GCM
  encrypted database are mandatory; Settings shows them as status rows and
  only allows rotating the PIN, locking now, and toggling the optional
  (simulated, stub-backed) biometric unlock.
- The wasm preview uses in-memory storage (`persistent == false`) so setup is
  bypassed there; use the `#onboarding` deep link to preview the flow.

`com.bvmdebu.nodexa.app.theme.NodexaTheme(darkTheme)` supports native light
and dark appearance. `NodexaSettings.themeMode` (`"system"` default,
`"light"`, `"dark"`) is persisted via `NodexaStorage`; `App.kt` combines it
with `rememberSystemDarkTheme()` (Android/Wasm `isSystemInDarkTheme()`,
Linux desktop polls XDG/GTK/KDE preferences off the main thread) and wraps
the app in `NodexaTheme`.

- Token palettes: `NodexaDarkColors` / `NodexaLightColors` exposed through
  `LocalNodexaColors` and dynamic `NodexaPalette` getters (`Bg`, `Surface`,
  `SurfaceHigh`, `Text`, `TextSoft`, `TextDim`, `Teal`, `Sky`, `Blue`,
  `Violet`, `Pink`, `Amber`, `Green`, `Red`, ... plus
  adaptive neutral surfaces `Tint`, `TintSoft`, `TintStrong`, `TintStroke`,
  `TintStrokeStrong`, `CardFill`, `CardBorder`, `Hairline`). UI code uses
  these tokens rather than fixed white/dark colors; fixed whites remain only
  on genuinely dark media/story/call surfaces.
- Background: `GlassBackground(backdrop = settings.chatBackground)` draws a
  layered mesh (vertical base gradient + soft radial glows, separate
  dark/light palettes) from `backdropPalette(preset, dark)` plus a subtle
  28dp dot grid. The same preset's `chatTint` feeds the chat gradient, so the
  theme backdrop is app-wide. Settings -> General holds both "Theme"
  (System/Light/Dark) and "Theme backdrop" (Aurora/Midnight/Ocean/Forest) —
  there is no separate Appearance section; a custom image chat background is
  a separate future feature.
- Panels: `GlassCard` is flat (no elevation shadow — on the translucent
  light fill a shadow bleeds through and tints the whole card) with 18dp
  radius using `CardFill`/`CardBorder`; `IconTile` uses neutral adaptive
  `Tint`/`TintStroke`;
  buttons are 48/44/38dp high with 14dp corners. `SectionHeader` is an
  uppercase tracked overline. Accent color is restrained teal; status colors
  (`Green`, `Amber`, `Red`) stay semantic.
- Motion & finish: screen changes cross-fade with a short lift
  (`AnimatedContent` in `App.kt`), chat rows animate in via `animateItem()`,
  `GradientButton` and `GradientCircleButton` press-scale with a spring
  (the circular buttons add a soft radial glow halo in the lead colour),
  `QuickTile` tiles press-scale over a gradient icon chip, `SectionHeader`
  carries a 3dp teal-to-sky accent tick, `EmptyState` rings its icon in a
  gradient with a faint aura, and PIN dots spring on entry. Dark cards get a
  faint top sheen; keep motion subtle and never blocking.
- Calls remain an intentionally cinematic dark stage in both themes by
  locally providing the dark palette in `CallScreen` (`LocalNodexaColors` +
  `LocalContentColor`), so call controls stay legible in light appearance.
- Every `Scaffold` uses `containerColor = Color.Transparent` and every
  `TopAppBar` a transparent container color, so the aurora background shows
  through. Never replace it with a flat single-color background.

## Feature parity status vs the legacy app

The redesigned adaptive light/dark app implements the legacy feature inventory
on the shared `ToxClient` seam (`core/tox/ToxClient.kt`, simulated by
`StubToxClient.kt` and persisted through SQLDelight on Android/Desktop):

| Area | Implemented |
|------|-------------|
| Friends | Add by Tox ID, own Tox ID copy + QR pattern, friend requests accept/decline, address book, friend info, block/unblock, archive, remove, auto-accept setting |
| Chats | Direct + group, delivery states, typing + auto-replies, reply quotes, long messages, reactions, pin, mute, search, clear, mark unread, media viewer, voice notes, file transfers (pause/resume/cancel) |
| Groups | Invite-only private groups, owner-managed (create, rename, invite, remove, roles), group invites, 8-member cap, group info, group voice/video calls |
| Calls | Direct voice/video (ring/answer/decline/mute/speaker/camera/end), conference up to 21 (standalone + group), shared call controls, minimize-to-bar, call log with filters, call-back, delete/clear |
| Social Hub | Feed, audience selection, photo/video posts, likes, comments, views, delete own posts, data-usage meter, auto-download toggle, disable hub |
| Stories | 24h expiry, text/photo/video, editor with backdrops, viewer progress, prev/next, reply, repost, save, delete own |
| Profile | Display name, status message, avatar, stats, Tox ID copy + QR |
| Settings | General (Theme, backdrop, font size, accent colour, language, confirm call/quit, Enter-to-send, compact lists), Notifications, Data & privacy (auto-accept media, Social Hub self-backup toggle, disable hub), Privacy & security (4-digit PIN app lock, lock now, PIN change, database encryption, window security), Groups, Calls (incl. quick replies), Battery, Network (proxy, timeouts, Wi-Fi only, connection health, bootstrap nodes), Maintenance, Backup & restore, About |
| Security | Mandatory onboarding: 4-digit PIN + AES-256-GCM encrypted local database (PBKDF2-wrapped data key, PIN never stored - only a salted verifier), optional biometric unlock (simulated until platform bindings), password-encrypted backup archive export/restore + onboarding import |
| Notifications | Snackbar events for messages, requests, group invites, calls |

All of it stays serverless and peer-to-peer: the only external touchpoint is
the Tox DHT/bootstrap nodes used to find peers.

Encryption notes (`core/src/commonMain/.../crypto`, `store/SecureStorage`):

- PBKDF2-HMAC-SHA256 (210k iterations) derives the key-encryption key from the
  4-digit PIN; a random 256-bit data key is wrapped by that KEK, so changing
  the PIN re-wraps only the key.
- The whole `NodexaSnapshot` is AES-256-GCM encrypted as one blob (random
  96-bit IV per save) — the plaintext SQL tables are wiped once encryption is
  on. Only the wasm preview target uses in-memory storage, where encryption is
  a no-op because nothing persists.
- The implementation is pure Kotlin (wasm-safe) and is cross-checked byte for
  byte against `javax.crypto` in `crypto/*Test`.

Deliberately deferred or simulated (documented, not fake):

- Real c-toxcore protocol and native bindings (v0.3) — UI only knows
  `ToxClient` + `createToxClient()`, so only the factory actuals change.
- Real camera/microphone capture and ToxAV media transport (v0.5);
  call controls are wired to the `ToxClient` state surface.
- Real file pickers / platform media storage, system notifications,
  Android `FLAG_SECURE` window security.
- i18n (legacy had 30+ locales — English only for now).
- Push notifications were removed from the legacy fork by the user's decision
  and are not part of Nodexa.

## Definition of done for a PR

- `./gradlew build` green (includes `:core:jvmTest`)
- New backend behaviour has a test in `core/src/jvmTest` (use
  `StubToxClient(InMemoryNodexaStorage())` for isolation)
- UI changes re-render correctly: screenshots distinct, light and dark appearance intact
- README roadmap updated if a milestone moved