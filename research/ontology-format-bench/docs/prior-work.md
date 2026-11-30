# Ontology-format bench: prior work (Phase 0-A)

Linear: MITHRIL-2895 (parent MITHRIL-2894). Status: research note, 2026-11-30.

This note summarises the prior work that our ontology-format comparison has to
be read against. The study measures how well an AI agent handles 15
representations (Turtle+OWL, Manchester, OWL Functional, RDF/XML, JSON-LD,
N-Quads, Datalog, CLIF, OBO, LinkML, EDN, Markdown, Mithril M-v1, M-v2c,
M-v2s) on tasks T1–T7 (generation, diff edit, entailment, SHACL repair, query,
rules, reading), one-shot and with a checker-feedback loop (at most 5
repairs).

Rules this note follows:

- Every number below comes from the full text of the paper: the table or
  section is named and the page is given. Page numbers are **PDF page
  indices** (the first page of the PDF is p.1), not printed folio numbers.
  arXiv HTML papers have no pages, so their sections are cited instead.
- If a paper could not be fetched, this note says so and gives no numbers
  for it.
- Papers added beyond the 12 assigned ones are marked **[added]**.

## 1. Reading status

| # | Paper | URL given | Read? | Version read |
|---|---|---|---|---|
| P1 | LLM-KG-Bench 3.0 | arxiv.org/pdf/2505.13098 | Full text | arXiv v1, 19 pp. |
| P2 | Scaling laws for KGE tasks | arxiv.org/pdf/2505.16276 | Full text | arXiv v1 |
| P3 | How well do LLMs speak Turtle? | arxiv.org/pdf/2309.17122 | Full text | arXiv v1 |
| P4 | Answer path and grounding instruction | arxiv.org/html/2609.10237 | Full text | arXiv v1 HTML (sections, no pages) |
| P5 | Hard-coding truth into LLMs via ontologies | ceur-ws.org/Vol-4079/paper10.pdf | Full text | CEUR, 12 pp. |
| P6 | Open Ontologies (tool-augmented) | arxiv.org/pdf/2605.09184 | Full text | arXiv v1, 10 pp. |
| P7 | "Well-written KGs" (AAAI) | ojs.aaai.org/…/30502/32636 | **Not read** | See below |
| P8 | DatalogBench | arxiv.org/pdf/2609.37233 | Full main text plus the appendices cited | arXiv v2 |
| P9 | ASPBench | arxiv.org/html/2507.19749v1 | Full main text | arXiv v1 HTML |
| P10 | OWL-SDA | ceur-ws.org/Vol-4293/paper44.pdf | Full text | CEUR, 8 pp. |
| P11 | OA-RAG | arxiv.org/pdf/2610.36335 | Full main text | arXiv v1 |
| P12 | NeOn-GPT | eprints.soton.ac.uk/511839/1/neon_gpt_2_final.pdf | **Given URL not read.** Two open versions read instead | See below |
| A1 | OntoAxiom **[added]** | arxiv.org/pdf/2512.05594 | Setup and results | arXiv v1 |
| A2 | LLM for OWL Proofs **[added]** | arxiv.org/pdf/2601.12444 | Setup and §6.2.2 | arXiv v1 |

