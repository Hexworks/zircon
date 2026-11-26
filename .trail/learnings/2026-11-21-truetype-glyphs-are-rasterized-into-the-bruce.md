---
title: "TrueType glyphs are rasterized into the atlas with full hinting and no subpixel positioning, because the platform default blurred them"
author: Bruce
date: 2026-11-21
branch: master
cost: { minutes: 3, tokens: 36902 }
id: l-e7b3a7ab
scope: repo
status: active
src: agent
touches:
  - zircon.fonts/src/jvmTest/kotlin/org/hexworks/zircon/fonts/CrispnessExperiment.kt
---

## Decided
- 2026-11-21, user reported Nerd Fonts looking soft. The blur came from rasterizing glyphs into the atlas with Compose's Linux default (FontHinting.Slight, subpixelPositioning = true): stems were smeared over two gray columns. TrueTypeTileset now applies FontRasterizationSettings(AntiAlias, Full hinting, subpixelPositioning = false) through `pixelAligned()` (expect in commonMain, actual in Fonts.skiko.kt, so desktop and browser alike) and draws glyphs at whole-pixel origins.
- Measured on a 8x16 / 10x20 strip (share of half-covered pixels): Gohu 0.70 -> 0.00, BigBlueTerm 0.32 -> 0.02, Terminess 0.79 -> 0.25; vector fonts (JetBrains, Monaspace) change little in the number but read sharper.

## Tried and ruled out
- The compositor or the shader: Hyprland has xwayland:force_zero_scaling = true on the user's 1.25-scale monitor, TileGridView lays out in physical px, and the shader samples the atlas nearest at texel centres. All 1:1.
- Snapping offsets alone: they were already whole pixels in practice, no change.
- Integer font sizes: no consistent gain, worse for Departure Mono.
- FontSmoothing.None: crisp but jagged and uneven for vector fonts.

## Watch out
- Pixel fonts drawn off their native size (Departure Mono, ProggyClean) stay soft whatever the settings; fixing that needs a per-font native pixel size, not done.
- The IBM BIOS golden was byte-identical after the change, so retro fonts were unaffected.
