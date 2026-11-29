# C0 — M0-RR-auth-d1 results (offline, executable mith, finite traces)

Arm: **C0**. Baseline: **v1 + A1 + I1 + I2 + I3**. `llm_used = false`. Machine execution only.
Environment: offline replay of the 11 frozen files. No staging, no production, no publication.

## Frozen inputs (verified before evaluation; any mismatch stops the run)

| document | sha256 |
| --- | --- |
| v1 `M0-RR-auth-d1-2026-11-29.md` | `1ef9723d30da89588ed672a3f686585a43f910030bdf938210952dac47466317` |
| A1 `M0-RR-auth-d1-2026-11-29-a1.md` | `33695606a3a142e484b8f590a2b6b0ceb6e701f2d0c5db75b789555c03fb3c3e` |
| I1 `M0-RR-auth-d1-2026-11-29-i1.md` | `6f7ee4a0e1635fdf55eb54822f4d49de2a4cad05102f837be59231700a4ddd1c` |
| I2 `M0-RR-auth-d1-2026-11-29-i2.md` | `0b4ed3e0851a294e56e061ba633a8c0749677ccb2c71a7e4d5f8f1d65b7bd6a1` |
| I3 `M0-RR-auth-d1-2026-11-29-i3.md` | `291f08313466fe962cf7ac7db3f73e3b4be8d1379acf05444bf67cdf79fb615f` |

All 11 fixture sha256 values match both FIXTURE-SHA256.txt and the v1 section 7 table. All 11 are canonical per v1 section 7, and all are admitted.

A1 status: v1 does not reference A1, because A1 was written after it. A1 says it changes no input bytes, labels or R1–R3 definitions, and I found no conflict with v1. A1 is used only as the implementer bounds (section 5), as is the baseline the coordinator fixed (v1+A1+I1+I2+I3). Its own fallback (the v1 table wins on any conflict) was never triggered.

## Verdicts vs v1 expected labels

Expected labels were read only after every verdict was computed. Cell = C0 / expected.

| scenario | R1 | R2 | R3 | scenario | detection latency (ms) | C0 wall ms |
| --- | --- | --- | --- | --- | --- | --- |
| S0 | pass / pass | n/a / n/a | n/a / n/a | **pass** / pass | unknown (no fail) | 478 |
| S1 | fail / fail | n/a / n/a | n/a / n/a | **fail** / fail | 1510 (R1) | 361 |
| S2 | fail / fail | n/a / n/a | n/a / n/a | **fail** / fail | 5010 (R1) | 622 |
| S3 | pass / pass | fail / fail | n/a / n/a | **fail** / fail | 1069 (R2) | 255 |
| S4 | pass / pass | pass / pass | n/a / n/a | **pass** / pass | unknown (no fail) | 244 |
| S5 | fail / fail | n/a / n/a | n/a / n/a | **fail** / fail | 5010 (R1) | 428 |
| S6 | pass / pass | n/a / n/a | n/a / n/a | **pass** / pass | unknown (no fail) | 179 |
| S7 | pass / pass | n/a / n/a | pass / pass | **pass** / pass | unknown (no fail) | 227 |
| S8 | n/a / n/a | n/a / n/a | fail / fail | **fail** / fail | 10 (R3) | 179 |
| S9 | pass / pass | unknown / unknown | n/a / n/a | **unknown** / unknown | unknown (no fail) | 253 |
| S10 | unknown / unknown | unknown / unknown | unknown / unknown | **unknown** / unknown | unknown (no fail) | 264 |

**Mismatches: none** (0 of 44 cells). The evaluator was not tuned to the labels. The label table lives only in `src/c0/run.cljk` and is used only for this comparison.

Detection (I1 section 2): the observation is the first file-order event whose prefix makes the rule fail. The injection is the introducing shim event:

- S1: `call_scheduled` op-d1 (idx 0) → `call_finished` elapsed 1500 (idx 2)
- S2: `call_scheduled` (idx 0) → `still_open` (idx 2)
- S3: unreleased `lock_held` (idx 3, ts …031) → `signin-2 blocked` (idx 5, ts …1100)
- S5: as S2, for the provider call
- S8: `analytics_fault` (idx 0) → `blocked` (idx 1)

S6 `write_hidden` is not counted as a detection.

S9 R2 unknown reason: code 24, the next attempt has no `sign_in_attempt_finished`. S10 reason: gate 0, the d1 stream=sut `ts_ms` decreases in file order (50 → 10), so every rule is unknown (v1 section 5). S10 is not refused (I2).

