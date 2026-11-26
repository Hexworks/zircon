# Designer road map

What the designer does not do yet, as short outlines. The goal is everything
[REXPaint](https://www.gridsagegames.com/rexpaint/) does, with a better user experience,
built on Zircon. The first version has one layer and one tool; see the
[README](./README.md) for what exists.

## Drawing tools

Line, rectangle, oval, fill and text tools next to the cell brush, with a preview while
dragging, as in REXPaint. Box drawing helpers on top: a rectangle tool that draws a frame
with a chosen box type, and a shadow tool.

## Layers

Several layers per mockup, with show, hide, lock and reorder. `.xp` already stores up to
nine; today a file with several layers opens flattened.

## Selection, copy and paste

A rectangular selection that can be moved, copied, cut and pasted, also between mockups.

## Resizing a mockup

Changing the size of an existing mockup, with a choice of which side grows or shrinks.

## Colors

A custom palette that is saved with the designer's settings (REXPaint's palette files), and
a picker with sliders (HSV, RGB) next to the swatches and the hex fields.

## Export

PNG export of the mockup as it is drawn with the picked font. A text export for terminals
(ANSI) is a candidate too.

## Remembering the font

`.xp` has no place for the font a mockup was made with. Options: a sidecar file, or a
Zircon-native format next to `.xp`. Rejected for the first version because it means more
files to share.

## Fonts beyond the bundled ones

Loading a font file from disk, and listing the glyphs a font really has instead of the
Code Page 437 set for every retro font.

## More launchers

A browser launcher and a terminal launcher. The app is common code and uses no Compose
controls, so both need only the launcher module (file access differs per platform).

## Asking before the window closes

Closing the window with unsaved changes should ask first, like `New` and `Open` do.

## Its own repository

The designer moves out of the Zircon repository once Zircon 2.0 is published and the
designer can depend on the released artifacts.
