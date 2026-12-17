using Microsoft.EntityFrameworkCore;

sealed class CatalogStore(CatalogDb db)
{
    public async Task<(int Added, int Skipped)> SaveAsync(IEnumerable<CategoryData> groups)
    {
        var existing = (await db.Books.Select(book => book.Url).ToListAsync()).ToHashSet(StringComparer.Ordinal);
        var categories = await db.Categories.ToDictionaryAsync(category => category.Name);
        int added = 0, skipped = 0;

        foreach (var group in groups)
        {
            foreach (var record in group.Books)
            {
                if (!existing.Add(record.Url))
                {
                    skipped++;
                    continue;
                }
                if (!categories.TryGetValue(group.Name, out var category))
                {
                    category = new Category { Name = group.Name };
                    db.Categories.Add(category);
                    categories.Add(group.Name, category);
                }

                db.Books.Add(new Book
                {
                    Category = category, Url = record.Url, Title = record.Title, Rating = record.Rating,
                    Availability = record.Availability, ImageUrl = record.ImageUrl, Price = record.Price
                });
                added++;
            }
        }
        await db.SaveChangesAsync();
        return (added, skipped);
    }

    public async Task ListAsync(string order)
    {
        var query = db.Books.Include(book => book.Category);
        var sorted = order switch
        {
            "1" => query.OrderBy(book => book.Title),
            "2" => query.OrderBy(book => book.PricePence),
            "3" => query.OrderByDescending(book => book.Rating),
            _ => throw new ArgumentException("Выберите поле 1, 2 или 3.")
        };
        Print(await sorted.ThenBy(book => book.Id).Take(100).ToListAsync());
    }

    public async Task UniqueAsync()
    {
        var names = await db.Books.Select(book => book.Category.Name).Distinct().OrderBy(name => name).ToListAsync();
        Console.WriteLine(names.Count == 0 ? "Категорий нет." : string.Join(", ", names));
    }

    public async Task SearchAsync(string title, Money min, Money max)
    {
        string normalized = title.ToLowerInvariant();
        Print(await db.Books.Include(book => book.Category)
            .Where(book => book.Title.ToLower().Contains(normalized) &&
                book.PricePence >= min.Pence && book.PricePence <= max.Pence)
            .OrderBy(book => book.Title).ThenBy(book => book.Id).ToListAsync());
    }

    public async Task SummaryAsync()
    {
        var rows = await db.Books.GroupBy(book => book.Category.Name).OrderBy(group => group.Key)
            .Select(group => new { Name = group.Key, Count = group.Count(), Average = group.Average(book => book.PricePence) })
            .ToListAsync();
        if (rows.Count == 0)
            Console.WriteLine("Данных нет.");
        foreach (var row in rows)
            Console.WriteLine(FormattableString.Invariant($"{row.Name}: {row.Count}, средняя цена {row.Average / 100:F2} GBP"));
    }

    public Task<int> RemoveBookAsync(int id) => db.Books.Where(book => book.Id == id).ExecuteDeleteAsync();

    public Task<int> RemoveCategoryBooksAsync(string category) =>
        db.Books.Where(book => book.Category.Name == category).ExecuteDeleteAsync();

    public async Task<int> ClearAsync()
    {
        await using var transaction = await db.Database.BeginTransactionAsync();
        int count = await db.Books.ExecuteDeleteAsync();
        await db.Categories.ExecuteDeleteAsync();
        await transaction.CommitAsync();
        return count;
    }

    public async Task<IReadOnlyList<CategoryData>> SnapshotAsync()
    {
        var categories = await db.Categories.AsNoTracking().Include(category => category.Books)
            .Where(category => category.Books.Any()).OrderBy(category => category.Name).ToListAsync();
        return categories.Select(category => new CategoryData(category.Name,
            category.Books.OrderBy(book => book.Url).Select(BookData.FromBook).ToArray())).ToArray();
    }

    private static void Print(IReadOnlyList<Book> books)
    {
        foreach (var book in books)
            Console.WriteLine($"{book.Id} | {book.Title} | {book.Category.Name} | {book.Price} | {book.Rating}/5 | {book.Availability}");
        Console.WriteLine($"Записей: {books.Count}");
    }
}
