# Zircon

Zircon is a tile engine and text GUI library; the designer is the app for drawing mockups with it. This glossary holds the terms the project has settled on so far.

## Language

### Designer

**Mockup**:
A picture drawn in the designer: a grid of cells of a fixed size, drawn with one font.
_Avoid_: Image, drawing, sprite

**Cell**:
One position of a mockup: a glyph and its foreground and background color, or nothing.
_Avoid_: Tile (a tile is what Zircon draws, a cell is what a mockup stores), pixel

**Empty cell**:
A cell that holds nothing and lets whatever is below show through.
_Avoid_: Blank cell, transparent tile

**Glyph**:
A single shape of a font, identified by its Unicode code point and known by a name.
_Avoid_: Character, icon, symbol

**Glyph catalog**:
The named glyphs offered for a font, grouped into categories.
_Avoid_: Glyph palette, icon list, charset

**Brush**:
What a click paints: a glyph, a foreground and a background, each of which can be switched off.
_Avoid_: Pen, tool, stamp

**Stroke**:
Everything painted or erased from one press of the mouse button to its release; one undo step.
_Avoid_: Edit, action, operation

**Swatch**:
A color offered for picking without typing its value.
_Avoid_: Palette entry, chip

**Font type**:
A kind of font the designer offers: CP437 sheets, retro fonts or Nerd Fonts.
_Avoid_: Font category, tileset type
