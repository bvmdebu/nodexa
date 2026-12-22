---
name: nodexa-conventions
description: Project conventions for the native Nodexa codebase - module layout, versions, glass design tokens, naming rules, and what never to change.
---

# Nodexa Conventions

## Layout

- Workspace root `/home/debabratamondal/Projects/Nodexa` contains only `.kilo/` + `nodexa-global/`.
- `nodexa-global/nodexa/` is THE app (modules `core`, `composeApp`). `nodexa-global/nodexa-legacy/` is the old Java fork - read-only reference. `ToxAndroidRefImpl/`, `Antox/`, `aTox/` are upstream reference clones - never modify.
- Package: `com.bvmdebu.nodexa.core` / `com.bvmdebu.nodexa.app`. The app name is **Nodexa** - the word "rewind" must not appear anywhere (user decision).

## Stack (pinned)

- Kotlin 2.1.0, AGP 8.7.3, Compose Multiplatform 1.7.3, Gradle 8.9, JDK 21 (toolchain target 17).
- kotlinx-coroutines 1.9.0, kotlinx-datetime 0.6.1.
- Targets: Android (minSdk 31), Desktop JVM, wasmJs (render/preview). iOS removed by user choice - re-add is 3 lines + iosMain source set.
- Tests live in `core/src/jvmTest` (not commonTest) because they use `runBlocking`.

## Design system (glass)

- Theme: `theme/Theme.kt` - one always-dark scheme; background `#070B14`, primary `#2DD4BF`, secondary `#A78BFA`.
- `components/Ui.kt`: `GlassBackground` (glow orbs), `GlassCard` (white 6% fill, 10% border, 22dp radius), `Avatar` (teal-violet gradient), `statusColor`/`statusLabel`.
- All Scaffolds use `containerColor = Color.Transparent`; all TopAppBars use `TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)` so the gradient shows through.
- No plain white/WhatsApp-style surfaces; no emojis unless asked.

## Backend seam

- UI never imports platform Tox code - only `ToxClient` + `createToxClient()`.
- `StubToxClient` simulates the protocol (delivery states, typing, replies, transfers, calls, backup) and must stay compatible with the real backend's event flows.

## Work habits

- Never touch `nodexa-legacy/`, upstream clones, or `.kilo/agent-manager.json`.
- After UI changes: compile wasm + desktop, run `:core:jvmTest`, then render screenshots per the nodexa-render skill.
- Record durable facts in Kilo memory (short entries - long texts get truncated).
