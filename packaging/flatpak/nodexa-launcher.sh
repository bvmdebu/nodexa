#!/bin/sh
set -eu
CACHE="${XDG_CACHE_HOME:-$HOME/.cache}/nodexa"
mkdir -p "$CACHE"
export LD_LIBRARY_PATH="/app/lib${LD_LIBRARY_PATH:+:$LD_LIBRARY_PATH}"
exec /app/jre/bin/java -Djava.io.tmpdir="$CACHE" -jar /app/share/nodexa/Nodexa.jar "$@"
