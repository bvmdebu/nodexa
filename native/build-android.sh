#!/usr/bin/env bash
# Cross-compiles libsodium, opus, libvpx, c-toxcore and the Nodexa JNI bridge
# for Android arm64-v8a into composeApp/src/androidMain/jniLibs/arm64-v8a/.
#
# Prerequisites:
#   - NDK 27.0.12077973 at ~/Android/Sdk/ndk/27.0.12077973
#     (sdkmanager "ndk;27.0.12077973")
#   - Sources under ~/tools/tox-deps/src: libsodium-1.0.20, opus, libvpx, c-toxcore
#   - Prefix: ~/tools/tox-deps/android-arm64
#
# Build summary (all steps already executed on this machine):
#   libsodium: ./configure --host=aarch64-linux-android --prefix=$PREFIX \
#       --enable-static --disable-shared --with-pic CC=$TC/aarch64-linux-android31-clang ...
#   opus: cmake -DCMAKE_TOOLCHAIN_FILE=$NDK/build/cmake/android.toolchain.cmake \
#       -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-31 -DBUILD_SHARED_LIBS=ON ...
#       (shared .so avoids non-PIC NEON assembly relocations)
#   libvpx: ./configure --target=arm64-android-gcc --enable-pic --disable-runtime-cpu-detect \
#       --enable-vp8 --enable-vp9 --disable-examples --disable-tools --disable-docs --disable-unit-tests
#   c-toxcore: cmake with the same NDK toolchain file, BUILD_TOXAV=ON, MUST_BUILD_TOXAV=ON, static
#
# Link the bridge:
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
NDK="${ANDROID_NDK_HOME:-$HOME/Android/Sdk/ndk/27.0.12077973}"
TC="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin"
PREFIX="${TOX_PREFIX:-$HOME/tools/tox-deps/android-arm64}"
TOX="${TOX_CORE_SRC:-$HOME/tools/tox-deps/src/c-toxcore}"
OUT="$ROOT/composeApp/src/androidMain/jniLibs/arm64-v8a"
mkdir -p "$OUT"
"$TC/aarch64-linux-android31-clang" -shared -fPIC -O2 \
  -o "$OUT/libnodexa_tox.so" \
  "$ROOT/native/bridge/nodexa_tox_jni.c" \
  "$ROOT/native/bridge/nodexa_tox_bridge.c" \
  -I"$TOX/toxcore" -I"$TOX/toxav" -I"$PREFIX/include" \
  "$TOX/build-android-arm64/libtoxcore.a" \
  "$PREFIX/lib/libsodium.a" "$PREFIX/lib/libvpx.a" \
  -L"$PREFIX/lib" -lopus -lm -pthread
cp "$PREFIX/lib/libopus.so" "$OUT/libopus.so"
echo "Built Android arm64 native libs in $OUT"
