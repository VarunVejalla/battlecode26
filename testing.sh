#!/usr/bin/env bash

# example call: [./testing.sh basebot3 basebot4]
# it will run both sides

START_TIME=$(date +%s)

set -uo pipefail

if [[ $# -ne 2 ]]; then
  echo "Usage: $0 TEAM1 TEAM2" >&2
  exit 1
fi  

TEAM1="$1"
TEAM2="$2"

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

# Build map list from maps/ directory (includes custom maps)
# Expected filenames like: trapped.map26, DefaultLarge.map26, etc.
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

echo $MAPS_CSV


t1_noncoin=0
t1_coin=0
t2_noncoin=0
t2_coin=0

gradle_failures=0
matches_seen=0

print_status() {
  local map="$1"
  local matchup="$2"
  local winner="$3"
  local kind="$4"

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

  echo "[INFO] Running: teamA=$A teamB=$B maps=$MAPS_CSV" >&2

  # IMPORTANT:
  # - 2>&1 so we capture [server] lines even if they are on stderr
  # - we do NOT let a nonzero gradle exit kill the whole script
  ./gradlew run -PteamA="$A" -PteamB="$B" -Pmaps="$MAPS_CSV" 2>&1
  echo "__GRADLE_EXIT__$?"  # sentinel so we can detect failure after parsing
}

consume_records() {
  local map matchup winner kind
  local gradle_exit=0

  # Parse stream into (map, matchup, winner, COIN|NONCOIN) records.
  # Also detect gradle exit status via sentinel line.
  while IFS= read -r line; do
    if [[ "$line" == __GRADLE_EXIT__* ]]; then
      gradle_exit="${line#__GRADLE_EXIT__}"
      break
    fi

    # Only care about [server] lines
    [[ "$line" =~ ^\[server\] ]] || continue

    # Stash matchup/map line
    if [[ "$line" =~ \ vs\.\ .*\ on\  ]]; then
      # Strip "[server]" prefix
      local tmp="${line#\[server\]}"
      tmp="${tmp#"${tmp%%[![:space:]]*}"}"  # ltrim
      # Split "... on MAP"
      matchup="${tmp% on *}"
      map="${tmp##* on }"
      continue
    fi

    # Winner line
    if [[ "$line" == *" wins "* ]]; then
      winner_line="$line"
      continue
    fi

    # Reason line (paired with last winner_line)
    if [[ "$line" =~ ^\[server\][[:space:]]*Reason: ]] && [[ -n "${winner_line:-}" ]]; then
      local reason_lc
      reason_lc="$(printf "%s" "$line" | tr '[:upper:]' '[:lower:]')"
      kind="NONCOIN"
      [[ "$reason_lc" == *coin* ]] && kind="COIN"

      winner=""
      echo $winner_line
      if [[ "$winner_line" == *"$TEAM1"* ]]; then
        winner="$TEAM1"
      elif [[ "$winner_line" == *"$TEAM2"* ]]; then
        winner="$TEAM2"
      fi

      # Update counters if we have enough context
      if [[ -n "${map:-}" && -n "${matchup:-}" && -n "$winner" ]]; then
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

  if [[ "$gradle_exit" -ne 0 ]]; then
    echo "[WARN] ./gradlew run exited with status $gradle_exit (continuing)." >&2
    ((gradle_failures++))
  fi
}

# Run both sides
consume_records < <(run_and_extract "$TEAM1" "$TEAM2")
consume_records < <(run_and_extract "$TEAM2" "$TEAM1")

# Final summary always prints
echo
echo "========== FINAL SUMMARY =========="
echo "$TEAM1: non coin flip wins $t1_noncoin"
echo "$TEAM2: non coin flip wins $t2_noncoin"
echo "$TEAM1: coin flip wins $t1_coin"
echo "$TEAM2: coin flip wins $t2_coin"

TOTAL=$((t1_noncoin + t1_coin + t2_noncoin + t2_coin))
EXPECTED=$((2 * MAP_COUNT))

echo "[INFO] Matches counted: $TOTAL ; expected: $EXPECTED (= 2 × maps)" >&2
echo "[INFO] Parsed match records seen: $matches_seen ; gradle failures: $gradle_failures" >&2

if [[ "$TOTAL" -ne "$EXPECTED" ]]; then
  echo "Warning: counted $TOTAL matches, expected $EXPECTED. This usually means the log format differs, or some matches did not emit the expected [server] lines." >&2
fi


END_TIME=$(date +%s)
ELAPSED=$((END_TIME - START_TIME))

echo
echo "========== TIMING =========="
echo "Total wall time: ${ELAPSED} seconds"