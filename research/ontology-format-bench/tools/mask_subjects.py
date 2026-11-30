#!/usr/bin/env python3
"""Generate the masked variants of the public gold subjects (MITHRIL-2910).

For every public subject S in gold/subjects.json this writes two subjects:

  S-iri-masked        every IRI in S's namespace is replaced by an opaque one
                      (x:E001, x:E002, ... in the namespace below); rdfs:label
                      values are kept, so names survive only in the labels.
  S-iri-label-masked  as above, and every rdfs:label value of a masked entity
                      becomes its opaque local name, so no name survives.

The ontology IRI becomes an opaque bench IRI too. Task ids, instructions,
expected terms, T3 queries and assertions, T4 data and reference repairs are
rewritten with the same mapping; everything else (structure, answers, change
budgets, out-of-scope reasons) is unchanged. The mapping numbers IRIs in
sorted order, so a rerun gives byte-identical files.

Run from the repository root:  python3 research/ontology-format-bench/tools/mask_subjects.py
"""
import json
import os
import re
import sys

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
MASKED_NS = "http://example.org/opaque#"
MASKED_PREFIX = "x"
ONTOLOGY_BASE = "https://mithril.fund/research/ontology-format-bench/masked/"
RDFS_LABEL = "http://www.w3.org/2000/01/rdf-schema#label"


def read(path):
    with open(os.path.join(ROOT, path), encoding="utf-8") as f:
        return f.read()


def write(path, text):
    full = os.path.join(ROOT, path)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    with open(full, "w", encoding="utf-8") as f:
        f.write(text)


def mapping_for(ns, texts):
    locals_ = set()
    pat = re.compile(re.escape(ns) + r"([A-Za-z_][\w\-.]*)")
    for t in texts:
        locals_.update(pat.findall(t))
    return {l: "E%03d" % (i + 1) for i, l in enumerate(sorted(locals_))}


def mask_iris(text, ns, m):
    # full IRIs, longest local name first so #Pizza never eats #PizzaBase
    for local in sorted(m, key=len, reverse=True):
        text = re.sub(re.escape(ns + local) + r'(?=["> \\])', MASKED_NS + m[local], text)
    return text


def outside_quotes(text, f):
    """Apply f to the parts of text that are not inside "…" literals."""
    parts = re.split(r'("(?:[^"\\]|\\.)*")', text)
    return "".join(p if i % 2 else f(p) for i, p in enumerate(parts))


def mask_instruction(text, prefix, ns, m, labels):
    text = text.replace(ns, MASKED_NS)
    text = re.sub(r"the \w+ namespace", "the namespace", text)
    text = re.sub(r"(?<![\w])" + re.escape(prefix) + r":", MASKED_PREFIX + ":", text)
    for local in sorted(m, key=len, reverse=True):
        text = re.sub(r"(?<![\w])" + re.escape(MASKED_PREFIX + ":" + local) + r"(?![\w])",
                      MASKED_PREFIX + ":" + m[local], text)
        # hand-written Phase 0 wording also uses bare local names (never inside a literal)
        text = outside_quotes(text, lambda p, l=local: re.sub(r"(?<![\w:])" + re.escape(l) + r"(?![\w])", m[l], p))
    # hand-written Phase 0 wording glosses a property with an English noun: "a topping (x:E030)"
    text = re.sub(r"(?:\b(?:an?|the) )?[A-Za-z]+ \((x:E\d+)\)", r"\1 value", text)
    for lex, opaque in labels.items():
        text = text.replace('"%s"' % lex, '"%s"' % opaque)
    return text


def mask_blanks(text):
    """Blank-node labels in the residual N-Quads are names too (_:father)."""
    labels = sorted(set(re.findall(r"_:([A-Za-z][\w-]*)", text)))
    m = {l: "b%d" % (i + 1) for i, l in enumerate(labels)}
    return re.sub(r"_:([A-Za-z][\w-]*)", lambda k: "_:" + m[k.group(1)], text)


