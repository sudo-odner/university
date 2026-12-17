using System.ComponentModel.DataAnnotations.Schema;
using System.Globalization;
using Microsoft.EntityFrameworkCore;

sealed class Category
{
    public int Id { get; set; }
    public required string Name { get; init; }
    public List<Book> Books { get; } = [];
}

sealed class Book
{
    public int Id { get; set; }
    public int CategoryId { get; set; }
    public required Category Category { get; init; }
    public required string Url { get; init; }
    public required string Title { get; init; }
    public required string ImageUrl { get; init; }
    public required int Rating { get; init; }
    public required string Availability { get; init; }
    public int PricePence { get; private set; }
    [NotMapped]
    public Money Price { get => new(PricePence); init => PricePence = value.Pence; }
}

readonly record struct Money(int Pence)
{
    public static bool TryParseAmount(string? text, out Money value)
    {
        value = default;
        if (!decimal.TryParse(text, NumberStyles.AllowDecimalPoint, CultureInfo.InvariantCulture, out decimal pounds) ||
            pounds < 0 || pounds > int.MaxValue / 100m)
            return false;

        decimal pence = pounds * 100m;
        if (pence != decimal.Truncate(pence))
            return false;

        value = new Money((int)pence);
        return true;
    }

    public override string ToString() => FormattableString.Invariant($"{Pence / 100m:F2} GBP");
}

sealed class CatalogDb : DbContext
{
    public DbSet<Category> Categories => Set<Category>();
    public DbSet<Book> Books => Set<Book>();

    protected override void OnConfiguring(DbContextOptionsBuilder options) =>
        options.UseSqlite("Data Source=catalog.db;Foreign Keys=True");

    protected override void OnModelCreating(ModelBuilder model)
    {
        model.Entity<Category>().HasIndex(category => category.Name).IsUnique();
        model.Entity<Book>().HasIndex(book => book.Url).IsUnique();
        model.Entity<Book>().HasOne(book => book.Category).WithMany(category => category.Books)
            .HasForeignKey(book => book.CategoryId).OnDelete(DeleteBehavior.Cascade);
    }
}

sealed record BookData(string Url, string Title, string ImageUrl, int Rating, string Availability, Money Price)
{
    public bool IsValid() => WebAddress(Url) && WebAddress(ImageUrl) && !string.IsNullOrWhiteSpace(Title) &&
        !string.IsNullOrWhiteSpace(Availability) && Rating is >= 1 and <= 5 && Price.Pence >= 0;

    private static bool WebAddress(string? text) =>
        Uri.TryCreate(text, UriKind.Absolute, out var uri) && uri.Scheme is "https" or "http";

    public static BookData FromBook(Book book) =>
        new(book.Url, book.Title, book.ImageUrl, book.Rating, book.Availability, book.Price);
}

sealed record CategoryData(string Name, IReadOnlyList<BookData> Books);
