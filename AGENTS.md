# AGENTS.md

## Project

Lyra is a small Android app with a home screen widget for suggesting short restorative activities and reminders.

## Tech stack

- Kotlin
- Jetpack Compose
- Android SDK
- Jetpack Glance for the widget (when we start implementing it)

## Development principles

- Start with the smallest working implementation.
- Prefer simple, readable code over elaborate architecture.
- Add files, dependencies, abstractions, and libraries only when they are needed for the current task.
- Do not implement features ahead of the current task.
- Do not introduce unnecessary layers, repositories, ViewModels, navigation, or dependency injection.
- Keep the project easy to understand and maintain.

## Workflow

- Explain the intended changes before making substantial modifications.
- For planning tasks, do not edit files.
- For implementation tasks, make the requested changes and verify the build.
- Do not silently change project requirements or introduce additional features.
- Report what was changed, what was tested, and any remaining issues.

## Current priority

Create a minimal Android project that builds successfully and can be installed and launched on a physical device.

Do not implement the widget, persistence, notifications, or activity library yet.

## Verification proportionality

- Do not run the full test suite after every small change.
- Pick checks according to the size and risk of the change.
- For small isolated changes, a successful debug build plus one targeted manual check (if needed) is enough.
- Do not write tests just to cover simple static UI elements.
- Use targeted tests for business logic, database changes, migrations and critical scenarios.
- Run the full test suite only when the scale or risk of the change really requires it.
- Do not run several redundant checks of the same result.
- Do not run a release build unless it is necessary or explicitly requested.
- Keep answers short: no long intermediate reports, answer the substance.
- If a real device is connected, run tests and manual checks on it, not on an emulator.