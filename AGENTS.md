# Zircon

## Agent skills

### Issue tracker

GitHub Issues on Hexworks/zircon, via the `gh` CLI. See `docs/agents/issue-tracker.md`.

### Triage labels

Default five-role vocabulary: needs-triage, needs-info, ready-for-agent, ready-for-human, wontfix. See `docs/agents/triage-labels.md`.

### Domain docs

Single-context: one `GLOSSARY.md` and `docs/adr/` at the repo root. See `docs/agents/domain.md`.

### Guidelines

Working conventions in `docs/guidelines/` (index `readme.md`). Before changing code, tests, docs or committing, use the `guidelines` skill. A PreToolUse hook (`.claude/hooks/guidelines.mjs`) names the guidelines whose `paths`/`commands` frontmatter match each edit or command.

### Docs check

Docs list the code they describe in `covers` frontmatter; the index and the ignore list are in `docs/readme.md`. A Stop hook (`.claude/hooks/docs.mjs`) won't end a turn until the docs covering changed files were read in full or edited, every changed file is covered or in `covers-ignore`, and all links resolve. Never create `build/docs-check-skip` or set `DOCS_CHECK`. `make docs-check` runs the same check without the hook.

### Decisions and plans

Architecture decisions: `docs/adr/`. Read the ADRs for the area before changing it, and say so when a change contradicts one. Planned features: `ROADMAP.md` (short outlines; add one when a new feature is discussed). The 2.0 release plan: `TODO.md`.

### Build

`make build`, `make test` (`./gradlew check` plus the docs check), `make demo`. After an intended public API change run `./gradlew apiDump` and commit the `.api` files.

<!-- trail:start -->
## Trail — repo context graph

This repo is indexed in `.trail/cache/`: small linked markdown nodes that explain each
system and carry exact file:line spans, kept in sync with the code through git.

For ANY task here — understanding how something works, finding where code lives,
or scoping a change — get context from the graph before grepping or opening
source files. Re-ask freely (it's cheap) and reuse literal identifiers you
already have (symbol, error string, file name) as the query. New to this repo?
Run `trail map` first — a token-budgeted orientation (dir clusters, hubs,
hotspots), no LLM, no key.

- Run `trail ask "<your question>" --source` → ranked nodes with the relevant
  code spans inlined (each hit's ≤8-line crux by default; `--full` for whole
  definitions when the crux isn't enough). Match the tool to the task shape:
  for understanding or editing, the top node IS the answer — cite its
  `covers:` file:line spans and edit straight from `--source`. For
  exhaustive tasks ("every occurrence / every caller of this pattern"), ranked
  results are top-N, not complete — run `trail grep "<literal>"` instead
  (exhaustive over indexed files, grouped by enclosing symbol), falling back
  to raw `grep -rn` only for unindexed files.
- `trail skeleton <file>` → every definition's signature + span, ~10× cheaper
  than reading the file; use it to skim an API surface.
- `trail callers <symbol>` gives precomputed, exact edges — who calls this.
  Add `--direction out` for what it calls, or `--depth N` to walk
  transitively for the full blast radius. For structural questions, skip
  ranking and use this directly.
- Or browse: `.trail/cache/INDEX.md` lists every node; follow the links.
- Monorepos and folders of multiple repos rank fairly across sub-projects —
  hits carry `[scope/]` labels naming which one they're from. Narrow with
  `trail ask "<task>" --in <scope>/` once you know where you're working.

If a returned span is truncated ("+N more lines"), open the file at that exact
range before finalizing. Only open source files when a node genuinely lacks a
needed detail, and then at the exact file:line the node points to — never
re-read whole files.

After big code changes, refresh the graph with `trail build` (deterministic,
no API key, $0).
<!-- trail:end -->
