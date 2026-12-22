#!/usr/bin/env bash
# Rebuilds the desktop JVM native bridge (c-toxcore + ToxAV + libsodium) into
# core/src/jvmMain/resources/native/linux-x86_64/libnodexa_tox.so
#
# Prerequisites (already present in ~/tools/tox-deps on the build machine):
#   - libsodium 1.0.20 built with --with-pic into ~/tools/tox-deps/prefix
#   - c-toxcore v0.2.19 built with -DCMAKE_POSITION_INDEPENDENT_CODE=ON
#     -DBUILD_TOXAV=ON -DMUST_BUILD_TOXAV=ON in ~/tools/tox-deps/src/c-toxcore/build
#   - system libopus + libvpx development packages
#
# Full bootstrap from scratch:
#   curl -sSLo /tmp/libsodium.tgz https://download.libsodium.org/libsodium/releases/libsodium-1.0.20.tar.gz
#   tar xzf /tmp/libsodium.tgz -C ~/tools/tox-deps/src
#   (cd ~/tools/tox-deps/src/libsodium-1.0.20 && CFLAGS="-fPIC -O2" ./configure \
#      --prefix=$HOME/tools/tox-deps/prefix --enable-static --disable-shared --with-pic && make -j4 && make install)
#   git clone --depth 1 --branch v0.2.19 https://github.com/TokTok/c-toxcore.git ~/tools/tox-deps/src/c-toxcore
#   (cd ~/tools/tox-deps/src/c-toxcore && git submodule update --init --recursive --depth 1 && mkdir build && cd build && \
#      PKG_CONFIG_PATH=$HOME/tools/tox-deps/prefix/lib/pkgconfig cmake .. -DCMAKE_PREFIX_PATH=$HOME/tools/tox-deps/prefix \
#        -DCMAKE_BUILD_TYPE=Release -DCMAKE_POSITION_INDEPENDENT_CODE=ON -DBUILD_TOXAV=ON -DMUST_BUILD_TOXAV=ON \
#        -DUNITTEST=OFF -DAUTOTEST=OFF -DDHT_BOOTSTRAP=OFF -DBOOTSTRAP_DAEMON=OFF -DBUILD_MISC_TESTS=OFF -DBUILD_FUN_UTILS=OFF && \
#      make -j4 toxcore_static)
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
TOX="${TOX_CORE_SRC:-$HOME/tools/tox-deps/src/c-toxcore}"
PREFIX="${TOX_PREFIX:-$HOME/tools/tox-deps/prefix}"
OUT="$ROOT/core/src/jvmMain/resources/native/linux-x86_64"
mkdir -p "$OUT"
gcc -shared -fPIC -O2 -o "$OUT/libnodexa_tox.so" \
  "$ROOT/native/bridge/nodexa_tox_bridge.c" \
  -I"$TOX/toxcore" -I"$TOX/toxav" -I"$PREFIX/include" \
  "$TOX/build/libtoxcore.a" "$PREFIX/lib/libsodium.a" \
  -lopus -lvpx -lm -lpthread
echo "Built $OUT/libnodexa_tox.so"
