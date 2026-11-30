# Ontology-format bench

Which ontology representation can an AI agent generate, edit, reason over and
repair best, one-shot and in a checker-feedback loop? This directory holds the
measurement apparatus for that study (Linear MITHRIL-2894). This README covers
Phase 0-B (MITHRIL-2896): the scoring-harness skeleton, the canonical model,
the M-v2 conformance tests with a minimal scoring-only reader, and round-trip
converters for the seven Phase 1 conditions. Phase 0-C (MITHRIL-2897) adds
converters and round trips for the eight Phase 2 conditions. `docs/prior-work.md`
is the literature review (MITHRIL-2895).

Nothing here changes the language implementation. `src/` and `vendor/` are
untouched. The M-v2 reader under `src/ofb/` exists only to score model output,
and it is not a candidate implementation of the spec.

## Layout

| Path | Contents |
|---|---|
| `schemas/` | JSON Schemas: `task`, `condition`, `run-record` (the harness I/O spec) |
| `conditions/` | One `<id>.json` per condition (Phase 1 and 2), plus a draft grammar summary `<id>.grammar.md` |
| `gold/<subject>/model.edn` | Canonical model of a subject (ground truth) |
| `gold/<subject>/tasks.json` | T1–T4 items for that subject |
| `src/ofb/` | Reader, canonical model, converters, harness (ClojureScript `.cljk`, run on the pinned nbb engine) |
| `test/` | Conformance, round-trip and harness tests; `test/run_ofb.cljk` is the runner |
| `tools/regen_gold.cljk` | Regenerates the internal gold from `ontology/jev-decision-v2.mith` |

Run the suite from the repository root with the same pinned engine the
Modules workflow uses (`.github/workflows/ontology-format-bench.yml` runs it in CI):

```sh
node .test-engine/cli.js \
  --classpath research/ontology-format-bench/src:research/ontology-format-bench/test \
  research/ontology-format-bench/test/run_ofb.cljk
```

## Conditions (Phase 1)

The Mithril names were confirmed by the owner on 2026-11-30.

| id | Condition | Read back to canonical by | Expresses |
|---|---|---|---|
| `turtle` | Turtle 1.1 with the OWL 2 RDF mapping | `ofb.turtle` → reverse OWL mapping | everything |
| `owl-functional` | OWL 2 Functional-Style Syntax | `ofb.ofn` (text layer over the vendored `owl.functional` tree shape) | the ontology, not the SHACL / residual RDF |
| `jsonld` | JSON-LD 1.1 | vendored `json-ld-api` expand + to-rdf (no remote contexts) | everything |
| `datalog` | Datalog, Description Logic Programs reading of OWL 2 RL, Soufflé-like surface | `ofb.datalog` | the one-clause Horn fragment (see below), no SHACL |
| `m-v1` | Current data-profile `.mith`, e.g. `ontology/jev-decision-v2.mith` | the unchanged `mithril.compiler` → JSON-LD → RDF path | everything except non-mithril.fund ontology IRIs and `owl:ReflexiveProperty` |
| `m-v2c` | Canonical S-form (`docs/language/spec`, `mithril.spec/v1-draft`) | `ofb.mv2` with sugar refused | everything |
| `m-v2s` | M-v2c plus the input sugar of sform-canonical.md §3 and rdf-owl-shacl-sform.md §2.3 / §6.1 | `ofb.mv2` with sugar admitted | everything |

To add a condition, implement the converter interface in
`src/ofb/formats.cljk` (`:scope`, `:write`, `:read`), add it to the registry
and to `phase-1-ids` / `phase-2-ids`, and add `conditions/<id>.json`. The
round-trip and oracle tests then run it over every gold subject and task.

## Conditions (Phase 2, MITHRIL-2897)

Every reader and writer is native ClojureScript. No JVM (OWL API, ROBOT),
linkml-runtime, XML or YAML library is installed or vendored; the subsets
each format needs are implemented in `src/ofb/` and listed in each
namespace docstring.

