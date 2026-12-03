#!/usr/bin/env python3
"""Phase 1 run table (MITHRIL-2898): one row per completed job, from the raw
shard records in results/phase1/raw/shard-*.jsonl. Writes
results/phase1/runs.csv, the input of analysis/phase1.R.

Columns follow docs/preregistration.md §3:
  correct        primary outcome: round 0 for loop-off runs, the final round
                 for loop runs (an early stop carries its last answer forward)
  correct_r0, correct_r1, correct_r3, correct_r5   checkpoint scores (loop runs; r0 only for one-shot)
  syntax_ok, contract_ok   of the final answer
  rounds         calls made; repairs = rounds - 1
Out-of-scope jobs are kept with out_of_scope=1 and no outcome; jobs with an
API error after retries are kept with api_error=1 and excluded by the analysis.
"""
import csv, glob, json, os, sys

HERE = os.path.dirname(os.path.abspath(__file__))
BENCH = os.path.join(HERE, "..")
RAW = os.path.join(BENCH, "results", "phase1", "raw")
OUT = os.path.join(BENCH, "results", "phase1", "runs.csv")

kinds = {s["subject"]: s["kind"] for s in json.load(open(os.path.join(BENCH, "gold", "subjects.json")))["subjects"]}


def records():
    for p in sorted(glob.glob(os.path.join(RAW, "shard-*.jsonl"))):
        for line in open(p, encoding="utf-8"):
            try:
                yield json.loads(line)
            except ValueError:
                continue  # a line cut off by a crash; its job is not complete


def main():
    jobs, current = {}, {}
    for r in records():
        rid = r["run_id"]
        current.setdefault(rid, []).append(r)
        if r.get("job_complete"):
            recs = current.pop(rid)
            # local failures and credit exhaustion (HTTP 402) are not finished jobs; their reruns replace them
            local = any(x.get("api_error") and (not str(x["api_error"]).startswith("OpenRouter")
                                                or "HTTP 402" in str(x["api_error"])) for x in recs)
            if not local:
                jobs[rid] = recs  # a rerun replaces a job that had failed locally (disk full, guard)
    rows = []
    for rid, recs in sorted(jobs.items()):
        task_id, cid, model, mode, rep = rid.split("|")
        subject = task_id.split("/")[0]
        last = recs[-1]
        row = {"run_id": rid, "item": task_id, "subject": subject, "kind": kinds.get(subject, ""),
               "family": task_id.split("/")[1], "condition": cid, "model": model,
               "loop": 1 if mode == "loop" else 0, "replicate": int(rep[1:]),
               "out_of_scope": 1 if last.get("out_of_scope") else 0,
               "api_error": 1 if any(x.get("api_error") for x in recs) else 0}
        scored = [x for x in recs if not x.get("api_error") and not x.get("out_of_scope")]
        if scored and not row["api_error"]:
            fin = scored[-1]
            cps = last.get("checkpoints") or {}
            row.update({
                "correct": int(bool(fin["scores"].get("correct"))),
                "syntax_ok": int(bool(fin["scores"].get("syntax_ok"))),
                "contract_ok": int(bool(fin["scores"].get("contract_ok"))),
                "correct_r0": int(bool(scored[0]["scores"].get("correct"))),
                "syntax_ok_r0": int(bool(scored[0]["scores"].get("syntax_ok"))),
                "contract_ok_r0": int(bool(scored[0]["scores"].get("contract_ok"))),
                "rounds": len(scored),
                "tokens_in": sum((x.get("prompt") or {}).get("tokens_in") or 0 for x in scored),
                "tokens_out": sum((x.get("output") or {}).get("tokens_out") or 0 for x in scored),
                "reasoning_tokens": sum(((x.get("usage") or {}).get("reasoning_tokens") or 0) for x in scored),
                "usd": round(sum(((x.get("cost") or {}).get("usd") or 0) for x in scored), 8),
                "provider": (fin.get("model") or {}).get("provider", ""),
                "model_version": (fin.get("model") or {}).get("version", ""),
                "error_code": ((fin.get("checker") or {}).get("error") or {}).get("code", "") if not fin["scores"].get("syntax_ok") else "",
                "f1": fin["scores"].get("f1", ""),
                "locality": fin["scores"].get("locality", ""),
            })
            for k in ("0", "1", "3", "5"):
                if k in cps:
                    row["correct_r" + k] = int(bool(cps[k]["correct"]))
        rows.append(row)
    cols = ["run_id", "item", "subject", "kind", "family", "condition", "model", "loop", "replicate",
            "out_of_scope", "api_error", "correct", "syntax_ok", "contract_ok", "correct_r0", "correct_r1",
            "correct_r3", "correct_r5", "syntax_ok_r0", "contract_ok_r0", "rounds", "tokens_in", "tokens_out",
            "reasoning_tokens", "usd", "provider", "model_version", "error_code", "f1", "locality"]
    with open(OUT, "w", newline="", encoding="utf-8") as f:
        w = csv.DictWriter(f, fieldnames=cols, extrasaction="ignore")
        w.writeheader()
        for r in rows:
            w.writerow(r)
    print("wrote %s: %d jobs (%d out of scope, %d api errors)" % (
        OUT, len(rows), sum(r["out_of_scope"] for r in rows), sum(r["api_error"] for r in rows)), file=sys.stderr)


if __name__ == "__main__":
    main()
