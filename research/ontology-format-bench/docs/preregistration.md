# Phase 1 pre-registration (MITHRIL-2910)

Registered on 2026-11-30, before any Phase 1 data. The only model calls so far
are the four smoke-test calls listed in
[`runner/smoke-2026-11-30.json`](../runner/smoke-2026-11-30.json). Those calls
tested the plumbing and are not part of the analysis. Changes after this date
are listed in the "Deviations" section at the end, with a date and reason.

## 1. Question

Which ontology representation can an AI agent generate, edit, reason over and
repair best, in one shot and with checker feedback? Phase 1 compares seven
representations on four task families:

- Representations: Turtle, OWL Functional, JSON-LD, Datalog (DLP), M-v1,
  M-v2c and M-v2s.
- Task families: T1 generate, T2 diff-edit, T3 entailment, T4 SHACL repair.

## 2. Design

| Factor | Levels |
|---|---|
| Condition | `turtle`, `owl-functional`, `jsonld`, `datalog`, `m-v1`, `m-v2c`, `m-v2s` |
| Item | 120: 30 per family (T1–T4), 15 internal and 15 public per family (`gold/*/tasks.json`) |
| Model | `anthropic/claude-sonnet-5.5`, `x-ai/grok-4.7`, `deepseek/deepseek-v4.1-flash-1017` (OpenRouter) |
| Loop | off (one answer, round 0) / on (round 0 plus at most 5 repairs fed with checker output) |
| Replicate | 3 runs per cell |

The full matrix has 7 × 120 × 3 × 2 × 3 = 15,120 runs. Pairs that a task
declares out of scope (`out_of_scope`) are recorded but make no model call.
Examples are T4 in OWL Functional and Datalog, and items outside the DLP
fragment in Datalog.

**Fixed settings**

- Prompt: one template for every condition (`ofb.harness/render-prompt`), in
  this order: task, output contract, grammar card, worked example,
  requirements, inputs.
  - Only the card, the example answer and the inputs differ between
    conditions.
  - The cards are at most 400 tokens and within ±10 % of each other under
    three proxy tokenizers (`conditions/cards.tokens.json`).
- Temperature: 0 where the model accepts it (Grok, DeepSeek). Claude Sonnet
  5.5 takes no temperature on OpenRouter, so it runs at the provider default
  and the record stores `null`.
- Reasoning: the provider default. Reasoning tokens are recorded.
- `max_tokens`: 8192.
- Provider: pinned per model before the matrix (`runner/models.json`,
  `provider`). In the smoke test, DeepSeek was served by two different
  providers on consecutive calls (§9).
- Feedback: the checker's own diagnostic, word for word: the reader's
  refusal, or the SHACL validation report. Never the gold answer.
  - A loop run stops when its answer is correct, when there is no checker
    feedback left, or after 5 repairs.
  - Semantic errors that parse and validate produce no feedback. This
    follows the plan and the prior work (prior-work.md §3.4).

## 3. Outcomes

**Primary outcome.** `correct` (binary):

- one-shot runs (loop off): scored at round 0;
- loop runs: scored at the final round. A loop run that stops early carries
  its last answer forward to rounds 1, 3 and 5 (`ofb.harness/checkpoints`).

`correct` is unconditional: an answer that does not parse scores 0. The
per-family definitions are in README §Harness I/O:

- T1: the axiom set matches exactly.
- T2: the result is RDF-isomorphic to the target.
- T3: the label matches.
- T4: the data conforms, every input `rdf:type` triple is kept, and the
  change count is at most the budget.

**Secondary outcomes**

- `syntax_ok`, the reader accepts the answer (≈ CP in DatalogBench).
- `contract_ok`, the answer is exactly one fenced block, or for T3 a bare
  label line.
- `correct` conditional on `syntax_ok`.
- Scores at rounds 0, 1, 3 and 5 of the loop runs.
- Repairs to converge.
- T1 axiom F1; T2 locality and identity match; T4 change count.
- Error classes: syntax, IRI, literal, axiom, inference.
- Input, output and reasoning tokens and USD per run, over the whole loop.

## 4. Hypotheses and the five key contrasts

All tests are two-sided. The direction we expect is given in brackets. It is
recorded so it can be checked, but the tests do not depend on it.

| # | Contrast | Hypothesis |
|---|---|---|
| C1 | M-v2s vs Turtle, and M-v2s vs OWL Functional | Primary `correct` differs between M-v2s and each of the two W3C syntaxes. [M-v2s ≥ Turtle and ≥ OWL Functional on T1/T2. No difference on T3, where reasoning dominates (prior-work.md §3.1).] |
| C2 | M-v2c vs M-v2s | The input sugar changes `correct` and `syntax_ok`. [M-v2s > M-v2c on `syntax_ok`. The full-IRI canonical form is about twice as long as M-v2s for the same gold: pizza-slice 10,015 vs 4,743 characters, owl-primer-family 11,411 vs 6,261, twin-v1 6,152 vs 3,094.] |
| C3 | M-v1 vs M-v2s | The second-generation form changes `correct`. [M-v2s ≥ M-v1.] |
| C4 | M-v2s vs EDN | Registered now, tested in Phase 2, when EDN joins the matrix (MITHRIL-2897 added the converter). Same model and outcome. |
| C5 | Loop vs no loop | Final-round `correct` with the loop is higher than round-0 `correct` without it. [Yes, mostly through syntax: prior-work.md §3.4 says feedback removes syntax errors, not semantic ones.] Also reported: round 0 vs round 5 within the loop arm. |

