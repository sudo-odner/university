using System.Collections.ObjectModel;
using CommunityToolkit.Mvvm.ComponentModel;
using CommunityToolkit.Mvvm.Input;
using Lab6.Models;

namespace Lab6.ViewModels;

public partial class V08ViewModel : ObservableObject
{
    private int sentCount;

    public ObservableCollection<Bouquet> Items { get; } = new(BouquetData.All);
    public List<Bouquet> Featured { get; } = BouquetData.All.Take(3).ToList();
    public List<string> PickerOptions { get; } = ["9–12", "12–15", "15–18", "18–21"];
    public DateTime Today { get; } = DateTime.Today;

    [ObservableProperty]
    private Bouquet? selected;

    [ObservableProperty]
    private string selectedText = "Ничего не выбрано";

    [ObservableProperty]
    private string? pickerChoice;

    [ObservableProperty]
    private string query = "";

    [ObservableProperty]
    [NotifyCanExecuteChangedFor(nameof(SubmitCommand))]
    private string name = "";

    [ObservableProperty]
    private DateTime? formDate = DateTime.Today;

    [ObservableProperty]
    private string formComment = "";

    [ObservableProperty]
    private bool formFlag;

    [ObservableProperty]
    private object formOption = "Крафт";

    [ObservableProperty]
    private string sentText = "Отправлено: 0";

    [ObservableProperty]
    private string resultText = "";

    [ObservableProperty]
    private string moreText = "";

    [ObservableProperty]
    [NotifyPropertyChangedFor(nameof(NewsText))]
    private bool subscribed;

    public string NewsText => Subscribed ? "Подписка оформлена" : "Вы не подписаны";

    [ObservableProperty]
    [NotifyPropertyChangedFor(nameof(RemindText))]
    private double remindDays = 1;

    public string RemindText => $"Напомним за {RemindDays:F0} дн. до визита";

    partial void OnSelectedChanged(Bouquet? value) => DescribeSelection(value);

    partial void OnPickerChoiceChanged(string? value) =>
        SelectedText = value is null ? "Интервал доставки не выбран" : $"Интервал доставки: {value}";

    [RelayCommand]
    private void Search()
    {
        string query = Query?.Trim() ?? "";
        if (query.Length == 0)
        {
            Selected = null;
            DescribeSelection(null);
            return;
        }

        Bouquet? result = Items.FirstOrDefault(bouquet => bouquet.Name.Contains(query, StringComparison.OrdinalIgnoreCase));
        Selected = result;
        if (result is null)
            SelectedText = "Ничего не найдено";
        else
            DescribeSelection(result);
    }

    private void DescribeSelection(Bouquet? value) =>
        SelectedText = value is null ? "Ничего не выбрано" : $"Выбрано: {value.Name}";

    [RelayCommand]
    private void Remove(Bouquet? bouquet)
    {
        if (bouquet is null)
            return;

        if (Selected == bouquet)
            Selected = null;
        Items.Remove(bouquet);
    }

    [RelayCommand]
    private void More() => MoreText = "Доставка: Заказы от 3000 ₽ доставляем бесплатно в пределах города.";

    private bool CanSubmit() => !string.IsNullOrWhiteSpace(Name);

    [RelayCommand(CanExecute = nameof(CanSubmit))]
    private void Submit()
    {
        SentText = $"Отправлено: {++sentCount}";
        string date = FormDate?.ToString("dd.MM.yyyy") ?? "не указана";
        string comment = string.IsNullOrWhiteSpace(FormComment) ? "нет" : FormComment.Trim();
        ResultText = $"Получатель: {Name.Trim()}; Дата доставки: {date}; Текст открытки: {comment}; " +
                     $"Анонимно: {(FormFlag ? "да" : "нет")}; Упаковка: {FormOption}";
    }
}
