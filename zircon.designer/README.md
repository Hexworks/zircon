---
covers:
  - "zircon.designer/build.gradle.kts"
  - "zircon.designer/src/*Main/**"
  - "zircon.designer.desktop/build.gradle.kts"
  - "zircon.designer.desktop/src/*Main/**"
---

# Zircon designer

A UI designer for Zircon in the spirit of [REXPaint](https://www.gridsagegames.com/rexpaint/):
pick a glyph of a font, pick its colors, paint a mockup on a canvas, and save it for use
elsewhere, for example as the picture a new component renderer has to draw. It is built
with Zircon alone and will move to its own repository; until then it lives here. The
decisions behind it are in [ADR-0030](../docs/adr/0030-the-designer-is-a-zircon-app-with-one-font-per-mockup.md),
what is planned in [ROADMAP.md](./ROADMAP.md), the vocabulary in the [glossary](../GLOSSARY.md).

Run it with `make designer`, or `./gradlew :zircon.designer.desktop:jvmRun`.

## Using it

- **Sidebar.** Pick the font type (CP437, Retro Fonts, Nerd Fonts), the cell size and the
  font. The glyphs of the font are listed below by category as an icon grid; a click on a
  category header collapses it. `Find` narrows the list by name while you type, and also
  takes a code point (`e0b0`, `U+E0B0`). Hovering a glyph shows its name and code point in
  the status line; a click makes it the brush's glyph.
- **Canvas.** The left button paints with the brush, the right button erases, both also
  while dragging. The middle button drags the view and the wheel scrolls it when the mockup
  is larger than the canvas. The cell under the cursor previews what a click would paint.
- **Brush panel.** `Glyph`, `Fore` and `Back` switch off a part of the brush: without the
  glyph it recolors what is there, without the colors it swaps the glyph. Colors come from
  the swatches (left click: foreground, right click: background) or from the two hex
  fields. `Swap` exchanges the colors. With `Pick` on, or while `Alt` is held, a click on
  the canvas takes the glyph and colors of that cell instead of painting.
- **Toolbar.** `New` asks for a width and a height (1 to 500, typed into two fields), `Open`, `Save` and `Save as` read and write `.xp`
  files, `Export Kotlin` writes a function that draws the mockup. Paths are typed, relative
  to the directory the designer was started in.

| Key | Does |
|---|---|
| `Ctrl+Z`, `Ctrl+Y` or `Ctrl+Shift+Z` | undo, redo (one step per stroke) |
| `Ctrl+N`, `Ctrl+O`, `Ctrl+S` | new, open, save |
| `Ctrl+F` | focus the search field |
| `X` | swap foreground and background |
| `Alt` + click | pick from the canvas |
| `Esc`, `Enter` | cancel a dialog, confirm a path or a size |

## Files

A mockup is saved as a REXPaint `.xp` file with one layer, through core's `saveREXFile`
and `loadREXFile`. Empty cells are REXPaint's transparent cells. Code Page 437 glyphs are
stored the way REXPaint stores them, so a mockup made of those opens in REXPaint; any other
glyph is stored as its Unicode code point, which only Zircon reads back
([ADR-0029](../docs/adr/0029-a-character-tile-holds-a-code-point.md)). An `.xp` file with
several layers opens flattened.

The format has no place for the font, so the file does not say which font the mockup was
made with: after opening, pick it in the sidebar. A glyph the picked font lacks shows
blank and stays in the mockup.

`Export Kotlin` writes a `drawMockup(surface, offset)` function: one `styleSet` per color
pair and one `draw` call per run of cells with the same colors, with every glyph outside
ASCII as a `\uXXXX` escape. The font's name is in the comment above it.

## How it is built

`zircon.designer` depends on `zircon.core` only and holds the whole app as common code;
`zircon.designer.desktop` is the launcher: a Compose window, the Nerd Fonts, and file
access.

- `model`: `Mockup` (a grid of `Cell`s: code point, foreground, background), `Brush`,
  `MockupEditor` (strokes, undo and redo, unsaved changes) and the color swatches.
- `glyph`: `GlyphCatalog` (categories of named glyphs, search) and `FontType`, which lists
  the bundled fonts of a kind and loads its catalog from the tables in `resources/files/glyphs`.
- `io`: `.xp` conversion, the Kotlin export and `MockupStorage`, the file access the
  launcher supplies.
- `ui`: `designerScreen` builds the screen around a `DesignerSession`. The toolbar,
  selectors, inputs, toggles and dialogs are Zircon components; the glyph list, the canvas
  and the swatches are panels with a renderer that draws them cell by cell
  (`drawnPanel`), and `DesignerUi` wires them together.

The whole screen is one tile grid, so the mockup, the glyph list and the designer's own
texts are all drawn with the font picked in the sidebar. A grid has a fixed number of cells
of a fixed size: when the window or the cell size changes the launcher builds a new screen
around the same session, which is why everything worth keeping is in `DesignerSession`.

The glyph tables are data files, one glyph per line as `category<TAB>name<TAB>code point`.
`nerd_glyphs.tsv` was written from core's Nerd Font glyph sets (aliases of one glyph share
a line), `cp437_glyphs.tsv` from the Unicode names of the Code Page 437 glyphs.
`GlyphTablesTest` fails when core has a glyph the tables lack.

## Current limits

- One layer, one tool (the cell brush). See [ROADMAP.md](./ROADMAP.md).
- A Nerd Font shows every listed icon; a CP437 sheet or a retro font is only offered the
  glyphs of Code Page 437, since the designer does not know what else such a font has.
- Closing the window does not ask about unsaved changes.
- The size fields of `New` are text fields that keep digits only: core's `NumberInput` does
  not take typing yet.
- `Alt` + click depends on the window manager passing that click on; `Pick` always works.
