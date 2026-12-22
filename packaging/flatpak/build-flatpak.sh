#!/usr/bin/env bash
# Builds the Nodexa Flatpak bundle (com.bvmdebu.nodexa) from the desktop uber jar.
# Requires flatpak-builder + the org.freedesktop.Sdk//24.08 runtime and the
# org.freedesktop.Sdk.Extension.openjdk21//24.08 extension on the host:
#   flatpak install flathub org.freedesktop.Sdk//24.08 \
#       org.freedesktop.Sdk.Extension.openjdk21//24.08
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
FLATPAK_DIR="$ROOT/packaging/flatpak"
JAR_DIR="$ROOT/composeApp/build/compose/jars"
OUT_DIR="$ROOT/composeApp/build/compose/flatpak"

# Prefer a host flatpak-builder, otherwise use the org.flatpak.Builder Flatpak
# (works from inside sandboxed IDEs via flatpak-spawn) with the host user
# Flatpak installation (XDG_DATA_HOME=/home/<user>/.local/share).
BUILDER_MODE="direct"
if ! command -v flatpak-builder >/dev/null 2>&1; then
  if command -v flatpak-spawn >/dev/null 2>&1 &&
     flatpak-spawn --host flatpak run --command=flatpak-builder org.flatpak.Builder --version >/dev/null 2>&1; then
    BUILDER_MODE="builder-flatpak"
  else
    echo "flatpak-builder is required to build the .flatpak bundle." >&2
    echo "Install it on the host (e.g. 'flatpak install flathub org.flatpak.Builder' or your distro package) and re-run." >&2
    exit 1
  fi
fi

host_flatpak() {
  if command -v flatpak >/dev/null 2>&1; then flatpak "$@"; else flatpak-spawn --host flatpak "$@"; fi
}

JAR="$(ls -t "$JAR_DIR"/Nodexa-linux-x64-*.jar 2>/dev/null | head -1 || true)"
if [ -z "$JAR" ]; then
  echo "Desktop uber jar not found. Run: ./gradlew :composeApp:packageUberJarForCurrentOS" >&2
  exit 1
fi
cp "$JAR" "$FLATPAK_DIR/Nodexa.jar"

mkdir -p "$OUT_DIR"
cd "$FLATPAK_DIR"
rm -rf build-dir repo
if [ "$BUILDER_MODE" = "direct" ]; then
  flatpak-builder --force-clean --repo=repo build-dir com.bvmdebu.nodexa.yml
  host_flatpak build-bundle repo "$OUT_DIR/Nodexa-0.2.0-x86_64.flatpak" com.bvmdebu.nodexa
else
  flatpak-spawn --host sh -c "cd '$FLATPAK_DIR' && XDG_DATA_HOME=\"$HOME/.local/share\" flatpak run --command=sh org.flatpak.Builder -c 'XDG_DATA_HOME=\"$HOME/.local/share\" flatpak-builder --force-clean --repo=repo build-dir com.bvmdebu.nodexa.yml'"
  host_flatpak build-bundle "$FLATPAK_DIR/repo" "$OUT_DIR/Nodexa-0.2.0-x86_64.flatpak" com.bvmdebu.nodexa
fi
rm -rf "$FLATPAK_DIR/build-dir" "$FLATPAK_DIR/repo" "$FLATPAK_DIR/.flatpak-builder" "$FLATPAK_DIR/Nodexa.jar"
echo "Built $OUT_DIR/Nodexa-0.2.0-x86_64.flatpak"
