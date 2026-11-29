# Language site source

This directory is the static document root intended for `lang.mithril.fund`.
It has no build-time JavaScript, remote assets, or runtime dependencies.

`index.html` is the public reference page. `grammar.ebnf` is the downloadable
reader-shape grammar. Keep both aligned with `docs/language/README.md` and the
implementation in `src/mithril/form.cljk` and `src/mithril/compiler.cljk`.

`ja/overview/index.html` is the Japanese technical overview, adapted from the
[public Enterprise page](https://app.mithril.fund/enterprise/ja/). It is not a
copy of the Enterprise sales material, and the language specification remains
the technical reference. The overview's canonical URL is
`https://lang.mithril.fund/ja/overview/`. The English reference at `/` is a
related resource, not a translation. Reserve `/en/overview/` for an equivalent
English overview; add reciprocal `hreflang` annotations only when both exist.

`CNAME` binds the custom hostname. It is copied to the Pages publishing branch
only by the gated cutover step in `.github/workflows/dataset.yml`
(`publish_language_site=true`), and the host is enabled through the Pages API.
Nothing here is live until `docs/operations/lang-mithril-fund-cutover.md` is
executed and its read-back checks pass.
