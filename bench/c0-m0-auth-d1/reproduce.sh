#!/bin/sh
# C0 arm of M0-RR-auth-d1: tests, evaluation, Amu differential. Offline only.
# Usage (from the repository root):
#   bench/c0-m0-auth-d1/reproduce.sh <qa-folder> <out-dir> [<amu-binary>]
# Needs the pinned engine at .test-engine (kotoba-lang/org-babashka-nbb 829f0ba).
set -eu
QA=$1; OUT=$2; AMU=${3:-}
B=bench/c0-m0-auth-d1
CP=src:vendor/src:resources:$B/src
node .test-engine/cli.js --classpath "$CP:$B/test" "$B/test/run.cljk"
mkdir -p "$OUT"
node .test-engine/cli.js --classpath "$CP" "$B/src/c0/run.cljk" "$QA" "$OUT"
if [ -n "$AMU" ]; then
  d=$(mktemp -d); trap 'rm -rf "$d"' EXIT
  node .test-engine/cli.js --classpath "$CP" "$B/src/c0/amu_diff.cljk" "$d/kernel" > "$d/exp.json"
  got=$(cd "$d" && "$AMU" run kernel.kotoba)
  node -e 'const fs=require("fs");const e=JSON.parse(fs.readFileSync(process.argv[1],"utf8"));const got=Number(process.argv[2]);fs.writeFileSync(process.argv[3],JSON.stringify({check:"c0.eval vs Amu native on cmp_le kernel (module-lower amu-source-v1 + main wrapper)",amu:process.argv[4],evaluator_checksum:e.expected,amu_checksum:got,match:got===e.expected,pairs:e.pairs},null,2)+"\n");if(got!==e.expected)process.exit(1)' "$d/exp.json" "$got" "$OUT/amu-differential.json" "$AMU"
fi
