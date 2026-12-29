namespace SlimeLoader.CSharpApi.Bridge;

/// <summary>
/// Versioned protocol shared with the Kotlin host. Operations are deliberately
/// read-only in this milestone; no assembly loading or game access is exposed.
/// </summary>
public static class BridgeProtocol
{
    public const int Version = 1;
    public const int MaxMessageChars = 16_384;
    public const string Hello = "runtime.hello";
    public const string Health = "runtime.health";
    public const string ListComponents = "component.list";

    public static bool IsAllowedOperation(string operation) =>
        operation is Hello or Health or ListComponents;
}

public sealed record BridgeRequest(
    int ProtocolVersion,
    string RequestId,
    string Operation,
    string Payload);

public sealed record BridgeResponse(
    int ProtocolVersion,
    string RequestId,
    bool Ok,
    string Status,
    string Payload,
    string? ErrorCode);

public static class BridgeValidation
{
    public static string? Validate(BridgeRequest request)
    {
        if (request.ProtocolVersion != BridgeProtocol.Version) return "unsupported_version";
        if (string.IsNullOrWhiteSpace(request.RequestId) || request.RequestId.Length > 80) return "invalid_request_id";
        if (!BridgeProtocol.IsAllowedOperation(request.Operation)) return "operation_not_allowed";
        if (request.Payload.Length > BridgeProtocol.MaxMessageChars) return "payload_too_large";
        return null;
    }

    public static string? ValidateResponse(BridgeRequest request, BridgeResponse response)
    {
        if (response.ProtocolVersion != BridgeProtocol.Version) return "unsupported_version";
        if (response.RequestId != request.RequestId) return "request_id_mismatch";
        if (string.IsNullOrWhiteSpace(response.Status) || response.Status.Length > 80) return "invalid_status";
        if (response.Payload.Length > BridgeProtocol.MaxMessageChars) return "payload_too_large";
        if (response.Ok && response.ErrorCode is not null) return "unexpected_error_code";
        if (!response.Ok && string.IsNullOrWhiteSpace(response.ErrorCode)) return "missing_error_code";
        return null;
    }
}
