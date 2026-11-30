#!/bin/sh
# Start (or resume) the Phase 1 matrix: one detached process per shard
# (MITHRIL-2898). Run from the repository root. Completed jobs are skipped.
set -eu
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
