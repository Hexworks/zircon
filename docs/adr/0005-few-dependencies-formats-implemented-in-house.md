# Core has four runtime dependencies; reflection, logging and compression libraries are out

`zircon.core` builds for every Kotlin Multiplatform target, and each dependency has to exist on all of them. 2.0 therefore keeps cobalt, kotlinx-collections-immutable, kotlinx-coroutines and kotlinx-serialization-json, and drops KorGE, kotlin-reflect (test only now), kotlin-logging, slf4j, logback and mockk. Logging goes through cobalt's `LoggerFactory`. Tileset and animation metadata moved from YAML to JSON because kotlinx-serialization has no multiplatform YAML. Inflate, zip and gzip (needed for graphical zip tilesets, REXPaint `.xp` and `.zap` animations) are implemented in core as a port of puff/tinf, since no compression library covers every target. Core does no file access: it exposes a `loadBytes` seam and `ByteArray` APIs, and the bundled files ship in `zircon.compose` as Compose resources. Tests use kotest assertions and hand-written fakes. Rejected: per-platform `expect`/`actual` wrappers around platform zlib (the in-house port is small, and one code path is tested once for all targets); dropping the zip-based formats (every 1.x asset format stays); a mocking library (mockk is JVM-only).

## Consequences

- Cobalt 2.0 had to come first: all targets, no reflection or logging libraries, Java 17 bytecode. Until it is on Maven Central, Zircon consumes it from `mavenLocal`, so a cobalt fix needs `publishToMavenLocal` there before Zircon sees it.
- Nothing in library code may use reflection or JVM-only APIs in `commonMain`; a JVM-only convenience goes into a `jvmMain` source set of a renderer module.
- A renderer or launcher that is not Compose must supply its own `loadBytes` (the terminal examples read the files from disk).
