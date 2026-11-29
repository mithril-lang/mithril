;; clj / cljs parity of the identity codec (ipld-identity.md §3, §5, §6.1).
;;
;; Every case below runs on both hosts: on :cljs through the module suite
;; (test/run_modules.cljk, pinned nbb), on :clj through the JVM Clojure CLI
;; (scripts/test-ipld-parity-clj.sh). Each host must produce exactly the
;; `golden` outcome: the same DAG-CBOR bytes and CID, or the same named
;; `:mithril/error` code. A host exception that is not a named refusal never
;; matches, so a host-only failure (an overflow, a NumberFormatException) is a
;; parity break, not a pass.
(ns mithril.ipld-parity-test
  (:require #?(:clj [clojure.test :refer [deftest is testing]]
               :cljs [cljs.test :refer [deftest is testing]])
            [ipld.core :as ipld]
            [nquads.core :as nq]
            [mithril.ipld-identity :as id]
            #?(:cljs [mithril.module :as module])
            #?(:cljs [mithril.transpiler-ipld :as tier-a])))

(def ^:private hex-digits "0123456789abcdef")

(defn- hex [bs]
  (apply str (map (fn [b] (let [v (bit-and b 0xff)]
                            (str (nth hex-digits (quot v 16)) (nth hex-digits (rem v 16)))))
                  (seq bs))))

(defn- unhex [s]
  (let [vs (map (fn [[a b]] (+ (* 16 (.indexOf hex-digits (str a))) (.indexOf hex-digits (str b))))
                (partition 2 s))]
    #?(:clj (byte-array (map unchecked-byte vs))
       :cljs (js/Uint8Array.from (clj->js vs)))))

(defn- outcome
  "The host-neutral outcome of `f`: its value, `{:error code}` for a named
  refusal, `{:cbor-error message}` for a codec ex-info, or `{:host-exception
  …}` for anything else (which no golden row contains)."
  [f]
  (try (f)
       (catch #?(:clj Throwable :cljs :default) e
         (if-let [code (:mithril/error (ex-data e))]
           {:error code}
           (if (ex-data e)
             {:cbor-error (ex-message e)}
             {:host-exception (str (type e) ": " (ex-message e))})))))

(defn- node-outcome [node]
  (let [{:keys [cid bytes]} (id/block node)] {:hex (hex bytes) :cid cid}))

(defn- term [t & [opts]] #(node-outcome (id/term->ipld t opts)))

(defn- i64
  "An i64 literal: its block, and the decoded value re-encoded."
  [decimal]
  #(let [node (id/i64->ipld decimal)
         bytes (ipld/encode node)
         decoded (ipld/decode bytes)]
     (assoc (node-outcome node)
            :decoded (str decoded)
            :re-encoded (hex (ipld/encode decoded)))))

(defn- raw-int
  "Codec level, beyond the i64 range: decode CBOR integer bytes, re-encode."
  [h]
  #(let [decoded (ipld/decode (unhex h))]
     {:decoded (str decoded) :re-encoded (hex (ipld/encode decoded))}))

