# Renderers are tested against golden output on the JVM; browser and native are checked by hand

A renderer's result is pixels or escape sequences, and unit assertions on intermediate state do not catch a wrong frame. `zircon.compose` therefore renders through the real pipeline (tilesets, `FrameData`, the shader) into an offscreen raster surface and compares with PNG files in `src/jvmTest/resources/golden`. `zircon.terminal` puts the tty behind a `Tty` interface, drives the session with a scripted `FakeTty`, and compares the bytes written with `.ansi` files (ESC shown as `␛`); key and mouse sequences have table tests. Both regenerate with `UPDATE_GOLDENS=1`. The examples modules render every example once through each renderer as a smoke test. The wasmJs build and real terminal emulators are checked by running the examples before a release; `zircon.terminal/README.md` holds the terminal checklist. Rejected: browser automation for wasm goldens (a headless Chrome with a real GPU in CI for one target); testing the terminal renderer through Gradle run tasks (Gradle gives the process no tty; end-to-end checks used a pty harness outside the build).

## Consequences

- A deliberate visual change, such as a new default palette, means regenerating the goldens of both renderers and looking at the diff before committing it.
- PNG viewers show transparent pixels as white: a white bar in a golden usually means nothing was drawn there.
- Goldens only run on the JVM, so a wasm-only or native-only regression (font loading, Skiko interop, POSIX tty code) is caught only by the manual pass.
- Performance bars are judged on the JVM too: Kotlin/Native runs the same per-cell code about three times slower than HotSpot.
