#!/usr/bin/env bash
# Run mithril.ipld-parity-test on the JVM (:clj). The same namespace runs on
# :cljs in test/run_modules.cljk; both hosts assert the one golden table.
#
# Mithril sources are .cljk (read as .cljs by scripts/run-sci.mjs). Clojure
# reads .clj/.cljc, so this mirrors every .cljk on the classpath roots as a
# .cljc symlink in a temporary tree placed ahead of the repository paths.
set -euo pipefail
repo="$(cd "$(dirname "$0")/.." && pwd)"
cd "$repo"
d="$(mktemp -d)"
trap 'rm -rf "$d"' EXIT
roots=(src lib vendor/src test)
for root in "${roots[@]}"; do
  while IFS= read -r f; do
    rel="${f#./}"
    alias="${rel%.cljk}.cljc"
    [ -e "$alias" ] && continue
    mkdir -p "$d/$(dirname "$alias")"
    ln -s "$repo/$rel" "$d/$alias"
  done < <(find "./$root" -name '*.cljk')
done
mirror_cp=""
for root in "${roots[@]}"; do mirror_cp="$mirror_cp:$d/$root"; done
cp="$(clojure -Spath)"
if [ "${1:-}" = "--dump" ]; then
  # Print every case's outcome on this host, one EDN pair per line (evidence).
  exec java -cp "${mirror_cp#:}:$repo/test:$cp" clojure.main -e "
(require 'mithril.ipld-parity-test)
(binding [*print-namespace-maps* false]
  (doseq [e (mithril.ipld-parity-test/results)] (prn e)))
(shutdown-agents)"
fi
exec java -cp "${mirror_cp#:}:$repo/test:$cp" clojure.main -e "
(require 'clojure.test 'mithril.ipld-parity-test)
(let [{:keys [test pass fail error]} (clojure.test/run-tests 'mithril.ipld-parity-test)]
  (shutdown-agents)
  (System/exit (if (and (pos? test) (zero? (+ fail error))) 0 1)))"
