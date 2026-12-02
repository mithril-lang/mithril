# Ontology as Code: Executable Ontology as a Language Design Discipline

> Provenance: Orca Item 1495, activity `item1495-oac-copy`; Linear MITHRIL-2918 and MITHRIL-2960. This manuscript is a source draft for review. It is not a claim of external publication.

## Abstract and research question

An ontology can specify the nouns, relations, constraints, and actions of an information system while remaining disconnected from the program that performs those actions. The resulting gap is both operational and evidentiary: a generated client may make the vocabulary convenient, but it does not by itself establish which checked program ran, which constraints admitted it, or which content-addressed record a later reader can verify. This paper treats Ontology as Code as a language-design discipline rather than a code-generation convenience. The research question is whether an authored ontology source, an explicit intermediate representation, a generated interoperability projection, and content-addressed execution evidence can reduce ontology/code drift without conflating declarative graph semantics with executable program semantics.

The proposed object of study is Mithril's pipeline. `.mts`/OSDK is the authored ontology source. The compiler constructs IR and `.mith` is a generated, round-trippable interoperability projection. RDF, OWL, SHACL, and SPARQL remain responsible for graph representation, entailment, validation, and query. Checked program execution uses typed Kotoba/Osaho IR and lowers through Amu to a backend. Receipts hash the actual inputs and outputs of bounded semantic steps, while Definition CIDs identify alpha-normalized checked definitions and dataset CIDs accompany canonical RDF graph digests. The paper presents this as a design argument with source-level implementation evidence, not as a completed empirical evaluation.

## 1. Introduction: ontology/code drift and the runtime record

