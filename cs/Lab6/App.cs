using Lab6.Pages;

namespace Lab6;

public sealed class App : Application
{
    public App() => UserAppTheme = AppTheme.Light;

    protected override Window CreateWindow(IActivationState? activationState) => new(new V08Page());
}
