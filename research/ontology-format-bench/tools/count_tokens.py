#!/usr/bin/env python3
"""Token counts of the grammar cards (MITHRIL-2910, deliverable 4).

None of the three Phase 1 models publishes its current tokenizer, so the
counts use documented proxies:

  claude  o200k_base (tiktoken)            proxy for anthropic/claude-sonnet-5.5
  grok    Xenova/grok-1-tokenizer          proxy for x-ai/grok-4.7 (the Grok-1 release tokenizer)
  deepseek deepseek-ai/DeepSeek-V3          proxy for deepseek/deepseek-v4.1-flash-1017

The live smoke test records each model's own prompt-token count, which
calibrates the proxies (docs/preregistration.md). Writes
conditions/cards.tokens.json; the test suite checks that every card still has
the recorded sha256, is <= 400 tokens under every proxy, and lies within
+-10 % of the mean of the seven cards under every proxy.

Run with uv (downloads the tokenizers on first use):
  uv run --no-project --with tiktoken --with tokenizers --with huggingface_hub \
    python research/ontology-format-bench/tools/count_tokens.py
"""
import hashlib
import json
import os
import sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
CONDITIONS = ["turtle", "owl-functional", "jsonld", "datalog", "m-v1", "m-v2c", "m-v2s"]
LIMIT = 400
TOLERANCE = 0.10


def tokenizers():
    import tiktoken
    from huggingface_hub import hf_hub_download
    from tokenizers import Tokenizer

    o200k = tiktoken.get_encoding("o200k_base")
    grok = Tokenizer.from_file(hf_hub_download("Xenova/grok-1-tokenizer", "tokenizer.json"))
    deepseek = Tokenizer.from_file(hf_hub_download("deepseek-ai/DeepSeek-V3", "tokenizer.json"))
    return {
        "claude": ("o200k_base (tiktoken)", lambda s: len(o200k.encode(s))),
        "grok": ("Xenova/grok-1-tokenizer", lambda s: len(grok.encode(s, add_special_tokens=False).ids)),
        "deepseek": ("deepseek-ai/DeepSeek-V3", lambda s: len(deepseek.encode(s, add_special_tokens=False).ids)),
    }


def main():
    toks = tokenizers()
    cards = {}
    for c in CONDITIONS:
        with open(os.path.join(ROOT, "conditions", c + ".grammar.md"), encoding="utf-8") as f:
            text = f.read()
        cards[c] = {"sha256": hashlib.sha256(text.encode("utf-8")).hexdigest(),
                    "tokens": {k: fn(text) for k, (_, fn) in toks.items()}}
    ok = True
    summary = {}
    for k in toks:
        counts = [cards[c]["tokens"][k] for c in CONDITIONS]
        mean = sum(counts) / len(counts)
        lo, hi = min(counts), max(counts)
        summary[k] = {"mean": round(mean, 1), "min": lo, "max": hi,
                      "max_deviation": round(max(abs(x - mean) / mean for x in counts), 4)}
        for c in CONDITIONS:
            n = cards[c]["tokens"][k]
            if n > LIMIT or abs(n - mean) / mean > TOLERANCE:
                ok = False
                print("OUT OF BAND: %s %s %d (mean %.1f)" % (c, k, n, mean), file=sys.stderr)
    out = {
        "description": "Grammar-card token counts (tools/count_tokens.py). Limit %d tokens; every card within "
                       "+-%d %% of the seven-card mean under every proxy tokenizer." % (LIMIT, TOLERANCE * 100),
        "tokenizers": {k: {"name": name} for k, (name, _) in toks.items()},
        "limit": LIMIT, "tolerance": TOLERANCE, "summary": summary, "cards": cards,
    }
    with open(os.path.join(ROOT, "conditions", "cards.tokens.json"), "w", encoding="utf-8") as f:
        f.write(json.dumps(out, indent=2) + "\n")
    for c in CONDITIONS:
        print(c, cards[c]["tokens"])
    print(json.dumps(summary))
    sys.exit(0 if ok else 1)


if __name__ == "__main__":
    main()
