#!/usr/bin/env bash
# Usage:
#   ./testing_java.sh TEAM1 TEAM2
# Optional env overrides:
#   OUTPUT_VERBOSE=true|false
#   SHOW_INDICATORS=true|false
#   SAVE_REPLAY=true|false
#   VALIDATE_MAPS=true|false
#   ALTERNATE_ORDER=true|false

set -uo pipefail

if [[ $# -ne 2 ]]; then
  echo "Usage: $0 TEAM1 TEAM2" >&2
  exit 1
fi

TEAM1="$1"
TEAM2="$2"

OUTPUT_VERBOSE="${OUTPUT_VERBOSE:-false}"
SHOW_INDICATORS="${SHOW_INDICATORS:-false}"
SAVE_REPLAY="${SAVE_REPLAY:-false}"
VALIDATE_MAPS="${VALIDATE_MAPS:-false}"
ALTERNATE_ORDER="${ALTERNATE_ORDER:-false}"

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

# Ensure classpath cache exists
if [[ ! -f ".bc26_classpath" ]]; then
  echo "Missing .bc26_classpath. Run:" >&2
  echo "  ./gradlew classes" >&2
  echo "  ./gradlew -q printRuntimeClasspath > .bc26_classpath" >&2
  exit 1
fi

CP="$(cat .bc26_classpath)"
MAIN_CLASS="battlecode.server.Main"

# Build map list from maps/ directory
if [[ ! -d "maps" ]]; then
  echo "Error: maps/ directory not found (expected at: $SCRIPT_DIR/maps)" >&2
  exit 1
fi

MAPS="$(
  find maps -maxdepth 1 -type f -name '*.map26' -printf '%f\n' 2>/dev/null \
    | sed 's/\.map26$//' \
    | awk 'NF' \
    | sort -u
)"

if [[ -z "$MAPS" ]]; then
  echo "Error: No .map26 files found in maps/" >&2
  exit 1
fi

MAPS_CSV="$(printf "%s\n" "$MAPS" | paste -sd, -)"
MAP_COUNT="$(printf "%s\n" "$MAPS" | wc -l | tr -d ' ')"

mkdir -p matches

t1_noncoin=0; t1_coin=0; t2_noncoin=0; t2_coin=0
matches_seen=0

print_status() {
  local map="$1" matchup="$2" winner="$3" kind="$4"
  echo
  echo "[UPDATE] $matchup on $map -> $winner ($kind)"
  echo "$TEAM1: non coin flip wins $t1_noncoin"
  echo "$TEAM2: non coin flip wins $t2_noncoin"
  echo "$TEAM1: coin flip wins $t1_coin"
  echo "$TEAM2: coin flip wins $t2_coin"
  echo "------------------------------------"
}

run_and_extract() {
  local A="$1"
  local B="$2"

  local replayFile="matches/${A}-vs-${B}-on-maps.bc26"
  local -a JVM_PROPS=(
    "--add-opens=java.base/jdk.internal.misc=ALL-UNNAMED"
    "--add-opens=java.base/jdk.internal.math=ALL-UNNAMED"
    "--add-opens=java.base/jdk.internal.util=ALL-UNNAMED"
    "--add-opens=java.base/jdk.internal.access=ALL-UNNAMED"
    "--add-opens=java.base/sun.security.action=ALL-UNNAMED"
    "-Dbc.server.wait-for-client=false"
    "-Dbc.server.map-path=maps"
    "-Dbc.server.robot-player-to-system-out=${OUTPUT_VERBOSE}"
    "-Dbc.server.debug=false"
    "-Dbc.engine.debug-methods=false"
    "-Dbc.engine.enable-profiler=false"
    "-Dbc.engine.show-indicators=${SHOW_INDICATORS}"
    "-Dbc.game.team-a=${A}"
    "-Dbc.game.team-b=${B}"
    "-Dbc.game.team-a.url=${SCRIPT_DIR}/build/classes"
    "-Dbc.game.team-b.url=${SCRIPT_DIR}/build/classes"
    "-Dbc.game.team-a.package=${A}"
    "-Dbc.game.team-b.package=${B}"
    "-Dbc.game.maps=${MAPS_CSV}"
    "-Dbc.server.validate-maps=${VALIDATE_MAPS}"
    "-Dbc.server.alternate-order=${ALTERNATE_ORDER}"
  )

  if [[ "${SAVE_REPLAY}" == "true" ]]; then
    JVM_PROPS+=("-Dbc.server.save-file=${replayFile}")
  fi

  # Run match headless; capture all output for parsing
  java "${JVM_PROPS[@]}" -cp "${CP}" "${MAIN_CLASS}" -c=-
  echo "__JAVA_EXIT__$?"
}

consume_records() {
  local map="" matchup="" winner="" kind="" java_exit=0
  local winner_line=""

  while IFS= read -r line; do
    if [[ "$line" == __JAVA_EXIT__* ]]; then
      java_exit="${line#__JAVA_EXIT__}"
      break
    fi

    [[ "$line" =~ ^\[server\] ]] || continue

    if [[ "$line" =~ \ vs\.\ .*\ on\  ]]; then
      local tmp="${line#\[server\]}"
      tmp="${tmp#"${tmp%%[![:space:]]*}"}"
      matchup="${tmp% on *}"
      map="${tmp##* on }"
      continue
    fi

    if [[ "$line" == *" wins "* ]]; then
      winner_line="$line"
      continue
    fi

    if [[ "$line" =~ ^\[server\][[:space:]]*Reason: ]] && [[ -n "${winner_line}" ]]; then
      local reason_lc
      reason_lc="$(printf "%s" "$line" | tr '[:upper:]' '[:lower:]')"
      kind="NONCOIN"
      [[ "$reason_lc" == *coin* ]] && kind="COIN"

      winner=""
      if [[ "$winner_line" == *"$TEAM1"* ]]; then
        winner="$TEAM1"
      elif [[ "$winner_line" == *"$TEAM2"* ]]; then
        winner="$TEAM2"
      fi

      if [[ -n "$map" && -n "$matchup" && -n "$winner" ]]; then
        if [[ "$winner" == "$TEAM1" ]]; then
          if [[ "$kind" == "COIN" ]]; then ((t1_coin++)); else ((t1_noncoin++)); fi
        else
          if [[ "$kind" == "COIN" ]]; then ((t2_coin++)); else ((t2_noncoin++)); fi
        fi
        ((matches_seen++))
        print_status "$map" "$matchup" "$winner" "$kind"
      fi

      winner_line=""
    fi
  done

  if [[ "$java_exit" -ne 0 ]]; then
    echo "[WARN] java exited with status $java_exit (continuing)." >&2
  fi
}

# Run both sides
consume_records < <(run_and_extract "$TEAM1" "$TEAM2")
consume_records < <(run_and_extract "$TEAM2" "$TEAM1")

echo
echo "========== FINAL SUMMARY =========="
echo "$TEAM1: non coin flip wins $t1_noncoin"
echo "$TEAM2: non coin flip wins $t2_noncoin"
echo "$TEAM1: coin flip wins $t1_coin"
echo "$TEAM2: coin flip wins $t2_coin"

TOTAL=$((t1_noncoin + t1_coin + t2_noncoin + t2_coin))
EXPECTED=$((2 * MAP_COUNT))
echo "[INFO] Matches counted: $TOTAL ; expected: $EXPECTED (= 2 × maps)" >&2
echo "[INFO] Parsed match records seen: $matches_seen" >&2
