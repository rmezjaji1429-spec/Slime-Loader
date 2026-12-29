using Android.App;
using Android.Content;
using Android.OS;
using Android.Util;
using SlimeLoader.CSharpApi.Bridge;

namespace SlimeLoader.ManagedRuntimeProbe;

/// <summary>
/// Read-only Messenger endpoint for protocol v1. Android signature permission
/// on this service restricts callers to apps signed with the same certificate.
/// </summary>
[Service(
    Name = "com.slimeloader.managedprobe.BridgeService",
    Exported = true,
    Permission = "com.slimeloader.permission.MANAGED_BRIDGE")]
public sealed class BridgeService : Service
{
    private Messenger? _messenger;

    public override void OnCreate()
    {
        base.OnCreate();
        _messenger = new Messenger(new BridgeHandler());
    }

    public override IBinder? OnBind(Intent? intent) => _messenger?.Binder;

    private sealed class BridgeHandler : Handler
    {
        public BridgeHandler() : base(Looper.MainLooper) { }

        public override void HandleMessage(Message? message)
        {
            if (message is null) return;
            var requestId = message.Data?.GetString("requestId") ?? "";
            var operation = message.Data?.GetString("operation") ?? "";
            var version = message.Data?.GetInt("protocolVersion", 0) ?? 0;
            var payload = message.Data?.GetString("payload") ?? "";

            var request = new BridgeRequest(version, requestId, operation, payload);
            var error = BridgeValidation.Validate(request);
            BridgeResponse response;

            if (error is not null)
            {
                response = new BridgeResponse(
                    BridgeProtocol.Version, requestId, false, "rejected", "",
                    error);
            }
            else
            {
                response = operation switch
                {
                    BridgeProtocol.Hello => new BridgeResponse(
                        BridgeProtocol.Version, requestId, true, "ready",
                        "Slime managed runtime bridge v1", null),
                    BridgeProtocol.Health => new BridgeResponse(
                        BridgeProtocol.Version, requestId, true, "healthy",
                        "managed-probe-only", null),
                    BridgeProtocol.ListComponents => new BridgeResponse(
                        BridgeProtocol.Version, requestId, true, "empty",
                        "[]", null),
                    _ => new BridgeResponse(
                        BridgeProtocol.Version, requestId, false, "rejected",
                        "", "operation_not_allowed")
                };
            }

            var reply = Message.Obtain(null, 1);
            reply.Data = new Bundle();
            reply.Data.PutInt("protocolVersion", response.ProtocolVersion);
            reply.Data.PutString("requestId", response.RequestId);
            reply.Data.PutBoolean("ok", response.Ok);
            reply.Data.PutString("status", response.Status);
            reply.Data.PutString("payload", response.Payload);
            reply.Data.PutString("errorCode", response.ErrorCode);
            try { message.ReplyTo?.Send(reply); }
            catch (RemoteException ex) { Log.Warn("SlimeBridge", ex.Message); }
        }
    }
}
