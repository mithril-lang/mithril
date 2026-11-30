**Document.** Datalog, Description Logic Programs reading of OWL 2: directives, then clauses ending with `.`.
**Names.** `.prefix p <ns>`; constants `p:local` or `<iri>`. `.ontology <O>` names the ontology. Variables start upper-case.
**Axioms.** Declarations: `.decl ex:A(x)` (class), `.decl ex:p(x, y)` (object property), `.decl ex:d(x, v: literal)` (data property), `.decl rdfs:label(x, v: annotation)`, `.individual ex:i`. Rules: `ex:B(X) :- ex:A(X).` (subclass), `ex:A(X) :- ex:p(X, Y).` (domain), `ex:B(Y) :- ex:p(X, Y).` (range), `ex:q(X, Y) :- ex:p(X, Y).` (subproperty), `ex:q(Y, X) :- ex:p(X, Y).` (inverse). Constraint `:- ex:A(X), ex:B(X).` (disjoint). Facts: `ex:A(ex:i).`, `ex:p(ex:i, ex:j).`
**Class expressions.** Only in bodies: `ex:C(X) :- ex:A(X), ex:B(X).`, `ex:C(X) :- ex:p(X, Y), ex:B(Y).` Existentials, cardinalities and functionality have no form.
**Literals.** `"text"` (xsd:string), `"text"@en`, `"5"^^xsd:integer`.
**Shapes and data.** Not expressible: SHACL shapes and other triples are left out.
**Comments.** `//` to end of line.
