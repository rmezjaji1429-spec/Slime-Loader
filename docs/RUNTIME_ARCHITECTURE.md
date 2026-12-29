# Slime Loader runtime architecture

## Goal

Build an original, maintainable mod-loading system for Terraria Mobile. The current app remains a package manager until a legitimate, version-compatible game integration exists. A package appearing in the library or having its local switch enabled must never be presented as running.

## What is confirmed today

- The Android app can import and safely extract `.bl`, `.bmod`, and `.zip` packages into its private storage.
- The importer validates package metadata and reports whether `content/main.js` is present.
- The app can detect and launch the Google Play Terraria package.
- There is currently no in-game runtime, game API bridge, asset replacement layer, or mod lifecycle.

## Required architecture

1. **Package layer** — validate manifests, dependencies, package versions, entry points, and file integrity. Keep extraction isolated from execution.
2. **Runtime core** — separate, constrained runtime profiles for supported JavaScript packages and (if the Android proof of concept succeeds) standalone C# components. Each profile needs explicit resource limits, error reporting, and a documented host API. Runtime availability does not imply Terraria API compatibility.
3. **Terraria adapter** — a separately versioned integration contract for a supported Terraria build. It translates game events and content registration to the runtime API. If no authorized and technically supportable integration point exists, this component remains unavailable.
4. **Asset service** — resolves mod assets through validated package-relative paths and applies them only through supported game integration points.
5. **Lifecycle and dependency manager** — loads enabled packages in deterministic dependency order, handles failures, and unloads or disables a mod without corrupting the game session.
6. **Compatibility and diagnostics** — records the exact game build and adapter version, rejects incompatible combinations, and exposes actionable logs.

## Implementation order

### Phase A — compatibility research
- Confirm the installed Terraria package identity and exact version/build on a test device.
- Identify a legitimate integration mechanism that can operate with that exact build.
- Review the applicable licenses and redistribution rights before reusing any third-party code.
- Do not bundle Terraria binaries, game data, proprietary assets, or private signing material.

### Phase B — standalone runtime tests
- Implement and test package metadata, dependency resolution, runtime lifecycle, resource limits, and error handling without connecting to Terraria.
- Evaluate a minimal Android-hosted C# proof of concept separately from the JavaScript runtime; see [PC C# mod compatibility](PC_MOD_COMPATIBILITY.md).
- Use synthetic test APIs and sample packages so runtime behavior can be tested safely and repeatably.

### Phase C — game adapter
- Proceed only after Phase A identifies an authorized integration point and its compatibility requirements.
- Keep the adapter version-specific. Never claim support for a game version based only on the app's package name or displayed version string.

### Phase D — device validation
- Test on a separate copy of user-created test worlds and packages.
- Verify startup, shutdown, failed-mod isolation, asset loading, and recovery after a crash before enabling general use.

## Important constraints

- Android apps run in separate sandboxes. Launching Terraria from Slime Loader does not grant Slime Loader access to Terraria's private memory, files, or internal APIs.
- This project will not bypass Android's app sandbox, defeat platform protections, or modify/distribute Terraria's proprietary game files.
- Bunny Loader is a technical reference, not code that this project can freely copy. Its repository identifies the app, native core, C# runtime, tools, and documentation as PolyForm Noncommercial 1.0.0; any reuse requires following that license and its restrictions. Slime Loader's implementation should remain original unless a specific component's license explicitly permits reuse.
- Package-format compatibility is not runtime compatibility. Supporting a manifest version does not mean the mod can run.

## References

- Bunny Loader licensing: https://github.com/JonataOliveiraa/Bunny-Loader/blob/main/LICENSING.md
- Bunny Loader contribution and repository rules: https://github.com/JonataOliveiraa/Bunny-Loader/blob/main/CONTRIBUTING.md
- Bunny Loader mod/package concepts: https://github.com/JonataOliveiraa/Bunny-Loader

## C# prototype checkpoint

An initial standalone C# contract now lives at
`runtime/csharp/SlimeLoader.CSharpApi`. It defines a minimal component
lifecycle (`OnLoad` / `OnUnload`) and a narrow host context for logging
and settings. `runtime/csharp/SmokeTest` exercises the contract, and the
Android build workflow runs that smoke test with .NET 10 before building the APK.

This is a CI-hosted prototype, not an Android runtime. It must not be described
as support for PC `.tmod` packages or as Terraria integration. Android runtime
hosting, isolation, package compatibility, and a legitimate game adapter remain
separate uncompleted milestones.

## PC package inspection milestone

The Android importer can now identify and store a PC `.tmod` package after
reading its container metadata. It deliberately treats the package as opaque:
no DLL is extracted or loaded. Parser tests cover the metadata table ordering,
invalid headers, and path traversal rejection. This does not provide tModLoader
API compatibility or in-game mod execution.
