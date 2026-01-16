#!/usr/bin/env bash
set -euo pipefail

# Usage:
#   ./run_one_java.sh TEAM_A TEAM_B MAP [PACKAGE_A] [PACKAGE_B]

A="$1"
B="$2"
MAP="$3"
PKG_A="${4:-$A}"
PKG_B="${5:-$B}"

: "${CP:?Set CP (runtime classpath) in environment}"
: "${CLASSES:?Set CLASSES (classesDirs path) in environment}"

java \
  -cp "$CP" \
  --add-opens=java.base/jdk.internal.misc=ALL-UNNAMED \
  --add-opens=java.base/jdk.internal.math=ALL-UNNAMED \
  --add-opens=java.base/jdk.internal.util=ALL-UNNAMED \
  --add-opens=java.base/jdk.internal.access=ALL-UNNAMED \
  --add-opens=java.base/sun.security.action=ALL-UNNAMED \
  -Dbc.server.wait-for-client=false \
  -Dbc.server.mode=headless \
  -Dbc.server.map-path=maps \
  -Dbc.server.robot-player-to-system-out=true \
  -Dbc.server.debug=false \
  -Dbc.engine.debug-methods=false \
  -Dbc.engine.enable-profiler=false \
  -Dbc.engine.show-indicators=false \
  -Dbc.server.validate-maps=false \
  -Dbc.game.team-a="$A" \
  -Dbc.game.team-b="$B" \
  -Dbc.game.team-a.url="$CLASSES" \
  -Dbc.game.team-b.url="$CLASSES" \
  -Dbc.game.team-a.package="$PKG_A" \
  -Dbc.game.team-b.package="$PKG_B" \
  -Dbc.game.maps="$MAP" \
  battlecode.server.Main -c=-