**P7 could not be fetched.** Both the `article/view/30502/32636` URL and the
`article/download/…` URL return a bot-check page ("Making sure you're not a
bot!") instead of the paper. I could not confirm the title: a web search for
"well-written knowledge graphs" at AAAI did not find it. This note contains
no content from P7. To include it, someone with browser access should
download the PDF and add a section.

**P12 at the given URL could not be fetched.** The Southampton ePrints server
returns HTTP 401 with a JavaScript challenge ("Ensuring the security of your
connection"). The agent's policy also blocked opening a browser. I read two
open versions of NeOn-GPT instead:

- (a) the ESWC 2024 paper "NeOn-GPT: A Large Language Model-Powered Pipeline
  for Ontology Learning" (Zenodo record 11221931);
- (b) the extended Semantic Web journal submission "From GPT to Mistral:
  Cross-Domain Ontology Learning with NeOn-GPT" (swj4014), which lists a
  Southampton affiliation.

The Southampton file is named `neon_gpt_2_final`, so it is probably (b) or a
version close to it. That is unverified.

## 2. Per-paper summaries

### P1 LLM-KG-Bench 3.0 (Meyer, Frey, Heim et al., ESWC 2025 Resources)

- **Tasks** (§3.4, p.9):
  - FactExtractStatic: text to Turtle.
  - RdfConnectionExplainStatic: shortest path between two nodes.
  - RdfFriendCount: the node with the most incoming edges.
  - RdfSyntaxFixList (new): fix 1–4 seeded syntax errors, given the parser
    error message. Up to 3 feedback rounds.
  - TurtleSampleGeneration.
  - Sparql2AnswerList and Text2AnswerList.
  - Text2SparqlList, on the organisational graph, CoyPu-Mini and Beastiary.
  - SparqlSyntaxFixingList.
- **Formats:** Turtle, JSON-LD, N-Triples and RDF/XML (RDF/XML is not used
  for RdfSyntaxFix). SPARQL.
- **Models** (Table 2, p.12):
  - OpenAI: GPT-3.5 turbo, GPT-4o, GPT-4o-mini, o1, o1-mini.
  - Google: Gemini 2.0 Flash, Gemini 1.5 Pro, Gemini 1.5 Flash.
  - Anthropic: Claude 3.5 Sonnet, Claude 3.5 Haiku.
  - Qwen2: 0.5B, 1.5B, 7B, 57B-A14B, 72B.
  - Qwen2.5: 0.5B, 1.5B, 3B, 7B, 14B, 32B, 72B, and Coder-32B.
  - Llama: 3 (8B, 70B), 3.1 (8B, 70B), 3.2 (1B, 3B), 3.3 (70B).
  - Phi: Phi-3 mini, small and medium; Phi-3.5 mini and MoE.
  - OpenCoder-8B, deepseek-coder-33b.
  - 20 iterations per proprietary model and 50 per open model (p.11).
- **Metrics for RdfSyntaxFix** (p.10):
  - `parsableSyntax`.
  - `contentF1`: triple-level F1 after normalisation, computed only when the
    output parses.
  - `strSimilarity`.
  - `brevity`: was anything other than the document returned?
  - `combined = 0.1·strSimilarity + 0.2·parsableSyntax + 0.7·contentF1`.
- **Seeded error types** (p.10): a missing or extra formatting character, an
  invalid combination of language tag and datatype, a misspelled prefix, or
  wrong escaping in a string literal.
- **Prompt contract** (p.9–10): "answer with just one markdown fenced code
  block … no other text"; "change as few characters as necessary". The
  authors avoid model-specific prompt optimisation.
- **Headline result** (Table 3, p.14): two-sided t-tests, Turtle versus
  JSON-LD, per model and task. Most cells show no significant preference.
  Gemini 1.5 Pro, Gemini 2.0 Flash, Claude 3.5 Sonnet, o1 and o1-mini prefer
  neither format on any task. Where a preference exists, it is mixed. For
  example, Claude 3.5 Haiku does better with JSON-LD on ConnectionExplain and
  with Turtle on FriendCount. Several Llama-3.x models prefer JSON-LD on
  FriendCount and SyntaxFix. The paper gives no table of absolute scores; they
  are in the results repository.
- **Limits:** no OWL axioms and no reasoning tasks. The only format contrast
  tested statistically is Turtle versus JSON-LD.

### P2 How do scaling laws apply to KGE tasks? (Heim, Meyer et al., ESWC 2025 ELMKE)

- **Data:** the LLM-KG-Bench v3 run above. 26 open models (Table 1),
  50 repetitions per task variation, 23 variations of 7 task classes.
  Proprietary models are used only as a reference line.
- **Metric types** (p.5–6):
  - *central*: sensitive to the requested format (`listTrimF1`, `f1`,
    `strSimilarity`, `trimF1`);
  - *fragment*: more lenient (`textHttpF1`, `contentF1`, `sparqlIrisF1`);
  - *syntax*: `parsableSyntax`, `answerParse`.
- **Scoring rules:** unparseable output scores 0. Only the last answer after
  up to 2 retries is counted, because "the mean of all scores for the first
  and last answers show only minor differences" (§4.1).
- **Headline numbers** (Table 2, p.7; means over the open models):

  | Task | Measure | JSON-LD | N-Triples | Turtle | RDF/XML |
  |---|---|---|---|---|---|
  | RdfConnectionExplain | listTrimF1 | 0.64 | 0.51 | 0.68 | 0.70 |
  | RdfFriendCount | f1 | 0.17 | 0.17 | 0.06 | 0.29 |
  | RdfSyntaxFixing | parsableSyntax | 0.81 | 0.74 | 0.68 | – |
  | RdfSyntaxFixing | contentF1 | 0.78 | 0.65 | 0.67 | – |
  | RdfSyntaxFixing | strSimilarity | 0.67 | 0.61 | 0.42 | – |
  | Sparql2Answer | trimF1 | 0.54 | – | 0.58 | – |
  | Text2Answer | trimF1 | 0.57 | – | 0.63 | – |

  - SparqlSyntaxFixing: answerParse 0.68, f1 0.60.
  - Text2Sparql, all with Turtle input (answerParse / f1): full schema
    0.72 / 0.13, sub-schema 0.74 / 0.10, sub-graph 0.81 / 0.57.
  - The authors find "no clear task-overarching preference for a specific KG
    format" (§4.1).
- **Size groups** (Table 3, p.9): Kruskal–Wallis tests are significant at
  p < 0.001 for every task variation; pairwise Dunn tests with Bonferroni
  correction follow. Example, RdfSyntaxFixing on Turtle, by size group
  tiny / small / medium / large: 0.34 / 0.66 / 0.95 / 0.92.
- **Best proprietary model** (§4.3, p.9–10): scores about 0.99–1.00 on every
  task except Text2Sparql, where the best is 0.49. Most of the gain from size
  happens between the tiny models and about 13B.
- **Limits:** open models only (72B at most). RDF and SPARQL only.

### P3 How well do LLMs speak Turtle? (Frey, Meyer et al., DL4KG@ISWC 2023)

- **Tasks** (§3):
  - T1: shortest path, scored by F1 over IRIs.
  - T2: fix two Turtle syntax errors. Scored by F1 over parsable,
    normalised triples, using an iterative heuristic that drops failing lines.
  - T3: generate n `foaf:Person` nodes, scored by `persons_relative_error`.
  - T4: find the person with the most incoming links.
  - T5: fact sheet to Turtle with QUDT and schema.org, scored by F1 against a
    curated reference.
  - T3 and T4 scale with a byte limit from 1,000 to 8,000 bytes (10–80
    persons).
- **Format:** Turtle only.
- **Models** (§4): gpt-4-0613, gpt-3.5-turbo-0613, claude-1.3-100k,
  Claude 2.0, GPT4All Vicuna-13B (q4_2) and GPT4All Falcon (q4_0).
  20 runs per configuration.
- **Results:** given only as box plots and mean plots (Fig. 1, p.7; Fig. 2,
  p.8). There are no numeric tables.
  - Claude 2.0 is perfect on T1.
  - GPT-3.5 often claims the Turtle is already correct (many F1 = 0 on T2).
  - Claude 2.0 adds prose around its fixes, which makes the output
    unparseable.
  - At large n, models write ellipses such as "continues with 70+ more
    persons".
  - On T4, models often confuse incoming and outgoing links.
- **Main finding** (§5): models do not consistently return plain Turtle even
  when asked to.
- **Limits:** one format, small tasks, old models, numbers only in figures.

### P4 The answer path and the grounding instruction (Canedo, arXiv 2609.10237, Sep 2026)

- **Task:** question answering over 50-triple oracle subgraphs built from
  gold SPARQL. 125 Wikidata questions: 82 from LC-QuAD 2.0 (1–2 hops) and 43
  from QALD-10 (3 or more hops). Depth is aliased with the benchmark.
  16 experiments, 30,841 trials (§III-A, Table II).
- **Formats (7):** prose, pipe-delimited table, Turtle, N-Triples, Cypher,
  JSON-LD and RDF/XML. Mean tokens per 50 triples (Table III): prose 644,
  RDF/XML 1,508, JSON-LD 1,642, N-Triples 2,383.
- **Models** (§III-B): Claude Sonnet 4.6, Claude Haiku 4.5, GPT-5,
  GPT-5 Mini, Gemini 2.5 Pro, Gemini 2.5 Flash. Temperature 0.
- **Metrics** (§III-E):
  - answer token-F1, with normalisation, an alias table and bipartite
    matching;
  - evidence faithfulness: the share of cited triples that match the
    subgraph;
  - 95 % bootstrap confidence intervals.
- **Format results** (§VII-A, Fig. 4, Table II row 7; 5,250 trials):
  - The top five formats (prose, table, Turtle, N-Triples, Cypher) score
    F1 0.580–0.589. JSON-LD scores 0.503 and RDF/XML 0.495.
  - The spread across formats is 0.234 at 1 hop and 0.036 at 3 hops.
  - The two bottom formats are exactly the two that show only P-numbers and
    no labels. Among the label-bearing formats, the 1-hop spread is 0.021, so
    syntax is aliased with predicate naming.
  - Mid-tier models have a spread of 0.160, frontier models 0.062
    (ratio 2.6).
- **Faithfulness:**
  - The average is 0.85: prose 0.902, table 0.907, RDF/XML 0.798.
  - RDF/XML's hallucination rate is 0.202, against 0.098 for prose.
  - Turtle has the highest F1 (0.589) and the lowest faithfulness (0.796).
  - A scorer defect gave Cypher 0.686. After the fix, it scores 0.839.
- **Other results:**
  - With no facts, the grounding instruction drops F1 from 0.299 to 0.035
    (a factor of 8.63).
  - Precision sweep: +0.003.
  - Chain-of-thought hurts (Table II row 12).
  - Triple order has no effect.
- **Limits** (§IX): depth aliased with benchmark; a format-sensitive scorer
  not validated across formats; contamination (Wikidata); coverage falls with
  depth; the vocabulary-versus-syntax ablation was not run.

### P5 Beyond statistical parroting: hard-coding truth via ontologies (Babaei Giglou et al., RAGE-KG@ISWC 2025)

- **Task:** answer competency questions about the Pizza ontology (100
  classes, 8 object properties, 800 axioms), with the ontology placed in the
  prompt.
  - 60 questions were written; 9 flawed ones were removed, leaving 51
    (Table 1, p.6).
  - Categories: CARD 4, DISJ 11, IND 7, LOGIC 6, PROP 9, SUB 14.
- **Formats:** RDF/XML, Manchester, OWL Functional and Turtle, compared with
  a question-only prompt and a question-plus-domain-hint prompt. **This is
  the only assigned paper that tests Manchester or Functional syntax.**
- **Models:** Qwen2.5 0.5B, 7B and 72B Instruct; Llama 3.2-1B, 3.1-8B and
  3.3-70B Instruct.
- **Metric:** cosine similarity between the answer and the gold answer, using
  `text-embedding-3-large`. Gold answers came from two annotators plus a
  GPT-4o judge. Agreement was 48 % by similarity and 76 % by the judge.
- **Headline numbers** (Table 4, p.8; mean cosine %):

  | Model | Q | Q+Domain | RDF/XML | Manchester | Functional | Turtle |
  |---|---|---|---|---|---|---|
  | Qwen2.5-0.5B | 39.7 | 40.5 | 34.7 | 12.7 | 29.3 | 28.6 |
  | Llama-3.2-1B | 39.5 | 40.6 | 44.3 | **44.8** | 44.3 | 43.4 |
  | Qwen2.5-7B | 43.8 | 45.1 | **57.1** | 52.9 | 51.4 | 53.3 |
  | Llama-3.1-8B | 44.2 | 44.9 | **54.2** | 50.1 | 52.2 | 52.1 |
  | Qwen2.5-72B | 45.7 | 45.4 | **60.3** | 56.9 | 50.4 | 57.2 |
  | Llama-3.3-70B | 46.4 | 45.7 | **55.2** | 48.1 | 39.7 | 46.8 |

  - RDF/XML is best for 5 of the 6 models.
  - Functional syntax is worst among the four ontology formats for Llama-3.3-70B
    (39.7) and Qwen2.5-72B (50.4), and Manchester is worst for Qwen2.5-0.5B (12.7).
  - Table 5 (p.9): with RDF/XML, IND rises from 51.2 to 82.3 for Qwen2.5-7B,
    and LOGIC falls from 46.2 to 36.0 for Llama-3.3-70B.
- **Limits:** 51 questions on one toy ontology that is well represented in
  pretraining data. The embedding-cosine metric cannot see syntax or logical
  errors. No significance tests. Reading only.

### P6 Open Ontologies (Rovai, arXiv 2605.09184, May 2026)

- **System:** a Rust MCP server. It has an Oxigraph SPARQL store, OWL-RL
  forward chaining with a partial SHIQ tableaux, a SHACL validator, a
  pattern enforcer and plan/apply/drift lifecycle tools.
- **Model:** Claude Opus 4 (`claude-opus-4-20250514`), default temperature,
  **single run** (§4, p.3).
- **Headline numbers** (Table 3, p.5): on OntoAxiom (9 ontologies, 3,042
  ground-truth axioms), F1 is:

  | Condition | Input | F1 |
  |---|---|---|
  | B: LLM only | name lists | 0.431 |
  | D: LLM plus the raw OWL (Turtle) file | file in context | 0.323 |
  | C: LLM plus MCP tools | file via SPARQL | 0.717 |

- **Why D does worse** (p.5): domain extraction scores F1 0.0 on 4 of the 9
  ontologies. Property IRIs are confused with class IRIs, language tags cause
  mismatches, and multi-line axiom blocks are missed.
  - Per ontology under D: NordStream 0.692, FOAF 0.647, GoodRelations 0.632,
    but Time 0.087, Pizza 0.154, ERA 0.058.
- **Other results:** OAEI Anatomy alignment F1 0.832 (Table 1, p.4);
  Conference 0.438.
- **Limits** (§7): a single run; Claude only. Condition D used sub-agents
  reading the file with a Read tool, not a controlled prompt. Single
  developer.

### P7 AAAI "well-written KGs": not read

See §1. No content.

### P8 DatalogBench (Li et al., arXiv 2609.37233v2, Nov 2026)

- **Task:** 136 text-to-Datalog tasks in the Soufflé 2.5 dialect. Sources:
  Soufflé, EGS, GenSynth and CodeFuse-Query.
  - 4 domains: program analysis 47, graph analytics 33, formal reasoning 29,
    knowledge discovery 27.
  - 78 tasks are recursive; 59 need auxiliary predicates.
  - Each task has 1 demonstration instance plus 1–7 held-out evaluation
    variants (251 in total).
  - The oracle kills 94.7 % of mutants (1,440 of 1,521) (§4.3).
- **Models** (Table 4, p.17): gpt-5.6-sol, claude-opus-5, gemini-3.8-flash,
  deepseek-v4-pro, and deepseek-v4-flash with thinking (FT) and without (FNT).
- **Agents:** Codex CLI with GPT 5.6 Sol, and Claude Code with Claude Opus 5.
  The first 4 turns count. After each turn, the agent sees the compile error
  or a bounded sample of differing tuples on the demonstration instance.
- **Statistics:** 3 runs; task-level bootstrap with 10,000 resamples;
  sign-flip tests.
- **Metrics:** Compile Pass (CP); Exact Match (EX) on all held-out variants;
  EX†, a diagnostic that also credits programs fixed by synthesising missing
  declarations only.
- **Headline numbers** (Table 2, p.7; zero-shot, signatures only):

  | Model | CP | EX | EX† |
  |---|---|---|---|
  | GPT 5.6 Sol | 74.3 | 53.2 | 59.8 |
  | Claude Opus 5 | 85.5 | 64.2 | 64.2 |
  | Gemini 3.8 Flash | 87.5 | 65.7 | 69.9 |
  | DeepSeek V4 Pro | 62.5 | 45.6 | 54.7 |
  | DeepSeek V4 FT | 60.0 | 45.3 | 57.1 |
  | DeepSeek V4 FNT | 67.9 | 43.4 | 43.4 |

  - Mean EX is 52.9 with signatures and 54.9 with descriptions. The best
    direct result is Claude Opus 5 with one input–output example: 75.7.
- **Effect of examples** (§6.1):
  - One input–output example adds 6.9 points (95 % CI [3.1, 10.6]).
  - Descriptions add 1.4 points (CI [−0.1, 3.0]), which is not significant.
  - A second example adds 1.7 points (CI [−1.5, 4.9]), also not significant
    (Table 5, p.18).
- **Agents** (Table 3, p.8): Codex reaches EX 83.1 and Claude Code 86.8.
  - Compile failures per run fall from 35.0 to 0.3 and from 19.7 to 0.3.
  - Programs that compile but are wrong fall only from 28.7 to 22.7 and from
    29.0 to 17.0.
  - The held-out variants reject 16.7 and 15.0 candidates per run that were
    exact on the demonstration instance, which shows overfitting to the
    feedback instance.
- **Failures** (§6.3 p.8; Table 12, p.31):
  - Of 9,792 direct runs: 27.2 % fail to compile, 14.8 % give wrong output,
    0.8 % time out.
  - Of the 2,665 compile failures: undeclared auxiliary predicate 37.0 %,
    untypable auxiliary rule 16.7 %, constant of the wrong type 12.1 %,
    aggregate in a rule head 9.3 %, `not` instead of `!` 5.2 %, reserved word
    4.3 %, ungrounded variable 3.7 %, negation that cannot be stratified
    2.1 %.
  - Exact match on recursive tasks is 23.5–51.3, against 67.8–85.1 on
    non-recursive ones.
- **Limits:** one dialect only (Soufflé); the oracle is bounded by mutation
  analysis; agent feedback uses a single demonstration instance.

### P9 ASPBench (arXiv 2507.19749v1)

- **Tasks** (§3.3, §4.5): 1,000 samples each, plus 47 real-world programs
  (RealP):
  - ASE, entailment: true / false / unknown, scored by macro-F1;
  - ASV, answer-set verification: negatives made by flipping a negation,
    deleting a fact, or adding a fact with changed constants or a changed
    predicate; scored by macro-F1;
  - ASC, answer-set computation: exact match against any gold answer set.
- **Representations:** symbolic ASP versus a text description, and predicate
  naming P-style (`P1`, `P2`) versus RanW (random ConceptNet words) versus
  RelW (related ConceptNet words).
- **Models** (§5.2):
  - General: qwen2.5-7b and 14b, glm-4-flash, gpt-4o-mini, gpt-4o, a Claude
    Haiku model, deepseek-v3, gemini-2.5-flash without thinking. The text
    says claude-3-haiku and Table 4 says claude-3.5-haiku; the paper is
    inconsistent.
  - Reasoning: qwen3-8b and 14b, o3-mini, o4-mini, deepseek-r1,
    gemini-2.5-flash with thinking.
  - All models use the same prompt. Output format is not restricted;
    gpt-4o-mini converts raw output to JSON for scoring.
- **Headline numbers** (Table 4, average row):

  | Task | Sym | Tex | P-style | RanW | RelW | RealP |
  |---|---|---|---|---|---|---|
  | ASE F1 | 0.672 | 0.704 | 0.665 | 0.700 | 0.696 | – |
  | ASV F1 | 0.645 | 0.649 | 0.644 | 0.641 | 0.652 | 0.576 |
  | ASC EM | 0.240 | 0.224 | 0.223 | 0.247 | 0.226 | 0.086 |

  - Best scores: ASE, o3-mini 0.982 (Sym); ASC, deepseek-r1 0.817 (Sym).
- **Error analysis** (§5.4):
  - Models predict "unknown" 47.2 % of the time, although only 26.6 % of
    labels are unknown: a risk-averse bias.
  - Answer sets with one fact deleted are misjudged about as often as correct
    sets (39 % versus 41 %).
- **Effect of program class** (§5.6): positive programs raise ASC exact
  match from 19.4 to 56.1.
- **Limits:** synthetic programs; an LLM sits in the scoring path; no
  writing of programs from natural language.

### P10 OWL-SDA (Van de Wynckel and De Roock, SEMANTiCS 2026 posters and demos)

- **Task:** generate synthetic RDF instances from an OWL ontology and SHACL
  shapes.
  - Worker agents each handle a few shapes; a supervisor coordinates; a
    reviewer checks the final graph.
  - Workers add and remove triples in an in-memory store instead of
    editing Turtle text. The reason given (§3, p.2): "direct Turtle editing
    by agents produced syntax errors and duplicate triples, while delayed
    validation caused an accumulation of violations".
  - SHACL validation runs continuously as the feedback loop.
  - The reviewer catches output that passes SHACL but is still wrong:
    implausible combinations, invented vocabulary, or a URI scheme that
    differs from the ontology's (SHACL did not catch the last one).
- **Models** (§4): gpt-5-mini workers, a gpt-5.4 supervisor, a
  claude-4.6-sonnet reviewer.
- **Evaluation:** exploratory, on two ontologies: IED-IEPR (rich
  constraints) and OpenCareOntology (sparse). Fig. 3 reports duration,
  triples and tokens per iteration. There is no accuracy metric, no baseline
  and no statistics.
- **Finding:** richer constraints lead to faster convergence and more
  informative instances.
- **Limits:** qualitative only; one model combination.

### P11 OA-RAG (Yang, Chen, Gao, arXiv 2610.36335, Oct 2026)

- **Task:** question answering over OWL EL+ ontologies (GO, FoodOn,
  SNOMED CT), in three tests:
  - Test 1, formal reasoning: 1,500 questions. Multiple-choice items are
    made by masking A, r or B in an entailed axiom A ⊑ ∃r.B. Each has 6
    options, 1–3 of them correct, all verified by a reasoner. Open
    questions have 2 or more conditions.
  - Test 2, ontology-grounded: 1,477 questions on revised ontologies, where
    the existential restrictions were moved into natural-language
    definitions.
  - Test 3: 6,781 medical QA items (PubMedQA, MedQA, MedMCQA, USMLE).
- **System:** a ReAct agent with a SPARQL tool over the ontology, plus
  name-suggestion repair. Each answer reports a grounding level: entailed,
  supported, related or unrelated.
- **Models:** Llama-3-8B-Instruct and Qwen3.5-9B. Every method gets an
  8,192-token context.
- **Metric** (§6.1, p.7): a multiple-choice item is correct only if the
  predicted option set exactly equals the gold set. An open question is
  correct if the answer is non-empty and entirely correct.
- **Headline numbers** (Table 1, p.6):
  - OA-RAG averages 50.5 with Llama and 68.1 with Qwen.
  - Test 1 (MCQ / OQ): base Qwen 56.4 / 8.3, OA-RAG 79.9 / 62.0.
  - Test 1 with Llama: base 45.1 / 7.8, OA-RAG 62.0 / 45.0.
  - On Test 3, OA-RAG uses 9.7k tokens per question, against 96.7k for
    i-MedRAG with a 262k context.
- **Grounding levels:** with Qwen on Test 3, 94.9 % of entailed answers and
  82.1 % of supported answers are correct, against 72.1 % for the rest.
- **Limits:** two small models. The model never reads a serialization; it
  sees SPARQL results and verbalisations.

### P12 NeOn-GPT (Fathallah et al.; read from the open versions)

- **(a) ESWC 2024 version:**
  - The pipeline follows the NeOn steps, writes Turtle, then runs repair
    loops fed by RDFLib syntax errors, HermiT inconsistency messages and
    OOPS! pitfalls.
  - GPT-3.5 was chosen over Llama and PaLM in a zero-shot pilot.
  - Turtle was chosen "after initial experiments with Owl syntax generated
    ontologies with syntactical errors" (§5, p.6).
  - Wine ontology only. Table 1 (p.7), gold versus generated: axioms 911
    versus 387, logical axioms 657 versus 139, classes 77 versus 39.
  - Generated class expressions use subsumption only, with no conjunction or
    disjunction.
- **(b) Semantic Web journal extension:**
  - Models: GPT-4o, mistral-large, llama-4-maverick-17B-128E-Instruct and
    deepseek-v3.2-exp, on 4 domains. One generation per model and domain
    (16 ontologies).
  - Turtle was chosen because "OWL/XML and RDF/XML led to frequent
    syntactical errors" (§3.1.5, p.14). Output goes between
    `###start turtle###` delimiters.
  - Repair loops: an RDFLib diagnostic plus the failing fragment, at most 25
    attempts; HermiT, Pellet and ROBOT explanations, at most 25; OOPS!
    critical pitfalls, at most 25.
  - Table 5 (p.38), before and after verification: syntax errors per
    ontology 0–14 before and 0 after (Llama-4: 11, 12, 14, 3); 7 of 16
    ontologies inconsistent before and 0 after; critical pitfalls in 13 of 16
    before and 0 after.
  - Lexical scoring uses exact matches plus Jaro–Winkler ≥ 0.8; semantic
    scoring uses sentence-transformer similarity, mostly 0.5–0.8.
- **Limits:** a single run; Turtle only; the number of repair rounds needed
  is not reported.

### A1 [added] OntoAxiom (Bakker et al., arXiv 2512.05594; cited by P6)

- **Task:** identify subclass, disjoint, subproperty, domain and range axioms
  from the names in 9 ontologies (17,118 triples, 2,771 axioms).
  - Two approaches: Direct (all axioms at once) versus Axiom-by-Axiom (AbA).
  - Zero-, one- and five-shot.
  - Temperature 0.2; 3 runs.
- **Models** (Table 4, p.10): Qwen2.5-Coder-14B, Qwen3-30B-A3B,
  Llama-3.3-70B, Mistral-Small-3.1, deepseek-r1:32b, GPT-4o-2024-08-06,
  GPT-4o-mini, GPT-4.1, GPT-4.1-mini, o1-2024-12-17, o1-mini and o4-mini.
- **F1 by axiom type** (Table 5, p.12): subclass 0.359, subproperty 0.106,
  disjoint 0.095, domain 0.038, range 0.030.
- **F1 by approach and shots** (Table 7, p.13): Direct 0.122 / 0.122 / 0.126
  and AbA 0.124 / 0.130 / 0.126 for zero / one / five shots. **The number of
  shots barely matters.**
- **F1 by model** (Table 9, p.13): o1 0.197 (the text says 0.164; the paper
  is inconsistent), o4-mini 0.190, GPT-4.1 0.176.

### A2 [added] Large Language Model for OWL Proofs (Yang, Chen, Sattler, arXiv 2601.12444; cited by P10)

- **Task:** build proofs over OWL EL: extract the justification, simplify it,
  derive the conclusion, and judge whether the premises are complete. Data:
  SNOMED CT (350 conclusions), FoodOn and GO-Plus (70 each).
- **Models:** DeepSeek-R1-Distill (Qwen-32B, Qwen-8B, Llama-8B), Qwen3-32B
  and 8B, Qwen2.5-32B, Magistral-Small-2506, GPT-o4-mini. Temperature 0;
  at most 5,000 output tokens.
- **Metrics:** a Format Correctness Rate (the three required sections are
  present), and weighted metrics equal to format correctness × metric (§5.2).
- **Format result** (§6.2.2, Table 2, p.8): axioms written in natural
  language instead of DL notation lose less than 8 %, and raising the token
  limit changes less than 2 %. The authors conclude that "logical complexity,
  rather than representation format … is the dominant factor".

## 3. What the prior work agrees on

1. **The format effect is real but small once reasoning dominates. It is
   larger for weaker models.**
   - P4: the spread is 0.234 at 1 hop and 0.036 at 3 hops; it is 2.6 times
     larger for mid-tier models.
   - P2: "no clear task-overarching preference".
   - P1: mostly no significant difference between Turtle and JSON-LD.
   - A2: less than an 8 % drop from DL notation to natural language.
   - P5 shows a large spread for small open models (Qwen2.5-0.5B: 12.7 to
     34.7).
2. **Naming is confounded with syntax.** Opaque identifiers hurt: P-numbers
   in P4 and P-style predicates in ASPBench. Every format comparison we
   design has to hold labels constant.
3. **XML-based OWL syntaxes hurt generation but not necessarily reading.**
   - NeOn-GPT (a) and (b) moved to Turtle because OWL syntax, OWL/XML and
     RDF/XML produced syntax errors.
   - Yet in reading tasks, RDF/XML was the best of four formats in P5 and the
     best on two tasks in P2.
   - The direction of the format effect therefore depends on the task, so
     generation and reading must be measured separately.
4. **Checker feedback removes syntax and compile errors, not semantic
   errors.**
   - DatalogBench: compile failures fall to 0.3 per run, but compiled-but-wrong
     programs only fall from 28.7 to 22.7 and from 29.0 to 17.0.
   - NeOn-GPT Table 5: syntax errors and inconsistencies fall to 0.
   - P2: little difference between the first and the last answer.
5. **Structured tool access beats reading raw serialization** (P6: 0.717
   versus 0.323). Editing a triple store beats editing text (P10).
6. **Output-contract violations are a major error source:** prose around the
   code, markdown fences, ellipses (P3, P1 Fig. 3).
7. **One worked example helps; more do not.** DatalogBench: +6.9 points for
   one, +1.7 (not significant) for a second. OntoAxiom: changing the shot
   count moves F1 by at most 0.008.

## 4. Mapping prior tasks and metrics to our study

| Prior task (paper) | Our task | Prior metric | Our metric |
|---|---|---|---|
| TurtleSampleGeneration, FactExtractStatic (P1, P3); NeOn-GPT draft (P12); OntoAxiom axiom identification (A1) | **T1 generation** | parsableSyntax; triple F1 against a reference; persons_relative_error; axiom F1 per type | syntax pass rate; semantic accuracy (canonical quad or axiom F1 and exact match); axiom over/under-generation; out-of-scope rate |
| RdfSyntaxFixList (P1), TurtleErrorsStatic (P3): "change as few characters as necessary" | **T2 diff edit** (closest analogue) | strSimilarity, contentF1, combined score | edit locality (line and quad diff size); ID stability (graph digest of unchanged parts); semantic accuracy |
| ASE three-valued entailment (P9); OA-RAG Test 1 MCQ and OQ (P11); OWL proofs extraction (A2); Pizza CARD/DISJ/SUB questions (P5) | **T3 entailment** | macro-F1; exact set match; Jaccard; cosine (P5) | semantic accuracy (exact label or set); reasoning error class |
| NeOn-GPT OOPS!/HermiT loops (P12); OWL-SDA SHACL loop (P10); RdfSyntaxFix feedback rounds (P1) | **T4 SHACL repair** | errors before/after (counts); none for rounds | SHACL conformance; repairs to converge; edit locality; out-of-scope rate |
| Sparql2Answer, Text2Answer, Text2Sparql (P1, P2); KGQA (P4); OA-RAG SPARQL tool (P11) | **T5 SPARQL/BGP query** | answerParse; result-set f1; trimF1; answer token-F1 | syntax pass; result-set exact match and F1 |
| DatalogBench (P8); ASC answer-set computation (P9) | **T6 rule writing** (and rule reading, via ASE/ASV) | CP; EX on held-out inputs; EM | syntax pass (≈ CP); semantic accuracy on held-out data (≈ EX); error taxonomy |
| RdfConnectionExplain, RdfFriendCount (P1, P2, P3); KGQA (P4); Pizza QA (P5); OntoAxiom condition D (P6) | **T7 reading** | listTrimF1; f1; answer F1 plus faithfulness; cosine | semantic accuracy; IRI confusion rate; faithfulness (cited facts exist in the input) |
| Feedback rounds: ≤ 3 (P1), last of ≤ 2 retries (P2), 4 agent turns (P8), ≤ 25 per checker (P12) | **checker loop, ≤ 5 repairs** | last-round score; before/after counts | repairs to converge; score at rounds 0, 1, 3 and 5 |
| Token length per serialization (P4 Table III); tokens per question (P11) | all | input tokens; total tokens | total tokens (input plus output over the loop) |
| DatalogBench compile-failure classes (P8 Table 12); P6 IRI/class confusion and language tags; P1 seeded error types | all | — | error taxonomy: syntax / IRI confusion / type-literal / axiom over-under / reasoning |

## 5. Gaps our study fills

1. **Format coverage.** No prior paper compares more than 7 formats. None
   includes CLIF, OBO, LinkML, EDN, Datalog as an ontology carrier, or any
   Mithril form. N-Quads appears only as N-Triples. Markdown appears only
   indirectly, as P4's prose and pipe tables.
2. **Manchester and Functional syntax** appear only in P5, only for reading,
   only on Pizza, and only scored by embedding cosine. Nobody has measured
   generating or editing in them.
3. **Cross-format generation** is reported only as anecdotes (NeOn-GPT moving
   to Turtle). No controlled syntax-pass or accuracy table exists by format
   for T1.
4. **Diff editing (T2), edit locality and ID stability** are not measured
   anywhere. The closest proxy is strSimilarity in the RdfSyntaxFix task.
5. **SHACL repair (T4)** has no quantitative benchmark. OWL-SDA is
   exploratory.
6. **Repairs to converge** are not reported by any paper. P1 and P2 report the
   last answer, and NeOn-GPT reports before and after.
7. **Token cost by format** is measured only for input length (P4). No paper
   reports total tokens over a repair loop.
8. **The confound between vocabulary and syntax** is noted (P4, P9) but never
   isolated by a factorial design.
9. **Rules over ontology data.** DatalogBench covers Soufflé on program
   analysis and graph tasks, not rules over an ontology's vocabulary. No paper
   compares writing rules across formats.
10. **Out-of-scope or invented vocabulary** is reported only qualitatively
    (P6, P10).
11. **Design weaknesses we can avoid:** single runs (P6, P12); LLM or
    embedding judges in the scoring path (P5, P9); a scorer not validated per
    format (P4 §IX); contaminated toy ontologies (Pizza, Wine, FOAF).

## 6. Recommendations

These recommendations keep our study comparable with the prior work.

### 6.1 Task wording

- **Use one template for all 15 conditions.** Only the grammar card, the
  worked example and the payload should change. Do not tune prompts for a
  particular model (P1 §3.4; P2 §3).
- **State the output contract word for word, as P1 does:** "Answer with
  exactly one fenced code block containing the `<format>` document, and no
  other text." Score `brevity` separately so that contract violations do not
  hide inside the syntax rate (P1, P3).
- **For T2 and T4, add P1's locality clause:** "change as few characters as
  necessary".
- **Hold the vocabulary constant across formats.** Use the same IRIs, local
  names and `rdfs:label` values in every format, so that P4's P-number alias
  cannot occur.
  - Add a small ablation, opaque IDs versus labelled IDs, on 2–3 formats
    (Turtle, Manchester, M-v2c). That makes our results comparable with P4
    and P9 and separates naming from syntax.
- **For T3, use the three labels of P9 (entailed / not entailed / unknown).**
  Report the rate of "unknown" predictions, because P9 found a risk-averse
  bias toward it.
  - For multi-answer items, follow P11: mask a component of an entailed
    axiom, verify every option with a reasoner, and require an exact set
    match.
- **Use a private or synthetic ontology and keep the test set encrypted at
  rest** (P1's encrypted task data). Pizza, Wine and FOAF are in training data
  (P4 §IX, P5).

### 6.2 Prompt structure

- **Grammar summary.** No prior paper varies grammar-card length, so this is
  a free design choice. Recommendation:
  - one card per format with a fixed token budget (≤ 400 tokens under a
    single reference tokenizer, with the count recorded);
  - the same sections in every card: lexical tokens, statement forms, IRIs
    and prefixes, literals and datatypes, comments, plus one 5–10-line
    snippet;
  - give a card to every format, including the well-known ones (Turtle,
    JSON-LD), so the conditions stay equal;
  - add a no-card ablation for Turtle, Manchester and M-v2c, to measure how
    much prior familiarity is worth.
- **Examples.** Use **exactly one** worked example per task type and format.
  - DatalogBench: one example adds 6.9 points and a second adds 1.7 (not
    significant). OntoAxiom: 0, 1 and 5 shots differ by at most 0.008.
  - Treat zero-shot as a secondary ablation on a subset. Do not use 5-shot.
- **Prompt order.** Use: task instruction, then output contract, then grammar
  card, then example, then payload.
  - Do not add a chain-of-thought instruction to the main condition. P4
    (Table II row 12) found that it hurts.
  - Do not let the strict grounding instruction differ between arms. P4 §V
    shows how that manufactures a spurious effect.
- **Feedback turn** in the checker loop:
  - send the checker's diagnostic word for word, with the line number when
    there is one (RDFLib in P1 and P12; the SHACL validation report for T4);
  - for semantic failures in T5 and T6, send a bounded sample of differing
    results, as DatalogBench does;
  - never show the held-out evaluation instance. DatalogBench's agents
    overfit the feedback instance in 15–17 candidates per run.

### 6.3 Scoring

- **Separate the syntax pass from semantic accuracy, as CP and EX do in
  DatalogBench.** Report semantic accuracy two ways:
  - as an unconditional rate, where unparseable output scores 0 (P2);
  - conditional on parsing.
- **Make semantic scores independent of the format.** Parse every answer into
  canonical quads or axioms, then compare. Our graph digest serves for exact
  match.
  - Report triple- or axiom-level F1 (P1's `contentF1`) as well as exact
    match, so that both prior conventions can be read off.
- **Report P1's composite score for T2 and T4:**
  `combined = 0.1·strSimilarity + 0.2·parse + 0.7·contentF1`.
- **Report A2's weighted metric:** format correctness × metric.
- **For T5, compute result-set exact match and P1/P2's `trimF1`.**
- **Do not use an LLM judge or embedding cosine as a primary metric** (P5,
  P9). If one is used, report it separately.
- **Validate each scorer on hand-checked samples from every format before the
  main run.** P4's Cypher faithfulness score moved from 0.686 to 0.839 after
  fixing a scorer defect.
- **Taxonomy.** Map each failure to our five classes with deterministic rules
  drawn from DatalogBench Table 12 and P6's failure list:
  - syntax: parser rejection, broken contract;
  - IRI confusion: property versus class, undeclared or misspelled prefix,
    wrong URI scheme (P10);
  - type-literal: language tag and datatype conflict (P1), constant of the
    wrong type (P8);
  - axiom over/under-generation;
  - reasoning.

### 6.4 Loop protocol and statistics

- **Loop:** allow at most 5 repairs. Report the score at rounds 0, 1, 3
  and 5. Round 3 matches P1's maximum of 3 rounds, and the last-answer
  convention matches P2.
- **Runs:** use temperature 0 where the API allows it (P4, A2), and at least
  3 runs per cell (DatalogBench). Use more runs for cheaper models; P1 used
  20–50.
- **Confidence intervals:** task-level bootstrap with 10,000 resamples, plus
  paired sign-flip tests between formats (DatalogBench).
- **Group tests:** Kruskal–Wallis with Dunn–Bonferroni across formats (P2),
  and two-sided t-tests for pairwise preferences (P1 Table 3).
- **Model overlap with prior work**, so that results can be anchored:
  - frontier: Claude Opus 5, GPT 5.6 Sol, Gemini 3.8 Flash (DatalogBench);
  - mid tier: Claude Sonnet 4.6, Claude Haiku 4.5, GPT-5 Mini (P4);
  - open: Qwen2.5-7B and -72B, Llama-3.3-70B (P2, P5, A1).
- **Include at least one mid-tier or small model.** The format effects are
  about 2.6 times larger there (P4) and largest for small open models (P5).
- **Tokens:** report input, output and total tokens per item and over the
  loop, with the tokenizer named (P4 Table III; P11).

## 7. Sources

Fetched full texts:

- P1 LLM-KG-Bench 3.0 — https://arxiv.org/pdf/2505.13098
- P2 Scaling laws for KGE tasks — https://arxiv.org/pdf/2505.16276
- P3 How well do LLMs speak Turtle? — https://arxiv.org/pdf/2309.17122
- P4 Answer path and grounding instruction — https://arxiv.org/html/2609.10237
- P5 Hard-coding truth via ontologies — https://ceur-ws.org/Vol-4079/paper10.pdf
- P6 Open Ontologies — https://arxiv.org/pdf/2605.09184
- P8 DatalogBench — https://arxiv.org/pdf/2609.37233
- P9 ASPBench — https://arxiv.org/html/2507.19749v1
- P10 OWL-SDA — https://ceur-ws.org/Vol-4293/paper44.pdf
- P11 OA-RAG — https://arxiv.org/pdf/2610.36335
- P12a NeOn-GPT (ESWC 2024) — https://zenodo.org/records/11221931
- P12b NeOn-GPT extended (SWJ) — https://semantic-web-journal.net/system/files/swj4014.pdf
- A1 [added] OntoAxiom — https://arxiv.org/pdf/2512.05594
- A2 [added] LLM for OWL Proofs — https://arxiv.org/pdf/2601.12444

Not fetched:

- P7 — https://ojs.aaai.org/index.php/AAAI/article/view/30502/32636 (bot check)
- P12 at the given URL — https://eprints.soton.ac.uk/511839/1/neon_gpt_2_final.pdf
  (HTTP 401 JavaScript challenge)

Cited in the papers above and relevant, but not read here; candidates for
Phase 0-B:

- Fatemi et al., "Talk like a graph": graph encodings (P4 [4]).
- Sui et al.: table formats (P4 [5]).
- Damiano and Orciuoli, "Evaluating LLMs on OWL Lite Reasoning",
  KG-NeSy@SEMANTiCS 2025 (P10 [4]).

None of the papers read cites an LLM study of OBO, LinkML or CLIF.