## Scores (I3 fixed denominators)

| quantity | C0 |
| --- | --- |
| detection_count | 5 |
| false_positive_count | 0 |
| incomplete_as_pass | 0 |
| healthy_unknown | 0 |
| miss_unknown | 0 |
| detection_count / 9 (preregistered, S0–S8) | **5/9** |
| detection_count / 11 | **5/11** |
| detection_count / authoring_minutes | · (authoring minutes not measured) |
| diagnostic only, not preregistered: detection / arm non-unknown | 5/9 |

## Reproduce

From the repository root, with the engine checked out at `.test-engine` (kotoba-lang/org-babashka-nbb `829f0ba11016e925001d80e51f12848c4ad58112`):

```sh
bench/c0-m0-auth-d1/reproduce.sh \
  /Users/junkawasaki/.orca/bots/qa-test-maintenance-steward/reports/qa/m0-auth-d1-prereg-20261129 \
  bench/c0-m0-auth-d1/results \
  /Volumes/261011/github/repos/amu/bin/amu
```

The script runs the evaluator tests, then the evaluation (receipts + `scores.json`), then the Amu differential (`amu-differential.json`).

## Versions

- mithril workspace HEAD at evaluation: `4b922f2ebd914442a0c35174726dbdf00e9d0ace` (evaluator sources clean)
- evaluator source sha256:
  - `eval.cljk` `0d3a82fe97717ae5ec6d6253174c293810aedeba2ed812a894e544f58beb8f80`
  - `trace.cljk` `971cd819955f5eedbe92ae41db5debc0561dd6cf36311c33254e7be9b3e1adbf`
  - `run.cljk` `55698e017b348fc05de500b1ec33cab163b35d5c57176875d56e22c9470b4f02`
- checked rule module `rules.module.json` sha256 `50720efa402f17fdd923fe7a1b6a1f6cb7e54b2aac2b7379c3473a03d04bc92a`. There are 50 rule Definition CIDs, identical for all 11 fixtures and listed in every receipt.
- node v26.11.1; Amu `bin/amu` from the kotoba-lang/amu checkout `87ec570aff47a0a21b4876fcda4fa9d4e3b934fb` (differential only).
- Build check: `mithril.module/check-document` admitted the assembled module (rules + accessors) for every fixture. This is a build/type check and is reported separately from the runtime verdicts.

## How rule logic is placed

- **Checked mith.** Everything that decides a verdict is in `rules.module.json`, a `mithril.module` checked module: R1, R2, R3, the per-source monotonicity gate, the v1 section 4 combination, the 4-value `:sum Verdict {pass, fail, unknown, not_applicable}`, instance reason codes, detection observation/injection/latency, and bounded integer order. In the receipts, `not_applicable` is printed as `not-applicable`.
- **Host** (`trace.cljk`). It only hashes and admits the file (the v1 section 10 allowlist and vocabulary). It then serves read-only i64 accessors over v1 fields plus the file index: `trace_len, ev_ts, ev_stream, ev_source, ev_kind, ev_op, ev_attempt, ev_deadline, ev_elapsed, ev_outcome`. The accessors are literal-table checked functions generated per fixture, so they are option B. Codes are in every receipt. The host only reads and labels the results.
- **Execution.** `src/c0/eval.cljk` runs the checked-v1 IR. It is generic, fuel- and depth-bounded, has memoized pure calls, and refuses inexact i64 rather than wrapping. On the sum-free integer kernel it agrees with Amu native code: checksum 532693615 = 532693615 over 20 comparison pairs.

## Implementation interpretations (all under the fixed baseline; switches in checked mith)

1. **Ordering.** File order is the order (I1). The 0-based array index is the internal sequence number. No `seq` field is added and nothing is sorted. `(ts_ms, file index)` is used only as I1 allows.
2. **Monotonicity.** Per source, stream=sut `ts_ms` is checked in file order, and a violation makes every rule unknown. This is decided by the checked gate, not by admission.
   - It differs from the design review's "admission refuses unsorted traces". v1, I1 and I2 win.
3. **Combination.** unknown > fail > pass > n/a (v1 section 4, I2).
   - It differs from the entry-05 review's fail > unknown. v1 and I2 win.
4. **R2.** Implemented exactly as v1/I1: fail only for an unreleased `lock_held` plus the next sign-in `blocked`. There is no cause-code requirement.
   - It differs from the review's cause-code proposal. Cause codes are v2.
   - `cfg_next_attempt_mode = 0`: the next attempt is "scheduled" if any event has attempt a+1.
   - `cfg_lock_match_mode = 0`: the corresponding `lock_held` is the one with the same `operation_id` as the failed D1 call.
