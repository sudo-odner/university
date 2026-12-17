using Android.App;
using Android.Content.PM;

namespace University.Labs.Android;

[Activity(Name = "university.labs.MainActivity", MainLauncher = true, Theme = "@style/Maui.MainTheme",
    ConfigurationChanges = ConfigChanges.ScreenSize | ConfigChanges.Orientation |
        ConfigChanges.UiMode | ConfigChanges.ScreenLayout | ConfigChanges.SmallestScreenSize |
        ConfigChanges.Density)]
public sealed class MainActivity : MauiAppCompatActivity;
