**Document.** Turtle 1.1: `@prefix` lines, then triples. Ontology header: `<O> a owl:Ontology .`
**Names.** `@prefix p: <ns> .` declares a prefix; write `p:local` or `<iri>`. Declare every prefix you use (owl, rdf, rdfs, xsd, sh too). `a` means rdf:type.
**Axioms.** The OWL 2 RDF mapping: `ex:A a owl:Class .` (owl:ObjectProperty, owl:NamedIndividual, …), `ex:A rdfs:subClassOf ex:B .`, owl:equivalentClass, owl:disjointWith, `ex:p rdfs:domain ex:A ; rdfs:range ex:B .`, rdfs:subPropertyOf, owl:inverseOf, `ex:i a ex:A ; ex:p ex:j .` `;` repeats the subject; statements end with `.`.
**Class expressions.** Blank nodes: `[ a owl:Restriction ; owl:onProperty ex:p ; owl:someValuesFrom ex:C ]` (owl:allValuesFrom, owl:minCardinality), `[ a owl:Class ; owl:intersectionOf ( ex:A ex:B ) ]`, owl:unionOf, owl:complementOf. `( … )` is a list.
**Literals.** `"text"` (xsd:string), `"text"@en`, `"5"^^xsd:integer`; bare `5`, `true`.
**Shapes and data.** Ordinary triples: `ex:S a sh:NodeShape ; sh:targetClass ex:A ; sh:property [ a sh:PropertyShape ; sh:path ex:p ; sh:minCount 1 ] .`
**Comments.** `#` to end of line.
