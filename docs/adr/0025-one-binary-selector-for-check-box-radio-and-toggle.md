# Check box, radio button and toggle button are one BinarySelector told apart by role and allowUnselect

The three components were separate interfaces, implementations, builders and per-kind state enums that had drifted apart: each had its own press and release bugs, and a fix to one did not reach the others. Since 2026-11-17 there is one component, `BinarySelector`. Its role (`CHECK_BOX`, `RADIO_BUTTON`, `TOGGLE_BUTTON`) picks the look through the theme ([ADR-0021](./0021-theme-lookup-by-role-variant-and-part-with-kind-fallback.md)) and `allowUnselect` picks the behavior (false is the radio rule: a click never unselects, only the group does). Renderers derive the mark from `isPressed` and `isSelected`. All three commit on release and cancel when the release happens outside ([ADR-0016](./0016-pressed-component-captures-the-mouse.md)). `ExclusiveSelectionGroup<T>` replaces `RadioButtonGroup` and works for any `Selectable` with a key. The old names remain as deprecated typealiases and the three builders as thin subclasses of `BinarySelectorBuilder`, so the DSL did not change. Rejected: one builder with the kind as a parameter (the space reserved for the mark is a constructor argument, and the no-argument builders are public API); keeping the old names as thin sub-interfaces (the one implementation would have to implement all three and keep the dead state enums).

## Consequences

- Every `Selectable` has a `key`, derived from its text by default. A selector with neither text nor key does not build, so icon-only check boxes need an explicit key.
- Keys in an exclusive group must be unique and non-blank; the group drops the selection when the selected member detaches.
- A toggle button now commits on release like the others. A synthetic click in a test is a press followed by a release.
- New two-state controls should be a role and a renderer on `BinarySelector`, not a new component.
