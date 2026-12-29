# Slime Loader runtime architecture

## Goal

Build an original, maintainable mod-loading system for Terraria Mobile. The current app remains a package manager until a legitimate, version-compatible game integration exists. A package appearing in the library or having its local switch enabled must never be presented as running.

## Current native-engine milestone (0.7.1)

The Android app now builds and packages an original C++20 shared library, `libslime_engine.so`, through the Android NDK and CMake. A small JNI bridge reports the native engine and API versions to the Kotlin app at startup.

This is an engine bootstrap and build-pipeline milestone only. It does not attach to Terraria, inspect game memory, resolve IL2CPP symbols, load C# assemblies, or execute mods. The status response explicitly reports `BOOTSTRAP_ONLY`, `terrariaAdapter=false`, and `modExecution=false`.

## What is confirmed today

- The Android app can import and safely extract supported package formats into its private storage.
- The importer validates package metadata and reports package contents without claiming that they are running.
- The app can detect and launch the Google Play Terraria package.
- The app packages its own native C++20 library and calls it through JNI.
- There is no in-game runtime, game API bridge, asset replacement layer, or mod lifecycle yet.

## Required architecture

1. **Package layer** — validate manifests, dependencies, package versions, entry points, and file integrity. Keep extraction isolated from execution.
2. **Native engine** — own the Android-native bootstrap, diagnostics, ABI checks, and stable internal interfaces. Keep it independent of proprietary Terraria files.
3. **Managed runtime** — evaluate a supported Android-hosted managed runtime with documented lifecycle, isolation, resource limits, and a narrow host API. The existing .NET smoke test runs in CI only and is not an Android runtime.
4. **Terraria adapter** — a separately versioned integration contract for a supported Terraria build. Proceed only if a legitimate, documented integration point is established.
5. **Asset service** — resolves mod assets through validated package-relative paths and applies them only through supported game integration points.
6. **Lifecycle and dependency manager** — loads enabled packages in deterministic dependency order, handles failures, and unloads or disables a mod without corrupting the game session.
7. **Compatibility and diagnostics** — records the exact game build and adapter version, rejects incompatible combinations, and exposes actionable logs.

## Implementation order

### Phase A — native foundation
- Build the Android NDK/CMake target for supported ABIs.
- Expose a narrow JNI boundary and native diagnostics.
- Add automated build validation for the native library.
- Keep the bootstrap independent of Terraria internals.

### Phase B — managed runtime research
- Evaluate a legally distributable Android-compatible managed runtime.
- Prove managed component startup and shutdown using synthetic host APIs.
- Define package signing, permissions, resource limits, and failure isolation.
- Do not claim C# mod support until this runs on Android.

### Phase C — compatibility and adapter research
- Confirm the installed Terraria package identity and exact version/build on a test device.
- Identify a legitimate integration mechanism that can operate with that exact build.
- Review applicable licenses and redistribution rights before reusing third-party code.
- Do not bundle Terraria binaries, game data, proprietary assets, or private signing material.

### Phase D — device validation
- Test on a separate copy of user-created test worlds and packages.
- Verify startup, shutdown, failed-mod isolation, asset loading, and recovery after a crash before enabling general use.

## Important constraints

- Android apps run in separate sandboxes. Launching Terraria from Slime Loader does not grant Slime Loader access to Terraria's private memory, files, or internal APIs.
- This project will not bypass Android's app sandbox, defeat platform protections, or modify/distribute Terraria's proprietary game files.
- Bunny Loader is a technical reference, not code that this project can freely copy. Its repository identifies major components as PolyForm Noncommercial 1.0.0; any reuse requires following the applicable license. Slime Loader's implementation remains original.
- Package-format compatibility is not runtime compatibility. Supporting a manifest or container format does not mean the mod can run.

## C# prototype checkpoint

An initial standalone C# contract lives at `runtime/csharp/SlimeLoader.CSharpApi`. Its smoke test runs in GitHub Actions with .NET 10. It is not an Android runtime or Terraria integration.

## PC package inspection milestone

The Android importer can identify and store a PC `.tmod` package after reading its container metadata. It deliberately treats the package as opaque: no DLL is extracted or loaded. This does not provide tModLoader API compatibility or in-game mod execution.
