# The component under a mouse press captures the drag and the release

The event dispatcher used to pick the target of every mouse event by cursor position. A drag that left the pressed component went to whatever was under the cursor, and the release deactivated that other component: a slider stopped following as soon as the cursor left its row and stayed highlighted. Since 2026-10-31 `UIEventToComponentDispatcher` does implicit capture for every component, with no opt-in: `MOUSE_PRESSED` stores its target, and every `MOUSE_DRAGGED` and the `MOUSE_RELEASED` go to that component wherever the cursor is. While captured, no other component gets `MOUSE_ENTERED` or `MOUSE_EXITED`; the captured component does get them when the cursor crosses its own bounds, so a button un-highlights when dragged off; on release, hover is re-synced to the component under the cursor. This is the model of Compose (checked against its pointer input sources), JavaFX and Qt. Rejected: fixing the slider alone by subscribing to root-level drags on press (the scroll bar and every future draggable would reinvent it); an opt-in capture flag (nobody would opt out); Swing's model, where enter and exit still fire everywhere during a drag and each widget ignores them while a button is held (pushes the check into every component); pure pointer capture with no boundary events to the captured component (a button would stay highlighted while dragged off it).

## Consequences

- A component can receive drag positions outside its bounds and outside the grid; draggable components clamp.
- A component that deliberately swallows `MOUSE_EXITED` during its own drag (the slider stays active) must apply the exit itself on release: the dispatcher does not re-send it.
- `MOUSE_CLICKED` stays routed by position. Selectors commit on release and cancel when released outside ([ADR-0025](./0025-one-binary-selector-for-check-box-radio-and-toggle.md)).
- A captured component that is detached mid-drag drops the capture.
