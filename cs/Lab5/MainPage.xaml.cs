namespace Lab5;

public partial class MainPage : ContentPage
{
    private int sent;

    public MainPage()
    {
        InitializeComponent();
        DeliveryDate.MinimumDate = DateTime.Today;
        DeliveryDate.Date = DateTime.Today;
    }

    private void SectionChanged(object? sender, CheckedChangedEventArgs e)
    {
        if (!e.Value || sender is not RadioButton tab ||
            HomeSection is null || CatalogSection is null || CartSection is null)
            return;

        HomeSection.IsVisible = Equals(tab.Value, "Home");
        CatalogSection.IsVisible = Equals(tab.Value, "Catalog");
        CartSection.IsVisible = Equals(tab.Value, "Cart");
    }

    private async void DeliveryTermsTapped(object? sender, TappedEventArgs e) =>
        await DisplayAlertAsync("Доставка", "Заказы от 3000 ₽ доставляем бесплатно в пределах города.", "ОК");

    private void DeliveryWindowChanged(object? sender, EventArgs e)
    {
        if (sender is not Picker picker || DeliveryWindowLabel is null)
            return;

        DeliveryWindowLabel.IsVisible = picker.SelectedIndex >= 0;
        DeliveryWindowLabel.Text = $"Интервал доставки: {picker.SelectedItem}";
    }

    private void CatalogSelectionChanged(object? sender, SelectionChangedEventArgs e)
    {
        if (SelectionLabel is not null)
            SelectionLabel.Text = e.CurrentSelection.FirstOrDefault() is string row
                ? $"Выбрано: {row}" : "Ничего не выбрано";
    }

    private void SearchRequested(object? sender, EventArgs e)
    {
        if (sender is not SearchBar search)
            return;

        string query = search.Text?.Trim() ?? "";
        string? match = query.Length == 0 ? null : CatalogList.ItemsSource.OfType<string>()
            .FirstOrDefault(row => row.Contains(query, StringComparison.OrdinalIgnoreCase));
        CatalogList.SelectedItem = match;
        SelectionLabel.Text = match is null ? "Ничего не найдено" : $"Выбрано: {match}";
        if (match is not null)
            CatalogList.ScrollTo(match, position: ScrollToPosition.MakeVisible, animate: false);
    }

    private void SubscriptionChanged(object? sender, CheckedChangedEventArgs e)
    {
        if (SubscriptionLabel is not null)
            SubscriptionLabel.Text = e.Value ? "Подписка оформлена" : "Вы не подписаны";
    }

    private void ReminderChanged(object? sender, ValueChangedEventArgs e)
    {
        if (ReminderLabel is not null)
            ReminderLabel.Text = $"Напомним за {(int)e.NewValue} дн. до визита";
    }

    private async void OrderClicked(object? sender, EventArgs e)
    {
        string recipient = Recipient.Text?.Trim() ?? "";
        if (recipient.Length == 0)
        {
            await DisplayAlertAsync("Ошибка", "Заполните поле «Получатель».", "ОК");
            return;
        }

        string wrapping = Kraft.IsChecked ? "Крафт" : Film.IsChecked ? "Плёнка" : "Коробка";
        string message = $"Получатель: {recipient}\n" +
            $"Дата доставки: {DeliveryDate.Date:dd.MM.yyyy}\n" +
            $"Текст открытки: {CardMessage.Text}\n" +
            $"Анонимно: {(Anonymous.IsToggled ? "да" : "нет")}\n" +
            $"Упаковка: {wrapping}";
        SentLabel.Text = $"Отправлено: {++sent}";
        await DisplayAlertAsync("Заказать", message, "ОК");
    }
}
