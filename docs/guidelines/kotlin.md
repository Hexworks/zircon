---
# This guideline is specific to the language the project uses, only share it for projects using the same language
type: language-specific
keywords: kotlin, multiplatform, clean-code, solid, dsl, builders, public-api, performance, coroutines, extension-functions, kdoc
paths: "**/*.{kt,kts}"
related: ./clean_code.md, ./solid.md, ./testing.md, ../adr/, ../../CONTRIBUTING.md
---

# Kotlin Guidelines

Kotlin-specific conventions on top of [Clean Code](./clean_code.md) and the official [Kotlin coding conventions](https://kotlinlang.org/docs/coding-conventions.html). Zircon is a Kotlin Multiplatform library (Kotlin 2.4), so some rules here exist because the code is published API, runs on every target, or runs once per tile per frame.

## Write common code first

Everything lives in `commonMain` unless a platform API is unavoidable. When it is, declare an `expect` next to the code that needs it and keep each `actual` as small as possible, so the behavior stays in common code and is tested once in `commonTest`.

Do:

```kt
// commonMain
internal expect fun currentTimeMs(): Long

// jvmMain
internal actual fun currentTimeMs(): Long = System.currentTimeMillis()
```

Don't:

```kt
// jvmMain: a whole feature that only one target gets
class JvmOnlyAnimationRunner { /* ... */ }
```

## Keep the public API explicit and free of internals

`zircon.core`, `zircon.compose`, `zircon.terminal` and `zircon.fonts` compile in explicit API mode: every public declaration states its visibility and its return type. The reasons are in [ADR-0004](../adr/0004-public-api-is-explicit-validated-and-kotlin-only.md).

- Public API goes into `org.hexworks.zircon.api`, implementations into `org.hexworks.zircon.internal`.
- Nothing from `internal` may appear in a public signature. `./gradlew check` enforces it (`checkApiLeaks`).
- The binary API is tracked in `<module>/api/<module>.api`. After an intentional API change run `./gradlew apiDump` and commit the result; an unintended diff in that file is a bug in the change.
- The API is Kotlin-only. Don't add `@JvmStatic`, `@JvmOverloads` or Java-shaped overloads for Java callers.
- The `Base*` abstract classes in `api` are extension points for users. Changing their constructors or abstract members breaks user code.

Do:

```kt
public interface Button : Component {
    public val text: String
}

internal class DefaultButton(/* ... */) : Button
```

Don't:

```kt
// leaks an internal type through a public signature
public fun Button.renderer(): DefaultButtonRenderer = /* ... */
```

## Builders are bare-noun DSLs

A builder is a Kotlin DSL with plain `var` properties, opened by a function named after the thing it builds (`button { }`, `tileGrid { }`). There are no `buildX` functions and no fluent `withX` chains.

Inside a nested DSL lambda the inner builder's properties shadow the outer scope's. Read an outer value through a labeled `this` (`this@Outer.size`), never by its bare name.

Do:

```kt
val ok = button {
    text = "OK"
    position = Position.create(2, 4)
}
```

Don't:

```kt
val ok = buildButton().withText("OK").withPosition(Position.create(2, 4)).build()
```

Default arguments plus named arguments cover most of what a builder does in Java; prefer them over overloads for plain functions.
If creating an object needs conditionals or other logic, keep the constructor private and expose a smart constructor (`create(...)` on the companion), so the object can only be made through the checks.
On a `data class` with a private constructor, add `@ConsistentCopyVisibility`, otherwise the generated `copy()` stays public and bypasses them.

## Use named arguments for complex function or constructor calls

If more than 2 parameters are passed to a function or a constructor, use named arguments instead of positional ones.
This matters most when the arguments have the same type (eg: `Int`, `Int`, `Int`), because a swapped pair still compiles.
Always name a `Boolean` argument, whatever the number of parameters: `true` alone says nothing at the call site.

Do:

```kt
drawBox(
    position = Position.create(0, 0),
    size = Size.create(10, 4),
    style = style,
)
```

Don't:

```kt
drawBox(Position.create(0, 0), Size.create(10, 4), style)
```

## Avoid Boolean parameters that switch behavior

A `Boolean` parameter that picks between two behaviors hides intent (`render(true)`). Prefer two functions, or an `enum` when there are more modes or the value is stored.
A `Boolean` that is plain data (`isSelected`, `allowUnselect`) is fine.

Do:

```kt
fun moveBy(offset: Position)
fun moveByUnchecked(offset: Position)
```

Don't:

```kt
fun moveBy(offset: Position, checkBounds: Boolean)
```

## Pick the error channel by who has to deal with the error

Following [ADR-0015](../adr/0015-exceptions-contained-per-unit-of-work.md):

- `require(...)` for an invalid argument, `check(...)` for invalid state, `error("...")` for a branch that cannot happen. These are programmer errors and they throw.
- A throw from user code that Zircon calls (a UI listener, an animation frame, a tile draw) must not kill the frame loop. Core contains it per unit of work and hands it to `reportError`, which logs it and calls `ZirconDefaults.current.onError`. New call sites that run user code follow the same pattern.
- A renderer that can't draw a tile or load a tileset draws a placeholder and reports the error; it doesn't fail the frame.
- Don't wrap a whole frame or a whole dispatch in one catch: one bad listener would then silence all the others.

Do:

```kt
for (listener in listeners) {
    try {
        listener.handle(event)
    } catch (e: Exception) {
        reportError("UI event listener", e)
    }
}
```

Don't:

```kt
try {
    listeners.forEach { it.handle(event) }
} catch (e: Exception) {
    // the listeners after the failing one never ran
}
```

## Catch narrowly and never swallow cancellation

Catch the specific exceptions you can recover from. In suspending code, `catch (e: Exception)`, `catch (e: Throwable)` and `runCatching { }` also catch `CancellationException`, which breaks coroutine cancellation.
If a broad catch is needed in suspending code, rethrow `CancellationException` first. A broad catch that hands the exception on (`reportError`) around non-suspending user code is fine.

Do:

```kt
try {
    loadTileset(resource)
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    reportError("tileset loader", e)
}
```

Don't:

```kt
val tileset = runCatching { loadTileset(resource) }.getOrNull()
```

## Respect structured concurrency

- Never use `GlobalScope`. Launch from a scope the caller passes in, or `coroutineScope { }`.
- `runBlocking` only in a launcher's `main` and in JVM tests; it doesn't exist on every target. Use `runTest` for coroutine logic in `commonTest`.
- A suspending call in a `finally` block runs in a possibly cancelled coroutine. Wrap it in `withContext(NonCancellable) { }`.

## Keep the render path free of per-tile allocation

Code under the render tick runs once per cell per layer per frame: 32,400 cells at 1080p with 8x8 tiles ([ADR-0010](../adr/0010-components-cache-their-rendering.md)). In `BaseRenderer`, the tile maps, `FrameData` and the renderers:

- no boxing: return a sentinel `Int` (`-1`) instead of `Int?`, use `IntArray`/`BooleanArray` instead of `List<Int>`/`Set<Int>`
- no string keys or string building per tile; cache by identity in front of a keyed map
- no per-tile collections or `Position`/`Size` objects; reuse buffers and bounds-check with ints first
- read per-layer and per-frame values once, outside the cell loop

Measure before and after with the benchmark demo or a JFR recording (`-XX:+DebugNonSafepoints`, or the attribution is wrong). Outside this path, prefer the clear version over the fast one.

Do:

```kt
private fun indexOf(x: Int, y: Int): Int = if (x in 0 until width && y in 0 until height) y * width + x else -1
```

Don't:

```kt
// boxes an Integer on every lookup
private fun indexOf(position: Position): Int? = /* ... */
```

## Handle null explicitly

- No `!!` in production code unless the code right above proves the value is non-null. Prefer `?: return`, `?: error("...")` or `checkNotNull(...)`.
- Parse with the `...OrNull` functions instead of catching the exception: `toIntOrNull()`.
- A public declaration whose value comes from a platform API declares its Kotlin type explicitly, with the nullability chosen on purpose.

Do:

```kt
val tileset = tilesets[resource.id] ?: error("No tileset loaded for ${resource.id}")
```

Don't:

```kt
val tileset = tilesets[resource.id]!!
```

## Prefer immutability

Declare `val` unless the value changes, and expose read-only types (`List`, `Map`, `StateFlow`). When a class keeps a mutable value but exposes a read-only view, use an explicit backing field instead of an `_x` / `x` pair.
Builders are the exception: their properties are `var` by design.

Do:

```kt
val status: StateFlow<Status>
    field = MutableStateFlow(Status())
```

Don't:

```kt
private val _status = MutableStateFlow(Status())
val status: StateFlow<Status> = _status.asStateFlow()
```

## Use scope functions sparingly

Use a scope function only when it removes a temporary variable or a null check: `?.let` for nullable values, `apply` for configuring an object, `also` for a side effect. Never nest them; use a plain `if` or a local `val` instead.

Do:

```kt
public fun zirconDefaults(init: ZirconDefaultsBuilder.() -> Unit): ZirconDefaults =
    ZirconDefaultsBuilder().apply(init).build().also { ZirconDefaults.current = it }
```

Don't:

```kt
val size = config?.let { c -> c.size?.let { s -> s.takeIf { it.width > 0 } ?: run { warn(); null } } } ?: Size.one()
```

## Match sealed types without `else`

Match a sealed type exhaustively, without an `else` branch, so adding a subtype makes the compiler point at every `when` that must handle it.
Use `else` only when the default truly applies to every future subtype, and say so in a comment.

Do:

```kt
when (tile) {
    is CharacterTile -> drawGlyph(tile)
    is GraphicalTile -> drawSprite(tile)
    is ImageTile -> drawImage(tile)
}
```

Don't:

```kt
when (tile) {
    is CharacterTile -> drawGlyph(tile)
    else -> drawSprite(tile)
}
```

## Group closely related declarations, keep files small

A file holds one public class, **or** a small family of closely related declarations: a sealed hierarchy, an interface with its small value types, or one feature's functions.
Name a single-class file after the class; otherwise name it after what it contains (`Errors.kt`, `BoxDrawing.kt`). Split a file once it grows past ~300 lines or holds unrelated things.
Subclasses of a sealed type need only the same package and module; keep them in one file while they are small.

Don't:

```kt
// Utils.kt: unrelated declarations that only share a file
fun Char.isBoxDrawing(): Boolean = /* ... */
fun clamp(value: Int, min: Int, max: Int): Int = /* ... */
object Ids { /* ... */ }
```

## Document every public declaration

Every public class, interface, object and non-override function in `api` gets a KDoc; it is what users of the library read. Document public properties too when their meaning is not obvious.
Keep it short: say what it means or why it exists, in the terms the README and the docs use. Don't restate the name or the signature.

Do:

```kt
/**
 * Called with every exception Zircon contained instead of letting it end the frame loop.
 */
public fun interface ErrorHandler {
    public fun onError(source: String, error: Throwable)
}
```

Don't:

```kt
/**
 * Error handler.
 */
public fun interface ErrorHandler {
    public fun onError(source: String, error: Throwable)
}
```

## Use private extension functions to improve readability

When an extension function makes the code easier to read but would not be useful outside its use site, make it `private`.
Don't leave an extension function public if it doesn't make sense outside its file or class; in explicit API mode a public extension is published API.

Do:

```kt
private fun Rect.clampTo(bounds: Rect): Rect = /* ... */
```

Don't:

```kt
// public, so every user of the library now sees `clampTo` in autocomplete
public fun Rect.clampTo(bounds: Rect): Rect = /* ... */
```

## Augment imported classes with extension functions where applicable

If an extension function on an imported class or interface makes the call site read better, or removes logic that would otherwise be repeated, add one.
Put it next to the code that needs it, not in a catch-all `Utils.kt`.

Don't over-use it: an extension that only renames an existing method, or that is used once, adds indirection without improving the code.
