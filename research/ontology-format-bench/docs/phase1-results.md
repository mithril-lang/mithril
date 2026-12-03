# Phase 1 results (MITHRIL-2898): interim, 50.2 % of the matrix

**Status: interim.** The run was paused at 21:28 JST on 2026-11-30. At that
point 7,583 of the 15,120 pre-registered jobs were complete (50.2 %), and
$74.14 had been spent.

The pause was not caused by the runner's spend cap. The OpenRouter account
behind the key was almost out of credit, and calls began to return HTTP 402
(recorded reason `in_flight_budget_exhausted`; the remaining balance is not
in the committed data). The run resumes from disk once credit is added.

This report applies the pre-registered analysis (`analysis/phase1.R`,
preregistration.md §5) to the completed half. Jobs ran in a seeded random
order (deviation D3), so the completed half is a balanced random sample of
the matrix:

- every condition × model × loop cell is represented;
- every key contrast uses all items in scope for both conditions (120 for
  C2 and C3, 119 for C1a, 90 for C1b by design).

Treat the numbers as provisional until the matrix completes. Rerunning the
same scripts then gives the final report.

This interim report is merged as it stands (2026-12-03). The remaining 7,537
jobs have not been run, so no number here describes the full matrix. Resuming
needs an OpenRouter credit top-up, which is a spend decision outside this
change. `status.json` counts 7,589 `job_complete` records; 6 of them (5 HTTP 402,
1 disk-full) are not complete jobs. It reports `"paused": false` because the
runner's `raw/PAUSED` marker is local and not committed; the run is stopped.

## 1. What was run

- **Design.** As pre-registered:
  - 7 conditions × 120 items (T1–T4, 30 each) × 3 models × loop off/on ×
    3 replicates;
  - frozen prompts and gold at commit 3c39d99, before the first matrix
    call (19:54 JST). The analysis code was committed later, without
    outcome data in the analysis (D5): `analysis/phase1.R` in f3284a0
    (20:01 JST), and the `extract_runs.py` exclusion of HTTP 402 and local
    failures in fe9ba57 (21:28 JST);
  - deviations D1–D5 in preregistration.md, recorded before the first
    matrix call.
- **Providers.** Pinned with no fallback: `anthropic` for Sonnet 5.5,
  `xai` for Grok 4.7 and `deepseek` for DeepSeek V4.1 Flash. Every record
  confirms its provider.
- **Jobs completed.** 7,583 unique jobs:
  - 697 out of scope (no call);
  - 6,886 analysed;
  - 0 API errors among analysed jobs.
- **Excluded jobs.** Attempts hit by local disk-full errors or by HTTP 402
  were not counted as complete. The one disk-full job has already rerun and
  is in the analysis; the five HTTP 402 jobs will rerun when the matrix
  resumes.
- **Spend.** $74.14 for 7,085 calls: Sonnet $36.35, Grok $34.17, DeepSeek
  $3.63 (call log, `status.json`). Attributed to completed jobs
  (`tables.md`) it is $73.77; the rest was spent on jobs that did not
  complete. At this rate the full matrix would cost about
  $148, against a pre-registered expectation of $200.

## 2. Key contrasts (pre-registered)

- **Model.** `correct ~ condition*loop + condition*model + family + (1|item)
  + (1|item:model)`, fitted with glmer.
- **Effect.** Each odds ratio (OR) is the emmeans marginal odds ratio,
  averaged over model, loop and family, with a 95 % Wald CI.
- **Correction.** Holm across the five Phase 1 tests.
- **Robustness.** Item-level bootstrap (10,000 resamples) of the raw
  accuracy difference, plus a paired sign-flip test.
- **Item set.** Each contrast uses the items in scope for both conditions.

