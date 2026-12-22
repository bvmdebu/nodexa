---
name: nodexa-build
description: Build, test, and run the native Nodexa app (KMP + Compose) in nodexa-global/nodexa - Gradle commands, toolchain setup, artifact paths, and device install.
---

# Building and Running Nodexa

Project root: `/home/debabratamondal/Projects/Nodexa/nodexa-global/nodexa` (package `com.bvmdebu.nodexa`, applicationId `com.bvmdebu.nodexa`, minSdk 31 / Android 12).

## Environment (required first)

```bash
source ~/tools/env.sh   # JAVA_HOME (Temurin 21), ANDROID_HOME (~/Android/Sdk), PATH
```

Toolchain: JDK 21 at `~/tools/jdk`, Gradle 8.9 at `~/tools/gradle`, Android SDK platform 35 + build-tools 35.0.0 at `~/Android/Sdk`. No system package manager exists (Flatpak runtime) - install tools as portable tarballs under `~/tools`.

## Common tasks

```bash
cd /home/debabratamondal/Projects/Nodexa/nodexa-global/nodexa

./gradlew build                                  # everything + unit tests (jvmTest)
./gradlew :core:jvmTest                          # core domain tests only
./gradlew :composeApp:assembleDebug              # Android APK
./gradlew :composeApp:packageUberJarForCurrentOS # desktop jar
./gradlew :composeApp:run                        # launch desktop app
./gradlew :composeApp:compileKotlinWasmJs        # web render target
```

## Artifacts

- Android APK: `composeApp/build/outputs/apk/debug/composeApp-debug.apk` (~22 MB)
- Desktop jar: `composeApp/build/compose/jars/composeApp-linux-x64-<version>.jar`
- Test report: `core/build/reports/tests/jvmTest/index.html`

## Gotchas

- Stale caches after moving/renaming the project folder: `./gradlew clean && rm -rf .gradle core/.gradle composeApp/.gradle` then rebuild (DexingNoClasspathTransform errors otherwise).
- JVM-target mismatch errors: Java compileOptions must stay at 17 in both module build files, matching Kotlin `jvmTarget`.
- Kotlin source changes do NOT hot-reload the wasm dev server - restart `wasmJsBrowserDevelopmentRun` to serve a new bundle.
- `String.format` / `@JvmInline` / `asDynamic` are unavailable on wasmJs - write wasm-safe Kotlin in shared code.
- Do not edit `local.properties` (holds sdk.dir, gitignored).
