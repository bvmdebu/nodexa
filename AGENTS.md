# Nodexa — Agent & rebuild context

Nodexa is a serverless peer-to-peer Tox messenger built with Kotlin Multiplatform + Compose Multiplatform (`core` + `composeApp`). Targets: Android (min SDK 31), Desktop JVM (Linux bundled Flatpak + uber jar), and an internal wasmJs visual-preview harness. iOS/macOS/Windows packaging are intentionally not produced in this environment. All protocol traffic travels over c-toxcore; there are no cloud services, accounts, telemetry, or push servers.

## Repository layout
- `core/` — protocol/domain layer: models, SQLDelight storage, encryption/PIN/backup, `ToxClient` seam, `StubToxClient` (tests + wasm preview), `NativeToxClient` (Desktop JVM JNA + Android JNI), native C bridge at `native/bridge/nodexa_tox_bridge.c` + `nodexa_tox_jni.c`.
- `composeApp/` — Compose UI (commonMain), Android platform layer, Desktop platform layer, wasm preview, bundled NCS ringtones (`composeApp/src/commonMain/composeResources/files/ringtones`), attribution (`.../files/licenses/NCS-ATTRIBUTION.txt`), prebuilt JNI libs (`composeApp/src/androidMain/jniLibs/{arm64-v8a,armeabi-v7a,x86_64}`), desktop native bridge (`core/src/jvmMain/resources/native/linux-x86_64/libnodexa_tox.so`).
- `native/` — C bridge sources and build scripts (`build-desktop.sh`, `build-android.sh`).
- `packaging/` — Flatpak manifest/launcher/desktop/metainfo and runtime libs (`libopus.so.0`, `libvpx.so.12`), Linux desktop/icon assets.
- `docs/` — `REMAINING.md` (current status/roadmap), `ENGINEERING-FOR-JUNIOR.md` (architecture), `Fix shots/` (user bug screenshots context).
- `.kilo/skills/` — project skills: build, conventions, render harness, Tox backend notes.
- `.github/workflows/native-build.yml` — CI matrix for Windows exe + macOS dmg (runners) and Linux APK/jar/wasm.

## Toolchain & environment
```bash
source ~/tools/env.sh   # JDK 21 (Temurin), ANDROID_HOME=~/Android/Sdk, PATH
```
- Kotlin 2.1.0, AGP 8.7.3, Compose Multiplatform 1.7.3, Gradle 8.9, JDK 21 (toolchain target 17), coroutines 1.9.0, kotlinx-datetime 0.6.1.
- Android SDK 35 + build-tools 35.0.0; NDK 27.0.12077973 at `~/Android/Sdk/ndk/27.0.12077973`.
- Native deps under `~/tools/tox-deps` (libsodium 1.0.20, c-toxcore v0.2.19 with toxav, opus, libvpx; prefixes for desktop and Android ABIs). Build output must stay under the repo source asset paths above.
- Heavy Gradle runs: `export TMPDIR=/home/debabratamondal/tmp-build && export GRADLE_OPTS="-Djava.io.tmpdir=/home/debabratamondal/tmp-build"` (sandbox `/tmp` is small).
- Keep working tree free of build outputs/caches; `local.properties` is local-only and ignored.

## Common build/test commands
```bash
source ~/tools/env.sh
./gradlew :core:jvmTest --console=plain
./gradlew :composeApp:compileKotlinDesktop :composeApp:compileDebugKotlinAndroid :composeApp:compileKotlinWasmJs --console=plain
./gradlew :composeApp:assembleDebug :composeApp:packageUberJarForCurrentOS :composeApp:wasmJsBrowserDistribution --console=plain
# Native bridges after editing native/bridge/*.c:
bash native/build-desktop.sh
bash native/build-android.sh   # arm64-v8a; armeabi-v7a/x86_64 linked the same way with their NDK clang + ~/tools/tox-deps/android-* prefixes
```
Artifacts: `composeApp/build/outputs/apk/debug/composeApp-debug.apk`, `composeApp/build/compose/jars/Nodexa-linux-x64-0.2.0.jar`, `composeApp/build/dist/wasmJs/productionExecutable`, Flatpak bundle `composeApp/build/compose/flatpak/Nodexa-0.2.0-x86_64.flatpak`.

Flatpak build requires host `flatpak-builder` or user Flatpak `org.flatpak.Builder` + `org.freedesktop.Sdk//24.08` + `org.freedesktop.Sdk.Extension.openjdk21//24.08` + `org.freedesktop.Platform//24.08`. `packaging/flatpak/build-flatpak.sh` supports both; inside sandbox use `flatpak-spawn --host ...` and host `XDG_DATA_HOME=/home/<user>/.local/share`. The Flatpak manifest uses `--socket=x11` (plus wayland) so Compose Desktop starts on Wayland hosts via XWayland.

## Current implementation status (see docs/REMAINING.md for details)
Completed: adaptive light/dark glass UI, onboarding + mandatory PIN/AES-256-GCM encrypted SQLDelight DB, optional Keystore-bound biometric unlock, PIN recovery, `.ndxbkp` encrypted backup/restore; chats (drafts, replies, reactions, multi-select, search, export, links, greentext, attachments, real local media previews/storage, real file transfer bytes over Tox file transfer, real microphone voice notes + playback); contacts/profiles/avatars (device photo + Android camera capture + EXIF strip); calls (direct ToxAV signalling + real audio frames end-to-end and video frames with Android Camera2 capture + desktop ffmpeg webcam capture, PiP self-view/drag, audio routes, stats, quick replies); NGC private groups (native `tox_group_*` bridge, JNA/JNI, create/invite/accept/join/leave/messages/topic/roles/kick, verified two-node delivery, group file chunks via lossless custom packets, group audio + video frames via custom packets); Social Hub/Status/Stories; settings reorganized into General/Notifications/Calls/Groups/Privacy & security/Battery/Network/Maintenance; five bundled 30-second NCS ringtones (On & On, Heroes Tonight, Invincible, My Heart, Sky High) with attribution; Android notifications/FGS keep-alive/boot receiver/crash report; `.github/workflows/native-build.yml` for Windows/macOS CI.

Known limitations/remaining:
- NGC group calls use NGC custom packets for audio/video rather than c-toxcore's legacy `toxav` group APIs (c-toxcore v0.2.19 has no modern NGC AV API). Group video works through the same chunk protocol but has no dedicated multi-party UI grid.
- Desktop webcam uses host `ffmpeg` (`/dev/video0`, AVFoundation/dshow); unavailable gracefully when ffmpeg/device absent. Desktop AEC is a lightweight custom DSP (delay-line echo suppressor + high-pass + noise gate + AGC/limiter), not studio-grade.
- No real iOS/macOS/Windows packaging built locally; CI workflow is provided.
- No release signing keystore/Play Store signing config; `.github` builds debug APK on Linux.
- Emulator AVD `nodexa35` exists for API 35; SwiftShader crashes in this sandbox so launch with `-gpu off -no-window` (audio disabled) for UI checks.
- On-device fingerprint enrollment and real two-device audio quality checks remain manual verification items.

## Conventions/constraints
- UI talks to Tox only through `ToxClient` + `createToxClient()`; keep wasm-safe commonMain (no JVM-only APIs), no emojis in UI, never use the word "rewind".
- Do not modify `nodexa-legacy/`, `Antox/`, `aTox/`, `ToxAndroidRefImpl/` reference clones.
- Never commit secrets, keystores, `local.properties`, or build outputs.
