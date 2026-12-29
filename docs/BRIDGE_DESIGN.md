# Slime Kotlin ↔ C# bridge

Updated: 2026-12-29

## Transport prototype

The first transport prototype uses Android Messenger IPC between:
- Kotlin app package: `com.slimeloader.app`
- .NET Android probe package: `com.slimeloader.managedprobe`

The C# probe exposes a read-only Messenger service. The service is protected by the Android signature-level permission `com.slimeloader.permission.MANAGED_BRIDGE`; the Kotlin app requests that permission. Android grants it only when both packages are signed by the same certificate. If the signatures do not match, binding must fail closed.

The Kotlin client uses an explicit component name, a 5-second timeout, request correlation IDs, response validation, and cancellation cleanup.

## Protocol v1 operations

- `runtime.hello`: returns a protocol greeting.
- `runtime.health`: returns a synthetic probe health response.
- `component.list`: returns an empty list.

These are diagnostic-only operations. No mod assembly loading, arbitrary code execution, filesystem access, process access, or Terraria integration is exposed.

## Important build/install requirement

Both APKs must be signed with the same persistent signing certificate. Debug APKs produced by different machines or workflows may not share a certificate. A signature mismatch is an expected security rejection, not a reason to weaken the permission. The CI pipeline must eventually sign both artifacts with the same configured key before device-level IPC testing.

## Current limitations

This is a transport implementation, not proof of a successful device connection. It must compile, both APKs must be installed with matching signatures, and the hello/health calls must be tested on an ARM64 Android device. The service is a separate managed probe app, not yet embedded in the main Slime Loader package.

## Next acceptance steps

1. Build both apps.
2. Configure one persistent signing certificate for both.
3. Install the managed probe first (it declares the signature permission), then install Slime Loader.
4. Install both on one device.
4. Verify `runtime.hello` and `runtime.health`.
5. Add a harmless component registration contract only after transport verification.
