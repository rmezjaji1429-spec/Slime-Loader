# Slime Loader

An Android companion app for managing Terraria Mobile mod packages, built with Kotlin and Jetpack Compose.

## Current status

- Imports and validates Bunny Loader-style `.bl`, `.bmod`, and `.zip` packages.
- Inspects and stores PC tModLoader `.tmod` packages as opaque files (metadata only; no DLL execution or Terraria integration).
- Extracts packages into Slime Loader's private storage.
- Detects and launches the Google Play Terraria app.
- Does not yet execute mod code or connect to Terraria's internal game API.

A mod shown in the library, or marked enabled locally, is **not running in the game**. A `.tmod` import is metadata inspection and storage only.

## Runtime development

See [Runtime Architecture](docs/RUNTIME_ARCHITECTURE.md) for the runtime plan, [Managed Runtime Research](docs/MANAGED_RUNTIME_RESEARCH.md) for the Android C# runtime feasibility checkpoint, and [PC C# Mod Compatibility](docs/PC_MOD_COMPATIBILITY.md) for the feasibility plan for Terraria PC / tModLoader C# mods.

## Build

GitHub Actions builds the Android APK. See the Releases page for available builds.
- Reads basic metadata from PC tModLoader `.tmod` packages and stores them without executing their assemblies.

### Stable Android update signing

For install-over-existing updates, configure the repository Actions secrets `SLIME_KEYSTORE_BASE64`, `SLIME_STORE_PASSWORD`, `SLIME_KEY_ALIAS`, and `SLIME_KEY_PASSWORD` with the same private signing keystore for every build. Never commit the keystore or its passwords to the repository. Builds without all four secrets use the debug variant and may not update an APK signed with a different certificate.

- [Kotlin ↔ C# Bridge Design](docs/BRIDGE_DESIGN.md): protocol v1, validation rules, and transport decision.
