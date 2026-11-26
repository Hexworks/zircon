---
title: "The docs check from the other project is ported with incremental coverage: undocumented packages are listed as explicit debt instead of blocking or being docum…"
author: Bruce
date: 2026-11-22
branch: master
cost: { minutes: 6, tokens: 183837 }
id: l-9728e3a7
scope: repo
status: active
src: agent
touches:
  - zircon.compose/README.md
  - ".github/workflows/TEST.yml"
  - mise.toml
---

## Decided
- 2026-11-22, user's pick. Zircon got the same guidelines hook, docs Stop hook and `make docs-check` as get-swell-in-forever. Existing docs got `covers` (themes, palettes, system theme, neobrutalism, animations, terminal README, root README for build files and launchers). Every package without a doc is listed in `covers-ignore` as debt, to be removed line by line as docs get written. Link checking is on for every doc from day one.
- The git guideline is rewritten for this repo: subject-only plain imperative sentence, no Conventional Commits, no body, no footers, master only. The Kotlin guideline is rewritten for a multiplatform library (common first, explicit API, bare-noun DSL builders, error containment, no per-tile allocation); the Arrow, Vert.x and serialization rules were dropped.
- `CLAUDE.md` only imports `AGENTS.md`, so Claude Code and Codex read the same file.

## Tried and ruled out
- Full coverage now (writing per-area docs for all 922 Kotlin files in one turn): docs written from a quick code read would need review and could be wrong; offered, not picked.
- Guidelines only, without the docs check: loses the one check that holds; offered, not picked.
- Ignoring `zircon.core/src/**` with one broad glob: a new package would then be silently ignored. Per-package debt lines make a new top-level package fail the check until it gets a doc or is added on purpose.
- Copying `domain_model.md` and the Kotlin research notes: both describe the other project's files and stack.

## Watch out
- `covers-ignore` wins over `covers`: an ignored file is never sent to a doc. A file inside a debt package that a doc covers needs a `!` line in `covers-ignore` as well as the doc's `covers` entry.
- Four guidelines fire on the first main-source Kotlin edit of a session (clean architecture, clean code, kotlin, solid), once per session.
- `zircon.compose/README.md` is three lines, so the Compose renderer is debt, not covered.

In the code: `.claude/hooks/guidelines.mjs`, `.claude/hooks/docs.mjs`, `scripts/docs-check.mjs`, `.claude/settings.json`, `docs/readme.md` (frontmatter), `docs/guidelines/`, `Makefile` (`docs-check`, part of `test`), `.github/workflows/TEST.yml` (`docs` job), `mise.toml` (node 22).
