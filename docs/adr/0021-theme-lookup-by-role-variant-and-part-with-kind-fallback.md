# Theme entries are looked up by role, variant and part, falling back to the component's kind

A flat list of roles (`BUTTON_PRIMARY`, `CARD_TITLE`, ...) multiplied with every new composite and every new emphasis. Since 2026-11-16 a theme key is three closed enums: `ComponentRole` (what the component is, or which composite it belongs to), `Variant` (`DEFAULT`, `PRIMARY`, `SECONDARY`, `LINK`, `INFO`, `SUCCESS`, `WARNING`, `ERROR`) and `Part` (title, body, dismiss button and so on). A component also carries its `kind`, the role its builder made it (a card's title is of kind `LABEL` with role `CARD` and part `TITLE`). Lookup tries (role, variant, part), then (role, default variant, part), then (kind, variant), then (kind, default variant), first in the active theme and then in the default theme. Role `NONE` resolves to nothing at all. Rejected: falling back from a part to the composite's own entry (the key without a part is the composite container's entry, so a card title would have inherited the card's frame); letting role `NONE` fall back to the kind (`NONE` is how layout-only panels opt out of theming, and the first run framed every one of them); variants as strings or value classes (variants must mean the same thing in every theme, so the set is closed).

## Consequences

- A theme must define an entry for every part whose look should differ from the plain kind. A missing part entry silently becomes the kind's look; it is not an error.
- Adding a variant or a part is a change to core's public API, not something a theme can do on its own.
- Selected, pressed and similar states are not part of the key: renderers read them from the component (`isSelected`, `isPressed`), and the palette's `selection` colors them.
- A selected tab and an unselected tab are different components with the same role and orientation, drawn by one renderer.
