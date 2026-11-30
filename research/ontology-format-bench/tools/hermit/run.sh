#!/bin/sh
# DL cross-check of the T3 gold with HermiT (MITHRIL-2910). Needs a JDK (11+)
# and Maven; run from the repository root with the pinned nbb engine in
# .test-engine (README). CI does not run this: it checks the committed
# gold/hermit-t3.json against the current items by digest.
set -eu
here=research/ontology-format-bench/tools/hermit
work=${TMPDIR:-/tmp}/ofb-hermit
rm -rf "$work" && mkdir -p "$work/cases"
(cd "$here" && mvn -q dependency:build-classpath -Dmdep.outputFile="$work/hermit.cp")
cp="--classpath research/ontology-format-bench/src"
node .test-engine/cli.js $cp research/ontology-format-bench/tools/hermit_cases.cljk export "$work/cases"
java -cp "$(cat "$work/hermit.cp")" "$here/HermitCheck.java" "$work/cases" > "$work/results.tsv"
node .test-engine/cli.js $cp research/ontology-format-bench/tools/hermit_cases.cljk import "$work/cases" "$work/results.tsv"
node .test-engine/cli.js $cp research/ontology-format-bench/tools/gen_tasks.cljk
