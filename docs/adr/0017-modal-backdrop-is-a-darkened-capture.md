# A modal's backdrop is a darkened static capture of the screen

In 1.x a modal dimmed what was behind it with a translucent filler. 2.0 has no alpha ([ADR-0006](./0006-sealed-tiles-without-alpha-or-per-tile-texture-effects.md)), so that filler became an opaque fill that hid everything below a dialog. Now `openModal` captures the screen with `TileGrid.captureFrame()` (public API), crops it to the modal's bounds, darkens it by the modal's `darkenPercent` and draws that as the modal's background. The capture flattens components and layers with the same top-down, stop-at-opaque walk the renderer uses (shared code), so the capture and the frame agree by construction. Rejected: dimming the lower layers live in the renderers (it touches the per-cell hot path and both renderers for a feature that only needs a snapshot); a new sealed `Tile` subtype that carries its tileset (every tileset would draw nothing for it until taught to unwrap it); one captured graphics per tileset (no single image, and the modal renderer gets complex).

## Consequences

- Whatever is under a modal stops animating while it is open. Accepted: it is a screenshot.
- Nested modals compound: each level captures the already darkened view, and closing one restores the previous view with no bookkeeping.
- `CharacterTile` carries an optional tileset so a captured tile from a layer with another tileset keeps its look. Only character tiles are darkened; graphical tiles have no colors in core and stay as they are.
- The grid's own layers render above components and therefore above modals, as in 1.x. Tiles drawn straight onto a screen are not covered by a backdrop.
- Events go only to the top modal. The container stack is not walked on `Pass`, which used to close every nested modal with one click.