| # | Contrast | Accuracy | OR [95 % CI] | p (Holm) | Raw diff [bootstrap CI] | Sign-flip p |
|---|---|---|---|---|---|---|
| C1a | M-v2s vs Turtle | 89.3 % vs 90.6 % | 0.66 [0.38, 1.15] | 0.14 (0.58) | −1.1 pt [−3.9, +2.0] | 0.48 |
| C1b | M-v2s vs OWL Functional (T1–T3, 90 items) | 92.5 % vs 91.4 % | 0.91 [0.54, 1.54] | 0.73 (1.00) | +1.5 pt [−2.4, +5.7] | 0.47 |
| C2 | M-v2s vs M-v2c | 88.9 % vs 88.8 % | 0.82 [0.46, 1.44] | 0.49 (1.00) | −0.4 pt [−2.8, +2.0] | 0.77 |
| C3 | M-v2s vs M-v1 | 88.9 % vs 85.8 % | 1.08 [0.65, 1.79] | 0.76 (1.00) | +1.8 pt [−1.6, +5.1] | 0.30 |
| C5 | Loop on vs off (final vs round 0) | 91.6 % vs 87.8 % | **1.83 [1.39, 2.43]** | 2.3e−5 (**1.2e−4**) | within the loop arm, round 5 − round 0: **+2.6 pt [+1.7, +3.6]** | — |

C4 (M-v2s vs EDN) waits for Phase 2.

**Reading**

- **C1–C3.** No difference between the representations reaches
  significance, and every CI includes "no effect".
  - The CIs exclude large effects. Against Turtle, the M-v2s difference is
    within −4 to +2 points.
  - The pre-registered direction (M-v2s ≥ Turtle and ≥ OWL Functional) is
    neither supported nor refuted at this sample size.
- **C3 detail.** M-v1's raw deficit (−3.0 points) is mostly a loop-off
  effect. M-v1 has the lowest one-shot syntax pass (88.2 %), and the loop
  recovers it to 92.0 %. The marginal OR averages over the loop arms, which
  is why it is close to 1.
- **C5.** The checker loop helps, and the effect survives correction.
  - The OR of 1.83 compares the loop-on arm with the loop-off arm.
  - Within the loop arm, nearly all of the gain comes at the first repair
    (89.1 % → 91.5 %). Rounds 3 and 5 add 0.1 points.
- **Fit notes.** The C1b full model was singular, so the registered fallback
  `(1|item)` was used. All other fits used the full specification. The
  emmeans note about interactions is expected, because the registered
  marginal averages over them.

**All seven conditions (pre-registered robustness).** Kruskal–Wallis over
per-item accuracy gives χ² = 31.8, df = 6, p = 1.8e−5. Dunn–Bonferroni
pairs with p < 0.05:

- JSON-LD > M-v1 (p = 0.001)
- JSON-LD > M-v2c (p = 0.001)
- JSON-LD > M-v2s (p = 0.003)
- Turtle > M-v1 (p = 0.044)
- Turtle > M-v2c (p = 0.044)

These pairs are not key contrasts. Note that they pool loop arms and ignore
models.

## 3. Exploratory findings (not pre-registered; label all as exploratory)

Full tables are in `results/phase1/tables.md`.

**E1. Near ceiling on T2 and T3.**
- T2 diff-edit is 89–100 % correct and T3 entailment 97.6–100 %, in every
  condition. Format differences in Phase 1 therefore come from T1 and T4.
- T1 generate:
  - M-v1 78.8 %, Datalog 73.2 % and OWL Functional 75.6 % are lowest;
  - JSON-LD (97.5 %) and Turtle (92.1 %) are highest.
- T4 SHACL repair: 69.5–79.3 %, with M-v2c and M-v2s highest.
- The pooled key contrasts average these opposing family patterns. A
  family-level reading needs the full matrix: a T1-only contrast has 90
  item × model pairs (preregistration.md §6).

**E2. T1 failures over-generate.** Wrong T1 answers that parse mostly add
axioms that were not asked for.
- Mean precision is 0.53–0.72, mean recall 0.68–1.00.
- OWL Functional's wrong answers have recall 1.00 and precision 0.72. They
  keep every required axiom and add extras.
- The added axioms are typically declarations or restatements, and the
  exact-match scoring counts them as wrong. This is the axiom-excess class
  of the plan's taxonomy.

**E3. The loop only acts on syntax and SHACL feedback.**
- Of 296 loop runs that ended wrong, 294 stopped because the last answer
  parsed and validated, leaving no checker feedback. Only 2 used all
  5 repairs.
- Mean repairs per loop run are 0.00–0.16.
- This matches prior-work.md §3.4: feedback removes syntax errors, not
  semantic ones.

**E4. Why T4 repairs fail.** In 357 failed T4 repairs:
- 237 conformed but changed more quads than the budget allows. A typical
  case adds a fresh blank-node base instead of reusing the existing node the
  instruction names.
- 92 deleted an input `rdf:type` triple, the shortcut the scoring rule
  excludes.
