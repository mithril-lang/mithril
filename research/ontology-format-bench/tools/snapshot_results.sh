#!/bin/sh
# Batch snapshot of the Phase 1 run (MITHRIL-2898): gzip the raw shard and
# call logs (the plain .jsonl files stay git-ignored), rebuild runs.csv and
# the status summary, then commit and push. Run from the repository root.
set -eu
case "$(git rev-parse --abbrev-ref HEAD)" in
  main|HEAD) echo "$0: run on a results branch, not $(git rev-parse --abbrev-ref HEAD); this script commits and pushes" >&2; exit 1 ;;
esac
b=research/ontology-format-bench/results/phase1
raw=research/ontology-format-bench/results/phase1/raw
for g in "$raw"/*.jsonl.gz; do
  [ -f "$g" ] || continue
  if [ ! -f "${g%.gz}" ]; then
    echo "$0: $g has no ${g%.gz}; decompress the committed records first (gunzip -k)" >&2
    exit 1
  fi
done
for f in "$b"/raw/shard-*.jsonl "$b"/raw/calls-*.jsonl; do
  [ -f "$f" ] && gzip -9 -n -c "$f" > "$f.gz.tmp" && mv "$f.gz.tmp" "$f.gz"
done
python3 research/ontology-format-bench/analysis/extract_runs.py
python3 research/ontology-format-bench/tools/matrix_status.py > "$b/status.json"
git add "$b"/raw/*.gz "$b"/runs.csv "$b"/status.json
git commit -q -m "research: ontology-format bench Phase 1 results batch $(date '+%H:%M JST') (MITHRIL-2898)

Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>" && git push -q