(def ^:private pinned
  "Checked IR as mithril.module produces it on :cljs, with its Definition CID
  (re-checked against the checker by module-output-is-the-pinned-ir there)."
  {:def/add-one
   {:ir
    {:name "main",
     :params [{:name "x", :type :i64}],
     :returns :i64,
     :body
     {:op :intrinsic,
      :name "add",
      :type :i64,
      :args
      [{:op :local, :name "x", :type :i64}
       {:op :literal, :type :i64, :value "1"}]}},
    :cid "bafyreigqiwhvi4d24qzswssgfmurozs5kc4vknezinvpuha5lxhvbd4r3m"},
   :def/let
   {:ir
    {:name "main",
     :params [{:name "x", :type :i64}],
     :returns :i64,
     :body
     {:op :let,
      :bindings
      [{:name "y",
        :value
        {:op :intrinsic,
         :name "add",
         :type :i64,
         :args
         [{:op :local, :name "x", :type :i64}
          {:op :literal, :type :i64, :value "1"}]},
        :type :i64}],
      :body
      {:op :intrinsic,
       :name "mul",
       :type :i64,
       :args
       [{:op :local, :name "y", :type :i64}
        {:op :local, :name "x", :type :i64}]},
      :type :i64}},
    :cid "bafyreiendsmm4tmhapxd6sikku2ule7wdpimrocqal5wlxtezwpuk7cfbq"},
   :def/self-rec
   {:ir
    {:name "main",
     :params [{:name "k", :type :i64}],
     :returns :i64,
     :body
     {:op :call,
      :name "main",
      :type :i64,
      :args [{:op :local, :name "k", :type :i64}]}},
    :cid "bafyreifzyk4ztpi3eypk3iswtrfvnzzzi7n7uts3v2joayhrpqexl3pyhi"},
   :def/i64-max
   {:ir
    {:name "main",
     :params [],
     :returns :i64,
     :body {:op :literal, :type :i64, :value "9223372036854775807"}},
    :cid "bafyreibx2ok257cchujmovjvsstyxraxiqbkmmtxwo5oi2vhr5xcfoxbxu"},
   :def/i64-min
   {:ir
    {:name "main",
     :params [],
     :returns :i64,
     :body {:op :literal, :type :i64, :value "-9223372036854775808"}},
    :cid "bafyreic45k2wejr4i3tovuhkezdza6iyyurg5k635eun4tovj7jwu33x54"},
   :def/i64-pow53-plus-1
   {:ir
    {:name "main",
     :params [],
     :returns :i64,
     :body {:op :literal, :type :i64, :value "9007199254740993"}},
    :cid "bafyreif2r6lcwjqu7u7ittkmjr6kvlujya7pgsqdvika65oebv2nwuxk2u"},
   :def/i64-neg-pow53-minus-1
   {:ir
    {:name "main",
     :params [],
     :returns :i64,
     :body {:op :literal, :type :i64, :value "-9007199254740993"}},
    :cid "bafyreia3ez7cmqbps3pj3kvlh4gr4wxpldvqpmkpe2nuxa2rguzqypi6gi"},
   :def/variant-match
   {:ir
    {:name "main",
     :params [],
     :returns :i64,
     :body
     {:op :variant-match,
      :type :i64,
      :scrutinee
      {:op :enum-case,
       :sum [:sum "Outcome" ["ok" "err"]],
       :case "ok",
       :type [:sum "Outcome" ["ok" "err"]]},
      :cases
      [{:case "ok",
        :body
        {:op :invoke,
         :function
         {:op :lambda,
          :params [{:name "a", :type :i64}],
          :returns :i64,
          :body {:op :local, :name "a", :type :i64},
          :type [:fn [[:i64] :i64]]},
         :function-type [:fn [[:i64] :i64]],
         :args [{:op :literal, :type :i64, :value "1"}],
         :type :i64}}
       {:case "err",
        :body
        {:op :invoke,
         :function
         {:op :lambda,
          :params [{:name "b", :type :i64}],
          :returns :i64,
          :body {:op :local, :name "b", :type :i64},
          :type [:fn [[:i64] :i64]]},
         :function-type [:fn [[:i64] :i64]],
         :args [{:op :literal, :type :i64, :value "1"}],
         :type :i64}}],
      :default nil}},
    :cid "bafyreiamedpwoqtkwx5pmfgybxy5fa4rkvaplq7tpjczukkl5sucqwvnui"}})

(def checked-ir (into {} (map (fn [[k v]] [k (:ir v)])) pinned))

(defn- definition [k]
  #(let [ir (get checked-ir k)]
     (assoc (node-outcome (id/definition-node ir)) :definition-cid (id/definition-cid ir))))

(def ^:private tier-a-i64-decimals
  "#180 (`mithril.transpiler-ipld`) i64 literal cases."
  {:tier-a/i64-zero "0"
   :tier-a/i64-one "1"
   :tier-a/i64-minus-one "-1"
   :tier-a/i64-pow53-minus-1 "9007199254740991"
   :tier-a/i64-minus-pow53 "-9007199254740992"
   :tier-a/i64-pow53-plus-1 "9007199254740993"
   :tier-a/i64-minus-pow53-minus-1 "-9007199254740993"
   :tier-a/i64-max "9223372036854775807"
   :tier-a/i64-min "-9223372036854775808"
   :tier-a/i64-max-plus-1 "9223372036854775808"})

(defn- tier-a-i64-module-text [decimal]
  (str "(mithril/module :name \"t.i64\" :exports [\"main\"] :functions [(mithril/function :name \"main\" :params [] :returns \"i64\" :body (mithril/literal :datatype \"i64\" :value \"" decimal "\"))])"))

(defn- tier-a-i64-node
  "The #180 Tier A IR node for `tier-a-i64-module-text`, built host-neutrally
  (mithril.transpiler-ipld needs the :cljs checker; `tier-a-output-is-the-
  parity-node` checks on :cljs that the transpiler produces exactly this)."
  [decimal]
  {"format" "mithril.transpiler-ipld/ir-v1"
   "name" "t.i64"
   "exports" ["main"]
   "functions" [{"name" "main" "params" [] "returns" "i64"
                 "body" {"op" "literal" "type" "i64" "value" (id/i64->ipld decimal)}}]
   "call-graph" {"main" []}})

(defn- tier-a-i64 [decimal]
  #(let [{:keys [hex] :as outcome} (node-outcome (tier-a-i64-node decimal))
         decoded (ipld/decode (unhex hex))]
     (assoc outcome :decoded (str (get-in decoded ["functions" 0 "body" "value"])))))

(def alice
  (str "_:b0 <http://xmlns.com/foaf/0.1/age> \"42\"^^<http://www.w3.org/2001/XMLSchema#integer> .\n"
       "<https://ex.org/alice> <http://xmlns.com/foaf/0.1/name> \"Alice\"@en .\n"
       "<https://ex.org/alice> <http://xmlns.com/foaf/0.1/knows> _:b0 .\n"))

