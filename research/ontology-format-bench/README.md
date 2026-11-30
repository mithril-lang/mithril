# Ontology-format bench

Which ontology representation can an AI agent generate, edit, reason over and
repair best, one-shot and in a checker-feedback loop? This directory holds the
measurement apparatus for that study (Linear MITHRIL-2894). This README covers
Phase 0-B (MITHRIL-2896): the scoring-harness skeleton, the canonical model,
the M-v2 conformance tests with a minimal scoring-only reader, and round-trip
converters for the seven Phase 1 conditions. Phase 0-C (MITHRIL-2897) adds
converters and round trips for the eight Phase 2 conditions. Phase 1
preparation (MITHRIL-2910) adds the 120-item gold set with a DL
cross-check, masked variants, token-matched grammar cards, the prompt template,
the loop runner with model adapters and a spend cap, and the pre-registration
([`docs/preregistration.md`](docs/preregistration.md)); see
[Phase 1 preparation](#phase-1-preparation-mithril-2910). `docs/prior-work.md`
is the literature review (MITHRIL-2895).

Nothing here changes the language implementation. `src/` and `vendor/` are
untouched. The M-v2 reader under `src/ofb/` exists only to score model output,
and it is not a candidate implementation of the spec.

## Layout

| Path | Contents |
|---|---|
| `schemas/` | JSON Schemas: `task`, `condition`, `run-record` (the harness I/O spec) |
| `conditions/` | One `<id>.json` per condition (Phase 1 and 2) and a grammar card `<id>.grammar.md` (token-matched for Phase 1, `cards.tokens.json`; drafts for Phase 2) |
| `gold/<subject>/model.edn` | Canonical model of a subject (ground truth) |
| `gold/<subject>/tasks.json` | T1–T4 items for that subject (Phase 1 items generated from `items.edn`) |
| `gold/subjects.json`, `gold/hermit-t3.json` | Subject registry (kind, prefixes, masked variants); HermiT results for every T3 item |
| `runner/` | Model table (`models.json`) and the smoke-test calibration |
| `src/ofb/` | Reader, canonical model, converters, harness (ClojureScript `.cljk`, run on the pinned nbb engine) |
| `test/` | Conformance, round-trip and harness tests; `test/run_ofb.cljk` is the runner |
| `tools/regen_gold.cljk` | Regenerates the internal gold models from their `ontology/*.mith` sources |
| `tools/gen_tasks.cljk`, `tools/mask_subjects.py` | Generate the Phase 1 items and the masked variants |
| `tools/hermit/`, `tools/hermit_cases.cljk` | DL cross-check of the T3 gold (JDK + Maven, not in CI) |
| `tools/count_tokens.py` | Grammar-card token counts under three proxy tokenizers (uv) |
| `tools/run_bench.cljk` | Runner CLI: `smoke` / `phase1` plans, `--dry-run` cost estimate, spend cap |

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
| `jev-decision-v2` | internal | `ontology/jev-decision-v2.mith`, read through M-v1 by `tools/regen_gold.cljk`. A test checks that the committed file still equals that reading. | 3 | 74 (one node shape, 12 property shapes) | T1 ×2, T2 ×3, T3 ×3, T4 ×5 |
| `twin-v1` | internal | `ontology/twin-v1.mith`, read the same way | 19 | 116 (5 node shapes) | T1 ×7, T2 ×6, T3 ×6, T4 ×6 |
| `state-graph-v1` | internal | `ontology/state-graph-v1.mith`, read the same way | 21 | 90 (9 node shapes) | T1 ×6, T2 ×6, T3 ×6, T4 ×4 |
| `pizza-slice` | public | A hand-written slice in the style of the Pizza tutorial ontology (entity IRIs in its namespace). Its ontology IRI is a bench IRI under mithril.fund, because M-v1 only admits mithril.fund ontology IRIs. | 57 | 13 (one node shape) | T1 ×7, T2 ×8, T3 ×8, T4 ×7 |
| `owl-primer-family` | public | A slice of the family ontology of the W3C OWL 2 Primer (its namespace, bench ontology IRI, bench-written labels on every class and property) | 75 | 19 (two node shapes) | T1 ×8, T2 ×7, T3 ×7, T4 ×8 |
| `*-iri-masked`, `*-iri-label-masked` | public | Masked variants of the two public subjects (`tools/mask_subjects.py`) | | | 30 each, renamings of the originals |

The ground truth is machine-checked in `test/ofb/harness_test.cljk`:

- T3 answers are recomputed with the vendored OWL 2 RL engine
  (`oak.semantic/entail`, the engine `mithril.reason` runs).
- Every T4 input must violate the shapes with exactly the listed number of
  results, and a reference repair of exactly `min-changes` quads must conform
  (`mithril.shacl`).

Phase 1 adds the checks listed under [Phase 1 preparation](#phase-1-preparation-mithril-2910):
HermiT agreement for every T3 item, and masked variants that keep every
answer.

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
   - T4: conforms, number of changed quads, every input `rdf:type` triple
     kept (`types_kept`), and `changes ≤ min-changes`. Deleting a focus
     node's type silences every shape on it in one change, so it is not
     counted as a repair.
   - Every family: `contract_ok`, the reply is exactly one fenced block (T3:
     a bare label line), scored apart from `syntax_ok`. The reader parses the
     first fenced block, or the whole reply when there is none.
   - `error_class` counts the plan's classes: syntax, IRI mix-up (pairs after
     IRI masking), literal / type (pairs after literal masking), axiom excess
     or deficit, and inference.
4. Round 0 is the first answer. In loop mode, the checker feedback (reader
   refusal, SHACL report) goes back to the agent until the reply is correct,
   there is no feedback left, or 5 repairs (rounds 1–5) have run.
   `ofb.harness/checkpoints` reports the scores at rounds 0, 1, 3 and 5. The
   loop is a step function (`start` / `step`), so the synchronous `run` and
   the asynchronous `ofb.runner` share it.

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
- H5. The Phase 1 grammar cards share one section structure (Document,
  Names, Axioms, Class expressions, Literals, Shapes and data, Comments). They
  are at most 400 tokens and within ±10 % of each other under three proxy
  tokenizers (`conditions/cards.tokens.json`, checked by the suite against
  each card's SHA-256). They were written by hand, checked against the bench
  readers, and not taken mechanically from the specs. The Phase 2 cards are
  still drafts.

## Phase 1 preparation (MITHRIL-2910)

### Gold: 120 items

- **Items.** 30 per family T1–T4, 15 internal (jev-decision-v2, twin-v1,
  state-graph-v1) and 15 public (pizza-slice, owl-primer-family).
- **Specs.** Each item is a short spec in `gold/<subject>/items.edn`, written
  with the subject's prefixes. `tools/gen_tasks.cljk` turns the specs into
  `tasks.json`.
  - The instruction is rendered mechanically from the canonical axioms
    (`ofb.items/nl-axiom`). The same construct is therefore always worded
    the same way, and every IRI is named.
  - The 16 hand-written Phase 0 items are kept as they were.
- **Generator checks.** The generator refuses an item when:
  - its T1/T2 axioms do not survive the RDF round trip;
  - a T2 removal is not in the base;
  - its T3 ontology is inconsistent;
  - a T4 input already conforms;
  - a T4 reference repair does not conform, or deletes an `rdf:type` triple.
- **T3 assertions.** A T3 item may add assertions to its subject's ontology
  (`input.assertions`). They are rendered as part of the ontology, so internal
  TBoxes with no individuals can carry instance questions.
- **T4 budget.** `min-changes` is the size of the reference repair
  (`reference-repair`, never shown to a model), so it is a change budget.
  Minimality is not proven. Phase 0's pizza-slice T4/002 budget of 3 is above
  the 2-change repair that exists, so it is a loose budget.

### DL cross-check of the T3 gold

`tools/hermit/run.sh` runs these steps:

1. Write each T3 item's ontology and query in OWL Functional, using the
   bench's own writer.
2. Check them with HermiT 1.4.5.519 (OWL API 5; JDK 24 and Maven
   locally).
3. Record the results in `gold/hermit-t3.json`, with a digest of the input.
4. Regenerate the gold.

The suite checks that the record matches the current items by digest, that
gold equals the HermiT answer, and that every RL-labelled item equals the RL
engine's answer.

| Item | OWL 2 RL | HermiT | Resolution |
|---|---|---|---|
| 28 of 30 | agree | agree | kept |
| `pizza-slice/T3/005` exampleMargherita ⊑ VegetarianPizza | not entailed | entailed (∀ hasTopping over toppings disjoint from meat) | gold fixed to ENTAILED (DL); Datalog out of scope |
| `owl-primer-family/T3/006` Jack ∈ ChildlessPerson | not entailed | entailed (Person ⊓ ¬Parent matches the definition) | gold fixed to ENTAILED (DL); Datalog out of scope |

No item was dropped. Both disagreements are incompleteness of the RL rules,
and HermiT gives the answer under the OWL 2 Direct Semantics that T3 asks
about. RL is sound, so a "RL yes, DL no" case would be a bug. None occurred.
Balance: 18 entailed, 12 not entailed.

### Masked variants

`tools/mask_subjects.py` writes two variants of each public subject:

- **`<s>-iri-masked`.** Every IRI in the subject's namespace becomes
  `x:E001`… in `http://example.org/opaque#`. The ontology IRI and blank-node
  labels become opaque too, and the wording in instructions and T4 violation
  labels is rewritten. `rdfs:label` values are kept, so names survive only in
  labels.
- **`<s>-iri-label-masked`.** As above, and every label value becomes the
  entity's opaque name.

The suite checks four things for each variant:

- same items;
- same T3 answers and T4 budgets;
- same out-of-scope sets;
- no original local name in anything a prompt can show (literals aside in
  the IRI-only variant).

The pizza slice labels only two entities, so its IRI-only variant is close
to fully opaque. The family slice labels everything.

### Prompt template, grammar cards, worked example

`ofb.harness/render-prompt` builds every prompt, for every condition and
family, from these sections in this order:

1. `# Task`
2. `# Output`: the output contract, word for word
3. `# Format`: the grammar card
4. `# Example`: requirements and answer
5. `# Requirements`
6. the inputs

A test checks that the section headings are identical across the seven
conditions.

The worked example is the same requirement for every condition: a small zoo
ontology inside the DLP fragment with no residual RDF. The condition's own
writer answers it, and a test reads every answer back.

Card token counts:

| Card | Claude proxy (o200k) | Grok proxy (Grok-1) | DeepSeek proxy (V3) |
|---|---|---|---|
| turtle | 376 | 384 | 394 |
| owl-functional | 362 | 385 | 374 |
| jsonld | 378 | 381 | 390 |
| datalog | 357 | 399 | 362 |
| m-v1 | 373 | 389 | 394 |
| m-v2c | 356 | 349 | 374 |
| m-v2s | 376 | 376 | 397 |
| max deviation from mean | 3.3 % | 8.3 % | 5.6 % |

The smoke test compared these proxies with each model's native count on the
same prompt. DeepSeek V3's proxy is within 2 %. Sonnet 5.5 counts 1.82× the
o200k count, and Grok 4.7 counts 1.53× the Grok-1 count. The matching is
therefore shown under proxies only. A native count of the cards is step 2 of
preregistration.md §8.

One card finding: the bench OWL Functional reader does not predefine `xsd:`
or `rdfs:`, so the card tells models to declare every prefix.

### Loop runner and model adapters

`ofb.runner` and `tools/run_bench.cljk` provide the runner.

- **Plans.** `smoke` makes 4–9 calls. `phase1` is 15,120 jobs. It refuses to
  run live without `--live-phase1`, and `--dry-run` prints the estimate.
- **Adapters.**
  - OpenRouter: the key is read from `OPENROUTER_API_KEY` /
    `OPENROUTER_APIKEY` at call time. It is never stored, logged or written,
    and errors are redacted.
  - Mock, for the tests.
  - Retries on 429/5xx. A call that fails for good is recorded as
    `api_error` and excluded.
- **Records.**
  - requested and returned model id, version and provider;
  - temperature, or `null` where the model takes none (Sonnet 5.5);
  - prompt digest and per-round digest;
  - native tokens, including reasoning and cached tokens;
  - USD, from the provider-reported cost or the price table;
  - checkpoints.
- **Spend cap.** Each call's worst case is reserved before the call:
  prompt characters / 2 for input tokens, and `max_tokens` at the output
  price. The call is skipped when it would cross the cap.
- **Tests.** `test/ofb/runner_test.cljk` covers checkpoints, the 5-repair
  limit, the cap, retries, out-of-scope jobs, no call without a credential,
  the matrix size, template identity, the worked examples, the output
  contract and the card token record.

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
- **Phase 1 matrix.** Not run. MITHRIL-2910 made the four smoke-test calls
  only (docs/preregistration.md §9).
- **Phase 2 items.** The Phase 1 items give out-of-scope reasons for the
  Phase 1 conditions and for the T4-less Phase 2 formats only. The oracle
  drives the Phase 2 formats over the hand-written Phase 0 items.
- **Phase 2 prompts.** The Phase 2 grammar summaries are drafts like the
  Phase 1 ones (H5).
- **Format subsets.** The Phase 2 readers cover the subsets in their
  docstrings. Phase 2 questions for the owner are F3–F6 below.
