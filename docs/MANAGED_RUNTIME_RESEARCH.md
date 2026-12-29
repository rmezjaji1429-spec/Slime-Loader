# Managed runtime feasibility research

Research checkpoint: 2026-12-29

## Findings

- Unity documents IL2CPP as an ahead-of-time pipeline: managed C# assemblies are converted to C++, then compiled into target-native code. A regular C# DLL therefore cannot be treated as a plug-in for an IL2CPP game simply because a separate runtime is present.
- Mono documents an embedding API that lets a native host run managed code alongside its own native code. This supports investigating an independent C# scripting runtime for Slime Loader's own host API.
- Microsoft's .NET for Android documentation describes Mono as the runtime used by .NET Android apps for supported .NET 10-and-earlier targets. This is useful evidence for Android runtime feasibility, but it does not establish that an arbitrary native Android app can safely or legally load arbitrary assemblies, nor that this runtime can call into Terraria's IL2CPP internals.
- Android's NDK packages native shared libraries for specific ABIs and exposes JNI as the bridge between Kotlin/Java and C++. The current C++ bootstrap validates this packaging path only.

## Architecture decision

Keep two problems separate:

1. **Slime-managed C# extensions:** first prove a supported managed runtime on Android using a synthetic host API that belongs entirely to Slime Loader. Test start, call, exception handling, resource limits, and shutdown on an ARM64 device.
2. **Terraria game integration:** do not assume the managed runtime provides access to the game. A separate, versioned and legitimate integration contract is still required. Do not attempt to infer private offsets or rely on undocumented binary layouts.

The existing .NET 10 CI smoke test is not proof of Android runtime support. The existing JNI library is not proof of Terraria integration. Both labels must remain explicit in the app and documentation.

## Implemented next checkpoint: Android C# runtime probe

A separate .NET 10 Android app now lives at `runtime/android/ManagedRuntimeProbe`. It uses the supported .NET for Android application model (Mono runtime on .NET 10) to run a tiny C# activity on Android and display the runtime framework and process architecture.

GitHub Actions installs the .NET Android workload, builds this probe, and uploads its APK as the `slime-managed-runtime-probe` workflow artifact. This probe is deliberately separate from the Kotlin Slime Loader app. It proves that C# code can run in an Android app built with .NET; it does **not** embed Mono inside the existing Kotlin app, load arbitrary mod DLLs, or communicate with Terraria.

## Next acceptance tests

- Confirm the CI build produces the probe APK artifact.
- Install the probe on an ARM64 Android device and confirm it reports its runtime and architecture.
- Design a supported bridge between the Kotlin host and a managed runtime. Do not assume a .NET Android app library can simply be loaded into a Kotlin APK.
- Only after the bridge is demonstrated, add a tiny synthetic C# extension using a narrow host API.
- Keep the Terraria adapter marked unavailable until a supported and documented integration path is established for an exact game build.

## Official references

- Unity, Introduction to IL2CPP: https://docs.unity.com/en-us/engine/6000.3/manual/programming-environment/scripting-backends/il2cpp/il2cpp-introduction
- Mono, Embedding: https://www.mono-project.com/docs/advanced/embedding/
- Microsoft, .NET for Android build properties (UseMonoRuntime): https://learn.microsoft.com/dotnet/android/building-apps/build-properties
- Android NDK concepts (native libraries, JNI and ABIs): https://developer.android.com/ndk/guides/concepts
