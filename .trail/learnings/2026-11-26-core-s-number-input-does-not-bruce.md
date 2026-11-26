---
title: "Core's number input does not take typing in 2.0, so the designer asks for sizes with digit-only text fields"
author: Bruce
date: 2026-11-26
branch: master
cost: { minutes: 1, tokens: 17845 }
id: l-97bf1662
scope: repo
status: active
src: agent
touches:
  - GLOSSARY.md
  - Makefile
  - README.md
  - build.gradle.kts
  - docs/adr/0030-the-designer-is-a-zircon-app-with-one-font-per-mockup.md
  - docs/guidelines/documentation.md
  - docs/readme.md
  - settings.gradle.kts
  - zircon.designer.desktop/build.gradle.kts
  - zircon.designer.desktop/src/jvmMain/kotlin/org/hexworks/zircon/designer/desktop/DesignerApp.kt
---

## Decided
The designer's New dialog asks for width and height with two plain text inputs that drop everything but digits, confirm on Enter, and clamp to 1..500 on confirm. Found on 2026-11-26 when the user could not type a size.

## Tried and ruled out
- Core's `horizontalNumberInput`: its key handling and its text are commented out since the 2.0 port, so it shows nothing and accepts no typing. Losing focus also sets its value to the minimum, because the empty text is read back as a number.

## Watch out
- The number input is public 2.0 API and broken for every user; repairing it in core is an open task, not done here.
- A screen test that only clicks a dialog's confirm button with the defaults does not prove its fields work: type into them.

In the code: `zircon.core/.../internal/component/impl/BaseNumberInput.kt`, `zircon.designer/.../ui/Dialogs.kt` (`addNumberField`), `DesignerScreenTest`.
