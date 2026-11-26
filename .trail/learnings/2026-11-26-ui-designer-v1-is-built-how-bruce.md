---
title: "UI designer v1 is built: how its custom-drawn parts, its tests and its resources work"
author: Bruce
date: 2026-11-26
branch: master
cost: { minutes: 32, tokens: 627462 }
id: l-f91c6547
scope: repo
status: active
src: agent
touches:
  - docs/adr/0026-nerd-fonts-opt-in-box-drawing-in-code.md
  - docs/adr/0029-a-character-tile-holds-a-code-point.md
  - zircon.compose/api/zircon.compose.api
  - zircon.compose/src/commonMain/kotlin/org/hexworks/zircon/compose/tileset/TrueTypeTileset.kt
  - zircon.compose/src/jvmTest/kotlin/org/hexworks/zircon/compose/TrueTypeAtlasTest.kt
  - zircon.core/api/zircon.core.api
  - zircon.core/src/commonMain/kotlin/org/hexworks/zircon/api/REXPaintResources.kt
  - zircon.core/src/commonMain/kotlin/org/hexworks/zircon/api/builder/data/CharacterTileBuilder.kt
  - zircon.core/src/commonMain/kotlin/org/hexworks/zircon/api/builder/graphics/CharacterTileStringBuilder.kt
  - zircon.core/src/commonMain/kotlin/org/hexworks/zircon/api/data/CharacterTile.kt
---

## Decided
The designer (`zircon.designer` + `zircon.designer.desktop`) shipped its first version on 2026-11-26 as grilled that day. How the parts that were not obvious work:

- The canvas, glyph list and swatches are panels with a custom component renderer, redrawn by calling `invalidateRender()` through a cast to core's internal component type. Components cache their rendering, so a state change without that call never shows.
- Glyph names are two tab-separated data files loaded as project resources, written once from core's glyph sets; a JVM test fails when core has a glyph they lack. Aliases of one code point share a line.
- The screen is rebuilt around a `DesignerSession` on window or cell size changes, like the examples app.
- Screen tests drive the grid directly: cast it to the internal grid type and call `process(event, UIEventPhase.TARGET)` with mouse and keyboard events at grid positions. No renderer needed, only a resource loader that reads the data files from disk.
- The launcher test uses a headless `ImageComposeScene`, which also writes screenshots to `zircon.designer.desktop/build/designer/` for looking at the layout.

## Tried and ruled out
- Layers for the canvas and the glyph list: a grid's layers draw above components, so they would cover the dialogs.
- An own word wrap helper: core's line breaker is internal, so wrapped text is drawn through `DrawWindow.fillWithText` with `TextWrap.WORD_WRAP` instead.
- Compose resources declared on `jvmMain` of the launcher: no `Res` class is generated. The custom directory goes on `commonMain` with `generateResClass = always`.

## Watch out
- A mouse drag event carries button 0 on the Compose renderer; the canvas remembers the button from the press.
- The right mouse button is 3, the middle one 2.
- Deferred features are listed in `zircon.designer/ROADMAP.md`.

In the code: `zircon.designer/src/commonMain/.../ui/Drawing.kt` (`drawnPanel`, `redraw`), `ui/DesignerUi.kt`, `zircon.designer/src/jvmTest/.../ui/DesignerScreenTest.kt`, `zircon.designer.desktop/build.gradle.kts`.
