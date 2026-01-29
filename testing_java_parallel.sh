#!/usr/bin/env bash

START_TIME=$(date +%s)

set -euo pipefail

# Usage: ./testing_java_parallel.sh TEAM1 TEAM2 [PARALLELISM]
TEAM1="${1:?TEAM1 required}"
TEAM2="${2:?TEAM2 required}"
P="${3:-6}"
RESULTS_FILENAME="${4:-results_$$}"

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

if [[ -z "$$JAVA_HOME" ]]; then
  export JAVA_HOME="/c/Program Files/Java/jdk-21"
fi
export PATH="$JAVA_HOME/bin:$PATH"

# Compile once (also ensures deps present)
./gradlew --no-configuration-cache -q classes

# Capture CP/CLASSES once
CP="$(./gradlew --no-configuration-cache -q printRuntimeClasspath)"
CLASSES="$(./gradlew --no-configuration-cache -q printClassesDirs)"
export CP CLASSES
mkdir -p matches logs

# Discover maps
MAPS="$(find maps -maxdepth 1 -type f -name '*.map26' -printf '%f\n' 2>/dev/null | sed 's/\.map26$//' | awk 'NF' | sort -u)"
if [[ -z "$MAPS" ]]; then
  echo "No maps found in maps/." >&2
  exit 1
fi

# RESULTS="logs/results_$$.tsv"
RESULTS="logs/${RESULTS_FILENAME}.tsv"
: > "$RESULTS"

run_job() {
  local A="$1" B="$2" MAP="$3" ID="$4"
#   local REPLAY="matches/${A}-vs-${B}-${MAP}-${ID}.bc26"

  # Run and capture output
  local OUT
  OUT="$(./run_one_java.sh "$A" "$B" "$MAP" 2>&1 || true)"

  # Parse winner + coinflip from [server] lines
  local WIN_LINE REASON_LINE KIND WINNER
  WIN_LINE="$(printf "%s\n" "$OUT" | grep -E '^\[server\].* wins ' | tail -n 1 || true)"
  REASON_LINE="$(printf "%s\n" "$OUT" | grep -E '^\[server\][[:space:]]*Reason:' | tail -n 1 || true)"

  KIND="NONCOIN"
  if printf "%s" "$REASON_LINE" | tr '[:upper:]' '[:lower:]' | grep -q coin; then
    KIND="COIN"
  fi
  if printf "%s" "$REASON_LINE" | tr '[:upper:]' '[:lower:]' | grep -q arbitrarily; then
    KIND="COIN"
  fi
  if printf "%s" "$REASON_LINE" | tr '[:upper:]' '[:lower:]' | grep -q resign; then
    KIND="RESIGN"
  fi

  WINNER="UNKNOWN"
  if [[ -n "$WIN_LINE" ]]; then
    if [[ "$WIN_LINE" == *"(A)"* ]]; then WINNER="$A"; echo "$A won as team A on map $MAP of kind $KIND"; fi
    if [[ "$WIN_LINE" == *"(B)"* ]]; then WINNER="$B"; echo "$B won as team B on map $MAP of kind $KIND"; fi
  fi

  printf "%s\t%s\t%s\t%s\t%s\n" "$MAP" "$A" "$B" "$WINNER" "$KIND" >> "$RESULTS"
}

export -f run_job
export TEAM1 TEAM2 RESULTS

# Build job list: both sides on each map
JOBS="logs/jobs_$$.txt"
: > "$JOBS"
i=0
while IFS= read -r m; do
  i=$((i+1))
  echo "$TEAM1 $TEAM2 $m $i" >> "$JOBS"
  echo "$TEAM2 $TEAM1 $m $((i+100000))" >> "$JOBS"
done <<< "$MAPS"

# Run in parallel
cat "$JOBS" | xargs -n 4 -P "$P" bash -lc 'run_job "$@"' _

# Aggregate
t1_noncoin=0; t1_coin=0; t2_noncoin=0; t2_coin=0; t1_resign=0; t2_resign=0; unknown=0
while IFS=$'\t' read -r map A B winner kind; do
  if [[ "$winner" == "UNKNOWN" ]]; then unknown=$((unknown+1)); continue; fi
  if [[ "$winner" == "$TEAM1" ]]; then
    if [[ "$kind" == "COIN" ]]; then
      t1_coin=$((t1_coin+1))
    elif [[ "$kind" == "RESIGN" ]]; then
      t1_resign=$((t1_resign+1))
    else
      t1_noncoin=$((t1_noncoin+1))
    fi
    # ([[ "$kind" == "COIN" ]] && t1_coin=$((t1_coin+1))) || ([[ "$kind" == "RESIGN" ]] && t1_resign=$((t1_resign+1))) || t1_noncoin=$((t1_noncoin+1))
  elif [[ "$winner" == "$TEAM2" ]]; then
    if [[ "$kind" == "COIN" ]]; then
      t2_coin=$((t2_coin+1))
    elif [[ "$kind" == "RESIGN" ]]; then
      t2_resign=$((t2_resign+1))
    else
      t2_noncoin=$((t2_noncoin+1))
    fi
    # ([[ "$kind" == "COIN" ]] && t2_coin=$((t2_coin+1))) || ([[ "$kind" == "RESIGN" ]] && t2_resign=$((t2_resign+1))) || t2_noncoin=$((t2_noncoin+1))
  else
    unknown=$((unknown+1))
  fi
done < "$RESULTS"

echo
echo "========== FINAL SUMMARY =========="
echo "$TEAM1: non coin flip wins $t1_noncoin"
echo "$TEAM2: non coin flip wins $t2_noncoin"
echo "$TEAM1: resign wins $t1_resign"
echo "$TEAM2: resign wins $t2_resign"
echo "$TEAM1: coin flip wins $t1_coin"
echo "$TEAM2: coin flip wins $t2_coin"
echo "UNKNOWN/failed parses: $unknown"
echo "Results: $RESULTS"

sort "$RESULTS" -o "$RESULTS"

END_TIME=$(date +%s)
ELAPSED=$((END_TIME - START_TIME))

echo
echo "========== TIMING =========="
echo "Total wall time: ${ELAPSED} seconds"