| id | Condition | Read back to canonical by | Out of scope (per axiom, reported by `:scope`) |
|---|---|---|---|
| `nquads` | N-Quads 1.1 with the OWL 2 RDF mapping | vendored `nquads.core` → reverse OWL mapping | nothing (named graphs are refused) |
| `rdfxml` | RDF/XML with the OWL 2 RDF mapping | `ofb.rdfxml` (native XML + RDF/XML grammar subset) | nothing (`parseType="Literal"`, containers, reification refused) |
| `manchester` | OWL 2 Manchester Syntax | `ofb.manchester` (frames; kinds from the document's frames) | GCIs, axioms about an undeclared subject, property axioms on inverse expressions, all residual RDF (T4) |
| `clif` | Common Logic CLIF, direct first-order translation; RDF in CL for the residual | `ofb.clif` (recognises the translation's sentence shapes) | axioms whose FO sentence is shared with another axiom (see below) |
| `obo` | OBO 1.4 subset with the OBO → OWL mapping | `ofb.obo` | data properties, restrictions other than `R some B`, n-ary disjointness, most annotations, residual RDF (T4); list in `conditions/obo.json` |
| `linkml` | LinkML schema YAML subset | `ofb.linkml` (YAML subset + bench-owned mapping) | individuals, class restrictions, functional properties, undeclared references, residual RDF (T4); list in `conditions/linkml.json` |
| `edn` | EDN plain data, key convention only: control condition against M-v2s | `ofb.edn` (one-to-one onto S-form terms) | nothing |
| `markdown` | Markdown with a fixed heading / bullet / table convention | `ofb.markdown` (line-based, deterministic; values in Manchester expression syntax) | the Manchester limits, but the residual RDF is a triple table (T4 in scope) |

Out of scope on the gold (round-trip test, `declared-out-of-scope`):

| Subject | manchester | obo | linkml | others |
|---|---|---|---|---|
| `pizza-slice` | 13 residual quads | 13 quads + 10 axioms | 13 quads + 16 axioms | none |
| `jev-decision-v2` | 74 residual quads | 74 quads | 74 quads | none |

Task-level out-of-scope entries (counted as 対象外, never as wrong) are in
`gold/*/tasks.json`: T4 for manchester / obo / linkml; for linkml also
pizza T1/001, T1/002 (restrictions), all four pizza T3 items (ABox queries)
and jev T1/002 (an undeclared domain class). A test checks that a family
marked `out-of-scope` in `conditions/<id>.json` is out of scope in every task
of that family. Under each condition's scope the T3 answers stay the gold
answers (checked with the OWL 2 RL engine), except LinkML's ABox items,
which are out of scope.

**Mapping notes.**

- **EDN** is the control: the same information as M-v2s with no M-v2
  semantics. One map `{:ontology :prefixes :axioms :quads}`; an axiom is a
  vector headed by the OWL FS name as a keyword, strings are IRIs (expanded
  by `:prefixes`), maps are literals.
- **CLIF.** Declarations, named class assertions, property and annotation
  assertions are written as RDF-in-CL atoms (`(owl:Class ex:A)`,
  `(ex:p ex:i ex:j)`) and typed by the reverse OWL mapping, like the RDF
  conditions. Class and property axioms use the direct translation
  (`(forall (x) (if (ex:A x) (exists (y) (and (ex:p x y) (ex:B y)))))`).
  Literals are datatype function terms (`(xsd:integer '263')`). The
  translation identifies some distinct OWL axioms (`min 1 C` / `some C`;
  `p∘p ⊑ p` / Transitive; `p ⊑ p⁻` / Symmetric; `min ∧ max` / exactly;
  unions of singletons / one nominal). The reader picks the first of each
  pair; `scope` reports the other as out of scope by a write / read check
  per axiom. The gold has none of them.
- **Markdown** uses fixed headings (`## Class: ex:A`), one `- label: value`
  bullet per statement, and a `| subject | predicate | object |` table for
  the residual. The parser refuses any other line.
- **OBO.** `idspace` gives the prefixes; IDs without an idspace take the OBO
  default purl. The ontology IRI is written verbatim after `ontology:`.
- **LinkML.** Every element has an explicit `class_uri` / `slot_uri`.
  An object slot without a range uses the class `Any`
  (`class_uri: linkml:Any`), which declares nothing.

## Canonical model

Every task's ground truth is one format-independent value
(`src/ofb/model.cljk`):

```
{:iri      "<ontology IRI>"
 :axioms   [canonical OWL 2 axiom terms …]   ; rdf-owl-shacl-sform.md §4
 :residual [RDF quads …]}                    ; non-OWL RDF: SHACL shapes graphs, data
```

- The axioms are canonical S-form terms with OWL Functional-Style heads and
  wrapped entities, e.g. `(SubClassOf (Class (iri "…#Cat")) (Class (iri "…#Animal")))`.
  They are sorted and deduplicated by DAG-CBOR byte order (sform-canonical.md
  §2.3), with set-valued arguments sorted (§4.2).
- The RDF view is `T(axioms) ∪ residual`, where `T` is the W3C *OWL 2 Mapping
  to RDF Graphs* (`ofb.owl/->rdf`). `ofb.owl/from-rdf` is the partial reverse.
  It uses OWL 2 DL typing: a predicate is an object, data or annotation
  property only when declared, and an `rdf:type` triple becomes a
  ClassAssertion only for a declared class.
- Every reader yields the RDF view or an axiom list, and then normalizes by
  re-splitting the RDF view. Two outputs that denote the same dataset
  therefore give the same model, however they were spelled.
- Identity (RQ3) is the graph digest and dataset CID of the RDF view
  (`mithril.ipld-identity/dataset-identity`, a single RDFC-1.0 run).
  `ofb.model/same?` is RDF dataset isomorphism. `ofb.model/diff` gives the
  axiom-level and quad-level differences used for scoring.
- The OWL fragment the bench supports is listed in the docstring of
  `src/ofb/owl.cljk`. Anything outside it is refused by name
  (`:ofb.owl/unsupported`), never dropped.

### Gold set

| Subject | Kind | Source | Axioms | Residual quads | Tasks |
|---|---|---|---|---|---|
| `jev-decision-v2` | internal | `ontology/jev-decision-v2.mith`, read through M-v1 by `tools/regen_gold.cljk`. A test checks that the committed file still equals that reading. | 3 | 74 (one node shape, 12 property shapes) | T1 ×2, T2 ×1, T3 ×2, T4 ×1 |
| `pizza-slice` | public | A hand-written slice in the style of the Pizza tutorial ontology (entity IRIs in its namespace). Its ontology IRI is a bench IRI under mithril.fund, because M-v1 only admits mithril.fund ontology IRIs. | 57 | 13 (one node shape) | T1 ×2, T2 ×2, T3 ×4, T4 ×2 |

The ground truth is machine-checked in `test/ofb/harness_test.cljk`:

- T3 answers are recomputed with the vendored OWL 2 RL engine
  (`oak.semantic/entail`, the engine `mithril.reason` runs).
- Every T4 input must violate the shapes with exactly the listed number of
  results, and a reference repair of exactly `min-changes` quads must conform
  (`mithril.shacl`).

The internal subject has a very small TBox, so its T3 items are thin.
Phase 1 needs more internal material, for example a slice of
`workspace-ops-v1`.

## Harness I/O spec

The schemas in `schemas/` are normative for the files. `src/ofb/harness.cljk`
implements them.

**Task** (`schemas/task.schema.json`, `gold/<subject>/tasks.json`). The
`family` field is one of the following:

- T1 generate
- T2 diff-edit
- T3 entailment
- T4 SHACL repair
- T5–T7 (query, rules, reading) are Phase 2

`expected` is stated over canonical terms only:

- T1: `axioms`
- T2: `add` / `remove`
- T3: `entailed` + `reasoner`
- T4: `min-changes` + `violations`

`out_of_scope` maps a condition to the reason it cannot express the task.
Such tasks are counted as out of scope (対象外), never as wrong.

**Condition** (`schemas/condition.schema.json`, `conditions/*.json`). Each
condition file gives:

- the converter id
- what the format covers (`ontology`: full / dlp; `residual_rdf`)
- the reader
- per-family scope
- the prompt material: grammar summary, two examples, how prefixes are given

**Run record** (`schemas/run-record.schema.json`). There is one record per
model reply per loop round. It holds:

- `model` {id, version, provider}
- `temperature`
- `loop` {enabled, round, max_rounds}
- `prompt` {digest (sha256 of the prompt text), tokens_in}
- `output` {digest, tokens_out, text}
- `checker` {parsed, error {code, message}, feedback}
- `parsed_canonical` {graph_digest, dataset_cid, axioms, residual_quads}
- `scores`

An out-of-scope pair yields a single record with `out_of_scope: true` and no
model call.

**Flow** (`ofb.harness/run`, with the model client injected as `model-fn`):

1. `render-prompt` builds the prompt from the task, the condition's grammar
   summary, and the inputs rendered in that condition's format from the
   canonical model. The gold answer is never in the prompt.
2. `check` parses the reply with the condition's reader, which fails closed.
   - T3: the first line must be ENTAILED or NOT-ENTAILED.
   - T4: the parsed data is also validated with SHACL Core over data ∪ T(ontology).
3. `score` computes the scores. The expected model is first restricted to
   what the condition can express (the converter's `:scope`).
   - T1: axiom precision / recall / F1 and exact match.
   - T2: exact match, locality (share of untouched axioms kept), and identity
     match (graph digest).
   - T3: answer match.
   - T4: conforms, number of changed quads, and `changes ≤ min-changes`.
   - `error_class` counts the plan's classes: syntax, IRI mix-up (pairs after
     IRI masking), literal / type (pairs after literal masking), axiom excess
     or deficit, and inference.
4. In loop mode, the checker feedback (reader refusal, SHACL report) goes back
   to the agent until the reply is correct, there is no feedback left, or
   5 rounds have run.

`test/ofb/harness_test.cljk` drives this end to end with an oracle `model-fn`
for every task × every condition. It also checks that a first bad reply
produces feedback and a second round.

**Harness decisions** (reversible, recorded here):

- H1. Datalog scores T1/T2 against `(dlp-normalize expected)` restricted to
  the DLP fragment. OWL Functional and Datalog get no SHACL input, so T4 is
  out of scope for both.
- H2. M-v2c is scored leniently: a `(dataset …)` with non-RDFC labels or a
  non-canonical axiom order is canonicalized, not refused, because a model
  cannot be expected to compute RDFC-1.0 labels by hand. `:strict? true`
  refuses instead (`:ofb.mv2/non-canonical-dataset`,
  `:ofb.mv2/non-canonical-ontology`). The conformance tests use both modes.
- H3. A T4 data graph is rendered as a model whose ontology IRI is `<O>/data`,
  so M-v1 can print it. That header triple is ignored when changes are counted.
- H4. Every task names the IRIs it needs, so the bench does not measure IRI
  guessing. M-v2s receives the same namespace table as its declared prefixes.
- H5. The grammar summaries in `conditions/*.grammar.md` are drafts. They
  must be token-matched across conditions before Phase 1 (plan: same length,
  taken mechanically from the official specs).

## Converters and round trips

`test/ofb/roundtrip_test.cljk` runs canonical → format → canonical for every
registered converter and both gold subjects. It passes only when the RDF views
are isomorphic (RDFC-1.0) and the canonical axiom lists are equal. It also
checks:

- Each condition's declared out-of-scope set: OWL Functional drops the 13 / 74
  residual quads; Datalog also drops the 9 pizza axioms listed below.
- The rendering of the gold in every RDF-capable condition reads back to the
  same graph digest and dataset CID.
- Hand-written Turtle, OWL Functional and M-v2s spellings of one ontology give
  one canonical model.
- Reader refusals for every format.

`test/ofb/phase2_test.cljk` adds, for the Phase 2 formats: hand-written
spellings that must read to the cross-format reference model, refusals by
name, the declared scope limits the gold does not exercise (CLIF
identifications, Manchester GCIs, OBO / LinkML splits), and the
condition-table check.

**Datalog scope.** `ofb.datalog/dlp-normalize` first splits axioms whose
meaning is a conjunction of one-clause readings:

- EquivalentClasses
- intersections on the right
- unions on the left
- inverse and equivalent properties
- n-ary disjointness
- `A ⊑ ¬B` → DisjointClasses

What remains outside the one-clause fragment is reported and never written:

- cardinalities
- Functional / InverseFunctional / Reflexive properties
- existentials on the right
- AllValuesFrom on the left
- unions on the right
- data ranges
- nominals
- equality

For the pizza slice, nine axioms fall outside the fragment:

- FunctionalObjectProperty
- FunctionalDataProperty
- DataPropertyRange
- four SubClassOf with an existential, union or min-cardinality on the right
- `Margherita ⊑ ≥2 hasTopping`
- EquivalentClasses VegetarianPizza (its `∀ hasTopping.¬MeatTopping` part)

**M-v1 notes.** The compiler places the `:graph` nodes in the named graph
`<O>` and the header in the default graph. The bench reads the M-v1 meaning
as the union of the two, minus the three `mith:profile` triples every M-v1
ontology must carry. The writer prints idiomatic tagged forms and falls back
to `(rdf/description …)` for predicates with no keyword (for example
`rdfs:label` and `owl:minCardinality`).

## M-v2 conformance

The suite has two parts:

- `test/ofb/sform_test.cljk` covers sform-canonical.md §2–§4.
- `test/ofb/mv2_test.cljk` covers rdf-owl-shacl-sform.md §2–§6, including the
  required case where N-Quads line order and §2.3 term order differ.

Every refusal is asserted by name:

| Code | Raised for |
|---|---|
| `:mithril.sform/map-arity` | odd map literal |
| `:mithril.sform/duplicate-key` | equal keys after desugaring (including `:xsd/integer` vs its `(iri …)`) |
| `:mithril.sform/unknown-prefix` | keyword prefix neither declared nor built in |
| `:mithril.sform/prefix-redefined` | a built-in prefix in the declared table |
| `:mithril.sform/not-absolute-iri` | relative or empty IRI atom |
| `:mithril.sform/reserved-head` | `(iri …)` with anything but one string |
| `:mithril.rdf/ill-typed-literal` | lexical form outside xsd:integer / boolean / bounded integer types |
| `:mithril.shacl/unsupported-sparql`, `:mithril.shacl/unsupported-constraint` | SHACL-SPARQL, non-Core parameters |
| `:mithril.shacl/recursive-shape` | a cycle in the shape-reference graph (§5.3) |
| `:mithril.form/unsupported-numeric-literal`, `:mithril.form/integer-range`, `:mithril.form/unsupported-dispatch` | token layer (grammar.ebnf) |
| `:ofb.mv2/sugar-in-canonical` | any sugar in M-v2c (bench code; the spec has no name for it) |
| `:ofb.mv2/ill-formed-language-tag` | bench code; see Q9 |

## Findings

- **F1. `mithril.ipld-identity/compare-encoded` is length-first, not
  lexicographic.** It compares unsigned byte vectors with
  `clojure.core/compare`, and Clojure orders vectors by length before content.
  sform-canonical.md §2.3 says lexicographic. The two orders differ whenever
  a shorter encoding has a larger leading byte. For example, a list
  (`0x8_ …`) sorts before an IRI atom (`0xa1 …`) under §2.3 but after it when
  it is longer. The function drives the `(map …)` / `(set …)` sort and the
  duplicate-key check in `term->ipld`. That path computes no published
  identity today (sform-canonical.md §6), but it will once S-form identities
  exist. The bench reader implements §2.3 literally (`ofb.sform/compare-bytes`).
  Fixing `src/` is out of scope here, so this is reported for a separate change.
- **F2. The §4.3 example is not in §2.3 order.** The DAG-CBOR order puts
  the two Declarations first (2-element arrays, `0x82`, before the 3-element
  SubClassOf, `0x83`). It then puts `(Declaration (Class (iri "…/Cat")))`
  before `…/Animal`, because the shorter string has the smaller CBOR header.
  The example lists Animal first, so the `(Ontology …)` in
  rdf-owl-shacl-sform.md §4.3 is not canonical by §4.2 rule 1. The test
  asserts this and builds the canonical order.

- **F3. Manchester and Markdown cannot state an axiom about an entity
  without declaring it.** A frame declares its subject (as in the OWL API),
  so a T1 answer that only references `ex:A` is fine, but one whose subject
  is undeclared is out of scope.
- **F4. LinkML has no functional-property metaslot.** `multivalued: false`
  is per class and owlgen turns it into cardinality restrictions, so the
  bench treats Functional(Object|Data)Property as out of scope rather than
  inventing a mapping.
- **F5. OBO 1.4 has no data properties.** `property_value` with a literal
  maps to an annotation in the OBO → OWL mapping, not a data property
  assertion, so data axioms are out of scope.
- **F6. CLIF names.** CL has no prefix mechanism. The bench passes the
  namespace table out of band (as for M-v2s, Q2) and accepts enclosed names
  `"<IRI>"` for anything else.

## Spec questions (not guessed; the bench's provisional choice in brackets)

1. **Document container.** No form holds an `(Ontology …)` together with its
   shapes and data. [A document is a sequence of top-level terms: at most one
   `(Ontology …)`, then any `(shapes …)` / `(dataset …)`.]
2. **Prefix declarations.** sform-canonical.md §7 open point 2 is undecided.
   [The prefix table is passed out of band (`:prefixes`). Without it,
   `:ex/Cat` is refused with `unknown-prefix`.]
3. **Is `(shapes …)` canonical?** §1 lists it in the "canonical S-form"
   column, but §5.2 calls it sugar over the shapes graph. Relatedly, is
   `(minCount 1)` (the §5.5 example) canonical, or must M-v2c write
   `(minCount (lit "1" (iri xsd:integer)))`? [M-v2c admits `(shapes …)` and
   plain integers for count / length parameters. Strings and booleans need
   `(lit …)`.]
4. **AnnotationAssertion subject.** Entities are wrapped, but an annotation
   subject is an IRI or an anonymous individual, with no entity kind. [It is
   a bare `(iri …)` atom.]
5. **Anonymous individuals.** §4.2 rule 3 labels them "by running RDFC-1.0
   on the ontology's RDF mapping", but it does not say how labels map back to
   the axiom terms when two blank structures are automorphic. [Out of the
   bench fragment: `:ofb.owl/anonymous-individual`.]
6. **Does `(PropertyShape …)` emit `rdf:type sh:PropertyShape`?** SHACL does
   not require it, and the choice moves the shapes-graph digest. [Yes, as the
   M-v1 compiler does for `shacl/property-shape`. A shapes graph without the
   triple is not printed as `(shapes …)`.]
7. **Non-validating SHACL parameters** (`severity`, `message`, `name`,
   `description`, `deactivated`). The §5.1 grammar has only `constraint`.
   [They use the same `(name arg)` shape.]
8. **Order inside a shape.** §5 does not say. Identity is unaffected because
   the shapes graph is the identity. [Targets first, then constraints, each
   in §2.3 order.]
9. **Error name for an ill-formed language tag.** §3 item 5 has no code.
   [`:ofb.mv2/ill-formed-language-tag`.]
10. **Where does the §3 item 2 scalar sugar apply?** "Object position" is
    defined for quads only. Does it cover shape arguments, and OWL literal
    positions such as a DataPropertyAssertion value? [M-v2s: quads, `node`
    objects and shape arguments. Never inside `(Ontology …)`.]
11. **Placement of `(graph …)` / `(node …)`.** May they appear at top level,
    or only inside a `(dataset …)`? [Top level only. A bare `(node …)` is in
    the default graph, per §2.3.]
12. **Non-canonical terms in canonical syntax.** §2.2 defines when a
    `(dataset …)` is canonical but gives no refusal code. Must a reader
    refuse a non-canonical one? [Canonicalize when scoring, refuse in strict
    mode (H2).]
13. **n-ary EquivalentClasses / SameIndividual.** `T` maps them to pairwise
    triples, so the reverse mapping cannot recover the n-ary axiom. Should
    canonical form split them? [Only 2 operands are in the fragment.]
14. **The OWL 2 DL boundary in a mixed graph.** `:mithril.owl/not-owl2-dl`
    refuses the whole graph, but a graph that holds an ontology plus SHACL
    shapes is common. [Non-OWL triples stay a residual `(dataset …)`. The
    bench does not refuse.]
15. **Keyword local names.** Which characters may follow `:p/`? IRIs whose
    local part has `/`, `#` or `.` cannot be keywords. [The printer uses a
    keyword only for `[A-Za-z_][A-Za-z0-9_.-]*`. Otherwise it writes `(iri …)`.]
16. **The §4.3 example order** (F2). Is the example meant to be canonical?
    If so, §2.3 and the example disagree.
17. **`?x` scope.** sform-canonical.md §3 does not list `?x`. Only
    rdf-owl-shacl-sform.md §6.1 calls it sugar. Is it reader-wide sugar or
    only for SPARQL algebra positions? [Reader-wide in M-v2s, refused in
    M-v2c.]

## Not done in this phase

- **T5–T7.** No SPARQL algebra evaluation, rule fixpoints or reading tasks.
  The reader accepts the §6 algebra terms, but nothing executes them.
- **Reasoner coverage.** No HermiT / DL reasoner cross-check: T3 ground truth
  is OWL 2 RL (sound, and complete for the atomic assertions used).
- **Gold size.** No IRI-masked variants of the public subject, and 16 items
  in total, not the 30 per family Phase 1 needs.
- **Prompts.** No token matching of the grammar summaries and no worked
  examples in the prompt (H5).
- **Model clients.** No model API client, and no spending: `model-fn` is
  injected.
- **Phase 2 prompts.** The Phase 2 grammar summaries are drafts like the
  Phase 1 ones (H5).
- **Format subsets.** The Phase 2 readers cover the subsets in their
  docstrings. Phase 2 questions for the owner are F3–F6 below.
