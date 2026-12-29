# Slime Kotlin ↔ C# bridge design

Design checkpoint: 2026-12-29

## Decision

Use a versioned, transport-neutral request/response contract first. Do not couple the contract to JNI, Binder, sockets, or a specific .NET hosting implementation until the Android runtime probe has been built and tested on a real ARM64 device.

The first transport adapter will be selected after the probe:
- If the managed runtime can be hosted in the existing app through a supported .NET Android packaging model, use an in-process adapter.
- Otherwise, keep the managed runtime as a separately installed Android service and evaluate Android Binder IPC with explicit package identity and signature-level permission checks. Do not expose an unauthenticated exported service.

## Protocol v1

Each request contains:
- `protocolVersion`: currently 1.
- `requestId`: caller-generated correlation identifier.
- `operation`: one of the allow-listed operations.
- `payload`: bounded text payload (maximum 16 KiB).

Each response contains:
- `protocolVersion`, matching `requestId`, `ok`, `status`, bounded `payload`, and optional `errorCode`.

Initial allow-list is intentionally read-only:
- `runtime.hello`
- `runtime.health`
- `component.list`

No arbitrary method invocation, assembly loading, filesystem access, process access, or Terraria API is exposed by protocol v1.

## Validation and safety

- Reject unknown protocol versions and operations.
- Reject empty/oversized request identifiers.
- Reject payloads larger than 16 KiB.
- Require response correlation IDs to match.
- Require a stable error code on failed responses.
- Keep all component execution disabled until runtime isolation, cancellation, timeouts, memory limits, and a permission model have been designed and tested.

## Implemented files

- Kotlin contract: `app/src/main/java/com/slimeloader/app/runtime/bridge/BridgeProtocol.kt`
- Kotlin unit tests: `app/src/test/java/com/slimeloader/app/runtime/bridge/BridgeProtocolTest.kt`
- Matching C# contract: `runtime/csharp/SlimeLoader.CSharpApi/Bridge/BridgeContracts.cs`

This is a protocol and validation milestone, not a live bridge. No transport is connected yet, and no mod code is executed.

## Acceptance tests before transport

1. Kotlin and C# implementations agree on protocol version, operation names, and size limits.
2. Invalid messages are rejected on both sides.
3. A real Android runtime probe responds to hello/health through the chosen authenticated transport.
4. The main Slime app can detect runtime absence and fail closed without crashing.
5. Only then consider a minimal, harmless managed component API.