def label_map(texts, ns, m):
    """rdfs:label lexical form -> opaque local name of the labelled entity."""
    out = {}
    pat = re.compile(r'\(AnnotationAssertion \(AnnotationProperty \(iri "' + re.escape(RDFS_LABEL)
                     + r'"\)\) \(iri "' + re.escape(ns) + r'([\w\-.]+)"\) \(lit "((?:[^"\\]|\\.)*)"')
    for t in texts:
        for local, lex in pat.findall(t.replace('\\"', '"')):
            out[lex] = m[local]
    return out


def mask_labels_in_terms(text, ns, m):
    pat = re.compile(r'(\(AnnotationAssertion \(AnnotationProperty \(iri \\?"' + re.escape(RDFS_LABEL)
                     + r'\\?"\)\) \(iri \\?"' + re.escape(MASKED_NS) + r'(E\d+)\\?"\) \(lit \\?")((?:[^"\\]|\\.)*?)(\\?")')
    return pat.sub(lambda k: k.group(1) + k.group(2) + k.group(4), text)


def variant(subject, prefix, ns, kind, idx):
    model = read("gold/%s/model.edn" % subject)
    tasks_text = read("gold/%s/tasks.json" % subject)
    m = mapping_for(ns, [model, tasks_text])
    labels = label_map([model, tasks_text], ns, m) if kind == "iri-label-masked" else {}
    name = "%s-%s" % (subject, kind)
    onto_iri = re.search(r':ontology-iri "([^"]+)"', model).group(1)
    new_onto = ONTOLOGY_BASE + "m%d" % idx

    mm = mask_blanks(mask_iris(model, ns, m).replace(onto_iri, new_onto))
    if kind == "iri-label-masked":
        mm = mask_labels_in_terms(mm, ns, m)
    mm = re.sub(r':subject "[^"]+"', ':subject "%s"' % name, mm, count=1)
    mm = re.sub(r':source "[^"]*"', ':source "Masked variant (%s) of gold/%s, generated by tools/mask_subjects.py"'
                % (kind, subject), mm, count=1)
    mm = re.sub(r"\A(;;[^\n]*\n)+", ";; Canonical model: %s variant of public subject \"%s\".\n"
                ";; GENERATED by tools/mask_subjects.py; do not edit by hand.\n" % (kind, subject), mm)
    write("gold/%s/model.edn" % name, mm)

    data = json.loads(tasks_text)
    out = []
    for t in data["tasks"]:
        t = json.loads(mask_iris(json.dumps(t), ns, m).replace(onto_iri, new_onto))
        if kind == "iri-label-masked":
            t = json.loads(mask_labels_in_terms(json.dumps(t), ns, m))
        # prefixed names outside the instruction (T4 violation labels)
        t["expected"] = json.loads(re.sub(r"(?<![\w])" + re.escape(prefix) + r":([A-Za-z_][\w\-.]*)",
                                          lambda k: MASKED_PREFIX + ":" + m.get(k.group(1), k.group(1)),
                                          json.dumps(t["expected"])))
        t["id"] = t["id"].replace(subject + "/", name + "/", 1)
        t["subject"] = name
        t["instruction"] = mask_instruction(t["instruction"], prefix, ns, m, labels)
        t["variant_of"] = "%s/%s" % (subject, t["id"].split("/", 1)[1])
        out.append(t)
    write("gold/%s/tasks.json" % name,
          json.dumps({"subject": name, "schema": "../../schemas/task.schema.json", "tasks": out},
                     indent=2, ensure_ascii=False) + "\n")
    return name, m


def main():
    reg = json.loads(read("gold/subjects.json"))
    base = [s for s in reg["subjects"] if not s.get("variant_of")]
    variants = []
    idx = 0
    for s in base:
        if s["kind"] != "public":
            continue
        (prefix, ns), = s["prefixes"].items()
        for kind in ("iri-masked", "iri-label-masked"):
            idx += 1
            name, m = variant(s["subject"], prefix, ns, kind, idx)
            variants.append({"subject": name, "kind": "public", "variant_of": s["subject"], "masking": kind,
                             "prefixes": {MASKED_PREFIX: MASKED_NS}})
            print("wrote gold/%s (%d IRIs masked)" % (name, len(m)), file=sys.stderr)
    reg["subjects"] = base + variants
    write("gold/subjects.json", json.dumps(reg, indent=2, ensure_ascii=False) + "\n")


if __name__ == "__main__":
    main()
