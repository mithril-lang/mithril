# Phase 1 preparation (MITHRIL-2910): status

All seven deliverables are in this directory. The details are in the README
section [Phase 1 preparation](../README.md#phase-1-preparation-mithril-2910)
and in [preregistration.md](preregistration.md).

1. [x] **Gold.** T1–T4 have 30 items each, 15 internal and 15 public.
   - Subjects: jev-decision-v2, twin-v1, state-graph-v1, pizza-slice and
     owl-primer-family.
   - Files: `gold/*/items.edn`, generated into `gold/*/tasks.json`.
2. [x] **DL cross-check.** HermiT checked every T3 item
   (`gold/hermit-t3.json`).
   - It agrees with OWL 2 RL on 28 of 30.
   - The other 2 are DL-only items: their gold was fixed to ENTAILED and
     Datalog marked out of scope.
   - None dropped.
3. [x] **Masked variants.** Each of the two public subjects has an
   IRI-masked and an IRI+label-masked variant (`gold/*-iri-masked`,
   `gold/*-iri-label-masked`).
4. [x] **Cards, example, template.**
   - Seven grammar cards: at most 400 tokens, within ±8.3 % under three
     proxy tokenizers.
   - One worked example per condition.
   - One prompt template for all conditions.
5. [x] **Loop runner.** `ofb.runner` and `tools/run_bench.cljk`: OpenRouter
   and mock adapters, at most 5 repairs, checkpoints at rounds 0/1/3/5,
   cost records, and a spend cap checked before each call. Tested with
   mock models.
6. [x] **Pre-registration.** `docs/preregistration.md`.
7. [x] **Smoke test.** 4 live calls for $0.0528. The Phase 1 estimate is
   $199.58 expected and $3,710.73 worst case.

**Before the matrix** (preregistration.md §8):

- pin the OpenRouter provider for each model;
- count the cards with the native Claude and Grok tokenizers.
