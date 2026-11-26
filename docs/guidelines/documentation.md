---
# This is a generic guidleine that can be shared accross projects
type: generic
keywords: architecture, readme, progressive-disclosure, ARC42
paths: "**/*.md, !.claude/**, !.codex/**, !.trail/**"
related: ./architecture.md, ../readme.md, ../adr/, ../../ROADMAP.md
---

# Documentation Guidelines

Documentation should stay close to the implementation and should prefer durable project knowledge over generic boilerplate. The goal is to make it easy for a future engineer or agent to understand the current architecture, the current vocabulary, and the reason past decisions were made.

You may find several complementary documentation forms. An `architecture` folder captures architecture views, `adr`s capture important decisions, guidelines capture working conventions, and a glossary captures shared domain language. The authoring conventions for architecture chapters live in [`architecture.md`](./architecture.md).

In this repo: [`docs/readme.md`](../readme.md) is the documentation index, the root [`README.md`](../../README.md) is the user-facing introduction, and there is no arc42 `architecture` folder yet. ADRs are in [`docs/adr/`](../adr/). The glossary is `GLOSSARY.md` at the repo root; it doesn't exist yet and is created by the `domain-modeling` skill when the first term is settled. Planned features go into [`ROADMAP.md`](../../ROADMAP.md) as short outlines (the README only links to it), and [`TODO.md`](../../TODO.md) is the 2.0 release plan. Every doc names the code it describes in its `covers` frontmatter, and a change to that code means re-reading the doc; see [Keeping docs current](../readme.md#keeping-docs-current).

## Update The Right Artifact

Use the most specific documentation type for the change you are making.

```text
Do:
- update an architecture chapter when the architecture view changes
- add an ADR when the team makes a durable architecture choice
- update a guideline when the team standardizes a way of working
- update the glossary when a domain term changes or appears
- add a short outline to ROADMAP.md when a new feature is discussed
```

```text
Don't:
- store long-term decision rationale only in a README
- add implementation conventions to an ADR
- define domain terms differently in multiple files
```

## Document Current Reality First

The first job of a document is to describe the current system accurately. Planned work can be noted, but it should not overwrite the present truth of the code.

```text
Do:
- say "the current implementation does X"
- call out gaps or ambiguities explicitly
```

```text
Don't:
- write future-state documentation as if it is already implemented
- smooth over mismatches between code and docs
```

## Keep Cross-Links Stable

The documentation set is meant to be navigated. Entry pages should link to canonical locations rather than duplicating content.

```text
Do:
- keep the documentation index (here: docs/readme.md) up to date for progressive disclosure
- let arc42 section 12 point to the canonical glossary (here: GLOSSARY.md)
- link arc42 section 9 to docs/adr/
```

```text
Don't:
- copy the same glossary content into multiple files
- leave orphan documentation pages without inbound links
```
