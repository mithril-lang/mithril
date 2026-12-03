#!/bin/sh
# Start (or resume) the Phase 1 matrix: one detached process per shard
# (MITHRIL-2898). Run from the repository root. Completed jobs are skipped.
set -eu
raw=research/ontology-format-bench/results/phase1/raw
for g in "$raw"/*.jsonl.gz; do
  [ -f "$g" ] || continue
  if [ ! -f "${g%.gz}" ]; then
    echo "$0: $g has no ${g%.gz}; decompress the committed records first (gunzip -k)" >&2
    exit 1
  fi
done
SHARDS=${SHARDS:-6}
CONC=${CONC:-8}
logs=research/ontology-format-bench/results/phase1/logs
mkdir -p "$logs"
i=0
while [ "$i" -lt "$SHARDS" ]; do
  nohup node .test-engine/cli.js --classpath research/ontology-format-bench/src \
    research/ontology-format-bench/tools/run_matrix.cljk \
    --shard "$i" --shards "$SHARDS" --concurrency "$CONC" --cap 1000 --pause-at 500 \
    >> "$logs/shard-$i.log" 2>&1 < /dev/null &
  i=$((i + 1))
done
echo "started $SHARDS shards"
