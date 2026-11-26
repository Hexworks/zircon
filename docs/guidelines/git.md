---
# This guideline is specific to this project: the commit message shape differs from the generic one (Conventional Commits).
type: specific
keywords: git, scm, commit, branches
commands: "git commit, git rebase, git merge, git push, git pull, git checkout -b, git switch -c"
---

# Git Guidelines

Git history in this project should make the purpose of each change easy to understand from `git log --oneline` alone. The project uses trunk-based development: everyone commits straight to `master`, and there are no topic branches.

## Commit Straight To master

Work on `master` and commit there directly. Keep every commit small and working, so `master` is always releasable.

```text
Do:
- commit to master directly, in small steps
- run ./gradlew check (or the affected modules' checks) and make docs-check before each commit
- run trail check before committing, and commit new .trail/learnings/ files with the change they belong to
- pull with git pull --rebase so the history stays linear
- resolve conflicts by preserving the intended behavior from both sides
```

```text
Don't:
- create topic or feature branches (no git checkout -b, no git switch -c)
- create merge commits
- commit work that breaks the build
- force-push master
- commit or push unless the user asked for it
```

## Write The Whole Message In The Subject

A commit message is one line: a plain sentence in the imperative that says what changed in behavior. There is no body and there are no footers.

```text
<Imperative sentence describing the change>
```

```text
Do:
- Capture the mouse on press so sliders and scroll bars keep tracking drags outside their bounds
- Dispatch events only to the top modal container so one click on Close no longer closes every nested modal
- say why in the same sentence when it isn't obvious ("... so ...", "... because ...")
- join the parts of one coherent change with commas and "and"
```

```text
Don't:
- add a body, a description or bullet points
- add AI attribution footers (Co-Authored-By, Generated with, session ids)
- use vague messages like update, fixes, or changes
- describe only the files changed instead of the behavior changed
- hide unrelated work inside one broad commit
```

Pass the message with a single `-m`. A second `-m` or a heredoc with blank lines creates a body.

## Mark Breaking Changes Clearly

Zircon is a published library. When a commit changes public API (the `.api` dump changes), the subject names what was removed, renamed or replaced, so the history doubles as migration notes.

```text
Do:
- Remove ColorTheme and the legacy themes, default to Catppuccin Mocha
- Replace the Box tile graphics with a drawBox function on DrawSurface and DrawWindow
```

```text
Don't:
- hide an API removal behind "Clean up themes"
- commit an API change without the regenerated .api file (./gradlew apiDump)
```

## Split Commits By Intent

If a change naturally falls into separate steps, split it when possible. This keeps review focused and lets a single step be reverted.

```text
Do:
- one commit for the refactor that makes the change easy, one for the change
- commit docs, ADRs and learnings with the code change they describe
```

```text
Don't:
- commit unrelated code, tests and docs as one "updates" commit
- use one large commit when separate commits would tell the story better
```
