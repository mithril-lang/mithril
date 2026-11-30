(ns compile-include-sdk
  (:require [mithril.native-esm :as esm] [mithril.native-declaration-program :as program]
            ["node:fs" :as fs] ["node:os" :as os] ["node:child_process" :as child]))
(defn ensure [p message] (when-not p (throw (js/Error. message))))
(def engine (.-MITHRIL_DECLARATIONS_ENGINE js/process.env))
(def compiler (.-MITHRIL_DECLARATIONS_TYPESCRIPT js/process.env))
(def type-roots (.-MITHRIL_DECLARATIONS_TYPE_ROOTS js/process.env))
(defn run [args]
  (let [r (child/spawnSync js/process.execPath (clj->js args)
            #js {:encoding "utf8" :timeout 240000 :maxBuffer 4194304})]
    (ensure (= 0 (.-status r)) (str (.-stdout r) (.-stderr r)))
    (print (.-stdout r)) (.-stdout r)))
(defn artifact [file]
  (let [text (fs/readFileSync (str "examples/" file) "utf8")
        sources (into {} (map #(vector % (fs/readFileSync (str "examples/" %) "utf8"))
                             (esm/source-basenames text)))]
    (esm/compile-text text sources)))
(def loader (artifact "native-js-include-esm.mith"))

(def type-text (fs/readFileSync "examples/native-js-include-program.mith" "utf8"))
(def type-plan (program/read-plan type-text))
(def type-sources (into {} (map #(vector % (fs/readFileSync (str "examples/" %) "utf8")) (:sources type-plan))))
(def runtime-text (fs/readFileSync "examples/native-js-include-esm.mith" "utf8"))
(def runtime-sources (into {} (map #(vector % (fs/readFileSync (str "examples/" %) "utf8")) (esm/source-basenames runtime-text))))
(def types (program/compile-text type-text type-sources (esm/check-text runtime-text runtime-sources)))
(ensure (= (set (:exports loader)) (set (:exports types))) "Exact Include runtime and declaration exports")
(ensure (= 25 (count (:module-files loader))) "Complete Include runtime module closure")
(ensure (= #{"Include" "applyEntryPatches" "default" "entryListSchema"} (set (:exports loader))) "Complete Include runtime surface")
(ensure (= #{"Include" "PatchOptions" "default"} (set (:type-exports types))) "Complete Include type surface")
(ensure (= 19 (count (:module-files types))) "Complete Include public declaration graph")
(def dir (fs/mkdtempSync (str (os/tmpdir) "/mithril-include-sdk-")))
(def config (str dir "/offline.edn"))
(fs/writeFileSync config (str "{:paths [" (js/JSON.stringify (fs/realpathSync "src")) " " (js/JSON.stringify (fs/realpathSync "vendor/src")) "]}"))
(try
  (doseq [target ["js" "js-browser"]]
    (let [sdk (str dir "/" target) typed (str sdk "-types")]
      (doseq [[source output expected]
              [["native-js-include-esm.mith" sdk loader]]]
        (fs/writeFileSync (str output ".log")
          (run [engine "--config" config "-cp" "src" "bin/mithril-native-esm.cljc"
                (str "examples/" source) "--target" target "--output-directory" output]))
        (doseq [[file bytes] (:files expected)]
          (ensure (= bytes (fs/readFileSync (str output "/" file) "utf8"))
                  "Complete runtime CLI bytes")))
      (fs/writeFileSync (str typed ".log")
        (run [engine "--config" config "-cp" "src" "bin/mithril-native-declaration-program.cljc"
              "examples/native-js-include-program.mith" "--target" target "--output-directory" typed]))
      (doseq [[file expected] (:files types)]
        (ensure (= expected (fs/readFileSync (str typed "/" file) "utf8")) "Actual Include declaration CLI bytes"))
      (run ["test/qualification/native-include-sdk/controls/types.mjs" compiler type-roots typed])
      (run ["test/qualification/native-include-sdk/controls/runtime.mjs" sdk])))
  (println "Include SDK: 25 own runtime/19 public declaration modules, 6 positive/8 negative strict paired consumers and 32 paired runtime groups per CLI label; pinned external YAML and Node execution only.")
  (finally (fs/rmSync dir #js {:recursive true :force true})))
