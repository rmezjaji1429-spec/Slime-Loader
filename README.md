# Slime Loader

An Android companion app for managing Terraria Mobile mod packages, built with Kotlin and Jetpack Compose.

## Current status

- Imports and validates supported mod package archives.
- Extracts packages into Slime Loader's private storage.
- Detects and launches the Google Play Terraria app.
- Does not yet execute mod code or connect to Terraria's internal game API.

A mod shown in the library, or marked enabled locally, is **not running in the game**.

## Runtime development

See [Runtime Architecture](docs/RUNTIME_ARCHITECTURE.md) for the independent runtime plan, compatibility gates, and implementation phases.

## Build

GitHub Actions builds the Android APK. See the Releases page for available builds.
