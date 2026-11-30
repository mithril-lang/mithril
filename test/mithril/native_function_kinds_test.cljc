(ns mithril.native-function-kinds-test
 (:require [cljs.test :refer [deftest is]] [clojure.string :as str] [mithril.native-js :as native] [mithril.form :as form]
           ["node:fs" :as fs] ["node:os" :as os] ["node:path" :as path] ["node:child_process" :as child]))
(defn lit [x] {"@type" "Literal" "datatype" "js-value" "value" x})
(defn local [x] {"@type" "Local" "name" x})
(defn grant [x] {"@type" "HostImport" "name" x})
(def this {"@type" "HostThis"})
(def nt {"@type" "HostNewTarget"})
(def argc {"@type" "HostArgumentsLength"})
(defn arr [& xs] {"@type" "HostArray" "items" (vec xs)})
(def base {"@type" "NativeFunction" "name" "__mithril_native_v1"
           "params" [{"name" "value" "datatype" "js-value" "default" argc}] "rest" "tail"
           "body" {"@type" "Sequence" "expressions" [{"@type" "HostInvoke" "function" (grant "mark") "args" [this]}
                                                      (arr this nt argc (local "value") (local "tail") (local "__mithril_native_v1"))]}})
(defn doc [x imports]
 {"@context" "https://mithril.fund/context/native-js-module/v1" "@type" "NativeJsModule" "name" "function.kinds"
  "imports" imports "functions" [] "exports" [{"name" "value" "value" x}]})
