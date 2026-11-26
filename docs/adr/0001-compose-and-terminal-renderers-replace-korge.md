# Compose Multiplatform and a terminal renderer replace KorGE; Android waits for 2.1

Zircon 1.x drew through KorGE (and Swing before it), which tied the library to a game engine most users did not otherwise need. For 2.0 `zircon.korge` and `zircon.examples.korge` are deleted and core drops `korge-core`. There are two renderers: `zircon.compose` on Compose Multiplatform for jvm and wasmJs, and `zircon.terminal` for jvm, linuxX64, linuxArm64, macosX64 and macosArm64 (decided a day later, see [ADR-0011](./0011-terminal-cells-are-text-in-truecolor-with-diffed-output.md)). `zircon.core` builds for every Kotlin Multiplatform target and holds everything that is not drawing, so a renderer is a thin module over core's `BaseRenderer` tick. Rejected: keeping KorGE next to Compose (two graphical renderers to keep at parity for one maintainer); a `js` target for `zircon.compose` (Compose for web is wasm-only); shipping Android in 2.0 (the build machine has no Android SDK and the owner chose not to install one for this release; the AGP library plugin also wants `ANDROID_HOME` at configuration time, which would break every build on a machine without an SDK).

## Consequences

- Android consumers of `zircon.core` and cobalt resolve the `jvm` variant (Java 17 bytecode); only `zircon.compose` needs a real `androidTarget`, in 2.1.
- When Android arrives: `RuntimeShader` needs API 33, so below that the renderer of [ADR-0002](./0002-tile-grid-drawn-by-a-data-texture-shader.md) needs a fallback (native `drawVertices` with flat arrays or `Bitmap.setPixels`), font loading needs an `actual`, and the target has to be conditional on the SDK being present.
- `zircon.terminal` has no `mingwX64` target yet: its tty layer is POSIX and Windows needs the Win32 console API.
