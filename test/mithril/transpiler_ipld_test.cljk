(ns mithril.transpiler-ipld-test
  (:require [cljs.test :refer [deftest is]]
            [ipld.core :as ipld]
            [mithril.transpiler-ipld :as tier-a]
            [mithril.transpiler-rust :as tier-b-tier]
            [mithril.module :as module]
            [clojure.string :as str]))

;;; Tier A end-to-end (M1): mith text -> parse/check -> IPLD IR -> DAG-CBOR -> CIDv1
;;; with CID stability round-trip. Fixtures are minimal but exercise the full
;;; checked-op vocabulary (intrinsic/local/literal, call, if, let, sequence,
;;; fn-type is covered via the closure case).

(def minimal-text
  "(mithril/module :name \"tier.a_minimal\" :exports [\"choose\" \"increment\"] :functions [(mithril/function :name \"increment\" :params [(rdf/node :name \"value\" :datatype \"i64\")] :returns \"i64\" :body (mithril/call :name \"add\" :args [(mithril/local :name \"value\") (mithril/literal :datatype \"i64\" :value \"1\")])) (mithril/function :name \"choose\" :params [(rdf/node :name \"condition\" :datatype \"bool\")] :returns \"i64\" :body (mithril/if :condition (mithril/local :name \"condition\") :then (mithril/literal :datatype \"i64\" :value \"7\") :else (mithril/literal :datatype \"i64\" :value \"0\"))) (mithril/function :name \"is_zero\" :params [(rdf/node :name \"value\" :datatype \"i64\")] :returns \"bool\" :body (mithril/call :name \"eq\" :args [(mithril/local :name \"value\") (mithril/literal :datatype \"i64\" :value \"0\")]))])")

(defn round-trip
  "Decode bytes and re-block: node equality + CID stability."
  [result]
  (let [decoded (ipld/decode (:bytes result))
        reblocked (ipld/node->block decoded)]
    {:decoded decoded :cid (:cid reblocked) :bytes (:bytes reblocked)}))

(deftest tier-a-minimal-end-to-end-uses-existing-checker-and-codec
  (let [result (tier-a/transpile-text minimal-text)
        {:keys [decoded cid]} (round-trip result)]
    (is (= (:node result) decoded) "decode(DAG-CBOR bytes) == IR node (canonical identity)")
    (is (= (:cid result) cid) "re-encoding the decoded node reproduces the same CIDv1")
    ;; Single codec: CIDv1 dag-cbor (0x71 = 113) via existing ipld.core, not a re-wrap.
    (is (= 113 (ipld/cid-codec (:cid result))))
    (is (= (:cid result) (:cid (tier-a/transpile-text minimal-text)))
        "same text twice => same CID (deterministic lowering)")
    ;; Bytes agree with direct node->block over the node (no hidden state).
    (is (= (:cid result) (:cid (ipld/node->block (:node result)))))))

(deftest tier-a-node-is-ipLD-data-model-shaped
  (let [node (:node (tier-a/transpile-text minimal-text))]
    (is (= "mithril.transpiler-ipld/ir-v1" (get node "format")))
    (is (= "tier.a_minimal" (get node "name")))
    (is (= ["choose" "increment"] (get node "exports")))
    (is (= 3 (count (get node "functions"))))
    ;; call-graph keys are function names (sorted callee lists), not CIDs.
    (is (= {"increment" [] "choose" [] "is_zero" []} (get node "call-graph")))
    ;; conditional lowered structurally (Q1: no profile gate needed here)
    (let [choose (second (get node "functions"))]
      (is (= "choose" (get choose "name")))
      (is (= "i64" (get choose "returns")))
      (is (= "if" (get-in choose ["body" "op"]))))))

(deftest tier-a-covers-call-graph-edges-and-let-sequence
  (let [call-text "(mithril/module :name \"t.call\" :exports [\"main\"] :functions [(mithril/function :name \"main\" :params [] :returns \"i64\" :body (mithril/call :name \"id\" :args [(mithril/literal :datatype \"i64\" :value \"7\")])) (mithril/function :name \"id\" :params [(rdf/node :name \"x\" :datatype \"i64\")] :returns \"i64\" :body (mithril/local :name \"x\"))])"
        let-text "(mithril/module :name \"t.let\" :exports [\"main\"] :functions [(mithril/function :name \"main\" :params [] :returns \"i64\" :body (mithril/let :bindings [(rdf/node :name \"a\" :value (mithril/literal :datatype \"i64\" :value \"3\"))] :body (mithril/local :name \"a\")))])"
        seq-text "(mithril/module :name \"t.seq\" :exports [\"main\"] :functions [(mithril/function :name \"main\" :params [] :returns \"i64\" :body (mithril/sequence :expressions [(mithril/literal :datatype \"i64\" :value \"1\") (mithril/literal :datatype \"i64\" :value \"2\")]))])"
        cases [call-text let-text seq-text]]
    (doseq [text cases]
      (let [result (tier-a/transpile-text text)
            {:keys [decoded cid]} (round-trip result)]
        (is (= (:node result) decoded))
        (is (= (:cid result) cid))))
    ;; call edge: main -> id
    (is (= {"main" ["id"] "id" []}
           (get (:node (tier-a/transpile-text call-text)) "call-graph")))))

