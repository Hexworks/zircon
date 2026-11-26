---
name: guidelines
description: Find and apply the project's working guidelines (code style, architecture, testing, docs, git). Use before any code, test or documentation change, before committing, when a hook says "Guidelines apply", or when adding or editing a guideline.
---

# Guidelines

Guidelines are working conventions, one markdown file per topic, in `docs/guidelines/` (index: `docs/guidelines/readme.md`). Projects may move them with the `GUIDELINES_DIR` env var.

## Apply guidelines to a change

1. List the files you will touch and the kind of change (new feature, refactor, test, docs, commit).
2. Pick the guidelines that fit:
   - **paths** in a guideline's frontmatter match a file you will touch, or
   - **commands** prefix a command you will run (for example `git commit`), or
   - **keywords** match the kind of change.
   The hook already names `paths`/`commands` matches; check `keywords` yourself, since the hook can't.
3. Read each picked guideline in full before writing code. Follow `related` links to other guidelines when the change crosses into their topic. Do not read `related` docs that aren't guidelines (ADRs, glossary) unless the change touches them.
4. Make the change following them. On conflict: the existing code's style and the project's own docs (GLOSSARY.md, ADRs, AGENTS.md) win over a generic guideline; say so when you deviate.
5. When reporting the change, name the guidelines you applied.

Each guideline is announced once per session. If the hook named it earlier and you have not read it yet, read it now.

## Frontmatter

```yaml
---
type: generic            # generic | language-specific | specific (shareable across projects?)
keywords: testing, tdd   # topics, for manual lookup
related: ./clean_code.md # related docs, relative paths
paths: "**/src/*Test/**, !**/resources/**"   # files that trigger this guideline
commands: "git commit, git push"           # command prefixes that trigger it
---
```

`paths` and `commands` are comma-separated, or a YAML block list (`- "glob"` lines). Quote the value: a bare `*` or `!` is invalid YAML. Globs:

- `*` any chars except `/`; `**` any depth; `?` one char; `{kt,kts}` alternatives
- no `/` in the glob → matches the file name at any depth (`*.kt`)
- with `/` → matches from the repo root (`zircon.core/src/**`; use `**/src/**` for any module)
- leading `!` → exclude

A guideline without `paths` or `commands` is never announced by the hook; it is found only through this skill.

## Add or change a guideline

1. Create `docs/guidelines/<topic>.md` with lowercase, underscore-separated name, frontmatter as above and a single `# <Title> Guidelines` heading.
2. Set `paths`/`commands` narrow enough that the reminder means something; a guideline that fires on every edit gets ignored.
3. Add it to the list in `docs/guidelines/readme.md`.
4. When copying a generic guideline from another project, keep the body, but rewrite `paths`, `commands` and `related` for this repo's layout.

## Moving this setup to another project

Copy `.claude/hooks/guidelines.mjs`, this skill, and the `PreToolUse` and `SessionStart` (`compact`) entries from `.claude/settings.json`. Needs Node 18+. Then set `paths`/`commands` in each guideline.
