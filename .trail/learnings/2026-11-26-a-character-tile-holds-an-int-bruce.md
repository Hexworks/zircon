---
title: "A character tile holds an Int code point since 2026-11-26, so Nerd Font icons above U+FFFF draw and .xp files can be written"
author: Bruce
date: 2026-11-26
branch: master
cost: { minutes: 32, tokens: 627462 }
id: l-75ab2aa7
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
`CharacterTile` holds `codePoint: Int` instead of a `Char`: the 6880 Material Design icons sit at U+F0001 and up and no tile could show them, which blocked the UI designer. `character` (a `Char`) stays as a convenience on the tile and its builder and reads U+FFFD above U+FFFF; renderers use `codePoint`. Tile strings split text by code point. The Compose glyph atlas is keyed by code point and grows from 1024 to 16384 slots. `saveREXFile` writes `.xp`: CP437 glyphs as their CP437 index, everything else as the code point; the reader tells them apart by the 256 limit. Gzip output uses stored blocks, no deflate encoder.

## Tried and ruled out
- `String` per tile: sequences have no fixed cell width, and the render path would allocate and compare strings per tile.
- `value class CodePoint`: boxes as a map key or nullable, on the same hot path.

## Watch out
- A code point below 256 that is not in Code Page 437 (the copyright sign) is saved as `?` in `.xp`.
- Three tests fail on unmodified master and are not from this change: the two `DefaultAnimationRunnerTest` cases on js, wasm and native (ConcurrentModificationException), and `SystemThemeTest.update_changes_the_mode...` in the browser. `assemble` also fails in `zircon.terminal` `compileNativeMainKotlinMetadata` (`TIOCGWINSZ` unresolved).

In the code: `zircon.core/.../api/data/CharacterTile.kt`, `api/REXPaintResources.kt`, `internal/util/compression/Gzip.kt`, `zircon.compose/.../tileset/TrueTypeTileset.kt`, `docs/adr/0029-a-character-tile-holds-a-code-point.md`.
