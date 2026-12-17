namespace Lab5;

public partial class App : Application
{
    public App()
    {
        InitializeComponent();
        UserAppTheme = AppTheme.Light;
    }

    protected override Window CreateWindow(IActivationState? activationState)
    {
        var window = new Window(new MainPage()) { Title = "Практическая работа № 5" };
#if WINDOWS
        window.Width = 1280;
        window.Height = 720;
#endif
        return window;
    }
}
