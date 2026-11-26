# The terminal loop blocks the calling thread and reaches the tty without native or library dependencies

A terminal application owns the process's terminal: it must enter raw mode, the alternate screen and the mouse and keyboard modes, and it must leave them again whatever happens, or the user's shell is left unusable. `runTerminal(tileGrid, targetFps, quitKeys, beforeFrame, ...)` therefore blocks the calling thread and runs one loop: poll stdin until the next frame is due, parse, dispatch, run core's render tick, diff, write. The modes are reversed in `finally` and on SIGTERM and SIGHUP; an uncaught exception restores the terminal first and is then rethrown. The loop lives in the public `TerminalSession` so tests can drive it with a scripted `Tty`. The tty layer is an `expect`/`actual` `Tty`: Kotlin/Native uses `platform.posix` (termios, ioctl, poll); the JVM runs `stty` on `/dev/tty` in a subprocess and listens for WINCH with `sun.misc.Signal`. Rejected: JLine on the JVM (a large dependency for raw mode and a size query, against [ADR-0005](./0005-few-dependencies-formats-implemented-in-house.md)); the Java foreign function API for termios (needs Java 22, the library ships Java 17 bytecode); a coroutine-based non-blocking loop (the terminal has one reader and one writer, and restoring the tty is simplest when one function owns both ends).

## Consequences

- Everything the application does per frame runs on the loop thread through `beforeFrame` and the event listeners; the `onTerminalColors` callback runs there too.
- The JVM path needs a controlling terminal: a Gradle run task gives the process none, so the JVM launcher has to be started from a real terminal or under a pty harness.
- Anything written to stdout or stderr while the loop runs lands on the alternate screen; see [ADR-0018](./0018-terminal-holds-log-output-until-it-exits.md).
- Windows needs a third `Tty` on the Win32 console API before `mingwX64` can be added.
- A new `Tty` implementation, including test fakes, must implement every member (`writeError` was added later for the log flush).