- 28 did not parse.

**E5. M-v1 and M-v2 syntax.**
- M-v1 refusals are mostly `mithril/invalid-identifier` and compile errors.
- M-v2c and M-v2s refusals are mostly unbalanced parentheses
  (`ofb.mv2/unbalanced`).
- DeepSeek accounts for most of the M-v2s round-0 deficit: 76.3 % one-shot,
  against 93.9 % for Sonnet. The loop lifts DeepSeek to 93.5 %.

**E6. Internal vs public.**
- The Mithril formats score lower on public subjects: M-v1 79.8 % vs 91.8 %,
  M-v2s 84.6 % vs 93.1 %.
- Turtle (93.2 % vs 88.1 %), JSON-LD (95.4 % vs 89.2 %) and M-v2c
  (92.0 % vs 85.5 %) show smaller gaps of 5–6.5 points. M-v1 (12.0) and
  M-v2s (8.5) have the largest. OWL Functional and Datalog score higher on
  public subjects.
- Public items contain the richer DL constructs (pizza, OWL Primer), so this
  gap mixes subject difficulty with familiarity.

**E7. The two arms differ at round 0.**
- Round-0 accuracy in the loop-on arm (89.1 %) is 1.3 points above the
  loop-off arm (87.8 %), although round 0 is the same prompt in both arms.
- This is sampling variation between independent runs, about 1.6 SE at this
  size. It inflates the between-arm C5 estimate slightly.
- The within-arm round 5 − round 0 gain (+2.6 points) is the cleaner
  estimate of what the loop adds.

**E8. Cost by format.**
- Per run, M-v1 ($0.0134), M-v2c ($0.0132) and JSON-LD ($0.0130) are the most
  expensive.
- M-v2s ($0.0096), OWL Functional ($0.0073) and Datalog ($0.0076) are the
  cheapest.
- M-v2s costs 27 % less than M-v2c for the same accuracy (C2).

## 4. Limitations

- **Half the planned replication.** CIs will narrow by about √2 at full
  size. Family-level and per-model effects are underpowered.
- **Ceiling effects.** T2 and T3 compress the pooled contrasts. Phase 2
  should harden these families with larger ontologies and multi-step
  entailment.
- **Loop design.** Loop termination uses checker feedback only, by design.
  The loop cannot repair semantic errors.
- **Version identity.** OpenRouter returns no dated model snapshot. The
  records hold the requested id, the returned id and the provider.
- **Execution environment.** The machine was overloaded (load average up to
  about 300, a full data disk). This slowed the run. Correctness was not
  affected: failed writes rerun, and a job counts only when its records are
  on disk complete.

## 5. Files

| Path | Contents |
|---|---|
| `results/phase1/raw/shard-*.jsonl.gz` | All run records: prompt digest, full reply text, checker output, scores, model, provider, tokens, cost |
| `results/phase1/raw/calls-*.jsonl.gz` | Per-call cost log |
| `results/phase1/runs.csv` | One row per job (`analysis/extract_runs.py`) |
| `results/phase1/analysis.json`, `analysis.txt` | Pre-registered analysis output (`analysis/phase1.R`; R 4.6.2, lme4 2.1.0, emmeans 2.0.5) |
| `results/phase1/tables.md` | Descriptive tables (`analysis/tables.py`) |
| `conditions/cards.native-tokens.json` | Native card counts (D1) |

To reproduce, run from the repository root:

```sh
for g in research/ontology-format-bench/results/phase1/raw/*.jsonl.gz; do
  [ -f "${g%.gz}" ] || gunzip -k "$g"
done
python3 research/ontology-format-bench/analysis/extract_runs.py
Rscript research/ontology-format-bench/analysis/phase1.R
python3 research/ontology-format-bench/analysis/tables.py
```

To resume the matrix after a credit top-up (the runner reads the plain
`.jsonl` files and refuses to start while a committed `.jsonl.gz` has no
`.jsonl` beside it, so it cannot rerun finished jobs from zero):

```sh
for g in research/ontology-format-bench/results/phase1/raw/*.jsonl.gz; do
  [ -f "${g%.gz}" ] || gunzip -k "$g"
done
rm -f research/ontology-format-bench/results/phase1/raw/PAUSED
CONC=32 sh research/ontology-format-bench/tools/launch_matrix.sh
```
