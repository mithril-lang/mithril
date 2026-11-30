**Document.** JSON-LD 1.1: `{"@context": {…}, "@graph": [node, …]}` (inline context only). Ontology header: `{"@id": "<O>", "@type": "owl:Ontology"}`.
**Names.** The context maps prefixes: `"ex": "https://…#"`, then `"ex:A"` is an IRI. `@type` is rdf:type.
**Axioms.** The OWL 2 RDF mapping, one node per subject: `{"@id": "ex:A", "@type": "owl:Class", "rdfs:subClassOf": {"@id": "ex:B"}}`, `{"@id": "ex:i", "@type": "ex:A", "ex:p": {"@id": "ex:j"}}`. IRI values need `{"@id": …}`; arrays give several values.
**Class expressions.** An object without `@id` is a blank node: `{"@type": "owl:Restriction", "owl:onProperty": {"@id": "ex:p"}, "owl:someValuesFrom": {"@id": "ex:C"}}`; lists are `{"@list": […]}`.
**Literals.** JSON string, integer, `true`; or `{"@value": "5", "@type": "xsd:integer"}`, `{"@value": "a", "@language": "en"}`.
**Shapes and data.** Ordinary nodes: `{"@id": "ex:S", "@type": "sh:NodeShape", "sh:targetClass": {"@id": "ex:A"}, "sh:property": {"sh:path": {"@id": "ex:p"}, "sh:minCount": 1}}`.
**Comments.** None.