Each contrast uses only the items that are in scope for both conditions.
For example, C1 against OWL Functional uses T1–T3, because T4 is out of scope
there. All other condition pairs are exploratory.

## 5. Analysis

**Model.** A mixed-effects logistic regression of the primary outcome, over
runs:

```
correct ~ condition * loop + condition * model + family
          + (1 | item) + (1 | item:model)
```

- Fitted with `lme4::glmer` (binomial, logit link, bobyqa optimizer).
- The 3 replicates are repeated observations within `item:model`.
- If the fit does not converge or is singular, the fallbacks are, in order:
  1. drop `(1 | item:model)`;
  2. drop the `condition × model` term and report models separately;
  3. fit the same model in `brms` with weakly informative priors
     (normal(0, 1.5) on fixed effects, half-normal(0, 1) on random-effect
     SDs).
- Contrasts C1–C3 and C5 are estimated as marginal odds ratios with
  `emmeans`, averaged over models and families, with 95 % CIs.
  - Holm correction runs across the four Phase 1 key contrasts. C1 counts
    as two tests, so there are five p-values.
  - Per-model and per-family estimates are reported as secondary results,
    without correction.

**Robustness.** The prior work reports these, so we report them too:

- task-level bootstrap CIs on accuracy differences (10,000 resamples of
  items);
- paired sign-flip tests between conditions on per-item mean accuracy
  (DatalogBench);
- Kruskal–Wallis with Dunn–Bonferroni across all seven conditions
  (prior-work.md §6.4).

**Ablations** (reported separately, not part of the key contrasts):

- Naming: IRI-masked and IRI+label-masked variants of the 60 public items
  (`gold/*-iri-masked`, `gold/*-iri-label-masked`).
  - Conditions: Turtle, M-v2c and M-v2s; loop off; 3 runs.
  - Each variant is compared with the original item.
- Public vs internal subject (contamination): `kind` is added as a fixed
  effect.

**Exclusions.** API failures after 3 retries are recorded as `api_error` and
excluded. If more than 2 % of the runs in any cell are excluded, the cell is
re-run before analysis. No other exclusions. Out-of-scope pairs are counted
apart, never as wrong.

## 6. Sample size

The unit of the key contrasts is the item × model pair, measured three times.

- A contrast over all four families has 120 items × 3 models = 360 paired
  observations, each the mean of 3 runs.
- For a McNemar-type paired comparison of two conditions, assume
  discordant pairs in 30 % of cases and a 10-point accuracy difference. Then
  80 % power at α = 0.0125 (Holm, four contrasts) needs
  n ≈ (2.50·√0.30 + 0.84·√0.29)² / 0.10² ≈ 332 pairs. The 360 pairs meet
  this.
- C1 against OWL Functional has 90 items, so 270 pairs. Its minimum
  detectable difference is about 11 points.
- Per-family analyses have 30 items × 3 models = 90 pairs. They detect
  differences of about 20 points, so they are secondary.

The 3 replicates are not extra independent items. They reduce run-to-run
noise, which matters for Sonnet because its temperature cannot be set. The
mixed model accounts for them.

## 7. Cost estimate

From the smoke test (`runner/smoke-2026-11-30.json`):

- Native prompt tokens per character: Sonnet 0.53, Grok 0.46, DeepSeek 0.33.
- Hidden reasoning tokens per call: Sonnet 0, Grok 585, DeepSeek 735.
- Prices: OpenRouter list prices of 2026-11-30 (`runner/models.json`).
- Each reply is taken to be as long as the gold answer in that format.
- A loop run is assumed to make 1.6 calls on average. This is an assumption,
  not a measurement (see the note in the smoke file). The worst case of
  6 calls per loop run is also given.

`tools/run_bench.cljk phase1 --dry-run --calibration runner/smoke-2026-11-30.json`
gives:

| | Sonnet 5.5 | Grok 4.7 | DeepSeek V4.1 Flash | Total |
|---|---|---|---|---|
| Expected (1.6 calls per loop run, gold-length replies) | $98.85 | $87.26 | $13.46 | **$199.58** |
| Worst case (6 calls per loop run, every reply 8,192 tokens) | $1,998.63 | $1,457.92 | $254.19 | $3,710.73 |

