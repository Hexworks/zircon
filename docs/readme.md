---
covers:
  - "scripts/docs-check.mjs"
covers-ignore:
  # Never described by a doc: tests, agent tooling, generated, vendored and binary files.
  - "**/src/*Test/**"
  - "scripts/*.test.mjs"
  - ".trail/**"
  - ".claude/**"
  - ".codex/**"
  - "opencode.json"
  - ".agentfiles/**"
  - "gradlew"
  - "gradlew.bat"
  - "gradle/wrapper/**"
  - "LICENSE"
  - ".gitignore"
  - ".ignore"
  - "**/api/*.api"
  - "images/**"
  - "**/composeResources/**"
  - "**/src/*Main/resources/**"
  - "zircon.examples/resources/**"
  - "zircon.designer/resources/**"
  # Debt: code no doc describes yet. Remove a line when a doc takes it into its `covers`.
  - "detekt.yml"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/api/*.kt"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/api/behavior/**"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/api/builder/**"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/api/color/**"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/api/component/**"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/api/config/**"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/api/data/**"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/api/dsl/**"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/api/extensions/**"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/api/fragment/**"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/api/game/**"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/api/graphics/**"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/api/grid/**"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/api/modifier/**"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/api/resource/**"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/api/screen/**"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/api/shape/**"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/api/tileset/**"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/api/uievent/**"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/api/util/**"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/api/view/**"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/internal/*.kt"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/internal/behavior/**"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/internal/color/**"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/internal/component/**"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/internal/data/**"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/internal/event/**"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/internal/extensions/**"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/internal/fragment/**"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/internal/game/**"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/internal/graphics/**"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/internal/grid/**"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/internal/renderer/**"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/internal/resource/**"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/internal/screen/**"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/internal/shape/**"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/internal/tileset/**"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/internal/uievent/**"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/internal/util/**"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/internal/view/**"
  - "zircon.compose/src/*Main/kotlin/**"
  - "zircon.fonts/build.gradle.kts"
  - "zircon.fonts/src/*Main/kotlin/**"
  - "zircon.examples/src/commonMain/kotlin/**"
  # Inside the debt above, but covered by a doc: a `!` line takes a path back out of the ignore list.
  - "!zircon.core/src/*Main/kotlin/org/hexworks/zircon/api/component/theme/ComponentTheme.kt"
  - "!zircon.core/src/*Main/kotlin/org/hexworks/zircon/api/component/theme/ComponentRole.kt"
  - "!zircon.core/src/*Main/kotlin/org/hexworks/zircon/api/component/theme/Part.kt"
  - "!zircon.core/src/*Main/kotlin/org/hexworks/zircon/api/component/theme/Variant.kt"
  - "!zircon.core/src/*Main/kotlin/org/hexworks/zircon/api/component/theme/ThemeEntry.kt"
  - "!zircon.core/src/*Main/kotlin/org/hexworks/zircon/api/component/theme/ThemeKey.kt"
  - "!zircon.core/src/*Main/kotlin/org/hexworks/zircon/api/component/theme/PinnedAspects.kt"
  - "!zircon.core/src/*Main/kotlin/org/hexworks/zircon/api/component/theme/StyleOverrideKey.kt"
  - "!zircon.core/src/*Main/kotlin/org/hexworks/zircon/api/component/theme/ComponentFactory.kt"
  - "!zircon.core/src/commonMain/kotlin/org/hexworks/zircon/api/ComponentThemes.kt"
  - "!zircon.core/src/commonMain/kotlin/org/hexworks/zircon/api/behavior/ComponentThemeOverride.kt"
  - "!zircon.core/src/commonMain/kotlin/org/hexworks/zircon/api/fragment/builder/ThemedFragmentBuilder.kt"
  - "!zircon.core/src/commonMain/kotlin/org/hexworks/zircon/internal/component/theme/DefaultComponentTheme.kt"
  - "!zircon.core/src/*Main/kotlin/org/hexworks/zircon/api/component/theme/ComponentPalette.kt"
  - "!zircon.core/src/*Main/kotlin/org/hexworks/zircon/api/component/theme/ComponentPaletteBuilder.kt"
  - "!zircon.core/src/*Main/kotlin/org/hexworks/zircon/api/component/theme/PaletteKey.kt"
  - "!zircon.core/src/*Main/kotlin/org/hexworks/zircon/api/component/theme/PaletteStyles.kt"
  - "!zircon.core/src/*Main/kotlin/org/hexworks/zircon/api/component/theme/BundledPaletteVariants.kt"
  - "!zircon.core/src/commonMain/kotlin/org/hexworks/zircon/api/Palettes.kt"
  - "!zircon.core/src/commonMain/kotlin/org/hexworks/zircon/api/behavior/ComponentPaletteOverride.kt"
  - "!zircon.core/src/commonMain/kotlin/org/hexworks/zircon/internal/component/theme/AnsiPalettes.kt"
  - "!zircon.core/src/commonMain/kotlin/org/hexworks/zircon/internal/component/theme/BundledPalettes.kt"
  - "!zircon.core/src/commonMain/kotlin/org/hexworks/zircon/internal/component/theme/ColorContrast.kt"
  - "!zircon.core/src/commonMain/kotlin/org/hexworks/zircon/internal/component/theme/DefaultComponentPalette.kt"
  - "!zircon.core/src/commonMain/kotlin/org/hexworks/zircon/internal/component/theme/neobrutalism/**"
  - "!zircon.examples/src/commonMain/kotlin/org/hexworks/zircon/examples/themes/**"
  - "!zircon.core/src/commonMain/kotlin/org/hexworks/zircon/api/animation/**"
  - "!zircon.core/src/commonMain/kotlin/org/hexworks/zircon/internal/animation/**"
  - "!zircon.core/src/commonMain/kotlin/org/hexworks/zircon/api/builder/animation/**"
  - "!zircon.core/src/commonMain/kotlin/org/hexworks/zircon/api/AnimationResources.kt"
  - "!zircon.examples/src/commonMain/kotlin/org/hexworks/zircon/examples/animations/**"
  - "!zircon.core/src/*Main/kotlin/org/hexworks/zircon/api/component/theme/{SystemTheme,NativeCommand}*.kt"
  - "!zircon.core/src/*Main/kotlin/org/hexworks/zircon/api/component/theme/ThemeMode.kt"
  - "!zircon.compose/src/*Main/kotlin/org/hexworks/zircon/compose/SystemThemeSource*.kt"
---

# Documentation

## Index

- [README.md](../README.md): what Zircon is, getting started, features, modules and targets, building and running the examples
- [CONTRIBUTING.md](../CONTRIBUTING.md): code conventions for contributors and how to submit a pull request
- [ROADMAP.md](../ROADMAP.md): planned features, as short outlines
- [TODO.md](../TODO.md): the 2.0 release plan and its status
- [ANIMATIONS.md](../ANIMATIONS.md): the `.zap` animation file format
- [PROJECTS.md](../PROJECTS.md): projects using Zircon
- [component-themes.md](./component-themes.md): component themes: roles, entries, lookup and the default theme
- [component-palettes.md](./component-palettes.md): component palettes: the semantic colors, the bundled palettes and how themes use them
- [system-theme-handover.md](./system-theme-handover.md): following the host's light/dark mode and colors, palette tuning
- [component-refactoring-handover.md](./component-refactoring-handover.md): the component refactoring sessions after component themes
- [neo-brutalism.md](./neo-brutalism.md): reference for the neobrutalism component theme
- [research/](./research/semantic-component-palettes.md): research notes behind decisions
- [zircon.terminal/README.md](../zircon.terminal/README.md): the terminal renderer, its requirements and the by-hand smoke test
- [zircon.compose/README.md](../zircon.compose/README.md): the Compose renderer
- [zircon.designer/README.md](../zircon.designer/README.md): the UI designer app, how to use it and how it is built; its plans are in [zircon.designer/ROADMAP.md](../zircon.designer/ROADMAP.md)
- [GLOSSARY.md](../GLOSSARY.md): the terms the project has settled on
- [adr/](./adr/): architecture decision records
- [guidelines/](./guidelines/readme.md): working conventions (code, tests, docs, git)
- [agents/](./agents/domain.md): how agent skills use the issue tracker, the triage labels and the domain docs

## Keeping docs current

Each doc names the files it describes in its frontmatter, with the same globs as the guidelines' `paths`:

```yaml
covers:
  - "zircon.terminal/src/*Main/**"
```

Every file in the repo is covered by at least one doc, or listed under `covers-ignore` above. Ignored paths are left out of the check entirely, markdown included, and an ignored path is never sent to a doc even when a doc's `covers` matches it. Markdown files are docs, never code; a doc without `covers` (ADRs, guidelines, research, the roadmap) is only link-checked.

`covers-ignore` has three parts:

1. files no doc will ever describe (tests, agent tooling, generated API dumps, fonts, tilesets, images),
2. **debt**: packages no doc describes yet. Most of `zircon.core`, `zircon.compose` and the examples are here because the docs that exist cover only some areas. When a doc is written for an area, remove its line from the debt list and add the globs to the doc's `covers`,
3. `!` lines that take a path back out of the ignore list, for the files inside a debt package that a doc already covers.

A new top-level package or module is in neither list, so the check fails until it is given a doc or added to the debt on purpose.

`make docs-check` (part of `make test` and CI) runs [`scripts/docs-check.mjs`](../scripts/docs-check.mjs). It prints only problems:

- a relative link to a missing file, or an `#anchor` that matches no heading of the target (GitHub slugs); external links are not checked
- a file no doc covers and `covers-ignore` doesn't list

For Claude Code, the Stop hook [`.claude/hooks/docs.mjs`](../.claude/hooks/docs.mjs) won't let a turn end until:

1. every file the agent changed this session, and that still exists, is covered or ignored,
2. every doc covering a changed file was read in full (the Read tool, no `offset`/`limit`) or edited after that change, and
3. `docs-check`'s link check passes.

It tracks only the agent's changes: files it edits, plus files whose modification time moved during one of its shell commands. Your own edits don't count. Reads are forgotten when the conversation is compacted.

Only you can let a blocked turn end anyway: start Claude Code with `DOCS_CHECK=off`, or create `build/docs-check-skip` (`! mkdir -p build && touch build/docs-check-skip`), which the hook deletes after one use.

The decisions behind this are in [`docs/adr/`](./adr/): guidelines declare their triggers, docs declare the code they cover.
