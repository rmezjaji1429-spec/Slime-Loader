using Android.App;
using Android.OS;
using Android.Util;

namespace SlimeLoader.ManagedRuntimeProbe;

[Activity(
    Label = "Slime Managed Runtime Probe",
    MainLauncher = true,
    Exported = true)]
public sealed class MainActivity : Activity
{
    private const string Tag = "SlimeManagedProbe";

    protected override void OnCreate(Bundle? savedInstanceState)
    {
        base.OnCreate(savedInstanceState);

        var result = ManagedProbe.Run();
        Log.Info(Tag, result);

        var view = new Android.Widget.TextView(this)
        {
            Text = result,
            TextSize = 18
        };
        view.SetPadding(32, 48, 32, 48);
        SetContentView(view);
    }
}

internal static class ManagedProbe
{
    public static string Run()
    {
        var runtime = System.Runtime.InteropServices.RuntimeInformation.FrameworkDescription;
        var architecture = System.Runtime.InteropServices.RuntimeInformation.ProcessArchitecture;
        return $"Slime C# runtime: OK\nRuntime: {runtime}\nABI: {architecture}\nHost API: synthetic test only";
    }
}
