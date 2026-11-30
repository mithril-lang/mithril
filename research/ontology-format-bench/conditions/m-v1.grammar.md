**Document.** One form `(mithril/ontology :id "<O>" :profile ["https://www.w3.org/TR/rdf11-concepts/" "https://www.w3.org/TR/owl2-profiles/#OWL_2_RL" "https://www.w3.org/TR/shacl/"] :graph [node …])`.
**Names.** Full IRI strings `"https://…#A"`, no prefixes. Fields: `:rdfs/sub-class-of`, `:rdfs/domain`, `:rdfs/range`, `:owl/equivalent-class`.
**Axioms.** Tagged nodes: `(owl/class :id "…#A" :rdfs/sub-class-of "…#B")`, `(owl/object-property :id "…#p" :rdfs/domain "…#A")`, `(owl/named-individual :id "…#i" :rdf/type ["…#A"])`.
**Class expressions.** Nested nodes: `(owl/restriction :owl/on-property "…#p" :owl/some-values-from "…#C")`, `(owl/class :owl/intersection-of ["…#A" "…#B"])`, `:owl/union-of`.
**Literals.** `(rdf/literal "x")`, `(rdf/literal "5" :datatype "…XMLSchema#integer")`.
**Shapes and data.** `(shacl/node-shape :id "…#S" :sh/target-class "…#A" :sh/property [(shacl/property-shape :sh/path "…#p" :sh/min-count 1)])`; other triples `(rdf/description "s" (rdf/property "p" (rdf/iri "o")))`.
**Comments.** `;` to end of line.