Ontology-as-code systems move domain definitions out of a point-and-click ontology manager and into versioned source. Palantir describes this beta model for OSDK and SuperRepo [@palantir-community](#palantir-community): TypeScript definitions of object types, interfaces, actions, and other entities are compiled and materialized, and SDK bindings are generated from those definitions [@palantir-superrepo](#palantir-superrepo). The benefit is visible in review, testing, dependency management, and editor support. A source file can be diffed, a type checker can reject a broken reference, and an SDK can be regenerated whenever the definition changes [@palantir-oac](#palantir-oac).

Generated SDKs alone do not close the runtime record. First, a generated client is a projection of ontology metadata into a host language. Its type declarations can describe callable APIs without saying how a program was checked or which backend executed it. Second, an ontology manager or service remains an external authority for materialization in some systems; repository source can agree with itself while deployed state waits for a publish, import, or platform workflow. Third, graph constraints and program behavior are different semantic layers. RDF describes statements, OWL supports entailment, SHACL validates graph shapes, and SPARQL queries graphs [@rdf11](#rdf11). None of those standards by itself specifies the complete execution semantics of an application language.

Mithril starts from that separation. It treats ontology code as an engineering artifact with a source form, a checked intermediate form, an interoperability output, and an evidence trail. This is closer to a language toolchain than to a schema exporter. The design question is not how much behavior can be hidden inside generated types. It is which meaning belongs to the graph layer, which meaning belongs to checked execution, and how the boundary is made explicit enough to inspect.

## 2. OSDK Ontology as Code and `.mts` as authored source

Palantir's public OSDK documentation defines Ontology as Code as a pro-code way to define ontology entities in a SuperRepo. It states that TypeScript definitions for object types, interfaces, actions, and other entities are compiled and materialized into real entities, and that the definitions are the source of truth for those entities [@palantir-superrepo](#palantir-superrepo). Its OSDK Ontology as code page describes `@osdk/maker` as validating definitions, compiling them to an Ontology IR, and using `@osdk/vite-plugin-oac` to generate an SDK and local mock server [@palantir-oac](#palantir-oac). The same page marks every ontology-as-code package as pre-1.0 and experimental, with possible changes to definitions, CLI flags, and IR format [@palantir-oac](#palantir-oac).

That explicit IR is the important structural precedent for this work. A generated SDK is a consumer-facing projection. The IR is the compiler boundary where declarations can be checked, transformed, pinned, and examined before they become executable or materialized. Mithril adopts the division of responsibilities while making its own source and generated projection distinct:

```text
.mts / OSDK definition          authored ontology source
       |
       v
compile IR                      checked, versioned boundary
       |
       +--> runtime / tooling
       |
       +--> .mith                  generated interoperability projection
```

`.mts` is authored source because it is where the ontology is defined and reviewed. `.mith` is generated because it is produced from the authored graph through the pinned compiler projection, not because it is disposable. It is round-trippable: Mithril Form and JSON-LD are distinct representations that can denote the same canonical RDF dataset, and the compiler tests compare Form and JSON-LD applications with the same library and expect the same compiled artifact and graph digest [@mithril-form-tests](#mithril-form-tests). This supports an interoperability projection for Lisp-familiar readers and graph-native tooling without making the projection the authoritative runtime IR.

The Mithril implementation currently names this cross-surface position as follows:

> Mithril is an Ontology as Code language whose executable ontology runtime uses typed, Kotoba-shaped S-expressions familiar to Lisp programmers; .mts/OSDK is the authored source and .mith is the generated interoperability projection.

This sentence is a product and documentation boundary, not a substitute for an executed conformance suite. The remaining sections distinguish implemented evidence from claims that the current pre-1.0 work is intended to evaluate.

## 3. Mithril language design

### 3.1 Typed, Kotoba-shaped S-expressions

The Mithril Form reader accepts one tagged S-expression and lowers it to an inert JSON-LD document. Its declared media type is `application/vnd.mithril.form`, and its version marker is `mithril.form/v1` [@mithril-form](#mithril-form). The module surface uses exact keyword fields and tagged nodes such as `mithril/module`, `mithril/function`, `mithril/literal`, `mithril/call`, `mithril/local`, `mithril/if`, `mithril/let`, and `mithril/sequence` [@mithril-form](#mithril-form). The surface is Kotoba-shaped because nested lists, symbols, vectors, booleans, and explicit tags carry the structure. It does not inherit a host evaluator.

Forms are inert data. The reader lowers the same pinned JSON-LD model and does not evaluate the form or resolve a host namespace [@mithril-form](#mithril-form). This distinction is part of the language contract: source text has semantic conversion, but source text is not executable host code. The module checker separately validates signatures, calls, locals, literals, exports, return types, and deterministic checked IR [@mithril-module](#mithril-module).

### 3.2 An inert, fail-closed Form reader

The reader's refusal list is unusually concrete. It refuses reader evaluation `#=`, discard `#_`, function, var, regex, and JavaScript dispatch shorthands, quote and syntax-quote, unquote and unquote-splicing, dereference, metadata notation, and wider or malformed integer forms unless they are represented as strings where the schema permits [@mithril-form](#mithril-form). Reader conditionals are only available with the `(mithril/form:v1)` marker and an explicit feature set, and backends never re-read source to resolve them [@mithril-form-tests](#mithril-form-tests).

These refusals are not a claim that Lisp-family syntax is dangerous. They identify the exact features Mithril does not implement. Its source is familiar to Lisp programmers because programs are parenthesized, tagged symbolic forms. It is not Common Lisp, Scheme, or Clojure: there is no macro system, no host `require`, no quote or syntax-quote expansion, no reader evaluation, and no dialect-level reader compatibility [@mithril-form](#mithril-form). This boundary is also documented in the repository's language reference, which treats the Kotoba S-form grammar as the surface authority and distinguishes opt-in data-profile reader conditionals from execution [@mithril-language-reference](#mithril-language-reference).

### 3.3 Explicit identities

Mithril separates two content identities. Data artifacts retain a canonical RDF graph digest and add a dataset CID over the canonical quad list. Code definitions receive a Definition CID over the alpha-normalized checked typed IR encoded as DAG-CBOR. The compiler computes the graph digest and dataset CID from one RDFC-1.0 run [@mithril-compiler](#mithril-compiler), while the identity codec fixes CIDv1 `dag-cbor` with SHA-256 [@mithril-ipld](#mithril-ipld). Tests cover DAG-CBOR corpus bytes, exact i64 encoding boundaries, key-order and alpha-renaming stability, and the co-presence of a dataset CID with an unchanged graph digest [@mithril-ipld-tests](#mithril-ipld-tests).

Identity is intentionally scoped. A graph digest answers which data graph is denoted. A Definition CID answers which checked definition is denoted. Neither substitutes for a runtime receipt that says which operation consumed which input and produced which output. The compiler also labels a module's definition CIDs explicitly rather than leaving an unlabeled hash to be interpreted differently on each side of the boundary [@mithril-compiler](#mithril-compiler).

## 4. Executable ontology pipeline and separation of concerns

The implemented pipeline is deliberately layered:

```text
Mithril Form                     inert tagged source
  -> JSON-LD / RDF Dataset       interoperable graph projection
  -> OWL 2 RL entailment         graph semantics
  -> SPARQL algebra query        graph selection
  -> SHACL validation            bounded graph admission
  -> checked program IR          executable meaning
  -> Kotoba HIR -> Osaho         typed checked execution contract
  -> Amu -> backend              lowering and runtime artifacts
  -> receipts / CID identities   replayable evidence and naming
```

RDF provides the directed labeled graph data model [@rdf11](#rdf11). OWL 2 provides ontology semantics and entailment beyond that data model [@owl2](#owl2). SHACL provides a separate shape-validation language whose reports are not OWL entailment [@shacl](#shacl). SPARQL provides graph-pattern querying over RDF [@sparql](#sparql). Mithril uses these standards where graph meaning, query selection, or shape validation is needed. It does not put OWL inside the checked program IR, and it does not treat RDF as the program-execution IR [@mithril-readme](#mithril-readme).

The code path is a different concern. Kotoba HIR and Osaho provide typed checked executable semantics and definition identity. Amu performs backend weaving, lowering, and verified artifact generation. The two planes meet at typed compile and call actions plus content identities, which keeps a graph axiom from silently acquiring the semantics of a host-language expression [@mithril-readme](#mithril-readme). This is a language-design separation: graph semantics answer what follows from an ontology, while executable IR answers what a checked program means.

The edge semantic executor demonstrates a bounded, receipt-producing prefix. `mithril.execution/execute` materializes OWL 2 RL entailment through OaK's adapter, executes a SPARQL algebra query, validates one application node against a canonical SHACL shape, and returns one receipt per step [@mithril-execution](#mithril-execution). Each receipt includes an operation, engine, input digest, output digest, and metrics. A non-conforming node is a named refusal rather than a successful trace. The tests verify that OWL adds an entailed application type, SPARQL reads that type, SHACL reports zero violations, and the inference receipt's output digest matches a separately materialized graph [@mithril-app-tests](#mithril-app-tests).

A receipt is evidence of a bounded operation. It does not establish that a remote service accepted a write, that an SDK was republished, or that a repository change was materialized in an external ontology manager. Those are separate receipt boundaries in the OSDK/SuperRepo lifecycle [@palantir-superrepo](#palantir-superrepo).

## 5. Implementation evidence

### 5.1 Form reader and compiler/module checks

The Form implementation is in `src/mithril/form.cljc`. It declares inert forms, explicit media and version constants, a closed feature vocabulary, and failure paths for an unknown tag, unsupported value, duplicate field, unknown field, bad field arity, unsafe integer width, quote/syntax-quote/unquote, and unidentified reader dispatch [@mithril-form](#mithril-form). `test/mithril/form_test.cljc` covers module node lowering, context preservation, unknown-host-tag refusal, duplicate fields, multiple-document refusal, Form/JSON-LD graph-digest equality, OWL/RDF/SHACL compilation, version-marker provenance, native-profile reader refusals, integer width, and opt-in reader conditionals [@mithril-form-tests](#mithril-form-tests).

The module checker is in `src/mithril/module.cljc`. It reads inert source text and returns `:mithril.module/checked-v1`, with typed function signatures, checked bodies, a call graph, exports, and definition CIDs [@mithril-module](#mithril-module). Its tests exercise checked signatures and calls, recursion and shadowing, explicit primitive types, fail-closed names and exports, literal bounds, source-depth refusal, collection and expression budgets, opaque JS signatures, and rules around shadowing intrinsic names [@mithril-module-tests](#mithril-module-tests).

No numerical performance claim is made from these tests. The verifiable evidence is behavioral: named refusal cases pass, checked IR is returned, and the same Form/JSON-LD meaning yields an identical graph digest in the tested fixture.

### 5.2 OaK execution and receipts

`src/mithril/execution.cljc` defines the OWL 2 RL, SPARQL, and SHACL sequence and its receipt structure [@mithril-execution](#mithril-execution). `test/mithril/app_test.cljc` compiles the repository's application fixture, executes the bounded semantic run, checks three receipts, verifies one inserted and one queried row in the fixtures under test, and confirms that a wrong SHACL datatype becomes a named refusal [@mithril-app-tests](#mithril-app-tests). The test also confirms that the inference receipt's output digest is recomputed from the actual entailed graph rather than copied from the input.

These are source tests, not an experiment over many ontologies or a performance benchmark. They establish that the current repository contains an executable, receipt-producing semantic prefix with fail-closed validation behavior. The repository also contains broader reasoning, checkpoint, and audit mechanisms described in the language reference [@mithril-readme](#mithril-readme), but this paper only makes detailed claims about the files and tests cited here.

### 5.3 Content identities

The identity implementation and tests are in `src/mithril/ipld_identity.cljc` and `test/mithril/ipld_identity_test.cljc` [@mithril-ipld](#mithril-ipld). The tests check exact DAG-CBOR bytes against a vendored corpus, exact i64 representation, CIDv1 dag-cbor SHA-256 form, alpha-normalized Definition CID stability, recursion and callee handling, and dataset CID behavior [@mithril-ipld-tests](#mithril-ipld-tests). The compiler tests separately assert stable graph digests for Form and JSON-LD inputs [@mithril-form-tests](#mithril-form-tests).

### 5.4 M0, C0, and Item 992

The repository changes inspected for this draft do not contain a separately named C0 evaluator artifact or a retrievable M0/C0 experiment record. A local Orca journal line records that Item 992, "Implement C0 executable-mith evaluator for frozen M0," was completed on 2026-11-29, but that note is not included as measured evidence here because its source patch, test counts, and executable output are not available in this checkout. This omission is deliberate: a historical completion note is weaker than retrievable source evidence, and the manuscript must not turn an unavailable artifact into a measurement.

The current Form, checker, semantic execution, and CID tests are therefore the evidence base for this draft. A later revision can add M0/C0 replication details if the exact PR, source revision, test runner, and raw output are recovered and pinned in the manuscript.

## 6. Evaluation design and threats to validity

### 6.1 Research design

A full evaluation should compare three or more conditions on the same ontology tasks:

1. **Schema-only baseline:** ontology definitions consumed through a generated client.
2. **Generated projection:** an authored OSDK source with generated `.mith` available for graph-native inspection.
3. **Checked executable path:** the same source compiled to checked IR, executed through the bounded semantic prefix, and paired with receipts and content identities.

The outcome variables should include ontology/code drift, unsupported constructs, failed round trips, receipt verifiability, repair time after a definition change, and the fraction of runtime behavior whose input and output identities can be independently checked. A dry-run or locally valid projection should not be scored as a deployed materialization.

### 6.2 Measurement protocol

Every number in a future revision should be tied to a pinned commit and a retrievable command. Record the command, stdout/stderr summary, fixture or corpus digest, and platform. Report counts separately for parser/refusal tests, compiler tests, semantic-execution tests, identity tests, and end-to-end tasks. Do not aggregate them into a single "passing tests" claim when the runners pin different totals.

Current repository evidence supports examples of exact figures from specific test sources: module/form/compiler/identity coverage is pinned by the repository's module runner at 140 tests and 1056 assertions [@mithril-run-modules](#mithril-run-modules), and the bounded application fixture is a six-step run with three semantic receipts [@mithril-app-tests](#mithril-app-tests). These figures describe those named fixtures and suites. They do not establish ontology-wide correctness or performance.

### 6.3 Threats to validity

**Pre-1.0 OSDK dependencies.** Palantir explicitly marks its ontology-as-code packages experimental and warns that definitions, CLI flags, and IR may change [@palantir-oac](#palantir-oac). Pin versions in any reproduction and separate package behavior from Mithril's own transforms.

**Unsupported-gap collection.** A generated projection can report an unsupported construct either by refusing generation or by omitting a behavior. These outcomes are not equivalent. The test plan should collect unsupported constructs by category, preserve input location, and distinguish refusals from lossy projections. MITHRIL-2960 is the repository-facing location for this gap work.

**Local-only evidence.** Source tests establish that the implementation behaves as asserted on the tested host. They do not establish browser, external-service, or distributed execution behavior. A receipt produced locally is not a remote materialization receipt. Replication should use a clean checkout, a pinned engine, and an independent verifier where available.

**Cross-surface coverage.** README copy, generated `.mith`, JSON-LD, RDF, checked program IR, and the runtime backend are different surfaces. Coverage on one does not entail semantic agreement on the others. Round-trip tests need positive equivalence cases and explicit negative cases. The test suite should not treat a string comparison or schema-valid YAML/JSON file as proof of semantic equivalence.

**Natural-language "Lisp" comparison.** Familiarity with parenthesized forms can be assessed without claiming dialect or macro compatibility. Any user study should give participants the exact source grammar and should report macro, quote, reader-eval, and host-interop questions separately, because a reader may incorrectly infer Common Lisp or Clojure behavior from the visual shape.

**Reference and implementation lag.** Standards documents and vendor manifests change. The bibliography pins the version or access date used for claims. Repository citations name file paths and current tests, but a future release may move them. Reproduction should pin a commit rather than relying on `main`.

## 7. Related work

Executable and actionable representations have a long history. Knowledge and Action Bases combine a description-logic knowledge base with actions that update an ABox over time, explicitly separating knowledge from an action specification [@kab](#kab). Terziyan and Kaykova explore executable knowledge and executable properties that invoke data or computation on demand from linked-data graphs [@executable-reality](#executable-reality). Research on knowledge-intensive process execution connects process models, ontology reasoning, and task execution [@kip](#kip). A general audience use of “ontological coding” describes semantic relationships for software and AI, but it is a secondary/conceptual source rather than a standards or systems reference [@conceptual-coding](#conceptual-coding). These works motivate a central distinction retained here: an executable ontology needs a defined action boundary and a theory of when a graph semantic layer has authority over runtime behavior.

Lisp's own history contributes the symbolic-expression surface and recursive function formalism [@mccarthy](#mccarthy), not a required semantic identity with Mithril. Procedural reflection and linguistic metaprogramming show why the boundary between a program and its representation matters [@smith-reflection](#smith-reflection), while a deliberately inert reader takes the opposite route for untrusted ontology input. That contrast is useful: Mithril borrows parenthesized symbolic notation for a graph-native language while refusing the macro, quote, syntax-quote, reader-evaluation, and ambient host-loading facilities that would make one Lisp dialect's behavior leak into the ontology language.

Ontology engineering and software modularity contribute the concern with concept integrity, information hiding, and change propagation [@parnas](#parnas) and [@concept-centric](#concept-centric). Palantir's Ontology SDK and SuperRepo make the industrial case for source-controlled ontology definitions and generated clients [@palantir-sdk](#palantir-sdk). Open Ontology shows a broader config-as-code direction in which one typed program elaborates across platform-specific configuration [@open-ontology](#open-ontology). Mithril's research contribution is narrower: it is an open-source, Lisp-familiar, graph-semantic language runtime with a generated interoperability projection, checked execution, and content-addressed evidence. The claim to test is whether that combination improves inspectability and replayability relative to generated SDKs alone.

## 8. Conclusion

Ontology as Code is most defensible as a language-design discipline when it makes four things explicit: what is authored, what is generated, which semantic layer admits a claim, and which execution artifact records it. Mithril provides a concrete starting point. The Form reader is inert and fail-closed, module checking returns typed IR, RDF/OWL/SHACL/SPARQL retain graph semantics and admission, Kotoba/Osaho and Amu provide checked execution and lowering, and receipts and content identities make bounded operations inspectable. The Lisp comparison is a familiar syntax and an explicit non-compatibility boundary. The next step is a reproducible evaluation with pinned dependencies, unsupported constructs scored as gaps, remote materialization distinguished from local execution, and every reported number tied to a retrievable command and source revision.

## Bibliography

<a id="palantir-superrepo"></a>**Palantir Technologies. "SuperRepo: Core concepts."** Palantir Foundry documentation, accessed 2026-12-02. https://www.palantir.com/docs/foundry/superrepo/core-concepts

<a id="palantir-oac"></a>**Palantir Technologies. "Ontology as code."** Foundry OSDK documentation, accessed 2026-12-02. https://palantir.github.io/osdk-ts/ontology-as-code

<a id="palantir-sdk"></a>**Palantir Technologies. "Ontology SDK (OSDK): Overview."** Palantir Foundry documentation, accessed 2026-12-02. https://www.palantir.com/docs/foundry/ontology-sdk/overview

<a id="palantir-community"></a>**Palantir Developer Community. "Ontology as Code (Beta)."** Community discussion, accessed 2026-12-02. https://community.palantir.com/t/ontology-as-code-beta/5257

<a id="open-ontology"></a>**Open Ontology. "Configuration for every platform, checked as one program."** Project website, accessed 2026-12-02. https://open-ontology.com/

<a id="conceptual-coding"></a>**Yazar, Maksut. "What is Ontological Coding?"** Medium, 27 November 2023. Secondary/conceptual source, not a standards reference. https://medium.com/@yazarmaksut/what-is-ontological-coding-cd4ad9638cca

<a id="rdf11"></a>**W3C. "RDF 1.1 Concepts and Abstract Syntax."** W3C Recommendation, 25 February 2014. https://www.w3.org/TR/rdf11-concepts/

<a id="owl2"></a>**W3C. "OWL 2 Web Ontology Language Document Overview (Second Edition)."** W3C Recommendation, 11 December 2012. https://www.w3.org/TR/owl2-overview/

<a id="shacl"></a>**W3C. "Shapes Constraint Language (SHACL)."** W3C Recommendation, 20 July 2017. https://www.w3.org/TR/shacl/

<a id="sparql"></a>**W3C. "SPARQL 1.1 Query Language."** W3C Recommendation, 21 March 2013. https://www.w3.org/TR/sparql11-query/

<a id="mccarthy"></a>**McCarthy, John. "Recursive Functions of Symbolic Expressions and Their Computation by Machine, Part I."** *Communications of the ACM* 3(4):184–195, April 1960. https://doi.org/10.1145/367177.367199

<a id="smith-reflection"></a>**Smith, Brian Cantwell. "Reflection and Semantics in a Procedural Language."** PhD dissertation, MIT, 1982. https://dspace.mit.edu/handle/1721.1/15961

<a id="amop"></a>**Kiczales, Gregor, Jim des Rivières, and Daniel G. Bobrow. *The Art of the Metaobject Protocol*.** MIT Press, 1991. https://mitpress.mit.edu/9780262610742/the-art-of-the-metaobject-protocol/

<a id="kab"></a>**Bagheri Hariri, Babak, Diego Calvanese, Marco Montali, Giuseppe De Giacomo, Riccardo De Masellis, and Paolo Felli. "Description Logic Knowledge and Action Bases."** *Journal of Artificial Intelligence Research* 46:651–686, 2013. https://doi.org/10.1613/jair.3826

<a id="executable-reality"></a>**Terziyan, Vagan, and Olena Kaykova. "Towards ‘Executable Reality’: Business Intelligence on Top of Linked Data."** BUSTECH 2011, pp. 26–33. https://www.thinkmind.org/library/BUSTECH/BUSTECH_2011

<a id="kip"></a>**Van der Aa, Han, et al. "Execution of Knowledge-Intensive Processes by Utilizing Ontology-Based Reasoning."** *SN Computer Science* 2, article 78, 2021. https://doi.org/10.1007/s13740-021-00127-w

<a id="parnas"></a>**Parnas, David L. "On the Criteria To Be Used in Decomposing Systems into Modules."** *Communications of the ACM* 15(12):1053–1058, 1972. https://doi.org/10.1145/361598.361623

<a id="concept-centric"></a>**Wilczynski, Peter, Taylor Gregoire-Wright, and Daniel Jackson. "Concept-Centric Software Development: An Experience Report."** Onward! 2023, pp. 120–135. https://doi.org/10.1145/3622758.3622894

<a id="mithril-readme"></a>**Mithril project. `README.md`.** Accessed at the branch revision that introduces this draft. https://github.com/mithril-lang/mithril/blob/main/README.md

<a id="mithril-language-reference"></a>**Mithril project. `docs/language/README.md`.** https://github.com/mithril-lang/mithril/blob/main/docs/language/README.md

<a id="mithril-form"></a>**Mithril project. `src/mithril/form.cljc`.** https://github.com/mithril-lang/mithril/blob/main/src/mithril/form.cljc

<a id="mithril-form-tests"></a>**Mithril project. `test/mithril/form_test.cljc`.** https://github.com/mithril-lang/mithril/blob/main/test/mithril/form_test.cljc

<a id="mithril-module"></a>**Mithril project. `src/mithril/module.cljc`.** https://github.com/mithril-lang/mithril/blob/main/src/mithril/module.cljc

<a id="mithril-module-tests"></a>**Mithril project. `test/mithril/module_test.cljc`.** https://github.com/mithril-lang/mithril/blob/main/test/mithril/module_test.cljc

<a id="mithril-compiler"></a>**Mithril project. `src/mithril/compiler.cljc`.** https://github.com/mithril-lang/mithril/blob/main/src/mithril/compiler.cljc

<a id="mithril-compiler-tests"></a>**Mithril project. `test/mithril/compiler_test.cljc`.** https://github.com/mithril-lang/mithril/blob/main/test/mithril/compiler_test.cljc

<a id="mithril-execution"></a>**Mithril project. `src/mithril/execution.cljc`.** https://github.com/mithril-lang/mithril/blob/main/src/mithril/execution.cljc

<a id="mithril-app-tests"></a>**Mithril project. `test/mithril/app_test.cljc`.** https://github.com/mithril-lang/mithril/blob/main/test/mithril/app_test.cljc

<a id="mithril-ipld"></a>**Mithril project. `src/mithril/ipld_identity.cljc`.** https://github.com/mithril-lang/mithril/blob/main/src/mithril/ipld_identity.cljc

<a id="mithril-ipld-tests"></a>**Mithril project. `test/mithril/ipld_identity_test.cljc`.** https://github.com/mithril-lang/mithril/blob/main/test/mithril/ipld_identity_test.cljc

<a id="mithril-run-modules"></a>**Mithril project. `test/run_modules.cljc`.** https://github.com/mithril-lang/mithril/blob/main/test/run_modules.cljc
