**Document.** OWL 2 Functional-Style Syntax: `Prefix(p:=<ns>)` lines, then one `Ontology(<O> axiom …)`.
**Names.** `p:local` or `<iri>`. Declare every prefix you use (rdfs, xsd too). Entities are bare names, wrapped only in `Declaration(Class(ex:A))`, `Declaration(ObjectProperty(ex:p))`, `Declaration(DataProperty(ex:d))`, `Declaration(NamedIndividual(ex:i))`.
**Axioms.** `Name(argument …)`: `SubClassOf(ex:A ex:B)`, `EquivalentClasses(ex:A CE)`, `DisjointClasses(ex:A ex:B)`, `SubObjectPropertyOf(ex:p ex:q)`, `ObjectPropertyDomain(ex:p ex:A)`, `ObjectPropertyRange(ex:p ex:B)`, `DataPropertyRange(ex:d xsd:integer)`, `FunctionalObjectProperty(ex:p)`, `ClassAssertion(ex:A ex:i)`, `ObjectPropertyAssertion(ex:p ex:i ex:j)`, `DataPropertyAssertion(ex:d ex:i "5"^^xsd:integer)`, `AnnotationAssertion(rdfs:label ex:A "a"@en)`.
**Class expressions.** `ObjectIntersectionOf(CE CE)`, `ObjectUnionOf`, `ObjectComplementOf(CE)`, `ObjectSomeValuesFrom(ex:p CE)`, `ObjectAllValuesFrom`, `ObjectMinCardinality(2 ex:p)`.
**Literals.** `"text"` (xsd:string), `"text"@en`, `"5"^^xsd:integer`.
**Shapes and data.** Not expressible: SHACL shapes and other triples are left out.
**Comments.** `#` to end of line.
