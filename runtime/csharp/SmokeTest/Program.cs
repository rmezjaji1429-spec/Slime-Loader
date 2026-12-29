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
