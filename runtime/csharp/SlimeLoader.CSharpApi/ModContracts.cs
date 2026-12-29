namespace SlimeLoader.CSharpApi;

/// <summary>
/// Entry point implemented by a Slime Loader C# component.
/// This contract is standalone and is not a tModLoader or Terraria API.
/// </summary>
public interface ISlimeMod
{
    string Id { get; }
    string DisplayName { get; }
    void OnLoad(IModContext context);
    void OnUnload();
}

/// <summary>
/// Small host surface exposed to C# components. Implementations must apply
/// capability checks and resource limits before exposing any real services.
/// </summary>
public interface IModContext
{
    void Log(string message);
    string? GetSetting(string key);
}

/// <summary>
/// Metadata used by the loader before a component is considered for loading.
/// </summary>
public sealed record CSharpModDescriptor(
    string Id,
    string DisplayName,
    string Version,
    string TargetFramework);
