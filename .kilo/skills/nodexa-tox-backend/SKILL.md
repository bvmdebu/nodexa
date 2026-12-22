---
name: nodexa-tox-backend
description: How to replace the stub Tox backend with real c-toxcore bindings (JNI Android, cinterop Desktop) without touching UI - the v0.3 milestone plan.
---

# Swapping in the Real Tox Backend (v0.3)

## The seam

All platform code talks to Tox exclusively through `core/src/commonMain/.../tox/ToxClient.kt`. The UI consumes `createToxClient()` (expect/actual per platform). `StubToxClient` implements the full interface with simulated protocol behaviour.

To go live: implement `RealToxClient : ToxClient` per platform and change ONLY the three factory actuals (`ToxClientFactory.android.kt`, `.jvm.kt`, `.wasmJs.kt`). Zero UI changes.

## c-toxcore strategy (user decision: black-box C dependency)

- Never reimplement Tox protocol logic; link c-toxcore as the sole C dependency.
- **Android**: JNI. The legacy repos `nodexa-legacy/jni-c-toxcore` and `nodexa-global/ToxAndroidRefImpl/jni-c-toxcore` show the binding pattern (build c-toxcore per ABI with the NDK + CMake, expose a small JNI surface). Write fresh glue code; treat those repos as read-only reference.
- **Desktop**: Kotlin/Native `cinterop` against a system libtoxcore, or JNA against a shared build. Keep the same Kotlin API.
- **Wasm**: keep the stub (c-toxcore cannot run in a browser sandbox; a WebSocket-to-Tox bridge is a separate, later project).

## Implementation order

1. `core` gains a `nativeInterop` module: CMake presets for c-toxcore (with libsodium) per ABI: arm64-v8a, armeabi-v7a, x86_64 (Android), linux-x86_64 (desktop).
2. Define the C ABI surface (bootstrap, friend add/message, file chunking, AV later) as a thin `tox_native.h`.
3. Android `actual` wraps JNI calls; pump `tox_iterate` on a dedicated thread at 20-50 ms; map callbacks into `ToxEvent` SharedFlow.
4. Desktop `actual` via cinterop; reuse the same event mapping.
5. Bootstrap node list lives in `ToxOptions`/`BootstrapNode`; seed with nodes.net list at runtime, editable in Settings.
6. Persistence: SQLDelight for contacts/messages (v0.3), real file pickers + audio capture (v0.4), ToxAV calls (v0.5).

## Rules

- Crypto/protocol bugs are catastrophic - never hand-roll crypto, never patch c-toxcore.
- Keep `ToxClient` API stable; UI must not know whether it talks to the stub.
- The old Java fork (`nodexa-global/nodexa-legacy`) is reference-only; copy nothing wholesale.