(def cases
  (array-map
    ;; §3 term encoding
    :term/sym (term 'filter)
    :term/ns-sym (term 'mithril/function)
    :term/keyword (term :a)
    :term/xsd-keyword (term :xsd/integer)
    :term/iri-form (term '(iri "http://www.w3.org/2001/XMLSchema#integer"))
    :term/declared-prefix (term :ex/x {:prefixes {"ex" "https://ex.org/v#"}})
    :term/base (term :x {:base "https://ex.org/base/"})
    :term/set (term #{3 1 2})
    :term/map (term {:b 2 :a 1})
    :term/vec (term [:xsd/string "x"])
    :term/nested (term '(f :a #{1 2} {:k "v"}))
    :term/nil (term nil)
    :term/true (term true)
    :term/utf8 (term "héllo 日本")
    :term/ints (term [0 1 -1 23 24 -24 -25 255 256 65535 65536 -9007199254740991 9007199254740991])
    :term/set-dedup (term #{:xsd/integer '(iri "http://www.w3.org/2001/XMLSchema#integer")})
    ;; §3 refusals
    :refuse/float (term 1.5)
    :refuse/unknown-prefix (term :nope/x)
    :refuse/relative-iri (term '(iri "rel"))
    :refuse/duplicate-key (term {:a 1 '(iri "https://mithril.fund/ns/v1#a") 2})
    :refuse/int-out-of-host-range (term 9007199254740993)
    ;; i64 literals: shortest form, exact over the signed 64-bit range
    :i64/zero (i64 "0")
    :i64/one (i64 "1")
    :i64/minus-one (i64 "-1")
    :i64/twenty-three (i64 "23")
    :i64/twenty-four (i64 "24")
    :i64/minus-twenty-four (i64 "-24")
    :i64/minus-twenty-five (i64 "-25")
    :i64/pow32 (i64 "4294967296")
    :i64/minus-pow32-minus-1 (i64 "-4294967297")
    :i64/pow53-minus-1 (i64 "9007199254740991")
    :i64/minus-pow53-plus-1 (i64 "-9007199254740991")
    :i64/pow53 (i64 "9007199254740992")
    :i64/minus-pow53 (i64 "-9007199254740992")
    :i64/pow53-plus-1 (i64 "9007199254740993")
    :i64/minus-pow53-minus-1 (i64 "-9007199254740993")
    :i64/max-minus-1 (i64 "9223372036854775806")
    :i64/max (i64 "9223372036854775807")
    :i64/min-plus-1 (i64 "-9223372036854775807")
    :i64/min (i64 "-9223372036854775808")
    ;; i64 refusals: one named code on both hosts
    :i64/max-plus-1 (i64 "9223372036854775808")
    :i64/min-minus-1 (i64 "-9223372036854775809")
    :i64/nineteen-nines (i64 "9999999999999999999")
    :i64/minus-nineteen-nines (i64 "-9999999999999999999")
    :i64/pow64 (i64 "18446744073709551616")
    :i64/leading-zero (i64 "01")
    :i64/minus-zero (i64 "-0")
    :i64/plus-sign (i64 "+1")
    :i64/decimal-point (i64 "1.0")
    :i64/empty (i64 "")
    :i64/not-a-string (i64 1)
    ;; codec level beyond i64: 8-byte CBOR integers decode and re-encode exactly
    :cbor/pow63 (raw-int "1b8000000000000000")
    :cbor/pow64-minus-1 (raw-int "1bffffffffffffffff")
    :cbor/minus-pow63-minus-1 (raw-int "3b8000000000000000")
    :cbor/minus-pow64 (raw-int "3bffffffffffffffff")
    ;; §6.1 Definition CIDs from checked IR
    :def/add-one (definition :def/add-one)
    :def/let (definition :def/let)
    :def/self-rec (definition :def/self-rec)
    :def/i64-max (definition :def/i64-max)
    :def/i64-min (definition :def/i64-min)
    :def/i64-pow53-plus-1 (definition :def/i64-pow53-plus-1)
    :def/i64-neg-pow53-minus-1 (definition :def/i64-neg-pow53-minus-1)
    :def/variant-match (definition :def/variant-match)
    ;; #180 Tier A IR node with i64 literals (IPLD int, not decimal strings)
    :tier-a/i64-zero (tier-a-i64 "0")
    :tier-a/i64-one (tier-a-i64 "1")
    :tier-a/i64-minus-one (tier-a-i64 "-1")
    :tier-a/i64-pow53-minus-1 (tier-a-i64 "9007199254740991")
    :tier-a/i64-minus-pow53 (tier-a-i64 "-9007199254740992")
    :tier-a/i64-pow53-plus-1 (tier-a-i64 "9007199254740993")
    :tier-a/i64-minus-pow53-minus-1 (tier-a-i64 "-9007199254740993")
    :tier-a/i64-max (tier-a-i64 "9223372036854775807")
    :tier-a/i64-min (tier-a-i64 "-9223372036854775808")
    :tier-a/i64-max-plus-1 (tier-a-i64 "9223372036854775808")
    ;; §5 data tier
    :dataset/alice #(select-keys (id/dataset-identity (nq/parse alice)) [:graph-digest :dataset-cid])))

(defn results
  "Every case's outcome on this host, in case order."
  []
  (into (array-map) (map (fn [[k f]] [k (outcome f)])) cases))

(def golden
  "The one outcome both hosts must produce."
  {:term/sym {:hex "a16373796d6666696c746572", :cid "bafyreiawita35hnahutrcefl6iukyp5hit6qraasnuwbghilwpaxrmqs6i"}
   :term/ns-sym {:hex "a16373796d706d69746872696c2f66756e6374696f6e", :cid "bafyreiffvtcozx42hbtxbif7dy7quxv2frgkot47p6rupcpjowfvm55b4m"}
   :term/keyword {:hex "a163697269781c68747470733a2f2f6d69746872696c2e66756e642f6e732f76312361", :cid "bafyreidgrnovxzqkvrr2qmgv3o7a6m2evgngogquhza7dgunlgaqoaith4"}
   :term/xsd-keyword {:hex "a1636972697828687474703a2f2f7777772e77332e6f72672f323030312f584d4c536368656d6123696e7465676572", :cid "bafyreibxieytlp742x7q2ne3kwpjeyio4xfqug4ycagyjcsi4g4xmzpghq"}
   :term/iri-form {:hex "a1636972697828687474703a2f2f7777772e77332e6f72672f323030312f584d4c536368656d6123696e7465676572", :cid "bafyreibxieytlp742x7q2ne3kwpjeyio4xfqug4ycagyjcsi4g4xmzpghq"}
   :term/declared-prefix {:hex "a1636972697268747470733a2f2f65782e6f72672f762378", :cid "bafyreig23vk4pjxhf5hlih4tght4bdd3izkjpwkaa7jww2nchb4ypxltli"}
   :term/base {:hex "a1636972697568747470733a2f2f65782e6f72672f626173652f78", :cid "bafyreifghugb4aznmwk24dh6p6wdtd2udhrnyqz6niwkekxati73j4qjr4"}
   :term/set {:hex "84a16373796d63736574010203", :cid "bafyreiby7mgo4z6mi62upvapdaw575fgz5y5odrhdsmaec72qitkry3cla"}
   :term/map {:hex "83a16373796d636d617082a163697269781c68747470733a2f2f6d69746872696c2e66756e642f6e732f763123610182a163697269781c68747470733a2f2f6d69746872696c2e66756e642f6e732f7631236202", :cid "bafyreigqvchzxt6xzypt5aanafzx4lnfb75ga4wxky6i3sbrtdkp7bo24m"}
   :term/vec {:hex "83a16373796d63766563a1636972697827687474703a2f2f7777772e77332e6f72672f323030312f584d4c536368656d6123737472696e676178", :cid "bafyreidrkwjzdhvfz4sdjilezpkpixiwbzew4twukjfslrlzwv2ngy4ppm"}
   :term/nested {:hex "84a16373796d6166a163697269781c68747470733a2f2f6d69746872696c2e66756e642f6e732f7631236183a16373796d63736574010282a16373796d636d617082a163697269781c68747470733a2f2f6d69746872696c2e66756e642f6e732f7631236b6176", :cid "bafyreidxal4nq56duweebxzi7yscfvg3w5u3e2kkuzuhpdlu7ck2qpvjiu"}
   :term/nil {:hex "f6", :cid "bafyreifqwkmiw256ojf2zws6tzjeonw6bpd5vza4i22ccpcq4hjv2ts7cm"}
   :term/true {:hex "f5", :cid "bafyreibhvppn37ufanewvxvwendgzksh3jpwhk6sxrx2dh3m7s3t5t7noa"}
   :term/utf8 {:hex "6d68c3a96c6c6f20e697a5e69cac", :cid "bafyreicfdnjnxa66dwmwsfenambj3pmeglgsrwhxo7aqzcsdzfzsvys24q"}
   :term/ints {:hex "8ea16373796d6376656300012017181837381818ff19010019ffff1a000100003b001ffffffffffffe1b001fffffffffffff", :cid "bafyreiafvz5ygoxxt7ftllenyrddpce3q4l56kjllo7ccdtgffgh6eveou"}
   :term/set-dedup {:hex "82a16373796d63736574a1636972697828687474703a2f2f7777772e77332e6f72672f323030312f584d4c536368656d6123696e7465676572", :cid "bafyreidt3qbo4yn2jjeya37mygc5dsarsen6ldb4x7eyarkqzlnltahrhq"}
   :refuse/float {:error :mithril.ipld/float}
   :refuse/unknown-prefix {:error :mithril.sform/unknown-prefix}
   :refuse/relative-iri {:error :mithril.sform/not-absolute-iri}
   :refuse/duplicate-key {:error :mithril.sform/duplicate-key}
   :refuse/int-out-of-host-range {:error :mithril.ipld/int-out-of-host-range}
   :i64/zero {:hex "00", :cid "bafyreidogqfzz75tpkmjzjke425xqcrmpcib2p5tg44hnbirumdbpl5adu", :decoded "0", :re-encoded "00"}
   :i64/one {:hex "01", :cid "bafyreicl6ujc6ncfktctxxroxognfn7d2fqavvrryoc2lv6m4i6hpbkfti", :decoded "1", :re-encoded "01"}
   :i64/minus-one {:hex "20", :cid "bafyreibwvht7dsk3ql73tf2d4dc4jtuv3a6juqykvrm7qtxtzp5lmfcqna", :decoded "-1", :re-encoded "20"}
   :i64/twenty-three {:hex "17", :cid "bafyreiepcgyf3j4f4q7hcpido5ggxu2alwm42mbev4zu77li3ntdvi3qgq", :decoded "23", :re-encoded "17"}
   :i64/twenty-four {:hex "1818", :cid "bafyreid4mnepp2ukj2brvl7grcrfk7l2hkyl5bkjzwyzbibjsvvn5fy3cu", :decoded "24", :re-encoded "1818"}
   :i64/minus-twenty-four {:hex "37", :cid "bafyreidzajuzxzbmrkhen653iuaxezix5bvsfrlkdcpxmjng3jeqqgzeke", :decoded "-24", :re-encoded "37"}
   :i64/minus-twenty-five {:hex "3818", :cid "bafyreig5povfiqe4auufb3joapsymcdl73jxuj224sxorcdrdtl4i26jd4", :decoded "-25", :re-encoded "3818"}
   :i64/pow32 {:hex "1b0000000100000000", :cid "bafyreih7bjhl52d4pa7l5mqzp62dnt7ocharokttmpd4cm7aqwdyy7ky74", :decoded "4294967296", :re-encoded "1b0000000100000000"}
   :i64/minus-pow32-minus-1 {:hex "3b0000000100000000", :cid "bafyreia6cv3m7flxthwduyaj46c3s3iolmo7pcmgbqjcn3fmrzfcfxyeee", :decoded "-4294967297", :re-encoded "3b0000000100000000"}
   :i64/pow53-minus-1 {:hex "1b001fffffffffffff", :cid "bafyreiau6uboriydiauixhnjr3kv3hzdbsfjf3uggnqzrx3ndnhcpdz5dy", :decoded "9007199254740991", :re-encoded "1b001fffffffffffff"}
   :i64/minus-pow53-plus-1 {:hex "3b001ffffffffffffe", :cid "bafyreifyx757rmvmwx42wig6lkhgpe2hikvsfu5d7ru55fyhugqoq2leii", :decoded "-9007199254740991", :re-encoded "3b001ffffffffffffe"}
   :i64/pow53 {:hex "1b0020000000000000", :cid "bafyreih5bei3fqgodkismrl7i4cqyoqcmdwym57ldijwizddtvleinixqe", :decoded "9007199254740992", :re-encoded "1b0020000000000000"}
   :i64/minus-pow53 {:hex "3b001fffffffffffff", :cid "bafyreictwassa7oj2p67275p5xztivqa3zcspn3zrilgohy3jwrv43klkm", :decoded "-9007199254740992", :re-encoded "3b001fffffffffffff"}
   :i64/pow53-plus-1 {:hex "1b0020000000000001", :cid "bafyreifaeaefufcjsfq65svkjres6monwqamg7gak5ktsuh5cmx52fpzsy", :decoded "9007199254740993", :re-encoded "1b0020000000000001"}
   :i64/minus-pow53-minus-1 {:hex "3b0020000000000000", :cid "bafyreicb5jhmhsjiazef7gbina6ozd2er7jugqaapmhvbhvubjc6ech2ie", :decoded "-9007199254740993", :re-encoded "3b0020000000000000"}
   :i64/max-minus-1 {:hex "1b7ffffffffffffffe", :cid "bafyreiaet6zsbqbedh7oxvsh635c7jiqbf7p2qphfolqqregdrkcsiuvqu", :decoded "9223372036854775806", :re-encoded "1b7ffffffffffffffe"}
   :i64/max {:hex "1b7fffffffffffffff", :cid "bafyreih2npqkh2altk6fydcmxj4kibc6qj5p44r7jnktdw22txixdi2qli", :decoded "9223372036854775807", :re-encoded "1b7fffffffffffffff"}
   :i64/min-plus-1 {:hex "3b7ffffffffffffffe", :cid "bafyreidaqm4hmiy4pfztyoxxo37jrkar66zby5tk75vf3m4jtjc5dqub4y", :decoded "-9223372036854775807", :re-encoded "3b7ffffffffffffffe"}
   :i64/min {:hex "3b7fffffffffffffff", :cid "bafyreidh4mvwi7pnv62beigtnibakkxpsgjzua5g7kdvu2deltah6kigay", :decoded "-9223372036854775808", :re-encoded "3b7fffffffffffffff"}
   :i64/max-plus-1 {:error :mithril.ipld/invalid-ir}
   :i64/min-minus-1 {:error :mithril.ipld/invalid-ir}
   :i64/nineteen-nines {:error :mithril.ipld/invalid-ir}
   :i64/minus-nineteen-nines {:error :mithril.ipld/invalid-ir}
   :i64/pow64 {:error :mithril.ipld/invalid-ir}
   :i64/leading-zero {:error :mithril.ipld/invalid-ir}
   :i64/minus-zero {:error :mithril.ipld/invalid-ir}
   :i64/plus-sign {:error :mithril.ipld/invalid-ir}
   :i64/decimal-point {:error :mithril.ipld/invalid-ir}
   :i64/empty {:error :mithril.ipld/invalid-ir}
   :i64/not-a-string {:error :mithril.ipld/invalid-ir}
   :cbor/pow63 {:decoded "9223372036854775808", :re-encoded "1b8000000000000000"}
   :cbor/pow64-minus-1 {:decoded "18446744073709551615", :re-encoded "1bffffffffffffffff"}
   :cbor/minus-pow63-minus-1 {:decoded "-9223372036854775809", :re-encoded "3b8000000000000000"}
   :cbor/minus-pow64 {:decoded "-18446744073709551616", :re-encoded "3bffffffffffffffff"}
   :def/add-one {:hex "a4626f70666c616d62646164626f6479a4626f7069696e7472696e736963646172677382a3626f70656c6f63616c64747970656369363465696e64657800a3626f70676c69746572616c6474797065636936346576616c756501646e616d656361646464747970656369363466706172616d7381a16474797065636936346772657475726e7363693634", :cid "bafyreigqiwhvi4d24qzswssgfmurozs5kc4vknezinvpuha5lxhvbd4r3m", :definition-cid "bafyreigqiwhvi4d24qzswssgfmurozs5kc4vknezinvpuha5lxhvbd4r3m"}
   :def/let {:hex "a4626f70666c616d62646164626f6479a4626f70636c657464626f6479a4626f7069696e7472696e736963646172677382a3626f70656c6f63616c64747970656369363465696e64657801a3626f70656c6f63616c64747970656369363465696e64657800646e616d65636d756c6474797065636936346474797065636936346862696e64696e677381a26474797065636936346576616c7565a4626f7069696e7472696e736963646172677382a3626f70656c6f63616c64747970656369363465696e64657800a3626f70676c69746572616c6474797065636936346576616c756501646e616d656361646464747970656369363466706172616d7381a16474797065636936346772657475726e7363693634", :cid "bafyreiendsmm4tmhapxd6sikku2ule7wdpimrocqal5wlxtezwpuk7cfbq", :definition-cid "bafyreiendsmm4tmhapxd6sikku2ule7wdpimrocqal5wlxtezwpuk7cfbq"}
   :def/self-rec {:hex "a4626f70666c616d62646164626f6479a4626f706463616c6c646172677381a3626f70656c6f63616c64747970656369363465696e646578006474797065636936346663616c6c656581a16373796d6473656c6666706172616d7381a16474797065636936346772657475726e7363693634", :cid "bafyreifzyk4ztpi3eypk3iswtrfvnzzzi7n7uts3v2joayhrpqexl3pyhi", :definition-cid "bafyreifzyk4ztpi3eypk3iswtrfvnzzzi7n7uts3v2joayhrpqexl3pyhi"}
   :def/i64-max {:hex "a4626f70666c616d62646164626f6479a3626f70676c69746572616c6474797065636936346576616c75651b7fffffffffffffff66706172616d73806772657475726e7363693634", :cid "bafyreibx2ok257cchujmovjvsstyxraxiqbkmmtxwo5oi2vhr5xcfoxbxu", :definition-cid "bafyreibx2ok257cchujmovjvsstyxraxiqbkmmtxwo5oi2vhr5xcfoxbxu"}
   :def/i64-min {:hex "a4626f70666c616d62646164626f6479a3626f70676c69746572616c6474797065636936346576616c75653b7fffffffffffffff66706172616d73806772657475726e7363693634", :cid "bafyreic45k2wejr4i3tovuhkezdza6iyyurg5k635eun4tovj7jwu33x54", :definition-cid "bafyreic45k2wejr4i3tovuhkezdza6iyyurg5k635eun4tovj7jwu33x54"}
   :def/i64-pow53-plus-1 {:hex "a4626f70666c616d62646164626f6479a3626f70676c69746572616c6474797065636936346576616c75651b002000000000000166706172616d73806772657475726e7363693634", :cid "bafyreif2r6lcwjqu7u7ittkmjr6kvlujya7pgsqdvika65oebv2nwuxk2u", :definition-cid "bafyreif2r6lcwjqu7u7ittkmjr6kvlujya7pgsqdvika65oebv2nwuxk2u"}
   :def/i64-neg-pow53-minus-1 {:hex "a4626f70666c616d62646164626f6479a3626f70676c69746572616c6474797065636936346576616c75653b002000000000000066706172616d73806772657475726e7363693634", :cid "bafyreia3ez7cmqbps3pj3kvlh4gr4wxpldvqpmkpe2nuxa2rguzqypi6gi", :definition-cid "bafyreia3ez7cmqbps3pj3kvlh4gr4wxpldvqpmkpe2nuxa2rguzqypi6gi"}
   :def/variant-match {:hex "a4626f70666c616d62646164626f6479a5626f706d76617269616e742d6d6174636864747970656369363465636173657382a264626f6479a5626f7066696e766f6b65646172677381a3626f70676c69746572616c6474797065636936346576616c7565016474797065636936346866756e6374696f6ea4626f70666c616d62646164626f6479a3626f70656c6f63616c64747970656369363465696e6465780066706172616d7381a16474797065636936346772657475726e73636936346d66756e6374696f6e2d74797065a162666e828163693634636936346463617365626f6ba264626f6479a5626f7066696e766f6b65646172677381a3626f70676c69746572616c6474797065636936346576616c7565016474797065636936346866756e6374696f6ea4626f70666c616d62646164626f6479a3626f70656c6f63616c64747970656369363465696e6465780166706172616d7381a16474797065636936346772657475726e73636936346d66756e6374696f6e2d74797065a162666e828163693634636936346463617365636572726764656661756c74f6697363727574696e6565a4626f7069656e756d2d636173656373756da16373756d82674f7574636f6d6582626f6b636572726463617365626f6b6474797065a16373756d82674f7574636f6d6582626f6b6365727266706172616d73806772657475726e7363693634", :cid "bafyreiamedpwoqtkwx5pmfgybxy5fa4rkvaplq7tpjczukkl5sucqwvnui", :definition-cid "bafyreiamedpwoqtkwx5pmfgybxy5fa4rkvaplq7tpjczukkl5sucqwvnui"}
   :tier-a/i64-zero {:hex "a5646e616d6565742e69363466666f726d6174781d6d69746872696c2e7472616e7370696c65722d69706c642f69722d7631676578706f72747381646d61696e6966756e6374696f6e7381a464626f6479a3626f70676c69746572616c6474797065636936346576616c756500646e616d65646d61696e66706172616d73806772657475726e73636936346a63616c6c2d6772617068a1646d61696e80", :cid "bafyreihxr746fvjanrcs76wcbb5bo7ztesq7bfzaio7d2pyln5rz3zoani", :decoded "0"}
   :tier-a/i64-one {:hex "a5646e616d6565742e69363466666f726d6174781d6d69746872696c2e7472616e7370696c65722d69706c642f69722d7631676578706f72747381646d61696e6966756e6374696f6e7381a464626f6479a3626f70676c69746572616c6474797065636936346576616c756501646e616d65646d61696e66706172616d73806772657475726e73636936346a63616c6c2d6772617068a1646d61696e80", :cid "bafyreif5smxy4rquktlsjzapun2uv2gvxen6l4glw2xmcib2swtu3kr3ba", :decoded "1"}
   :tier-a/i64-minus-one {:hex "a5646e616d6565742e69363466666f726d6174781d6d69746872696c2e7472616e7370696c65722d69706c642f69722d7631676578706f72747381646d61696e6966756e6374696f6e7381a464626f6479a3626f70676c69746572616c6474797065636936346576616c756520646e616d65646d61696e66706172616d73806772657475726e73636936346a63616c6c2d6772617068a1646d61696e80", :cid "bafyreieplyym42p4jjusnbcu3qq54bqrjo2tvlqdg3wygkzwes5ptmf25e", :decoded "-1"}
   :tier-a/i64-pow53-minus-1 {:hex "a5646e616d6565742e69363466666f726d6174781d6d69746872696c2e7472616e7370696c65722d69706c642f69722d7631676578706f72747381646d61696e6966756e6374696f6e7381a464626f6479a3626f70676c69746572616c6474797065636936346576616c75651b001fffffffffffff646e616d65646d61696e66706172616d73806772657475726e73636936346a63616c6c2d6772617068a1646d61696e80", :cid "bafyreidvrfkiw754pkz24u2flh3q5jymzxmghx2vo6vkhawremrrmitcmq", :decoded "9007199254740991"}
   :tier-a/i64-minus-pow53 {:hex "a5646e616d6565742e69363466666f726d6174781d6d69746872696c2e7472616e7370696c65722d69706c642f69722d7631676578706f72747381646d61696e6966756e6374696f6e7381a464626f6479a3626f70676c69746572616c6474797065636936346576616c75653b001fffffffffffff646e616d65646d61696e66706172616d73806772657475726e73636936346a63616c6c2d6772617068a1646d61696e80", :cid "bafyreihirycy34evmd2dtt2u3mqvkm63veeqewher44rbjoqiemh4hfnm4", :decoded "-9007199254740992"}
   :tier-a/i64-pow53-plus-1 {:hex "a5646e616d6565742e69363466666f726d6174781d6d69746872696c2e7472616e7370696c65722d69706c642f69722d7631676578706f72747381646d61696e6966756e6374696f6e7381a464626f6479a3626f70676c69746572616c6474797065636936346576616c75651b0020000000000001646e616d65646d61696e66706172616d73806772657475726e73636936346a63616c6c2d6772617068a1646d61696e80", :cid "bafyreicjjdt6esrwcoqhfu72nrzv36jobzqhjpof5jonearzllvysp4xsa", :decoded "9007199254740993"}
   :tier-a/i64-minus-pow53-minus-1 {:hex "a5646e616d6565742e69363466666f726d6174781d6d69746872696c2e7472616e7370696c65722d69706c642f69722d7631676578706f72747381646d61696e6966756e6374696f6e7381a464626f6479a3626f70676c69746572616c6474797065636936346576616c75653b0020000000000000646e616d65646d61696e66706172616d73806772657475726e73636936346a63616c6c2d6772617068a1646d61696e80", :cid "bafyreiczntwk5mqjapilfeiixgmxwzdcyqbby5g7u4vocyxeotyckabtr4", :decoded "-9007199254740993"}
   :tier-a/i64-max {:hex "a5646e616d6565742e69363466666f726d6174781d6d69746872696c2e7472616e7370696c65722d69706c642f69722d7631676578706f72747381646d61696e6966756e6374696f6e7381a464626f6479a3626f70676c69746572616c6474797065636936346576616c75651b7fffffffffffffff646e616d65646d61696e66706172616d73806772657475726e73636936346a63616c6c2d6772617068a1646d61696e80", :cid "bafyreiciuhnze6aa7rx2g2enoszeeo42x7vw74sirlgsqddefavmnxbaey", :decoded "9223372036854775807"}
   :tier-a/i64-min {:hex "a5646e616d6565742e69363466666f726d6174781d6d69746872696c2e7472616e7370696c65722d69706c642f69722d7631676578706f72747381646d61696e6966756e6374696f6e7381a464626f6479a3626f70676c69746572616c6474797065636936346576616c75653b7fffffffffffffff646e616d65646d61696e66706172616d73806772657475726e73636936346a63616c6c2d6772617068a1646d61696e80", :cid "bafyreihg3smxee4sjjumpa5iwupzl5rgqy2rsiucxfm4rtlyjelrjsiawi", :decoded "-9223372036854775808"}
   :tier-a/i64-max-plus-1 {:error :mithril.ipld/invalid-ir}
   :dataset/alice {:graph-digest "sha256:52d3e14a3b6b7f010a9f5d438320ce3af5fa101cf378151b1a03c15de04fe812", :dataset-cid "bafyreihnkx2ecdgkwpmd5ajq7ockkagd2xnkikhc53kwyrs3z6gzyywvoi"}})

(deftest every-case-has-one-golden-outcome
  (is (= (set (keys cases)) (set (keys golden)))))

(deftest this-host-matches-the-golden-outcomes
  (let [actual (results)]
    (doseq [k (keys cases)]
      (is (= (get golden k) (get actual k)) (str k)))))

#?(:cljs
   (deftest tier-a-output-is-the-parity-node
     ;; mithril.transpiler-ipld (#180) emits exactly the host-neutral node above,
     ;; so its i64 literals carry the golden bytes and CIDs on both hosts.
     (doseq [[k decimal] tier-a-i64-decimals
             :when (contains? (get golden k) :cid)]
       (let [result (tier-a/transpile-text (tier-a-i64-module-text decimal))]
         (is (= (tier-a-i64-node decimal) (:node result)) (str k))
         (is (= (get-in golden [k :cid]) (:cid result)) (str k))))))

(deftest definition-cids-are-the-checker-cids
  (doseq [[k {:keys [cid]}] pinned]
    (is (= cid (get-in golden [k :definition-cid])) (str k))))

#?(:cljs
   (deftest module-output-is-the-pinned-ir
     (let [module-text (fn [f] (str "(mithril/module :name \"example\" :exports [\"main\"] :functions [" f "])"))
           lit (fn [v] (module-text (str "(mithril/function :name \"main\" :params [] :returns \"i64\" :body (mithril/literal :datatype \"i64\" :value \"" v "\"))")))
           sources {:def/add-one (module-text "(mithril/function :name \"main\" :params [(rdf/node :name \"x\" :datatype \"i64\")] :returns \"i64\" :body (mithril/call :name \"add\" :args [(mithril/local :name \"x\") (mithril/literal :datatype \"i64\" :value 1)]))")
                    :def/self-rec (module-text "(mithril/function :name \"main\" :params [(rdf/node :name \"k\" :datatype \"i64\")] :returns \"i64\" :body (mithril/call :name \"main\" :args [(mithril/local :name \"k\")]))")
                    :def/i64-max (lit "9223372036854775807")
                    :def/i64-min (lit "-9223372036854775808")
                    :def/i64-pow53-plus-1 (lit "9007199254740993")
                    :def/i64-neg-pow53-minus-1 (lit "-9007199254740993")}]
       (doseq [[k text] sources]
         (let [checked (module/check-text text)]
           (is (= (get checked-ir k) (first (:functions checked))) (str k))
           (is (= (get-in pinned [k :cid]) (:cid (first (:definition-cids checked)))) (str k)))))))
