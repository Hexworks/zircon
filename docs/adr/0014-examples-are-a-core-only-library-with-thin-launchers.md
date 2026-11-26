# The examples are one core-only library with a launcher per renderer, and their UI is built with Zircon alone

The examples have to run in a desktop window, in the browser and in a terminal, and the terminal launcher builds for Kotlin/Native, where Compose does not exist. So `zircon.examples` depends on `zircon.core` only and holds every example plus the app shell (`ExamplesScreen`); `zircon.examples.compose` holds the Compose glue shared by `zircon.examples.desktop` and `zircon.examples.web`; `zircon.examples.terminal` runs the same screen through `runTerminal`. The shell uses no Compose controls: it is one full-window `TileGrid` with a Zircon `MatrixTabBar` (packages across the top, a package's examples down the side), a header of Zircon selectors, and the fps counter and error line as layers. Examples are built lazily on first show and get shown/hidden/frame hooks. Rejected: Compose Material controls around a grid per example (the first 2.0 demo app; it cannot run in the terminal and demonstrates Compose rather than Zircon); building every example up front (hidden examples with layers and animations would draw over the visible one, and the benchmark's per-frame fill would tax every tab); packages down the side and examples across the top (one package has 30 examples and a row holds about 7).

## Consequences

- The app itself is the demo of the horizontal, vertical and matrix tab bars. Do not add tab bar examples back to the fragments package.
- The minimum grid is 100x40 and examples lay out to the content size they are given; the terminal launcher exits with a message below that, and tilesets above 24 px are left out because the minimum grid would not fit a window.
- The data files live once in `zircon.examples/resources/files`: the Compose module includes them as a custom resources directory and the terminal launcher reads them from disk.
- Only a tile size change rebuilds the grid (the cell count changes); tileset, palette and component theme are applied in place, and the new screen takes over the old one's selection.
- Example names are global keys of the matrix tab bar and must be unique across packages. The package strip is exactly full at the minimum width, so new pages go into existing packages.
- 1.x examples that 2.0 cannot express (border modifiers, custom tiles, image tiles, screenshots, window title) were not ported.
