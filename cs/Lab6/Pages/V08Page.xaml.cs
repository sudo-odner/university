using Lab6.ViewModels;

namespace Lab6.Pages;

public partial class V08Page : ContentPage
{
    public V08Page()
    {
        InitializeComponent();
        BindingContext = new V08ViewModel();
    }
}
