---
title: Nerd Fonts ship in their own zircon.fonts module and the renderer draws box drawing and block elements in code
author: Bruce
date: 2026-11-21
branch: master
cost: { minutes: 27, tokens: 230284 }
id: l-42f02bce
scope: repo
status: active
src: agent
touches:
  - zircon.core/src/commonMain/kotlin/org/hexworks/zircon/internal/resource/BuiltInNerdFontResource.kt
  - zircon.core/src/commonMain/kotlin/org/hexworks/zircon/api/NerdFontResources.kt
  - zircon.fonts/build.gradle.kts
  - zircon.fonts/src/commonMain/kotlin/org/hexworks/zircon/fonts/NerdFonts.kt
  - zircon.compose/src/commonMain/kotlin/org/hexworks/zircon/compose/ComposeResources.kt
  - zircon.fonts/src/jvmTest/kotlin/org/hexworks/zircon/fonts/NerdFontRenderTest.kt
  - zircon.compose/src/commonMain/kotlin/org/hexworks/zircon/compose/tileset/BoxDrawing.kt
  - zircon.compose/src/commonMain/kotlin/org/hexworks/zircon/compose/tileset/TrueTypeTileset.kt
  - zircon.compose/src/jvmTest/kotlin/org/hexworks/zircon/compose/GoldenRenderTest.kt
---

## Decided
- 2026-11-21. 22 Nerd Fonts bundled for desktop/browser so the neobrutalism theme works there. Each is the "Nerd Font Mono" Regular cut (icons one cell wide) from ryanoasis/nerd-fonts v3.5.1. ~65 MB total (Iosevka Term alone 14 MB), so they live in a separate opt-in module `zircon.fonts`; zircon.compose stays small. The descriptors stay in core (like the retro TTFs) so the shared examples code can list them.
- Monaspace comes from the Nerd Fonts "Monaspice" patch (Monaspace.tar.xz, 19 MB) rather than GitHub's own monaspace-nerdfonts zip (330 MB, every weight and format): same patcher version as the rest and it has an explicit Mono cut.
- Variant picks: BigBlueTerm Plus (437 lacks most Unicode), GohuFont uni14, ProggyClean plain, RecMono Linear.
- Every Nerd Font is narrow (width = height / 2), matching the examples app's tile sizes.
- TrueTypeTileset draws U+2500..U+259F in code (like kitty / Windows Terminal) for every TrueType font, not just Nerd Fonts.

## Tried and ruled out
- Taking box drawing glyphs from the font: TrueTypeTileset shrinks and centres each glyph to fit the cell, so `━ ┃ ▀ ▌` stopped short of the edges and every border and shadow broke into dashes in all 22 fonts. Stretching the font's cell box non-uniformly was rejected (letters distort up to ~25% for Overpass, OpenDyslexic, BigBlueTerm), so was a per-font natural width (breaks the half-width rule and the examples' size matching).

## Watch out
- The neobrutalism check box uses ☐ and ✓, which most of these fonts lack. On the JVM Skia falls back to a system font so it looks fine; in the browser there are no system fonts, so expect tofu. The user chose to leave it for now (options were: draw them in code too, or bundle a fallback symbols font).
- Only BMP icons work: a tile holds one Char, so the Material Design set (U+F0001+) is unreachable.
- Fonts with a narrow advance-to-line-height ratio (Overpass 0.40, OpenDyslexic 0.42) render visibly small text in a 1:2 cell.
- `NerdFonts.install()` must be called: Compose resources belong to their module and wasm has no service loading.

In the code: zircon.fonts/ (NerdFonts.install, composeResources/files/nerd_fonts + licenses/), zircon.core/.../api/NerdFontResources.kt, internal/resource/BuiltInNerdFontResource.kt, zircon.compose/.../tileset/BoxDrawing.kt (ARMS table generated from Unicode names), golden test box-drawing-in-code, zircon.fonts jvmTest renders every font to build/nerd_fonts/.
