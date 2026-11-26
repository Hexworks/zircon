---
title: Examples app has a font type selector; font tileset resources compare by identity so the catalog keeps one list per size
author: Bruce
date: 2026-11-21
branch: master
cost: { minutes: 4, tokens: 54904 }
id: l-81080182
scope: repo
status: active
src: agent
---

## Decided
- 2026-11-21. Header gained a font type selector (CP437 / Retro Fonts / Nerd Fonts) before the size selector. The type narrows both the size and the tileset selectors. Sizes per type come from one candidate list (CP437 sheet sizes + 1:2 sizes 6x12, 8x16, 10x20, 12x24 + 2:1 sizes 16x8, 24x12, capped at 24 px high), kept where the type has a tileset. A type switch whose list has the current size swaps the tileset in place (selector `valuesProperty` is updated); otherwise it sets the nearest size and the launcher rebuilds as for any size change.
- Header is now exactly MIN_SIZE wide (100): 13 + 9 + 26 + 26 + 16 + 4 spacings of 2 + margin 2.

## Watch out
- `TrueTypeTilesetResource` (retro and Nerd Fonts) gets a random UUID per `toTilesetResource` call and has no equals, so two calls give unequal resources. `SelectorBuilder` requires the selected value to be in the value list, so a carried-over font tileset threw on rebuild. `FontType.tilesetsFor` memoizes per size to keep instances stable. The renderer is unaffected (TilesetRegistry keys by path@WxH).

In the code: zircon.examples/.../Catalog.kt (FontType, CANDIDATE_SIZES), ExamplesScreen.kt (fontTypeProperty, onChange), ExamplesScreenTest font type tests.
