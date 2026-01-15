#!/usr/bin/env bash
set -uo pipefail

START_TIME=$(date +%s)

if [[ $# -ne 2 ]]; then
  echo "Usage: $0 TEAM1 TEAM2" >&2
  exit 1
fi

TEAM1="$1"
TEAM2="$2"

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

if [[ ! -d "maps" ]]; then
  echo "Error: maps/ directory not found (expected at: $SCRIPT_DIR/maps)" >&2
  exit 1
fi

# Parallelism (default 6). Set like: PARALLEL=8 ./parallel_chunked.sh A B
PARALLEL="${PARALLEL:-6}"

# Optional Gradle flags to reduce oversubscription (recommended)
GRADLE_FLAGS="${GRADLE_FLAGS:-}"

# Build unique map list from maps/*.map26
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

MAP_COUNT="$(printf "%s\n" "$MAPS" | wc -l | tr -d ' ')"
EXPECTED=$((2 * MAP_COUNT))

echo "[INFO] maps=$MAP_COUNT expected_matches=$EXPECTED parallel=$PARALLEL" >&2
echo "[INFO] gradle_flags: $GRADLE_FLAGS" >&2

WORKDIR="$(mktemp -d)"
trap 'rm -rf "$WORKDIR"' EXIT

# Create ~PARALLEL chunks (at most), each chunk is a comma-separated map list.
# chunk_size = ceil(MAP_COUNT / PARALLEL)
chunk_size=$(( (MAP_COUNT + PARALLEL - 1) / PARALLEL ))
if [[ "$chunk_size" -lt 1 ]]; then chunk_size=1; fi

CHUNKS_FILE="$WORKDIR/chunks.txt"
: > "$CHUNKS_FILE"

# Build chunks preserving sorted order
i=0
chunk=""
while IFS= read -r m; do
  if [[ $((i % chunk_size)) -eq 0 ]]; then
    # flush previous chunk
    if [[ -n "$chunk" ]]; then
      echo "$chunk" >> "$CHUNKS_FILE"
    fi
    chunk="$m"
  else
    chunk="${chunk},${m}"
  fi
  ((i++))
done <<< "$MAPS"
if [[ -n "$chunk" ]]; then
  echo "$chunk" >> "$CHUNKS_FILE"
fi

CHUNK_COUNT="$(wc -l < "$CHUNKS_FILE" | tr -d ' ')"
echo "[INFO] chunk_size=$chunk_size chunks=$CHUNK_COUNT (total gradle invocations ~= 2*chunks = $((2*CHUNK_COUNT)))" >&2

# run_one_chunk: runs ONE side (A vs B) over a chunk of maps in ONE gradle invocation,
# emits one TSV record per match:
# map \t winner \t COIN|NONCOIN \t A \t B \t rc
run_one_chunk() {
  local maps_csv="$1"
  local A="$2"
  local B="$3"

  # Capture output (stdout+stderr), and rc
  local out rc
  out="$(./gradlew $GRADLE_FLAGS run -PteamA="$A" -PteamB="$B" -Pmaps="$maps_csv" 2>&1)"
  rc=$?

  # Parse: whenever we see a winner line + subsequent reason line, emit a record.
  # We rely on the earlier map line: "[server] A vs. B on <map>"
  local map="" winner_line="" matchup=""
  while IFS= read -r line; do
    [[ "$line" =~ ^\[server\] ]] || continue

    # Map/matchup line
    if [[ "$line" =~ \ vs\.\ .*\ on\  ]]; then
      local tmp="${line#\[server\]}"
      tmp="${tmp#"${tmp%%[![:space:]]*}"}"    # ltrim
      matchup="${tmp% on *}"
      map="${tmp##* on }"
      continue
    fi

    # Winner line
    if [[ "$line" == *" wins "* ]]; then
      winner_line="$line"
      continue
    fi

    # Reason line
    if [[ "$line" =~ ^\[server\][[:space:]]*Reason: ]] && [[ -n "$winner_line" ]]; then
      local reason_lc kind winner
      reason_lc="$(printf "%s" "$line" | tr '[:upper:]' '[:lower:]')"
      kind="NONCOIN"
      [[ "$reason_lc" == *coin* ]] && kind="COIN"

      winner="__UNKNOWN__"
      if [[ "$winner_line" == *"$TEAM1"* ]]; then winner="$TEAM1"; fi
      if [[ "$winner_line" == *"$TEAM2"* ]]; then winner="$TEAM2"; fi

      if [[ -n "$map" ]]; then
        printf "%s\t%s\t%s\t%s\t%s\t%d\n" "$map" "$winner" "$kind" "$A" "$B" "$rc"
      else
        # If map somehow missing, still emit record
        printf "__NOMAP__\t%s\t%s\t%s\t%s\t%d\n" "$winner" "$kind" "$A" "$B" "$rc"
      fi

      winner_line=""
    fi
  done <<< "$out"

  # If gradle failed hard, you still want to see it in stderr
  if [[ "$rc" -ne 0 ]]; then
    echo "[WARN] gradle rc=$rc for A=$A B=$B maps=$maps_csv" >&2
  fi
}

export -f run_one_chunk
export TEAM1 TEAM2 GRADLE_FLAGS SCRIPT_DIR

# Build job list: for each chunk, one job for each side (separate invocations)
JOBS_FILE="$WORKDIR/jobs.tsv"
: > "$JOBS_FILE"
while IFS= read -r chunk_csv; do
  printf "%s\t%s\t%s\n" "$chunk_csv" "$TEAM1" "$TEAM2" >> "$JOBS_FILE"
  printf "%s\t%s\t%s\n" "$chunk_csv" "$TEAM2" "$TEAM1" >> "$JOBS_FILE"
done < "$CHUNKS_FILE"

RESULTS_FILE="$WORKDIR/results.tsv"
: > "$RESULTS_FILE"

# Run jobs in parallel; store results
# Each job line has 3 fields: chunk_csv A B
cat "$JOBS_FILE" \
  | xargs -P "$PARALLEL" -n3 bash -lc \
      'cd "'"$SCRIPT_DIR"'" && run_one_chunk "$0" "$1" "$2"' \
  | tee "$RESULTS_FILE" > /dev/null

# Aggregate results in the parent shell (no subshell issues)
t1_noncoin=0; t1_coin=0; t2_noncoin=0; t2_coin=0
unknown=0
gradle_failures=0
done_cnt=0

print_status() {
  echo
  echo "[UPDATE] Completed $done_cnt / $EXPECTED"
  echo "$TEAM1: non coin flip wins $t1_noncoin"
  echo "$TEAM2: non coin flip wins $t2_noncoin"
  echo "$TEAM1: coin flip wins $t1_coin"
  echo "$TEAM2: coin flip wins $t2_coin"
  echo "__UNKNOWN__ results $unknown"
  echo "Gradle nonzero exits $gradle_failures"
  echo "------------------------------------"
}

while IFS=$'\t' read -r map winner kind A B rc; do
  ((done_cnt++))

  if [[ "$rc" -ne 0 ]]; then
    ((gradle_failures++))
  fi

  if [[ "$winner" == "$TEAM1" ]]; then
    if [[ "$kind" == "COIN" ]]; then ((t1_coin++)); else ((t1_noncoin++)); fi
  elif [[ "$winner" == "$TEAM2" ]]; then
    if [[ "$kind" == "COIN" ]]; then ((t2_coin++)); else ((t2_noncoin++)); fi
  else
    ((unknown++))
  fi

  # Print updates as records arrive (per match)
  # If you prefer less spam, print every k matches instead.
  print_status
done < "$RESULTS_FILE"

echo
echo "========== FINAL SUMMARY =========="
echo "$TEAM1: non coin flip wins $t1_noncoin"
echo "$TEAM2: non coin flip wins $t2_noncoin"
echo "$TEAM1: coin flip wins $t1_coin"
echo "$TEAM2: coin flip wins $t2_coin"
echo "__UNKNOWN__ results $unknown"
echo "Gradle nonzero exits $gradle_failures"

TOTAL=$((t1_noncoin + t1_coin + t2_noncoin + t2_coin + unknown))
echo "[INFO] Counted: $TOTAL ; expected: $EXPECTED" >&2
if [[ "$TOTAL" -ne "$EXPECTED" ]]; then
  echo "Warning: counted $TOTAL results, expected $EXPECTED. Check __UNKNOWN__ and gradle failures." >&2
fi

END_TIME=$(date +%s)
ELAPSED=$((END_TIME - START_TIME))

echo
echo "========== TIMING =========="
echo "Total wall time: ${ELAPSED} seconds"