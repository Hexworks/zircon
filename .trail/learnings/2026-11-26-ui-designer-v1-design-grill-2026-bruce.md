---
title: "UI designer v1 design (grill 2026-11-26): core-only zircon.designer plus desktop launcher, one font per mockup, .xp save format, glyph grid sidebar"
author: Bruce
date: 2026-11-26
branch: master
cost: { minutes: 5, tokens: 6923 }
id: l-b5bcf978
scope: repo
status: active
src: agent
---

## Decided
Grill 2026-11-26. The designer (REXPaint-like mockup editor, later its own repo) starts inside this repo.

- Two modules shaped like ADR 0014: `zircon.designer` (core-only, whole app) and `zircon.designer.desktop` (thin Compose launcher). No dependency on the examples; the font type catalog is copied.
- UI is Zircon components only, in one tile grid; chrome and canvas share the selected tileset.
- One font per mockup. A cell stores code point, foreground and background. Glyphs missing from a newly picked font show blank but stay in the data.
- Glyph catalog: Nerd icon sets from core's glyph enums (category = icon set), plus an in-house name and category table for the 256 CP437 glyphs, which the CP437 and Retro fonts list too.
- Sidebar shows glyphs as an icon grid under collapsible category headers; names appear on hover and are what search matches.
- Canvas has a fixed user-chosen size (default 60x30), centered, scrolls.
- Painting follows REXPaint: brush = glyph + fg + bg, left paints, right erases, three apply toggles, hover preview, Alt+click eyedropper.
- Colors: fg/bg swatches, palette swatch grid from the bundled palettes, hex input.
- Save format is plain `.xp` (writer added to core next to the reader), no sidecar: the font is not stored and is picked by hand after opening. Plus a Kotlin DSL snippet export. Paths are typed into a Zircon dialog.
- Chrome uses the default theme and Catppuccin, no selectors. Empty cells are transparent, shown as a dim pattern.
- Shortcuts: Ctrl+Z/Y/Shift+Z, Ctrl+S/O/N, Ctrl+F, X swaps colors.

## Tried and ruled out
- Name rows in the sidebar: Material Design alone has about 7k glyphs.
- Sidecar file for the font: more files to share.
- Compose controls around the canvas: would not dogfood Zircon and blocks a terminal launcher.

## Watch out
Left out of v1 on purpose and to be built later: line, rectangle, oval, fill and text tools, layers, selection copy/paste, PNG export, custom palettes, mockup resize, slider color picker, web and terminal launchers. The list belongs in the designer module's own roadmap file, not the root one.

In the code: `zircon.designer/`, `zircon.designer.desktop/`, `zircon.core/.../api/graphics/nerd/*Glyphs.kt`, `zircon.core/.../api/REXPaintResources.kt`.
