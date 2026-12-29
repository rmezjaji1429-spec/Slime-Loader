# PC C# mod compatibility plan

## User goal

Investigate whether Slime Loader can support C# mods made for Terraria PC / tModLoader on Android, while keeping the Android app and Terraria installation intact.

## Direct answer

A PC tModLoader mod cannot be assumed to run on Terraria Mobile by copying its DLL or `.tmod` file to Android. A typical mod is compiled against PC-side tModLoader and Terraria assemblies, game APIs, runtime assumptions, and sometimes native libraries. Android has a different game build and platform environment. Adding a .NET runtime alone does not provide those missing APIs.

## Compatibility levels

| Level | What it means | Feasibility |
|---|---|---|
| C# code libraries | Reuse platform-neutral C# logic that has no Terraria/tModLoader dependencies | Possible after a .NET runtime and packaging path are proven |
| Content/assets | Reuse textures, sounds, and data after validating formats and mapping them to supported mobile hooks | Depends on each asset and available integration |
| tModLoader API subset | Support selected APIs through an original compatibility layer | Large project; requires a legitimate game adapter |
| Full PC tModLoader mod | Run arbitrary existing PC mods unchanged, including their PC hooks and dependencies | Not a realistic initial target; cannot be promised |

## Proposed design

1. Keep PC mod files isolated and inspect metadata before any execution.
2. Identify the exact tModLoader release, target framework, and Terraria PC version required by a candidate mod.
3. Build a small proof of concept that runs a harmless, standalone C# library on Android without accessing Terraria.
4. Define a Slime Loader C# host API. Do not pretend it is the tModLoader API.
5. Add compatibility shims only for APIs that can be implemented correctly through an authorized mobile integration point.
6. Reject unsupported hooks, native dependencies, and incompatible game versions with clear diagnostics.
7. Test one deliberately small sample mod at a time. Expand the supported API only after repeatable device tests.

## First technical milestone

Before attempting to load a real PC mod, prove that the Android app can:
- identify a candidate C# package and its target framework;
- run a minimal, trusted C# test component in an isolated runtime;
- pass a small documented host API call;
- stop execution and report errors without affecting the game.

This milestone is a runtime experiment only. It does not imply Terraria integration or tModLoader compatibility.

## Security and legal boundaries

- Treat third-party mods as untrusted code. Never execute imported code automatically on import.
- Do not grant mod code unrestricted access to Android, private app data, or the filesystem.
- Do not patch, redistribute, or bundle proprietary Terraria PC/mobile binaries.
- Do not copy tModLoader or another loader's implementation without checking its exact license and complying with it.
- Android app sandboxing means Slime Loader cannot control Terraria's internal process simply because it can launch the game.

## Go / no-go decision

The project should proceed to a Terraria adapter only after a documented, authorized integration point is identified for the exact supported mobile build. If no such point exists, Slime Loader can still manage packages and run standalone C# tools, but must not claim to load mods into Terraria.

## References to investigate

- tModLoader documentation: https://github.com/tModLoader/tModLoader/wiki
- tModLoader source and licensing: https://github.com/tModLoader/tModLoader
- .NET for Android documentation: https://learn.microsoft.com/dotnet/android/

## C# API prototype status

The repository now contains an initial standalone .NET 10 contract under
`runtime/csharp/SlimeLoader.CSharpApi` and a smoke-test executable under
`runtime/csharp/SmokeTest`. GitHub Actions compiles and runs this test.

This is deliberately a host-API prototype only. It proves that the contract
and sample component compile and execute in the CI environment. It does **not**
prove that C# can execute inside the Android app, does not load `.tmod` files,
and does not provide Terraria or tModLoader APIs. The next milestone is to
evaluate an Android-hosted .NET runtime and its packaging/deployment model.

## Current Android app behavior for .tmod

Slime Loader now recognizes the tModLoader container header and reads its
metadata table (loader version, mod name/version, file count, and DLL count).
It stores the original package as an opaque file. It does not extract or load
assemblies, verify the stored hash/signature, execute code, or connect the mod
to Terraria. The parser has unit tests for valid metadata, invalid headers,
and unsafe paths. This is a package-inspection milestone only.
