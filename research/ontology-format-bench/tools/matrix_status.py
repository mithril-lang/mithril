#!/usr/bin/env python3
"""Progress of the Phase 1 matrix (MITHRIL-2898): jobs done, spend, calls,
API errors, per model. Reads results/phase1/raw/. Run from anywhere."""
import glob, json, os, collections
RAW = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "results", "phase1", "raw")

def lines(p):
    out = []
    for l in open(p, encoding="utf-8"):
        try: out.append(json.loads(l))
        except ValueError: pass
    return out

calls = [c for p in glob.glob(os.path.join(RAW, "calls-*.jsonl")) for c in lines(p)]
recs = [r for p in glob.glob(os.path.join(RAW, "shard-*.jsonl")) for r in lines(p)]
done = [r for r in recs if r.get("job_complete")]
by_model = collections.defaultdict(lambda: {"calls": 0, "usd": 0.0})
for c in calls:
    by_model[c["model"]]["calls"] += 1; by_model[c["model"]]["usd"] += c["usd"]
oos = sum(1 for r in done if r.get("out_of_scope"))
api = sum(1 for r in recs if r.get("api_error"))
print(json.dumps({"jobs_done": len(done), "of": 15120, "out_of_scope": oos, "api_error_records": api,
                  "calls": len(calls), "usd": round(sum(c["usd"] for c in calls), 4),
                  "by_model": {k: {"calls": v["calls"], "usd": round(v["usd"], 4)} for k, v in by_model.items()},
                  "paused": os.path.exists(os.path.join(RAW, "PAUSED"))}, indent=1))