(deftest native-function-kinds-and-complete-constructor-classifier
 (let [text (fs/readFileSync "examples/native-js-is-constructor.mith" "utf8")
       bad [(doc (assoc base "generator" 1) ["mark"])
            (doc (assoc base "async" nil) ["mark"])
            (doc (assoc base "generator" true "source" "raw JS") ["mark"])
            (doc (assoc base "async" true "params" [{"name" "x" "datatype" "js-value" "default" (local "missing")}]) ["mark"])
            (doc (assoc base "async" true "generator" true "rest" "return") ["mark"])
            (doc (assoc base "async" true "generator" true "name" "yield") ["mark"])
            (doc (assoc base "generator" true "rest" "value") ["mark"])
            (doc (assoc base "generator" true "body" {"@type" "HostSuperCall" "items" []}) ["mark"])
            (doc (assoc base "generator" true "body" {"@type" "HostAwait" "value" (lit 0)}) ["mark"])
            (doc (assoc base "async" true "body" {"@type" "HostYield" "value" (lit 0)}) ["mark"])]
       artifacts (into {} (for [[name flags] [["normal" {}] ["generator" {"generator" true}] ["async" {"async" true}] ["asyncGenerator" {"async" true "generator" true}]]]
                           [name (:source (native/compile-document (doc (merge base flags) ["mark"]))) ]))
       artifacts (into artifacts (for [[name flags] [["returnNormal" {}] ["returnGenerator" {"generator" true}] ["returnAsync" {"async" true}] ["returnAsyncGenerator" {"async" true "generator" true}]]]
                                [name (:source (native/compile-document (doc (merge base flags {"body" {"@type" "HostInvoke" "function" (grant "mark") "args" []}}) ["mark"]))) ]))
       artifacts (assoc artifacts "classifier" (:source (native/compile-text text)))
       dir (fs/mkdtempSync (path/join (os/tmpdir) "mithril-function-kinds-"))]
  (is (and (= (native/compile-text text) (native/compile-document (form/parse text)))
           (= (:source (native/compile-document (doc base ["mark"])))
              (:source (native/compile-document (doc (assoc base "async" false "generator" false) ["mark"]))))))
  (is (every? (fn [d] (try (native/check-document d) false (catch :default _ true))) bad))
  (try
   (fs/writeFileSync (path/join dir "artifacts.json") (js/JSON.stringify (clj->js artifacts)))
   (let [engine (.-MITHRIL_NATIVE_ENGINE js/process.env) config (path/join dir "offline.edn")]
    (fs/writeFileSync config (pr-str {:paths [(fs/realpathSync "src") (fs/realpathSync "vendor/src")]}))
    (doseq [target ["js" "js-browser"]]
     (let [r (child/spawnSync js/process.execPath
              (clj->js [engine "--config" config "-cp" "src" "bin/mithril-native-js.cljc" "examples/native-js-is-constructor.mith" "--target" target "--output" (path/join dir (str target ".mjs"))])
              #js {:encoding "utf8" :timeout 30000})]
      (when-not (= 0 (.-status r)) (throw (js/Error. (str (.-stdout r) (.-stderr r))))))))
   (let [r (child/spawnSync js/process.execPath (clj->js ["test/fixtures/native-function-kinds-contract.mjs" dir]) #js {:encoding "utf8" :timeout 30000})]
    (is (= 0 (.-status r)) (str (.-stdout r) (.-stderr r))) (print (.-stdout r)))
   (finally (fs/rmSync dir #js {:recursive true :force true})))))

(def arguments-object {"@type" "HostArguments"})
(defn arguments-function [params body]
 {"@type" "NativeFunction" "name" nil "params" params "rest" nil "body" body})
(deftest arguments-object-shape-and-source-context
 (let [cases [[arguments-object :mithril.native-js/scope]
              [(assoc arguments-object "source" "arguments") :mithril.native-js/shape]
              [{"@type" "NativeLambda" "params" [] "rest" nil "body" arguments-object} :mithril.native-js/scope]
              [{"@type" "NativeLambda" "params" [{"name" "x" "default" arguments-object}] "rest" nil "body" (lit 0)} :mithril.native-js/scope]]]
  (is (= (mapv second cases)
         (mapv (fn [[value _]] (try (native/check-document (doc value [])) :admitted
                           (catch :default e (:mithril/error (ex-data e))))) cases)))
  (is (= arguments-object (form/parse "(mithril/host-arguments)")))))
(defn arguments-form-text [x]
 (cond
  (map? x) (str "(" (if-let [tag (get x "@type")]
                      (str "mithril/" (subs (str/replace tag #"[A-Z]" #(str "-" (str/lower-case %))) 1)) "rdf/node")
                (apply str (for [[k v] x :when (not (contains? #{"@type" "@context"} k))]
                             (str " :" k " " (arguments-form-text v)))) ")")
  (vector? x) (str "[" (str/join " " (map arguments-form-text x)) "]")
  :else (pr-str x)))
(deftest actual-arguments-object-identity-and-lexical-capture
 (let [p (fn [name] {"name" name "datatype" "js-value"})
       read-args (arguments-function [(p "first") (p "second")] (arr arguments-object arguments-object (local "first")))
       mutate (arguments-function [(assoc (p "first") "mutable" true) (p "second")]
                {"@type" "Sequence" "expressions"
                 [{"@type" "LocalSet" "name" "first" "value" (lit 91)}
                  {"@type" "HostSet" "object" arguments-object "key" (lit 1) "value" (lit 92)}
                  (arr arguments-object (local "first") (local "second"))]})
       defaulted (assoc (arguments-function [(assoc (p "first") "default" {"@type" "HostGet" "object" arguments-object "key" (lit 1)})]
                            (arr arguments-object (local "first") (local "tail"))) "rest" "tail")
       arrow (arguments-function [(p "outer")]
               {"@type" "NativeLambda" "params" ["ignored"] "rest" nil "body" arguments-object})
       nested (arguments-function [(p "outer")]
                (arguments-function [(p "inner")] arguments-object))
       variants {"readArgs" read-args "mutate" mutate "defaulted" defaulted "arrow" arrow "nested" nested
                 "generator" (assoc read-args "generator" true)
                 "asyncFn" (assoc read-args "async" true)
                 "asyncGenerator" (assoc read-args "async" true "generator" true)}
       module (assoc (doc (lit nil) []) "exports" (mapv (fn [[name value]] {"name" name "value" value}) variants))
       dir (fs/mkdtempSync (path/join (os/tmpdir) "mithril-arguments-object-"))]
  (try
   (fs/writeFileSync (path/join dir "module.mith") (arguments-form-text module))
   (let [engine (.-MITHRIL_NATIVE_ENGINE js/process.env) config (path/join dir "offline.edn")]
    (fs/writeFileSync config (pr-str {:paths [(fs/realpathSync "src") (fs/realpathSync "vendor/src")]}))
    (doseq [target ["js" "js-browser"]]
     (let [r (child/spawnSync js/process.execPath
                (clj->js [engine "--config" config "-cp" "src" "bin/mithril-native-js.cljc"
                          (path/join dir "module.mith") "--target" target "--output" (path/join dir (str target ".mjs"))])
                #js {:encoding "utf8" :timeout 30000})]
      (when-not (= 0 (.-status r)) (throw (js/Error. (str (.-stdout r) (.-stderr r))))))))
   (let [r (child/spawnSync js/process.execPath (clj->js ["test/fixtures/native-arguments-object-contract.mjs" dir])
                           #js {:encoding "utf8" :timeout 30000})]
    (is (= 0 (.-status r)) (str (.-stdout r) (.-stderr r))) (print (.-stdout r)))
   (finally (fs/rmSync dir #js {:recursive true :force true})))))