The matrix has 15,120 jobs. 1,350 of them are out of scope and make no call.
The expected number of calls is 17,901, with about 53 M input tokens and
22 M output tokens; the worst case is 48,195 calls.

Most of the expected cost is T2 prompts and replies. T2 resends and returns
the whole ontology, and Sonnet's tokenizer counts 0.53 tokens per character.

The worst case is not reachable in practice, because no reply in the smoke
test came near 8,192 tokens. It is still why the cap matters. Run the
matrix with `--cap 1000`. Order it model by model, cheapest first, so that a
cap stop leaves complete models rather than a thin slice of all three.

The owner's cap is $1,000. The runner stops before a call would exceed the
configured cap. The cap is checked before every call against that call's
worst case.

## 8. What is fixed before the matrix runs

1. Pin the OpenRouter provider per model (`provider` in `runner/models.json`).
2. Count the seven grammar cards with the native Claude and Grok tokenizers:
   7 calls per model with `max_tokens` 1, about $0.01.
   - The smoke test found a native/proxy ratio of 1.82 for Sonnet (o200k)
     and 1.53 for Grok (Grok-1). The ±10 % matching is therefore shown
     under the proxies only.
   - DeepSeek's proxy is within 2 % of its native count.
3. Record the analysis code commit in this file.

## 9. Smoke-test observations

- 4 calls, $0.0528.
- Sonnet and Grok answered pizza-slice T2/003 in M-v2s correctly.
- DeepSeek produced unbalanced parentheses in M-v2s
  (`ofb.mv2/unbalanced`).
- DeepSeek's Turtle T4 loop run was correct at round 0, so the loop made
  one call.
- DeepSeek was served by "Sail Research" on one call and "PrimeIntellect" on
  the next. Pinning is needed (§8).
- The model ids that OpenRouter returned carry no dated snapshot. The
  record stores the requested id, the returned id and the provider.

## Deviations

All recorded on 2026-11-30, before the first matrix call (MITHRIL-2898).
After the commit that records them, no prompt, gold item or analysis rule
changed.

**D1. Grammar cards trimmed after the native count (§8 step 2).**
`tools/count_native.cljk` counted the cards on each model's pinned provider,
using `prompt_tokens(card) − prompt_tokens("x") + 1`. The results are in
`conditions/cards.native-tokens.json`.

- Native Sonnet 5.5 had two cards outside ±10 %: OWL Functional at +12.9 %
  and JSON-LD at −10.04 %.
- Grok (8.5 %) and DeepSeek (5.6 %) were inside the band.

Two cards were trimmed:

- OWL Functional dropped `ObjectPropertyRange(ex:p ex:B)` and
  `DataPropertyRange(ex:d xsd:integer)`. Claude's tokenizer splits the
  camel-case OWL names finely.
- M-v2s replaced the `(ObjectMinCardinality 2 (ObjectProperty :ex/p))`
  example with the bare name.

Recount after the change (max deviation from the seven-card mean):

| Count | Max deviation | Cards ≤ 400 tokens |
|---|---|---|
| native Sonnet | 8.6 % | n/a, see below |
| native Grok | 7.3 % | yes |
| native DeepSeek | 7.1 % | yes |
| o200k proxy | 6.5 % | yes |
| Grok-1 proxy | 7.0 % | yes |
| DeepSeek-V3 proxy | 7.1 % | yes |

The 400-token limit stays defined under the proxies. Native Sonnet counts
these cards at about 1.65 times o200k (553–648 tokens).

**D2. Providers pinned (§8 step 1).** Each model runs on its first-party
OpenRouter provider with no fallback (`runner/models.json`, `provider`):

| Model | Provider | Notes |
|---|---|---|
| Sonnet 5.5 | `anthropic` | |
| Grok 4.7 | `xai` | standard tier, not priority or ZDR |
| DeepSeek V4.1 Flash | `deepseek` | unquantized; the fp4/fp8 resellers are avoided |

The DeepSeek provider's list price ($0.15 / $0.60 per M) is below the table
price. Costs are the provider-reported ones.

**D3. Execution order and parallelism.** §7 suggested running model by model,
cheapest first. Instead, `tools/run_matrix.cljk` runs 6 shard processes with
8 concurrent jobs each.

- Jobs are dealt in a seeded random order, so any completed prefix is a
  balanced sample of the matrix.
- Reason: about 18,000 calls in sequence would take days, and the expected
  spend ($200) is far below the $1,000 cap.
- Two rules still apply across all shards: the global cap is checked before
  every call, and the run pauses at $500 if less than half the matrix is
  done.

**D4. Retries.** §5 exclusions said "after 3 retries". The runner makes up to
6 retries with exponential backoff from 3 s. Reason: dozens of parallel
streams make transient 429 errors likely. The exclusion rule is otherwise
unchanged.

**D5. Analysis code.** `analysis/phase1.R` implements §5 exactly. It is
written while the matrix runs, without looking at outcome data. Its commit
is named in the results report.
