#!/usr/bin/env bash
# Run mithril.ipld-parity-test on the JVM (:clj). The same namespace runs on
# :cljs in test/run_modules.cljc; both hosts assert the one golden table.
set -euo pipefail
repo="$(cd "$(dirname "$0")/.." && pwd)"
cd "$repo"
cp="$(clojure -Spath)"
if [ "${1:-}" = "--dump" ]; then
  # Print every case's outcome on this host, one EDN pair per line (evidence).
  exec java -cp "$repo/test:$cp" clojure.main -e "
(require 'mithril.ipld-parity-test)
(binding [*print-namespace-maps* false]
  (doseq [e (mithril.ipld-parity-test/results)] (prn e)))
(shutdown-agents)"
fi
exec java -cp "$repo/test:$cp" clojure.main -e "
(require 'clojure.test 'mithril.ipld-parity-test)
(let [{:keys [test pass fail error]} (clojure.test/run-tests 'mithril.ipld-parity-test)]
  (shutdown-agents)
  (System/exit (if (and (pos? test) (zero? (+ fail error))) 0 1)))"
