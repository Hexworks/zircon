# 2.0 is one breaking release cut from master, with no pre-releases and no branches

The 2.0 work rewrites the renderer, the entry point, the theme model and most of the public API. It is done by one maintainer with agents, in small commits. All of it lands directly on `master`; there are no feature branches and no merge commits. The release is a single `2.0.0` when the plan in `TODO.md` is complete: no alphas, betas or release candidates, and no deprecation cycle from 1.x. Cobalt 2.0 is released first because Zircon depends on it ([ADR-0005](./0005-few-dependencies-formats-implemented-in-house.md)). Rejected: pre-releases (each one publishes an API that the next weeks would break again, and nobody is waiting on an intermediate state); a long-lived `2.x` branch beside a maintained 1.x (1.x gets no further work).

## Consequences

- `master` is not a usable 1.x any more and is not yet a released 2.0; it must still build and pass `check` at every commit.
- Because there is no deprecation cycle from 1.x, things can be deleted outright (`ColorTheme` in [ADR-0022](./0022-colortheme-removed-palettes-tuned-by-contrast.md)). Deprecated aliases added during 2.0 work, such as the old selector names in [ADR-0025](./0025-one-binary-selector-for-check-box-radio-and-toggle.md), are a courtesy, not a policy.
- Features that came up during the work but are not needed for 2.0 go to `ROADMAP.md` as short outlines; `TODO.md` is only the release plan.
