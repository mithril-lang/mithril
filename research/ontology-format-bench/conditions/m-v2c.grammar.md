**Document.** Mithril M-v2c canonical S-form: top-level terms, at most one `(Ontology (iri "<O>") axiom …)`, then `(shapes …)`, `(dataset …)`. Only lists, symbols, strings, integers.
**Names.** IRIs in full: `(iri "https://…#A")`, no prefixes. Entities are wrapped: `(Class (iri …))`, `(ObjectProperty (iri …))`, `(NamedIndividual (iri …))`.
**Axioms.** OWL 2 Functional-Style heads: `(Declaration (Class (iri "…#A")))`, `(SubClassOf (Class (iri "…#A")) (Class (iri "…#B")))`, EquivalentClasses, DisjointClasses, ObjectPropertyDomain, ObjectPropertyRange, FunctionalObjectProperty, ClassAssertion, ObjectPropertyAssertion, DataPropertyAssertion, AnnotationAssertion.
**Class expressions.** `(ObjectSomeValuesFrom (ObjectProperty (iri …)) (Class (iri …)))`, ObjectAllValuesFrom, ObjectIntersectionOf, ObjectUnionOf, ObjectComplementOf, `(ObjectMinCardinality 2 (ObjectProperty (iri …)))`.
**Literals.** Explicit: `(lit "5" (iri "http://www.w3.org/2001/XMLSchema#integer"))`, `(lit "a" (lang "en"))`.
**Shapes and data.** `(shapes (NodeShape (iri …) (targetClass (iri …)) (property (PropertyShape (bnode "p") (path (iri …)) (minCount 1)))))`; triples `(dataset (quad s p o default) …)`.
**Comments.** `;` to end of line.