(deftest tier-a-preserves-i64-exactly-and-fn-types-losslessly
  (let [big-text "(mithril/module :name \"t.big\" :exports [\"main\"] :functions [(mithril/function :name \"main\" :params [] :returns \"i64\" :body (mithril/literal :datatype \"i64\" :value \"9223372036854775807\"))])"
        big-result (tier-a/transpile-text big-text)
        ;; js-value closure round-trip proves :fn is not silently dropped.
        fn-text "(mithril/module :name \"t.fn\" :exports [\"keep\"] :functions [(mithril/function :name \"id\" :params [(rdf/node :name \"v\" :datatype \"js-value\")] :returns \"js-value\" :body (mithril/local :name \"v\")) (mithril/function :name \"keep\" :params [(rdf/node :name \"v\" :datatype \"js-value\")] :returns \"js-value\" :body (mithril/let :bindings [(rdf/node :name \"f\" :value (mithril/lambda :params [] :returns \"js-value\" :body (mithril/local :name \"v\")))] :body (mithril/invoke :function (mithril/local :name \"f\") :args [])))])"
        fn-result (tier-a/transpile-text fn-text)
        ;; 2^63-1 is an exact IPLD int (js/BigInt here), not a lossy Number.
        literal-value (get-in (:node big-result) ["functions" 0 "body" "value"])]
    (is (not (string? literal-value)))
    (is (= "9223372036854775807" (str literal-value)))
    (is (= "i64" (get-in (:node big-result) ["functions" 0 "body" "type"])))
    (let [{:keys [decoded cid]} (round-trip big-result)]
      (is (= (:node big-result) decoded))
      (is (= (:cid big-result) cid)))
    ;; fn-type survives: lambda node's type is the fn map, keeps return type.
    (let [lambda-type (get-in (:node fn-result)
                              ["functions" 1 "body" "bindings" 0 "value" "type" "fn"])]
      (is (= [[] "js-value"] (vec lambda-type)))
      (let [{:keys [decoded cid]} (round-trip fn-result)]
        (is (= (:node fn-result) decoded))
        (is (= (:cid fn-result) cid))))))

(deftest tier-a-transpile-checked-and-document-agree
  (let [result (tier-a/transpile-text minimal-text)]
    (is (= (:cid result)
           (:cid (tier-a/transpile-checked (module/check-text minimal-text))))
        "text and checked entry points agree (checker is the only gate)")))

(deftest tier-a-renamed-exports-keep-export-targets-losslessly
  ;; A module exporting {:name "pub" :function "internal"} must keep the
  ;; public-name -> target mapping in the IR node, or "pub" cannot resolve to
  ;; "internal". Plain exports emit no "export-targets" key (unchanged CIDs).
  (let [internal-fn {"@type" "Function" "name" "internal"
                     "params" [{"name" "v" "datatype" "i64"}]
                     "returns" "i64"
                     "body" {"@type" "Local" "name" "v"}}
        doc {"@context" "https://mithril.fund/context/module/v1" "@type" "Module"
             "name" "t.alias" "functions" [internal-fn]
             "exports" [{"name" "pub" "function" "internal"} "internal"]}
        result (tier-a/transpile-document doc)
        plain-result (tier-a/transpile-document
                       (assoc doc "exports" ["internal"]))]
    (is (= ["pub" "internal"] (get (:node result) "exports")))
    (is (= {"pub" "internal" "internal" "internal"}
           (get (:node result) "export-targets"))
        "renamed export target survives into the IR node")
    (is (not (contains? (:node plain-result) "export-targets"))
        "plain exports keep the original shape (no extra key)")
    (let [{:keys [decoded cid]} (round-trip result)]
      (is (= (:node result) decoded) "export-targets round-trips through DAG-CBOR")
      (is (= (:cid result) cid)))))

(deftest tier-a-display-is-dag-json-never-identity
  ;; dag-json is display only (Item 374 D3): it must render the node, and must
  ;; not be mistaken for the DAG-CBOR CID. The display text is canonical
  ;; dag-json (sorted keys, no whitespace) produced by the existing codec.
  (let [result (tier-a/transpile-text minimal-text)
        display (tier-a/display-string (:node result))]
    (is (string? display))
    (is (str/includes? display "mithril.transpiler-ipld/ir-v1")
        "format marker present in dag-json display")
    (is (not= display (:cid result)) "display text is never the CID")))

