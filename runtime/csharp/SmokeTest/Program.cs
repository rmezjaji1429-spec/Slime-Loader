using SlimeLoader.CSharpApi;

var mod = new SampleMod();
var context = new TestContext();

mod.OnLoad(context);

if (mod.Id != "sample.hello" || context.Messages.Count != 1)
{
    throw new InvalidOperationException("C# host API smoke test failed.");
}

mod.OnUnload();
Console.WriteLine("Slime Loader C# API smoke test passed.");


using SlimeLoader.CSharpApi.Bridge;

var hello = new BridgeRequest(BridgeProtocol.Version, "probe-1", BridgeProtocol.Hello, "");
if (BridgeValidation.Validate(hello) is not null)
    throw new InvalidOperationException("Valid bridge hello was rejected.");

var blocked = hello with { Operation = "assembly.load" };
if (BridgeValidation.Validate(blocked) != "operation_not_allowed")
    throw new InvalidOperationException("Unknown bridge operation was not rejected.");

var reply = new BridgeResponse(BridgeProtocol.Version, "probe-1", true, "ready", "", null);
if (BridgeValidation.ValidateResponse(hello, reply) is not null)
    throw new InvalidOperationException("Valid bridge response was rejected.");

Console.WriteLine("Slime bridge protocol smoke test passed.");

sealed class SampleMod : ISlimeMod
{
    public string Id => "sample.hello";
    public string DisplayName => "Hello Sample";

    public void OnLoad(IModContext context)
    {
        context.Log($"Loaded {DisplayName}");
    }

    public void OnUnload() { }
}

sealed class TestContext : IModContext
{
    public List<string> Messages { get; } = [];

    public void Log(string message) => Messages.Add(message);

    public string? GetSetting(string key) => null;
}
