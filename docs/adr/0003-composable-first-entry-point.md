# The entry point is a composable; core has no application or loop of its own

In 1.x core owned the application: `Application`, `VirtualApplication`, `start()` and a continuous loop, with the renderer plugged in underneath. That model does not fit Compose, where the host owns the window, the frame clock and the tree. In 2.0 the entry point is `TileGridView`, a `@Composable` the user drops into their own tree with a `TileGrid` built by `tileGrid { }`; `runDesktop` is a JVM-only convenience that opens a window around it. Core keeps `TileGrid`, `Screen`, the config of [ADR-0009](./0009-per-grid-config-and-process-wide-defaults.md) and a backend-neutral render tick (`BaseRenderer`) that each renderer drives from its own clock: Compose from `withFrameNanos`, the terminal from the blocking loop of [ADR-0013](./0013-terminal-loop-blocks-and-reaches-the-tty-without-dependencies.md). Rejected: keeping `Application` as a facade over Compose (it would own a window the user cannot compose into, and several grids per window would need a second API).

## Consequences

- Window concerns (title, full screen) are parameters of `runDesktop`, not Zircon configuration; anything more (an icon, several windows) means writing your own `Window` around `TileGridView`.
- Several `TileGridView`s can live in one window, which is why building a grid may not touch process-wide state.
- A `Screen` is only obtained from a grid (`tileGrid.toScreen()`), never built on its own.