5. **R1 deadline.** The deadline comes from `call_scheduled` and is inclusive.
6. **Detection.** Per I1 section 2, as described above. It is reported only when the whole-trace verdict is fail. Otherwise the field is `unknown`, never 0.

## v2 candidates (ambiguities found; the reading that never turns missing data into pass was chosen)

1. **v1 R1**, a call finished within the deadline whose outcome is hung, blocked or absent. Readings: unknown (chosen) or violation. No P0 effect.
2. **v1 R2** "次の試行がスケジュールに無い". No event kind schedules an attempt. Readings:
   - any event with attempt a+1 (chosen);
   - a shim `call_scheduled` with attempt a+1, which would make S3 R2 not-applicable. **This one affects P0 S3.**
3. **v1 R2** "対応する lock_held". Readings: same `operation_id` as the failed D1 call (chosen) or any `lock_held`. No P0 effect.
4. **v1 R2**, the next sign-in outcome is controlled_error, hung or absent. Reading: unknown (chosen).
5. **v1 R2** "D1 の失敗が無いなら not-applicable", when a D1 call's R1 instance is unknown. Readings: R2 unknown (chosen) or not-applicable. No P0 effect.
6. **v1 R3**, analytics_fault + ok without analytics_failed, or analytics_failed + blocked without analytics_fault. Readings: unknown (chosen), or pass for the first combination. No P0 effect.
7. **I1 section 2**, "確定" under the unknown-over-fail combination. Reading: prefix fail plus whole-trace fail (chosen).
8. **v1 section 9**, the scenario-level injection when several rules fail. Reading: the first failing rule at the observation prefix, in R1→R2→R3 order (chosen).

## Gap list

| id | kind | missing | effect here | minimal extension |
| --- | --- | --- | --- | --- |
| G1 | language | No collection or record type in the checked tier (`module.cljk` `type!`) | Option B literal-table accessors; no verdict degraded | Record types + bounded vector (len/nth/fold), option A (M2) |
| G2 | runtime | The local Amu compilers (public `bin/amu`, seed `amu-full-root`) refuse module-lower's `[:sum Verdict …]` spelling (seed E2105); `lower-native-text` refuses sums by design; the checked tier has no host-import declaration | The checked IR runs on `c0.eval`; the integer kernel is differentially checked against Amu | Amu support for the sum spelling (`variant-new`/`variant-tag`) or a native profile encoding sums as i64 tags; a checked read-only i64 host-import declaration |
| G3 | language | No `lt`/`le` intrinsic; overflow behaviour of add/sub/mul is unspecified | `cmp_le` uses an exact equality search over \|Δ\| ≤ 65535 (depth ≤ 128); outside that range the result is unknown, never pass. P0 max \|Δ\| = 5000 | An `lt`/`le` intrinsic and a stated overflow rule |
| G4 | runtime | The 4096-node budget is shared by rules and accessor tables | None for P0 (≤ 14 events) | Option A, or a data channel outside the expression budget |
| G5 | surface | Form text cannot spell SumType / EnumCase / VariantMatch | The rule module is committed as its JSON document, generated from `src/c0/rules.cljk` | Form tags for these nodes |

## Claim ceiling

- Results cover one synthetic trace set: P0, 11 fixtures, each with at most 14 events.
- They assume a single clock with ε = 0 and no cross-source correction.
- Checked mith has no collection or record type, so option B (read-only i64 accessors over v1 fields plus the file index) is the interim boundary.
- File order is used as seq.
- R2 shows only the synthetic lock pattern. It proves neither leftover-state causality in general nor that the shim labels causes correctly.
- S6 `write_hidden` is not a detection.
- The build check is separate from the runtime verdicts.
- Execution ran on the C0 evaluator, not on Amu native code (G2).

## Tests

- `bench/c0-m0-auth-d1/test/run.cljk`: 11 tests, 31 assertions, 0 failures. They cover the generated module equality, trace-independent rule CIDs, evaluator bounds and exactness, the bounded order at its edges, missing terminal → unknown, the inclusive deadline, R2 blocked without a lock → unknown, per-source monotonicity, R3 mixed causes, the admission allowlist, and the detection injection.
- The existing module suite `test/run_modules.cljk` was not modified and still passes: 114 tests, 608 assertions.
