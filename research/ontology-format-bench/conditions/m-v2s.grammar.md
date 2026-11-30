**Document.** Mithril M-v2s (S-form plus sugar): top-level terms: at most one `(Ontology (iri "<O>") axiom …)`, then `(shapes …)`, `(graph …)`.
**Names.** Keywords are IRIs: `:p/local` for the task's prefixes; `:xsd/…`, `:rdfs/…`, `:owl/…` are built in. Entities are wrapped: `(Class :ex/A)`, `(ObjectProperty :ex/p)`, `(NamedIndividual :ex/i)`.
**Axioms.** OWL 2 Functional-Style heads: `(Declaration (Class :ex/A))`, `(SubClassOf (Class :ex/A) (Class :ex/B))`, EquivalentClasses, DisjointClasses, ObjectPropertyDomain, ObjectPropertyRange, FunctionalObjectProperty, ClassAssertion, ObjectPropertyAssertion, DataPropertyAssertion, AnnotationAssertion.
**Class expressions.** `(ObjectSomeValuesFrom (ObjectProperty :ex/p) (Class :ex/C))`, ObjectAllValuesFrom, ObjectIntersectionOf, ObjectUnionOf, ObjectComplementOf, `(ObjectMinCardinality 2 (ObjectProperty :ex/p))`.
**Literals.** `(lit "5" :xsd/integer)`, `(lit "a" (lang "en"))`; outside `(Ontology …)` also bare `"text"`, `42`, `true`.
**Shapes and data.** `(shapes (NodeShape :ex/S (targetClass :ex/A) (property (PropertyShape (bnode "p") (path :ex/p) (minCount 1)))))`; triples `(graph default (node :ex/i (:ex/p "x") (:ex/q :ex/j)))`.
**Comments.** `;` to end of line.
