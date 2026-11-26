# Guidelines declare their own triggers; a hook names them before each edit

Guidelines in [docs/guidelines/](../guidelines/readme.md) only help if they are read before the change they govern. Each guideline therefore says when it applies, in its frontmatter: `paths` (globs of files, e.g. `"**/src/*Test/**"`) and `commands` (shell command prefixes, e.g. `"git commit"`). A Claude Code PreToolUse hook, `.claude/hooks/guidelines.mjs`, runs before every Edit, Write, MultiEdit, NotebookEdit and Bash call, and adds a note naming the matching guidelines the agent hasn't been told about yet in this session. The `guidelines` skill holds the how-to and the frontmatter format. The setup was taken over on 2026-11-22 from another project of the same author, where it was built first. Rejected: a skill or an `AGENTS.md` rule alone (the model decides when to use them, so they aren't guaranteed to fire); substring matching for `commands` (it fired on heredoc text that merely contained "git commit"; commands are split into simple commands, with env assignments and wrappers like `rtk` or `sudo` dropped, and matched by prefix).

## Consequences

- The hook only reminds, it never blocks: an agent can still skip reading. That is enough for conventions; keeping docs current needed a check that holds ([ADR-0028](./0028-docs-declare-the-code-they-cover.md)).
- Each guideline is named once per session; a compaction resets that, since the note may have been summarized away.
- A guideline with only `keywords` is never announced; it is found through the skill.
- `paths` and `commands` values must be quoted: a bare `*` or `!` is invalid YAML. A glob with `/` is anchored at the repo root, one without matches file names at any depth.
- The generic guidelines are shared with the other project; [git.md](../guidelines/git.md) and [kotlin.md](../guidelines/kotlin.md) are written for this repo. Commit messages here are a single plain sentence, not Conventional Commits.
- `CLAUDE.md` only imports `AGENTS.md`, so Claude Code and other agents read the same instructions.
