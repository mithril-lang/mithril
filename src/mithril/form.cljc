(ns mithril.form
  "Fail-closed Kotoba-shaped S-expression surface for Mithril (fenced data
  profile, mithril.form/v1).

  Forms are inert data. They lower to the same pinned JSON-LD document used by
  the compatibility reader; no form is evaluated and no host namespace is
  resolved.

  Named reader refusals (fail-closed, never silent; pinned by form_test):
   - ^-metadata                 :mithril.form/metadata
                                Metadata is :keyword value pairs inside the
                                tagged form; ^ attaches nothing at lower time.
   - malformed integers         :mithril.form/unsupported-numeric-literal
   - integers outside i64       :mithril.form/i64-out-of-range
                                Decimal and hex reader tokens span the exact
                                signed i64 range. Values outside the safe JS
                                integer range stay exact host integers, never
                                rounded Numbers or decimal-string escapes.
   - #?/#?@ in the native       :mithril.form/reader-cond
     profile                    Admitted only under the (mithril/form:v1)
                                version marker with an explicit feature set;
                                resolved at read time, never by backends.
   - .cljc idioms the native    :mithril.form/unsupported-dispatch
     (kotoba) profile refuses   Reader evaluation (#=), discard (#_),
                                fn/var/regex shorthand (#(, #', #\", #js),
                                quote/syntax-quote/unquote (#', `, ~, ~@)
                                and deref (@). Ambient Clojure heads
                                (defmacro, require/use/import/load/eval) fail
                                unknown-tag like any unlisted tag: there is
                                no macro system, no host require, no eval.

  The data profile admits only .mith (this surface) and JSON-LD; it is never
  .cljc/.cljc/.clj/.cljs source and never pretends to be (Amu native admits
  only .kotoba; those extensions are :retired-source there)."
  (:require [cljs.reader :as reader]
            [clojure.string :as str]
            [mithril.ipld-identity :as identity]))

(def media-type "application/vnd.mithril.form")

(def language-version "mithril.form/v1")
;; v1 is Mithril form 1.0: additive-only within v1; a new top-level tag,
;; a new field on a tag, or a new type constructor is a major change (v2).

(def legacy-language-version "mithril.form/v0")
;; Absence of the version marker: every shipped corpus file, unchanged digest.

(def kotoba-profile-version 6)
;; guest-grammar profile-version this surface lowers to (lowering contract:
;; docs/lowering-contract.md).

(def version-marker "(mithril/form:v1)")

(def ^:private feature-vocabulary #{:mithril :js :rust :py :kotoba :default})
;; Closed reader-conditional features. A test is a keyword or a sequence of
;; keywords (any-match); :default always matches. First match wins.

(def ^:private exact-i64-tag 'mithril.form/exact-i64)
;; Wide integers are rewritten to this private tag before cljs.reader sees
;; them. The reader callback accepts only this generated tag; source text
;; containing it is still refused by the existing dispatch scan.


(def ^:private top-level-tags
  {'mithril/program "Program"
   'mithril/library "Library"
   'mithril/web-application "WebApplication"
   'mithril/synthesize-web-application "SynthesizeWebApplication"
   'mithril/synthesize-web-pipeline-application "SynthesizeWebPipelineApplication"
   'mithril/graph-agent "GraphAgentApplication"
   'mithril/app-agent "AppAgentApplication"
   'mithril/bot-profile "BotProfile"
   'mithril/bot-checkpoint "BotCheckpoint"
   'mithril/bot-checkpoint-semantic "BotCheckpoint"
   'mithril/growth-profile "GrowthProfile"
   'mithril/growth-decision "GrowthDecision"
   'mithril/jev-decision "JevDecision"
   'mithril/hermes-profile "HermesProfile"
   'mithril/hermes-bpmn-scheduler-contract "HermesBpmnSchedulerContract"
   'mithril/hermes-bpmn-coding-scheduler-contract "HermesBpmnCodingSchedulerContract"
   'mithril/edit-proposal "EditProposal"
   'mithril/desktop-application "DesktopApplication"
   'mithril/ontology "Ontology"
   'mithril/twin-document "TwinDocument"
   'mithril/twin-service "TwinService"
   'mithril/component "Component"
   'mithril/assembly "Assembly"
   'mithril/stack "Stack"
   'mithril/twin-run "TwinRun"
   'mithril/cluster "Cluster"
   'mithril/module "Module"
   'mithril/native-js-module "NativeJsModule"
   'mithril/native-js-package "NativeJsPackage"
   'mithril/native-js-esm-package "NativeJsEsmPackage"
   'mithril/native-js-esm-entry-package "NativeJsEsmEntryPackage"
   'mithril/native-js-declarations "NativeJsDeclarations"
   'mithril/native-js-declaration-module "NativeJsDeclarationModule"
   'mithril/native-js-declaration-program "NativeJsDeclarationProgram"
   'mithril/native-js-declaration-composition "NativeJsDeclarationComposition"
   'mithril/language "LanguageKernel"
   'mithril/codegraph "CodeGraphApplication"})

(def ^:private nested-tags
  #{'mithril/choice 'mithril/export 'mithril/import 'mithril/route
    'mithril/source 'mithril/loop 'mithril/app 'mithril/page
    'mithril/agent-loop 'mithril/bot-policy 'mithril/growth-policy
    'mithril/growth-action 'mithril/hermes-job
    'mithril/actor 'mithril/activity 'mithril/service 'mithril/resource 'rdf/node})

(def ^:private typed-node-tags
  {'owl/class "owl:Class"
   'owl/object-property "owl:ObjectProperty"
   'owl/datatype-property "owl:DatatypeProperty"
   'owl/restriction "owl:Restriction"
   'owl/all-disjoint-classes "owl:AllDisjointClasses"
   'owl/named-individual "owl:NamedIndividual"
   'shacl/node-shape "sh:NodeShape"
   'shacl/property-shape "sh:PropertyShape"
   'bpmn/process "bpmn:Process"
   'bpmn/start-event "bpmn:StartEvent"
   'bpmn/end-event "bpmn:EndEvent"
   'bpmn/exclusive-gateway "bpmn:ExclusiveGateway"
   'bpmn/service-task "bpmn:ServiceTask"
   'bpmn/sequence-flow "bpmn:SequenceFlow"
   'mithril/function "Function"
   'mithril/call "Call"
   'mithril/function-set "FunctionSet"
   'mithril/host-optional-chain "HostOptionalChain"
   'mithril/local "Local"
   'mithril/literal "Literal"
   'mithril/if "If"
   'mithril/let "Let"
   'mithril/sequence "Sequence"
   'mithril/function-type "FunctionType"
   'mithril/lambda "Lambda"
   'mithril/invoke "Invoke"
   'mithril/function-ref "FunctionRef"
   'mithril/host-import "HostImport"
   'mithril/host-import-meta "HostImportMeta"
   'mithril/host-dynamic-import "HostDynamicImport"
   'mithril/host-optional-get "HostOptionalGet"
   'mithril/host-get "HostGet"
   'mithril/host-invoke "HostInvoke"
   'mithril/host-invoke-items "HostInvokeItems"
   'mithril/host-optional-invoke "HostOptionalInvoke"
   'mithril/host-optional-invoke-items "HostOptionalInvokeItems"
   'mithril/host-method "HostMethod"
   'mithril/host-array "HostArray"
   'mithril/native-lambda "NativeLambda"
   'mithril/native-function "NativeFunction"
   'mithril/native-class "NativeClass"
   'mithril/host-update "HostUpdate"
   'mithril/host-super-call "HostSuperCall"
   'mithril/host-super-get "HostSuperGet"
   'mithril/host-super-set "HostSuperSet"
   'mithril/host-super-method "HostSuperMethod"
   'mithril/host-this "HostThis"
   'mithril/host-new-target "HostNewTarget"
   'mithril/host-undefined "HostUndefined"
   'mithril/host-unary "HostUnary"
   'mithril/host-binary "HostBinary"
   'mithril/host-logical "HostLogical"
   'mithril/host-logical-assign "HostLogicalAssign"
   'mithril/host-compound-assign "HostCompoundAssign"
   'mithril/host-object "HostObject"
   'mithril/host-spread "HostSpread"
   'mithril/host-set "HostSet"
   'mithril/host-delete "HostDelete"
   'mithril/host-for-of "HostForOf"
   'mithril/host-for-in "HostForIn"
   'mithril/host-switch "HostSwitch"
   'mithril/host-binding-let "HostBindingLet"
   'mithril/host-for "HostFor"
   'mithril/host-local-update "HostLocalUpdate"
   'mithril/host-construct "HostConstruct"
   'mithril/host-array-items "HostArrayItems"
   'mithril/host-optional-method "HostOptionalMethod"
   'mithril/local-set "LocalSet"
   'mithril/host-return "HostReturn"
   'mithril/host-await "HostAwait"
   'mithril/host-yield "HostYield"
   'mithril/host-continue "HostContinue"
   'mithril/host-break "HostBreak"
   'mithril/host-throw "HostThrow"
   'mithril/host-try-catch "HostTryCatch"
   'mithril/host-try-finally "HostTryFinally"
   'mithril/local-function "LocalFunction"
   'mithril/host-arguments "HostArguments"
   'mithril/host-arguments-length "HostArgumentsLength"
   'mithril/host-while "HostWhile"
   'mithril/host-do-while "HostDoWhile"
   'mithril/host-to-string "HostToString"
   'mithril/host-object-spreads "HostObjectSpreads"
   'mithril/host-tagged-template "HostTaggedTemplate"
   'mithril/host-regexp "HostRegExp"
   'mithril/host-method-items "HostMethodItems"})

(def ^:private key-names
  {:id "@id"
   :type "@type"
   :graph "@graph"
   :data-shape "dataShape"
   :report-rows "reportRows"
   :content-type "contentType"
   :confidence-floor "confidenceFloor"
   :max-steps "maxSteps"
   :max-sources "maxSources"
   :max-bytes-per-source "maxBytesPerSource"
   :nav-label "navLabel"
   :session-title "sessionTitle"
   :max-polls "maxPolls"
   :poll-interval-ms "pollIntervalMs"
   :receipt-policy "receiptPolicy"
   :workspace-policy "workspacePolicy"
   :max-goal-chars "maxGoalChars"
   :scheduler-policy "schedulerPolicy"
   :board-policy "boardPolicy"
   :worker-board "workerBoard"
   :profile-name "profileName"
   :job-id "jobId"
   :profile-root "profileRoot"
   :config-digest "configDigest"
   :soul-digest "soulDigest"
   :jobs-digest "jobsDigest"
   :prompt-digest "promptDigest"
   :script-digest "scriptDigest"
   :script-present "scriptPresent"
   :schedule-digest "scheduleDigest"
   :no-agent "noAgent"
   :workdir "workdir"
   :max-active-jobs "maxActiveJobs"
   :max-dispatch-tasks "maxDispatchTasks"
   :max-retries "maxRetries"
   :lease-seconds "leaseSeconds"
   :effects "effects"
   :legacy-profiles "legacyProfiles"
   :run-id "runId"
   :run-status "runStatus"
   :state-digest "stateDigest"
   :parent-digest "parentDigest"
   :profile-digest "profileDigest"
   :profile-graph-digest "profileGraphDigest"
   :definition-digest "definitionDigest"
   :observation-digest "observationDigest"
   :model-result-digest "modelResultDigest"
   :decision-state-digest "decisionStateDigest"
   :domain-graph-digest "domainGraphDigest"
   :domain-ontology-digest "domainOntologyDigest"
   :effect-id "effectId"
   :receipt-digest "receiptDigest"
   :selected-action "selectedAction"
   :model-id "modelId"
   :request-id "requestId"
   :parent-cid "parentCid"
   :bot-profile-digest "botProfileDigest"
   :tool-profile-digest "toolProfileDigest"
   :checkpoint-mode "checkpointMode"
   :decision-mode "decisionMode"
   :task-digest "taskDigest"
   :process-digest "processDigest"
   :last-effect-digest "lastEffectDigest"
   :step "step"
   :facts "facts"
   :bpmn-token-at "bpmnTokenAt"
   :awaiting-effect "awaitingEffect"
   :receipt-count "receiptCount"
   :process "process"
   :nodes "nodes"
   :flows "flows"
   :source "source"
   :target "target"
   :condition "condition"
   :then "then"
   :else "else"
   :default "default"
   :action "action"
   ;; Twin document profile (mithril.twin, context twin/v1). Multi-word twin
   ;; terms only; single-word twin keys lower to their own name.
   :dataset-kind "datasetKind"
   :generated-at "generatedAt"
   :entity-type "entityType"
   :forward-to "forwardTo"
   :retention-days "retentionDays"
   :jump-host "jumpHost"
   :dual-approval "dualApproval"
   :blast-radius "blastRadius"
   :network-value "networkValue"
   :heat-saturation "heatSaturation"
   :max-ease "maxEase"
   :min-retention-days "minRetentionDays"
   :focus-plane "focusPlane"
   :show-label "showLabel"
   :cross-links "crossLinks"
   :viz-only "vizOnly"
   :no-runners "noRunners"
   :observation-count "observationCount"
   :relative-score "relativeScore"
   ;; Twin World time and provenance terms
   :valid-from "validFrom"
   :valid-to "validTo"
   :date-precision "datePrecision"
   :recorded-at "recordedAt"
   :source-id "sourceId"
   :snapshot-sha256 "snapshotSha256"
   :record-id "recordId"
   :score-note "scoreNote"
   :node-ids "nodeIds"
   :rdf/type "@type"
   :rdfs/sub-class-of "subClassOf"
   :rdfs/sub-property-of "subPropertyOf"
   :rdfs/domain "domain"
   :rdfs/range "range"
   :owl/equivalent-class "equivalentClass"
   :owl/inverse-of "inverseOf"
   :sh/target-class "targetClass"
   :sh/property "property"
   :sh/path "propertyPath"
   :sh/min-count "minCount"
   :sh/max-count "maxCount"
   :sh/class "valueClass"
   :sh/datatype "datatype"
   ;; SHACL Core (W3C 2017), beyond the seven keys above. Context terms are
   ;; "sh<LocalName>" so they cannot collide with a bare key an existing
   ;; document already uses (such keys were dropped by JSON-LD expansion and
   ;; would start producing triples -- moving that document's digest).
   :sh/target-node "shTargetNode"
   :sh/target-subjects-of "shTargetSubjectsOf"
   :sh/target-objects-of "shTargetObjectsOf"
   :sh/deactivated "shDeactivated"
   :sh/severity "shSeverity"
   :sh/message "shMessage"
   :sh/name "shName"
   :sh/description "shDescription"
   :sh/node-kind "shNodeKind"
   :sh/min-exclusive "shMinExclusive"
   :sh/min-inclusive "shMinInclusive"
   :sh/max-exclusive "shMaxExclusive"
   :sh/max-inclusive "shMaxInclusive"
   :sh/min-length "shMinLength"
   :sh/max-length "shMaxLength"
   :sh/pattern "shPattern"
   :sh/flags "shFlags"
   :sh/language-in "shLanguageIn"
   :sh/unique-lang "shUniqueLang"
   :sh/equals "shEquals"
   :sh/disjoint "shDisjoint"
   :sh/less-than "shLessThan"
   :sh/less-than-or-equals "shLessThanOrEquals"
   :sh/not "shNot"
   :sh/and "shAnd"
   :sh/or "shOr"
   :sh/xone "shXone"
   :sh/node "shNode"
   :sh/qualified-value-shape "shQualifiedValueShape"
   :sh/qualified-min-count "shQualifiedMinCount"
   :sh/qualified-max-count "shQualifiedMaxCount"
   :sh/qualified-value-shapes-disjoint "shQualifiedValueShapesDisjoint"
   :sh/closed "shClosed"
   :sh/ignored-properties "shIgnoredProperties"
   :sh/has-value "shHasValue"
   :sh/in "shIn"
   ;; OWL 2 vocabulary (expression only; what `mithril.reason` entails is
   ;; its capability set, see `mithril.reason/owl-vocabulary`).
   :owl/disjoint-with "owlDisjointWith"
   :owl/members "owlMembers"
   :owl/property-chain-axiom "owlPropertyChainAxiom"
   :owl/has-key "owlHasKey"
   :owl/intersection-of "owlIntersectionOf"
   :owl/union-of "owlUnionOf"
   :owl/complement-of "owlComplementOf"
   :owl/one-of "owlOneOf"
   :owl/on-property "owlOnProperty"
   :owl/some-values-from "owlSomeValuesFrom"
   :owl/all-values-from "owlAllValuesFrom"
   :owl/has-value "owlHasValue"
   :owl/max-cardinality "owlMaxCardinality"
   :owl/max-qualified-cardinality "owlMaxQualifiedCardinality"
   :owl/on-class "owlOnClass"
   :owl/same-as "owlSameAs"
   :owl/different-from "owlDifferentFrom"
   :owl/property-disjoint-with "owlPropertyDisjointWith"
   :owl/equivalent-property "owlEquivalentProperty"})

(defn- fail! [code detail]
  (throw (ex-info detail {:mithril/error code :detail detail})))

(defn source? [text]
  (boolean (re-find #"^(?:\s|;[^\n]*(?:\n|$))*\(" (or text ""))))

(defn- key-name [k]
  (when-not (keyword? k)
    (fail! :mithril.form/non-keyword-field "Mithril form fields must be keywords"))
  (or (get key-names k)
      (when-not (namespace k) (name k))
      (fail! :mithril.form/unknown-field (str "unknown namespaced field: " k))))

(declare lower-form)

(defn- lower-value [value]
  (cond
    (list? value) (lower-form value)
    (vector? value) (mapv lower-value value)
    (or (string? value) (integer? value) (boolean? value) (nil? value)
        #?(:cljs (identical? js/BigInt (type value)) :clj false)) value
    :else (fail! :mithril.form/unsupported-value
                 (str "unsupported Mithril form value: " (pr-str value)))))

;; IRI-coerced terms whose values may also be integer or boolean literals
;; (sh:targetNode 7, sh:in [1 2], sh:hasValue true) are lowered as plain
;; native values: org-w3-json-ld-api ef6a81a coerces only STRINGS under
;; "@type" "@id" (JSON-LD 1.1 §5.3.2), so 7 expands to the literal it is.
;; (Earlier pins made it a relative IRI and the Form wrapped such values in
;; explicit value objects; the RDF -- and so every graph digest -- is the
;; same either way at this pin, checked by form_test.)

(defn- fields
  ([xs] (fields xs false))
  ([xs js-value-literal?]
   (when (odd? (count xs))
     (fail! :mithril.form/field-arity "Mithril forms require keyword/value pairs"))
   (let [pairs (partition 2 xs)
         names (map (comp key-name first) pairs)]
     (when-not (= (count names) (count (set names)))
       (fail! :mithril.form/duplicate-field "Mithril form fields must be unique"))
     (into {} (map (fn [[k v]]
                     (let [name (key-name k)]
                       [name (if (and js-value-literal? (= name "value") (number? v))
                               (if (js/Number.isFinite v) v
                                   (fail! :mithril.form/unsupported-value "Native JS numeric literals must be finite"))
                               (lower-value v))])) pairs)))))

(def ^:private path-tags
  "SHACL property path sub-syntax (SHACL §2.3.1). Positional, not keyword
  pairs: each argument is an IRI string or another path form."
  {'path/sequence nil
   'path/alternative "shAlternativePath"
   'path/inverse "shInversePath"
   'path/zero-or-more "shZeroOrMorePath"
   'path/one-or-more "shOneOrMorePath"
   'path/zero-or-one "shZeroOrOnePath"})

(def ^:private not-owl2-rl-types
  "OWL terms Mithril refuses to express: its ontologies declare the OWL 2 RL
  profile, and these are outside it."
  #{"owl:ReflexiveProperty" "http://www.w3.org/2002/07/owl#ReflexiveProperty"})

(defn- lower-path [p]
  (cond
    (string? p) {"@id" p}
    (and (list? p) (contains? path-tags (first p))) (lower-form p)
    :else (fail! :mithril.form/invalid-path
                 (str "a path is an IRI string or a path/... form: " (pr-str p)))))

(defn- lower-path-form [[tag & args]]
  (let [n (count args)]
    (if (contains? #{'path/sequence 'path/alternative} tag)
      (when (< n 2)
        (fail! :mithril.form/path-arity (str tag " takes at least two paths")))
      (when-not (= 1 n)
        (fail! :mithril.form/path-arity (str tag " takes exactly one path"))))
    (cond
      (= 'path/sequence tag) {"@list" (mapv lower-path args)}
      (= 'path/alternative tag) {"shAlternativePath" (mapv lower-path args)}
      :else {(get path-tags tag) (lower-path (first args))})))

(defn- lower-literal
  "(rdf/literal \"lexical\" [:datatype \"xsd:date\" | :language \"en\"]) -> a
  JSON-LD value object: for typed or language-tagged literals, which bare
  Form values (strings, integers, booleans) cannot state."
  [[_ lexical & opts]]
  (when-not (string? lexical)
    (fail! :mithril.form/invalid-literal "rdf/literal takes a lexical string first"))
  (when (odd? (count opts))
    (fail! :mithril.form/field-arity "rdf/literal options are keyword/value pairs"))
  (let [{:keys [datatype language] :as o} (apply hash-map opts)]
    (when-not (every? #{:datatype :language} (keys o))
      (fail! :mithril.form/unknown-field "rdf/literal accepts only :datatype or :language"))
    (when (and datatype language)
      (fail! :mithril.form/invalid-literal "a literal has a datatype or a language, not both"))
    (when-not (every? #(or (nil? %) (string? %)) [datatype language])
      (fail! :mithril.form/invalid-literal "rdf/literal :datatype / :language are strings"))
    (cond-> {"@value" lexical}
      datatype (assoc "@type" datatype)
      language (assoc "@language" language))))

(defn- merge-type
  "A typed tag's own type first, then any :rdf/type the body adds."
  [tag-type body-type]
  (let [extra (cond (nil? body-type) [] (vector? body-type) body-type :else [body-type])
        types (vec (distinct (cons tag-type extra)))]
    (if (= 1 (count types)) (first types) types)))

(declare lower-tagged)

(defn- rdf-id! [value blank?]
  (when-not (and (string? value)
                (not (re-find #"[\s<>\u0000-\u001f]" value))
                (or (and blank? (re-matches #"_:[A-Za-z0-9_.-]+" value))
                    (re-find #"^[A-Za-z][A-Za-z0-9+.-]*:" value)))
    (fail! :mithril.form/invalid-rdf-iri "RDF data requires an absolute IRI or admitted blank node"))
  value)

(defn- lower-rdf-data [[tag & args]]
  (let [children! (fn [children expected]
                    (when-not (every? #(and (list? %) (= expected (first %))) children)
                      (fail! :mithril.form/invalid-rdf-data (str tag " requires " expected " children")))
                    (mapv lower-form children))]
    (case tag
      rdf/dataset (vec (mapcat (fn [g] (if (get g "@id") [g] (get g "@graph")))
                              (children! args 'rdf/graph)))
      rdf/graph (let [[identity & nodes] args]
                  (when (empty? args) (fail! :mithril.form/invalid-rdf-data "rdf/graph needs a graph identity or nil"))
                  (cond-> {"@graph" (children! nodes 'rdf/description)}
                    identity (assoc "@id" (rdf-id! identity true))))
      rdf/description
      (let [[identity & properties] args
            _ (rdf-id! identity true)
            _ (children! properties 'rdf/property)]
        (reduce (fn [node [_ predicate & values]]
                  (let [predicate (rdf-id! predicate false)]
                    (when (contains? node predicate)
                      (fail! :mithril.form/invalid-rdf-data "duplicate RDF property"))
                    (assoc node predicate (mapv lower-form values)))) {"@id" identity} properties))
      rdf/property
      (let [[predicate & values] args]
        (rdf-id! predicate false)
        (when-not (and (seq values) (every? #(and (list? %) (contains? #{'rdf/iri 'rdf/literal} (first %))) values))
          (fail! :mithril.form/invalid-rdf-data "rdf/property needs explicit RDF terms"))
        (mapv lower-form values))
      rdf/iri (do (when-not (= 1 (count args))
                    (fail! :mithril.form/invalid-rdf-data "rdf/iri takes exactly one identity"))
                  {"@id" (rdf-id! (first args) true)}))))

(defn lower-form [form]
  (when-not (and (list? form) (symbol? (first form)))
    (fail! :mithril.form/invalid-form "Mithril source must be one tagged S-expression"))
  (cond
    (contains? #{'rdf/dataset 'rdf/graph 'rdf/description 'rdf/property 'rdf/iri} (first form))
    (lower-rdf-data form)
    (contains? path-tags (first form)) (lower-path-form form)
    (= 'rdf/literal (first form)) (lower-literal form)
    :else (lower-tagged form)))

(defn- lower-tagged [form]
  (let [tag (first form)
        ;; Only this typed literal's scalar value admits native finite doubles.
        ;; General fields, guest numeric datatypes and RDF/policy forms stay inert
        ;; and integer-only; the native backend still checks context/type/shape.
        body (fields (rest form) (and (= tag 'mithril/literal)
                                     (some #(= [:datatype "js-value"] (vec %)) (partition 2 (rest form)))))
        types (let [t (get body "@type")] (if (vector? t) t [t]))]
    (when-let [bad (some not-owl2-rl-types types)]
      (fail! :mithril.form/not-owl2-rl
             (str bad " is outside the OWL 2 RL profile Mithril ontologies declare")))
    (cond
      (contains? top-level-tags tag)
      (assoc body "@context" (cond
                                (= tag 'mithril/growth-decision)
                                "https://mithril.fund/context/growth-decision/v1"
                                (= tag 'mithril/jev-decision)
                                "https://mithril.fund/context/jev-decision/v2"
                                (= tag 'mithril/bot-checkpoint-semantic)
                                "https://mithril.fund/context/bot-checkpoint/v1"
                                (= tag 'mithril/twin-document)
                                "https://mithril.fund/context/twin/v1"
                                (= tag 'mithril/module)
                                "https://mithril.fund/context/module/v1"
                                (= tag 'mithril/native-js-module)
                                "https://mithril.fund/context/native-js-module/v1"
                                (= tag 'mithril/native-js-package)
                                "https://mithril.fund/context/native-js-package/v1"
                                (= tag 'mithril/native-js-esm-package)
                                "https://mithril.fund/context/native-js-esm-package/v1"
                                (= tag 'mithril/native-js-esm-entry-package)
                                "https://mithril.fund/context/native-js-esm-package/v2"
                                (= tag 'mithril/native-js-declarations)
                                "https://mithril.fund/context/native-js-declarations/v1"
                                (= tag 'mithril/native-js-declaration-module)
                                "https://mithril.fund/context/native-js-declaration-module/v1"
                                (= tag 'mithril/native-js-declaration-program)
                                "https://mithril.fund/context/native-js-declaration-program/v1"
                                (= tag 'mithril/native-js-declaration-composition)
                                "https://mithril.fund/context/native-js-declaration-composition/v1"
                                :else "https://mithril.fund/context/v1")
                  "@type" (get top-level-tags tag))

      (= 'mithril/task tag)
      (cond-> (-> body (dissoc "@id") (assoc "id" (get body "@id")))
        (contains? body "toolProfileDigest")
        (dissoc "toolProfileDigest")
        (contains? body "toolProfileDigest")
        (assoc "tool-profile-digest" (get body "toolProfileDigest")))

      (contains? nested-tags tag) body

      (contains? typed-node-tags tag)
      (assoc body "@type" (merge-type (get typed-node-tags tag) (get body "@type")))

      :else (fail! :mithril.form/unknown-tag (str "unknown Mithril form tag: " tag)))))

(defn- trivia-char? [ch]
  (or (= ch " ") (= ch "\t") (= ch "\n") (= ch "\r") (= ch ",")))

(defn- skip-trivia [text from]
  (let [n (count text)]
    (loop [i from]
      (if (>= i n) i
        (let [ch (.charAt text i)]
          (cond
            (= ch ";") (let [nl (.indexOf text "\n" i)]
                         (recur (if (neg? nl) n (inc nl))))
            (trivia-char? ch) (recur (inc i))
            :else i))))))

(defn- string-end
  "Index just past the closing quote at from, or nil when unterminated."
  [text from]
  (let [n (count text)]
    (loop [j (inc from)]
      (cond (>= j n) nil
            (= (.charAt text j) "\\") (recur (+ j 2))
            (= (.charAt text j) "\"") (inc j)
            :else (recur (inc j))))))

(defn- balanced-end
  "Index just past the closer matching the opener at from, or nil. Strings and
  comments inside are skipped, not interpreted."
  [text from]
  (let [n (count text)]
    (loop [j (inc from) depth 1]
      (if (>= j n) nil
        (let [ch (.charAt text j)]
          (cond
            (= ch "\"") (if-let [e (string-end text j)]
                          (recur e depth) nil)
            (= ch ";") (let [nl (.indexOf text "\n" j)]
                         (recur (if (neg? nl) n (inc nl)) depth))
            (or (= ch "(") (= ch "[") (= ch "{")) (recur (inc j) (inc depth))
            (or (= ch ")") (= ch "]") (= ch "}"))
            (let [d (dec depth)] (if (zero? d) (inc j) (recur (inc j) d)))
            :else (recur (inc j) depth)))))))

(defn- token-end [text from limit]
  (let [n (min limit (count text))]
    (loop [j from]
      (if (>= j n) j
        (let [ch (.charAt text j)]
          (if (or (trivia-char? ch)
                  (= ch "(") (= ch ")") (= ch "[") (= ch "]")
                  (= ch "{") (= ch "}") (= ch "\"") (= ch ";"))
            j (recur (inc j))))))))

(defn- split-top-forms
  "Source substrings of the top-level forms in text[from, limit). A #?/#?@
  conditional is one element, however deeply its clause list nests."
  [text from limit]
  (loop [i from acc []]
    (let [i (skip-trivia text i)]
      (if (>= i limit) acc
        (let [ch (.charAt text i)]
          (cond
            (and (= ch "#") (< (inc i) limit) (= "?" (.charAt text (inc i))))
            (let [splicing? (= "@" (.charAt text (+ i 2)))
                  open (skip-trivia text (+ i (if splicing? 3 2)))
                  e (balanced-end text open)]
              (when-not (and e (<= e limit))
                (fail! :mithril.feature/bad-clause "unbalanced conditional clause"))
              (recur e (conj acc (subs text i e))))
            (or (= ch "(") (= ch "[") (= ch "{"))
            (let [e (balanced-end text i)]
              (when-not (and e (<= e limit))
                (fail! :mithril.feature/bad-clause "unbalanced conditional clause"))
              (recur e (conj acc (subs text i e))))
            (= ch "\"")
            (let [e (string-end text i)]
              (when-not e (fail! :mithril.form/read-error "unterminated string"))
              (recur e (conj acc (subs text i e))))
            :else (let [e (token-end text i limit)]
                    (recur e (conj acc (subs text i e))))))))))

(defn- take-version-marker
  "Strip an optional leading (mithril/form:vN) marker. Returns [version rest].
  The marker is trivia: it never reaches the lowered document or the digest."
  [text]
  (let [n (count text)
        i (skip-trivia text 0)]
    (if (and (> n (+ i 14)) (= "(mithril/form:" (subs text i (+ i 14))))
      (let [close (.indexOf text ")" i)
            tag (when (pos? close) (subs text (inc i) close))]
        (if (= "mithril/form:v1" tag)
          [language-version (subs text (inc close))]
          (fail! :mithril.form/unknown-version
                 (str "unknown Mithril form version: " tag))))
      [legacy-language-version text])))

(def ^:private skipped-text-source
  "\"(?:[^\"\\\\]|\\\\[\\s\\S])*\"?|;[^\\n]*")
;; One string literal (to its closing quote, or to the end when unterminated)
;; or one comment (to the end of its line). Every surface scan skips these
;; with one native regex pass instead of a per-character loop.

(defn- find-conditional
  "Index of the first #? outside strings/comments, or nil."
  [text]
  (when-not (neg? (.indexOf text "#?"))
    (let [re (js/RegExp. (str skipped-text-source "|#\\?") "g")]
      (loop []
        (when-let [m (.exec re text)]
          (if (= "#?" (aget m 0)) (.-index m) (recur)))))))

(defn- feature-keywords
  "Keyword vector for one feature-test source; fails on closed-vocab violations."
  [src]
  (let [parsed (try (reader/read-string src)
                    (catch :default e
                      (fail! :mithril.feature/bad-clause
                             (str "malformed feature test: " src))))
        keywords (cond (keyword? parsed) [parsed]
                       (sequential? parsed) (vec parsed)
                       :else nil)]
    (when-not (and keywords (seq keywords) (every? keyword? keywords))
      (fail! :mithril.feature/bad-clause (str "malformed feature test: " src)))
    (doseq [k keywords]
      (when-not (contains? feature-vocabulary k)
        (fail! :mithril.feature/unknown-feature (str "unknown feature test: " k))))
    keywords))

(defn- conditional-replacement
  "Resolve the #? or #?@ conditional at hash-i to source text, or refuse.
  Clause list is (test form)*, first matching clause wins, :default matches.
  Returns [replacement close-end]."
  [text hash-i version features]
  (when-not (= version language-version)
    (fail! :mithril.form/reader-cond
           "reader conditionals (#?) require the (mithril/form:v1) version marker; the native profile refuses them"))
  (when (empty? features)
    (fail! :mithril.form/reader-cond
           "reader conditionals (#?) require an explicit feature set, e.g. {:features #{:js}}; the native profile refuses them"))
  (let [splicing? (= "@" (.charAt text (+ hash-i 2)))
        open (skip-trivia text (+ hash-i (if splicing? 3 2)))]
    (when-not (and (< open (count text)) (= "(" (.charAt text open)))
      (fail! :mithril.feature/bad-clause "reader conditional must be followed by a clause list"))
    (let [close-end (balanced-end text open)]
      (when-not close-end
        (fail! :mithril.feature/bad-clause "unbalanced reader conditional"))
      (let [elements (split-top-forms text (inc open) (dec close-end))]
        (when-not (and (seq elements) (even? (count elements)))
          (fail! :mithril.feature/bad-clause
                 "reader conditional requires feature/expression pairs"))
        (let [pairs (partition 2 elements)
              tests (mapv #(feature-keywords (first %)) pairs)
              match-idx (first (filter (fn [i]
                                         (let [ks (nth tests i)]
                                           (or (some #(= :default %) ks)
                                               (some features ks))))
                                       (range (count pairs))))]
          (when-not match-idx
            (fail! :mithril.feature/no-match
                   "no reader-conditional clause matches the selected feature set"))
          (let [form-src (second (nth pairs match-idx))]
            [(if splicing?
               (let [fs (skip-trivia form-src 0)]
                 (when-not (and (< fs (count form-src))
                               (contains? #{"[" "("} (.charAt form-src fs)))
                   (fail! :mithril.feature/splice-arity
                          "#?@ selected form must be a vector or list whose elements splice"))
                 (subs form-src (inc fs) (dec (count form-src))))
               form-src)
             close-end]))))))

(defn- expand-conditionals
  "Expand every #?/#?@ in text against features. Returns [text expanded?]."
  [text version features]
  (loop [src text expanded? false]
    (let [pos (find-conditional src)]
      (if-not pos [src expanded?]
        (let [[replacement close-end] (conditional-replacement src pos version features)]
          (recur (str (subs src 0 pos) replacement (subs src close-end))
                 true))))))

(defn- parse-exact-integer [token]
  (let [negative? (str/starts-with? token "-")
        unsigned (cond-> token
                   (contains? #{"+" "-"} (subs token 0 1)) (subs 1))
        hex? (re-matches #"0[xX][0-9a-fA-F]+" unsigned)]
    #?(:cljs
       (let [magnitude (js/BigInt unsigned)
             value (if negative? (- magnitude) magnitude)]
         (when-not (= value (js/BigInt.asIntN 64 value))
           (fail! :mithril.form/i64-out-of-range
                  (str "integer literal " token
                       " is outside the signed i64 range [-9223372036854775808, 9223372036854775807]")))
         value)
       :clj
       (let [magnitude (if hex?
                         (BigInteger. ^String (subs unsigned 2) 16)
                         (BigInteger. ^String unsigned))
             value (if negative? (.negate magnitude) magnitude)]
         (when-not (<= Long/MIN_VALUE value Long/MAX_VALUE)
           (fail! :mithril.form/i64-out-of-range
                  (str "integer literal " token
                       " is outside the signed i64 range [-9223372036854775808, 9223372036854775807]")))
         value))))

(defn- exact-number-needed? [value]
  #?(:cljs (> (if (neg? value) (- value) value)
              (js/BigInt "9007199254740992"))
     :clj (> (.abs ^BigInteger value) 9007199254740992)))

(defn- numeric-token-replacement [token]
  (cond
    (re-matches #"^[+-]?0[xX][0-9a-fA-F]+$" token)
    (let [value (parse-exact-integer token)]
      (when (exact-number-needed? value)
        (str "#" exact-i64-tag " \"" value "\"")))
    (re-matches #"^[+-]?0[0-9]+$" token)
    (fail! :mithril.form/unsupported-numeric-literal
           "a leading zero is not an octal prefix in Mithril form")
    (re-matches #"^[0-9]+[rR][0-9A-Za-z]+$" token)
    (fail! :mithril.form/unsupported-numeric-literal
           (str "unsupported numeric literal: " token))
    (re-matches #"^[0-9]+N$" token)
    (fail! :mithril.form/unsupported-numeric-literal
           (str "unsupported numeric literal: " token))
    (re-matches #"^[+-]?[0-9]+$" token)
    (let [value (parse-exact-integer token)]
      (when (exact-number-needed? value)
        (str "#" exact-i64-tag " \"" value "\"")))
    :else nil))

(def dispatch-idioms
  {"=" "reader evaluation (#=)"
   "_" "discard (#_)"
   "(" "fn shorthand (#()"
   "'" "var-quote (#')"
   "\"" "regex literal (#\"…\")"
   "j" "host literal (#js)"})

(def ^:private surface-suspect-source
  (str "(?:^|(?<=[ \\t\\n\\r,(\\[{]))"
       "(?:[\\^#'`~@]|[+-]?(?:0[0-9xX]|[0-9]+[rRN]|[0-9]{16}))"))
;; A token start (start of text, or after trivia or an opener, exactly as
;; trivia-char? and the readers see it) carrying a refused reader idiom or a
;; numeric literal that numeric-token-replacement may rewrite or refuse: leading zero, hex,
;; radix, N suffix, or at least 16 digits (2^53 has 16; 15 digits are safe).

(defn- check-surface
  "Refuse ^, reader idioms, and malformed or out-of-range integers outside
  strings and comments. Wide in-range integers are rewritten to a private
  exact tag. Floats pass through: general fields already refuse them via
  unsupported-value, while a js-value literal keeps native doubles.
  Strings and comments are replaced by an equal-length mask before one regex
  finds the few suspect token starts, so replacement offsets still refer to
  original source. Returns source with exact-i64 rewrites."
  [text]
  (let [masked (.replace text (js/RegExp. (str "(?=([\";]))(?:" skipped-text-source ")") "g")
                         (fn [matched]
                           (str (.charAt matched 0)
                                (apply str (repeat (dec (count matched)) " ")))))
        re (js/RegExp. surface-suspect-source "g")
        replacements
        (loop [found []]
          (if-let [m (.exec re masked)]
            (let [i (.-index m)
                  ch (.charAt masked i)]
              (case ch
                "^" (fail! :mithril.form/metadata
                           "^-metadata is refused in the fenced data profile; the metadata spelling is :keyword value pairs inside the tagged form")
                "#" (let [nxt (.charAt masked (inc i))]
                      (fail! :mithril.form/unsupported-dispatch
                             (str "reader idiom " (or (get dispatch-idioms nxt) (str "#" nxt))
                                  " is refused in the fenced data profile: no macros, no reader evaluation, no ambient reading")))
                "'" (fail! :mithril.form/unsupported-dispatch
                           "quote (') is refused in the fenced data profile")
                "`" (fail! :mithril.form/unsupported-dispatch
                           "syntax-quote (`) is refused in the fenced data profile")
                "~" (fail! :mithril.form/unsupported-dispatch
                           "unquote (~) is refused in the fenced data profile")
                "@" (fail! :mithril.form/unsupported-dispatch
                           "deref (@) is refused in the fenced data profile")
                (let [e (token-end masked i (count masked))
                      replacement (numeric-token-replacement (subs masked i e))]
                  (set! (.-lastIndex re) e)
                  (recur (if replacement (conj found [i e replacement]) found)))))
            found))]
    (reduce (fn [source [start end replacement]]
              (str (subs source 0 start) replacement (subs source end)))
            text
            (reverse replacements))))

(defn parse-with-meta
  "Read exactly one inert Mithril form and lower it to the JSON-LD document
  model. Wrapping in a vector makes trailing second forms observable.
  Returns {:document doc :version language-version :kotoba-profile 6
  :features #{...}}. The document never carries the version marker: dead
  digests stay dead. opts {:features #{:js ...}} is the opt-in that admits
  reader conditionals (with the (mithril/form:v1) marker); default is the
  native profile, which refuses them."
  ([text] (parse-with-meta text {}))
  ([text opts]
   (try
     (let [[version rest] (take-version-marker text)
           features (set (or (:features opts) []))
           [expanded expanded?] (expand-conditionals rest version features)
           checked (check-surface expanded)
           forms (reader/read-string
                  {:default (fn [tag form]
                              (if (= exact-i64-tag tag)
                                (identity/i64->ipld form)
                                (fail! :mithril.form/unknown-tag
                                       (str "unknown Mithril form tag: " tag))))}
                  (str "[" checked "\n]"))]
       (cond
         (and expanded? (zero? (count forms)))
         (fail! :mithril.feature/empty-document "reader conditional resolved to zero top-level forms")
         (and expanded? (> (count forms) 1))
         (fail! :mithril.feature/multi-document "reader conditional resolved to more than one top-level form")
         (not= 1 (count forms))
         (fail! :mithril.form/form-count "Mithril source must contain exactly one form")
         :else {:document (lower-form (first forms))
                :version version
                :kotoba-profile kotoba-profile-version
                :features features}))
     (catch :default error
       (if (:mithril/error (ex-data error))
         (throw error)
         (fail! :mithril.form/read-error (or (.-message error) "invalid Mithril form")))))))

(defn parse
  "Read exactly one inert Mithril form and lower it to the JSON-LD document
  model. Wrapping in a vector makes trailing second forms observable."
  ([text] (parse text {}))
  ([text opts] (:document (parse-with-meta text opts))))
