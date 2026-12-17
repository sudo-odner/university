using Newtonsoft.Json;
using Microsoft.Data.Sqlite;
using Microsoft.EntityFrameworkCore;

using var http = new HttpClient { Timeout = TimeSpan.FromSeconds(15) };
http.DefaultRequestHeaders.UserAgent.ParseAdd("UniversityCatalogLab/1.0");
var scraper = new Scraper(http);

Console.WriteLine("Лабораторная 4. Сборщик каталога Books to Scrape");
while (true)
{
    Console.WriteLine("""

        1 — Загрузить сайт             2 — Разобрать сохранённый HTML
        3 — Первые 100 с сортировкой   4 — Уникальные категории
        5 — Поиск по названию и цене   6 — Сводка по категориям
        7 — Удалить по ID              8 — Удалить книги категории
        9 — Удалить все данные        10 — Экспорт JSON
        11 — Импорт JSON                0 — Выход
        """);

    string? action = Console.ReadLine()?.Trim();
    if (action is null or "0")
        break;

    try
    {
        await using var db = new CatalogDb();
        await db.Database.EnsureCreatedAsync();
        var store = new CatalogStore(db);
        switch (action)
        {
            case "1":
                Report(await store.SaveAsync(await scraper.DownloadAsync()));
                break;
            case "2":
                Report(await store.SaveAsync([await Scraper.LoadSavedAsync()]));
                break;
            case "3":
                await store.ListAsync(Read("Сортировка (1 — название, 2 — цена, 3 — рейтинг по убыванию)"));
                break;
            case "4":
                await store.UniqueAsync();
                break;
            case "5":
                string title = Read("Подстрока названия (пусто — все)");
                Money min = ReadMoney("Минимальная цена, GBP");
                Money max = ReadMoney("Максимальная цена, GBP");
                if (min.Pence > max.Pence)
                    throw new ArgumentException("Минимум цены превышает максимум.");
                await store.SearchAsync(title, min, max);
                break;
            case "6":
                await store.SummaryAsync();
                break;
            case "7":
                if (!int.TryParse(Read("ID книги"), out int id) || id <= 0)
                    throw new ArgumentException("Введите положительный целочисленный ID.");
                Console.WriteLine($"Удалено: {await store.RemoveBookAsync(id)}");
                break;
            case "8":
                Console.WriteLine($"Удалено: {await store.RemoveCategoryBooksAsync(Read("Название категории"))}");
                break;
            case "9":
                if (string.Equals(Read("Введите «да» для удаления всех данных"), "да", StringComparison.OrdinalIgnoreCase))
                    Console.WriteLine($"Удалено: {await store.ClearAsync()}");
                break;
            case "10":
                string path = ReadPath();
                var snapshot = await store.SnapshotAsync();
                await CatalogJson.ExportAsync(path, snapshot);
                Console.WriteLine($"Экспортировано: {snapshot.Sum(category => category.Books.Count)}");
                break;
            case "11":
                var imported = await CatalogJson.ImportAsync(ReadPath());
                Report(await store.SaveAsync(imported.Groups));
                Console.WriteLine($"Некорректных: {imported.Invalid}");
                break;
            default:
                Console.WriteLine("Неизвестный пункт меню.");
                break;
        }
    }
    catch (EndOfStreamException)
    {
        break;
    }
    catch (Exception error) when (error is IOException or UnauthorizedAccessException or JsonException or
        FormatException or ArgumentException or DbUpdateException or SqliteException or HttpRequestException or TaskCanceledException)
    {
        Console.WriteLine($"Ошибка: {error.Message}");
    }
}

static void Report((int Added, int Skipped) result) =>
    Console.WriteLine($"Добавлено: {result.Added}; пропущено дублей: {result.Skipped}");

static string Read(string prompt)
{
    Console.WriteLine(prompt);
    return Console.ReadLine()?.Trim() ?? throw new EndOfStreamException();
}

static string ReadPath()
{
    string path = Read("Путь к файлу JSON");
    return path.Length > 0 ? path : throw new ArgumentException("Путь не может быть пустым.");
}

static Money ReadMoney(string prompt)
{
    string input = Read(prompt).Replace(',', '.');
    if (!Money.TryParseAmount(input, out var value))
        throw new ArgumentException("Введите неотрицательную цену с точностью до пенса.");
    return value;
}
