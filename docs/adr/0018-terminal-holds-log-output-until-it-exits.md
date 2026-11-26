# The terminal renderer holds log output back while it owns the screen and prints it on exit

Cobalt's default log sink prints to stdout, which in a terminal application is the screen: log lines, including the contained-error reports of [ADR-0015](./0015-exceptions-contained-per-unit-of-work.md), scribbled over the alternate screen. The library handles this, not each application: `TerminalSession.run()` swaps the default sink for a bounded in-memory buffer (1000 entries, oldest dropped, drop count reported) once the tty is open, and after the modes are left and the tty is closed it restores the sink and prints the buffer to stderr. An application that installed its own sink keeps it and is responsible for keeping it off the terminal; the session tells the two apart through `LoggerFactory.defaultSink`, added to cobalt for this purpose. Rejected: logging to stderr during the session (stderr is the same tty); switching to the normal screen to print and back (flickers); always writing a log file (surprise writes and a path to configure); returning the buffered lines for the application to print (every application would repeat the same loop).

## Consequences

- Nothing is visible while the application runs; a crash-free session with no warnings prints nothing on exit.
- Library code must not log at INFO or above on a hot path: it would all be dumped at exit, and past 1000 entries the oldest are lost.
- A stray `println` in core bypasses the sink and corrupts the screen. Core has none; keep it that way.
- Live logging when stderr is redirected to a file is a `ROADMAP.md` entry, not part of 2.0.
