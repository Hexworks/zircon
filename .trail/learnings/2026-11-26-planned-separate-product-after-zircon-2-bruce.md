---
title: "Planned separate product after Zircon 2.0 ships: a TUI/Nerd Font UI designer app built…"
author: Bruce
date: 2026-11-26
id: l-c575bb4f
scope: repo
status: active
touches:
  - ROADMAP.md
---

## Decided
On 2026-11-09 the user decided to build a TUI designer as a **separate product** (not a zircon module, not in ROADMAP.md yet), once the new zircon version is released.

Need: Monosketch-style canvas but with colors, box/shadow drawing helpers using box-drawing chars, and above all a Nerd Font glyph palette. Research on 2026-11-09 found nothing that covers this; the user tried durdraw, termdraw and others and judged them all bad. Only Nerd Font glyph pickers exist (nerdfonts.com cheat sheet, nerdy.nvim, Raycast picker).

**Why:** gap in the market, and it dogfoods zircon's Compose renderer, TTF loading and truecolor.

## Watch out
don't add it to ROADMAP.md or zircon itself unless asked. Bring it up when the 2.0 release lands or when the user mentions the designer. See zircon-2-0-plan for release sequence.

_From Claude Code's memory of this repo, last updated Nov 9._
