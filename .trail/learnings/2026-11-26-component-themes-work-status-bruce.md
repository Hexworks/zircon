---
title: Component themes work status
author: Bruce
date: 2026-11-26
id: l-6ba398c6
scope: repo
status: active
touches:
  - docs/component-themes.md
  - docs/component-palettes.md
  - docs/component-refactoring-handover.md
  - ROADMAP.md
  - TODO.md
  - docs/system-theme-handover.md
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/api/component/theme/SystemTheme.kt#SystemTheme"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/api/config/ZirconDefaults.kt#ZirconDefaults"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/api/extensions/ScreenExtensions.kt#followSystemPalette"
  - "zircon.core/src/commonMain/kotlin/org/hexworks/zircon/api/Palettes.kt#Palettes.fromAnsi"
---

## Decided
Component themes landed 2026-11-14 (Neobrutalism theme, `docs/component-themes.md`). The palette split was
planned at the 2026-11-16 grill (`docs/component-palettes.md`), run as one session per letter in the order
C, A, B, D, all committed:

- C (role / variant / part split): 537b2367b.
- A (default theme always active): 83c158129.
- B (palette, `ColorTheme` adapter + deprecations): 7bf4f9249. The user eyeballed the examples and accepted.
- D (bundled Catppuccin / Tokyo Night / Kanagawa, "Palette" selector): c1b25b340.
- Follow-up 2026-11-17 (bda515028): app-wide "Theme" selector in the examples, Neobrutalism page follows the
  app palette and the OS theme, theme-switch bugs fixed (containers carry their subtree with unchecked
  `shiftBy`, matrix tab bar roles, examples placeholders role NONE). Learning `l-9bb5b8cc`.

The three handover refactors (`docs/component-refactoring-handover.md`: 1 BinarySelector, 2 DefaultLinearBox,
3 TextArea/ScrollBar fixes) were done 2026-11-17 on the user's "do 1-3" in one working tree, with Status lines
in the doc and learnings l-18fd18c8, l-8fce0ba7, l-a4fee5b4; committed as b8ed001e0. After that nothing is queued from the component plans; ROADMAP.md holds the ideas.

2026-11-17 follow-up (committed: zircon a50072c34, cobalt 6bac7d2): cobalt leaked every property
listener through its global `Cobalt.eventbus` (fixed in `~/projects/cobalt`, `PropertyScope` owns listeners,
…

## Watch out
start a session from the handover doc and the latest trail learning; one refactor per
session, commit only when asked. Related: zircon-2-0-plan, commit-style.

_From Claude Code's memory of this repo, last updated Nov 17._
