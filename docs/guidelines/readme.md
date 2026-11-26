# Guidelines

Guidelines define how the project should be developed and documented across multiple changes. They are not architecture decisions themselves; instead they describe the preferred way to work within the architecture that the ADRs and the current codebase establish.

Whenever you make a change in the codebase try to find the relevant file(s) based on what you want to change and use the guidelines written there.

For example if you want to add a component to `zircon.core` you should look at [Kotlin](./kotlin.md), [Clean Code](./clean_code.md) and [Testing](./testing.md).

Each guideline file contains _frontmatter_ with a `keywords` that will help you find the right one. It also contains an optional `related` field that contains paths to related markdown files.

Guidelines can also declare when they apply: `paths` (globs of files, e.g. `"**/src/*Test/**"`) and `commands` (shell command prefixes, e.g. `"git commit"`). A hook reminds agents of the matching guidelines before they edit a file or run a command, and the `guidelines` skill describes how to apply them and the full frontmatter format.

## Available Guidelines

- [Architecture](./architecture.md)
- [Clean Architecture](./clean_architecture.md)
- [Clean Code](./clean_code.md)
- [Documentation](./documentation.md)
- [Git](./git.md)
- [Kotlin](./kotlin.md)
- [SOLID](./solid.md)
- [Testing](./testing.md)
