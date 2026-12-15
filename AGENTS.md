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