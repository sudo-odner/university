using HtmlAgilityPack;

sealed class Scraper(HttpClient http)
{
    public const string SavedPage = "first-page.html";
    private static readonly Uri Root = new("https://books.toscrape.com/catalogue/category/books/");
    private static readonly string[] Categories =
        ["fiction_10", "nonfiction_13", "historical-fiction_4", "mystery_3"];
    private static Uri Start(string slug) => new(Root, $"{slug}/index.html");

    public async Task<IReadOnlyList<CategoryData>> DownloadAsync()
    {
        var found = new List<CategoryData>();
        var addresses = new HashSet<string>(StringComparer.Ordinal);
        int errors = 0, malformed = 0;
        foreach (string slug in Categories)
        {
            // Следующая независимая категория остаётся доступна, даже если первая страница недоступна.
            Uri? page = Start(slug);
            for (int pageNumber = 0; page is not null && pageNumber < 2; pageNumber++)
            {
                try
                {
                    string html = await http.GetStringAsync(page);
                    if (slug == Categories[0] && pageNumber == 0)
                        await File.WriteAllTextAsync(SavedPage, html);
                    var parsed = Parse(html, page);
                    malformed += parsed.Invalid;
                    found.Add(parsed.Data);
                    foreach (var book in parsed.Data.Books)
                        addresses.Add(book.Url);
                    Console.WriteLine($"{parsed.Data.Name}, страница {pageNumber + 1}: {parsed.Data.Books.Count} книг.");
                    page = parsed.Next;
                }
                catch (Exception error) when (error is HttpRequestException or TaskCanceledException or FormatException)
                {
                    errors++;
                    Console.WriteLine($"Пропущена страница {page}: {error.Message}");
                    break;
                }
                finally
                {
                    await Task.Delay(150);
                }
            }
        }
        Console.WriteLine($"Получено уникальных книг: {addresses.Count}; ошибки страниц: {errors}; пропущено карточек: {malformed}.");
        if (addresses.Count < 50)
            Console.WriteLine("Получено меньше 50 объектов. Повторите загрузку, когда сайт доступен.");
        return found;
    }

    public static async Task<CategoryData> LoadSavedAsync()
    {
        string html = await File.ReadAllTextAsync(SavedPage);
        var parsed = Parse(html, Start(Categories[0]));
        Console.WriteLine($"Локальный HTML: {parsed.Data.Name}, корректных: {parsed.Data.Books.Count}, пропущено: {parsed.Invalid}.");
        return parsed.Data;
    }

    private static (CategoryData Data, Uri? Next, int Invalid) Parse(string html, Uri page)
    {
        var document = new HtmlDocument();
        document.LoadHtml(html);
        string category = Text(document.DocumentNode.SelectSingleNode("//h1"));
        var cards = document.DocumentNode.SelectNodes("//article[contains(concat(' ', normalize-space(@class), ' '), ' product_pod ')]");
        if (string.IsNullOrWhiteSpace(category) || cards is null)
            throw new FormatException("Не найдены название категории или карточки.");

        var books = new List<BookData>();
        int invalid = 0;
        foreach (var card in cards)
        {
            var link = card.SelectSingleNode("./h3/a");
            string title = HtmlEntity.DeEntitize(link?.GetAttributeValue("title", "") ?? "").Trim();
            Uri? url = Resolve(page, link?.GetAttributeValue("href", ""));
            Uri? image = Resolve(page, card.SelectSingleNode(".//img")?.GetAttributeValue("src", ""));
            string amount = Text(card.SelectSingleNode(".//p[@class='price_color']"));
            string availability = Text(card.SelectSingleNode(".//p[contains(@class,'availability')]"));
            string[] classes = (card.SelectSingleNode("./p[contains(@class,'star-rating')]")?
                .GetAttributeValue("class", "") ?? "").Split(' ', StringSplitOptions.RemoveEmptyEntries);
            string[] levels = ["One", "Two", "Three", "Four", "Five"];
            int rating = Array.FindIndex(levels, level => classes.Contains(level)) + 1;

            if (url is null || image is null || !amount.StartsWith('£') ||
                !Money.TryParseAmount(amount[1..], out var price))
            {
                invalid++;
                continue;
            }

            var book = new BookData(url.AbsoluteUri, title, image.AbsoluteUri, rating, availability, price);
            if (book.IsValid())
                books.Add(book);
            else
                invalid++;
        }

        string? nextLink = document.DocumentNode.SelectSingleNode("//li[@class='next']/a")?.GetAttributeValue("href", "");
        return (new CategoryData(category, books), Resolve(page, nextLink), invalid);
    }

    private static string Text(HtmlNode? node) => HtmlEntity.DeEntitize(node?.InnerText ?? "").Trim();

    private static Uri? Resolve(Uri page, string? href) =>
        !string.IsNullOrWhiteSpace(href) && Uri.TryCreate(page, href, out var url) &&
        url.Scheme == "https" && url.Host == Root.Host ? url : null;
}