(deftest tier-b-rust-is-stubbed-and-refuses
  ;; Tier B (M2) lowering direction/interface only (Q3). Lowering must fail
  ;; closed with an explicit Tier B marker, never emit Rust or fall back to A.
  (let [result (tier-a/transpile-text minimal-text)
        error (try (tier-b-tier/lower (:node result))
                   nil
                   (catch :default e (ex-data e)))
        error2 (try (tier-b-tier/lower-result result)
                    nil
                    (catch :default e (ex-data e)))]
    (is (= :mithril.transpiler-rust/tier-b (:mithril/error error)))
    (is (= :mithril.transpiler-rust/tier-b (:mithril/error error2)))
    (is (= :B (:tier error)) "error explicitly marks Tier B, not a Tier A artifact")))

;;; i64 literals are IPLD ints (docs/language/spec/ipld-identity.md §3 and §7:
;;; "Integer literals use IPLD int (§3). Decimal strings are not used for
;;; integers."). DAG-CBOR major type 0/1, shortest form, exact over the full
;;; signed 64-bit range. Expected bytes are the RFC 8949 encodings.

(def ^:private i64-cases
  [["0" [0x00]]
   ["1" [0x01]]
   ["-1" [0x20]]
   ["23" [0x17]]
   ["24" [0x18 0x18]]
   ["-25" [0x38 0x18]]
   ["256" [0x19 0x01 0x00]]
   ["9007199254740991" [0x1b 0x00 0x1f 0xff 0xff 0xff 0xff 0xff 0xff]]    ; 2^53-1
   ["9007199254740992" [0x1b 0x00 0x20 0x00 0x00 0x00 0x00 0x00 0x00]]    ; 2^53
   ["9007199254740993" [0x1b 0x00 0x20 0x00 0x00 0x00 0x00 0x00 0x01]]    ; 2^53+1
   ["-9007199254740991" [0x3b 0x00 0x1f 0xff 0xff 0xff 0xff 0xff 0xfe]]   ; -(2^53-1)
   ["-9007199254740992" [0x3b 0x00 0x1f 0xff 0xff 0xff 0xff 0xff 0xff]]   ; -2^53
   ["-9007199254740993" [0x3b 0x00 0x20 0x00 0x00 0x00 0x00 0x00 0x00]]   ; -(2^53+1)
   ["9223372036854775807" [0x1b 0x7f 0xff 0xff 0xff 0xff 0xff 0xff 0xff]] ; i64 max
   ["-9223372036854775808" [0x3b 0x7f 0xff 0xff 0xff 0xff 0xff 0xff 0xff]]]) ; i64 min

(defn- i64-literal-text [decimal]
  (str "(mithril/module :name \"t.i64\" :exports [\"main\"] :functions [(mithril/function :name \"main\" :params [] :returns \"i64\" :body (mithril/literal :datatype \"i64\" :value \"" decimal "\"))])"))

(defn- literal-of [node] (get-in node ["functions" 0 "body" "value"]))

(deftest tier-a-i64-literals-are-ipld-ints-not-decimal-strings
  (doseq [[decimal expected-bytes] i64-cases]
    (let [result (tier-a/transpile-text (i64-literal-text decimal))
          value (literal-of (:node result))
          decoded (ipld/decode (:bytes result))
          reblocked (ipld/node->block decoded)]
      (is (not (string? value)) (str decimal " must not be a decimal string (spec §7)"))
      (is (= decimal (str value)) (str decimal " is exact in the node"))
      (is (= expected-bytes (mapv #(bit-and % 0xff) (ipld/encode value)))
          (str decimal " encodes as a shortest-form DAG-CBOR int"))
      (is (= decimal (str (literal-of decoded))) (str decimal " decodes exactly"))
      (is (str/includes? (tier-a/display-string (:node result)) (str "\"value\":" decimal "}"))
          (str decimal " displays as a dag-json number, not a string"))
      (is (= (vec (:bytes result)) (vec (:bytes reblocked)))
          (str decimal " re-encodes to identical bytes"))
      (is (= (:cid result) (:cid reblocked)) (str decimal " CID is stable across decode/encode"))
      (is (= (:cid result) (:cid (tier-a/transpile-text (i64-literal-text decimal))))
          (str decimal " CID is deterministic")))))

(deftest tier-a-i64-distinct-values-have-distinct-cids
  ;; Neighbours across the 2^53 and i64 boundaries must not collide (no rounding).
  (let [cids (mapv (comp :cid tier-a/transpile-text i64-literal-text first) i64-cases)]
    (is (= (count cids) (count (set cids))))))
