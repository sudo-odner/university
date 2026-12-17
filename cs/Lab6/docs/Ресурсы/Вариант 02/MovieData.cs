// Замените пространство имён на пространство имён своего проекта.
namespace MyApp.Models;

public class Movie
{
    public string Title { get; set; } = "";
    public string Genre { get; set; } = "";
    public int Duration { get; set; }
    public int AgeRating { get; set; }
    public DateTime Premiere { get; set; }
    public bool Is3D { get; set; }
    public string Category { get; set; } = "";
    public string Photo { get; set; } = "";
}

public class MovieGroup : List<Movie>
{
    public string Name { get; }

    public MovieGroup(string name, IEnumerable<Movie> items) : base(items) => Name = name;
}

public static class MovieData
{
    public static List<Movie> All { get; } = new()
    {
        new() { Title = "Северный ветер", Genre = "драма", Duration = 128, AgeRating = 12, Premiere = DateTime.Parse("2026-10-02"), Is3D = false, Category = "Драма", Photo = "v02_card1.png" },
        new() { Title = "Кот-детектив", Genre = "мультфильм", Duration = 92, AgeRating = 0, Premiere = DateTime.Parse("2026-10-09"), Is3D = true, Category = "Мультфильм", Photo = "v02_card2.png" },
        new() { Title = "Орбита", Genre = "фантастика", Duration = 141, AgeRating = 12, Premiere = DateTime.Parse("2026-09-25"), Is3D = true, Category = "Фантастика", Photo = "v02_card3.png" },
        new() { Title = "Последний рейс", Genre = "триллер", Duration = 110, AgeRating = 18, Premiere = DateTime.Parse("2026-10-16"), Is3D = false, Category = "Триллер", Photo = "v02_card1.png" },
        new() { Title = "Пёс и море", Genre = "мультфильм", Duration = 85, AgeRating = 6, Premiere = DateTime.Parse("2026-10-23"), Is3D = true, Category = "Мультфильм", Photo = "v02_card2.png" },
        new() { Title = "Дом у реки", Genre = "драма", Duration = 119, AgeRating = 16, Premiere = DateTime.Parse("2026-08-28"), Is3D = false, Category = "Драма", Photo = "v02_card3.png" },
        new() { Title = "Звёздный пилот", Genre = "фантастика", Duration = 133, AgeRating = 12, Premiere = DateTime.Parse("2026-10-30"), Is3D = true, Category = "Фантастика", Photo = "v02_card1.png" },
        new() { Title = "Тихий город", Genre = "триллер", Duration = 104, AgeRating = 16, Premiere = DateTime.Parse("2026-09-11"), Is3D = false, Category = "Триллер", Photo = "v02_card2.png" },
        new() { Title = "Летние каникулы", Genre = "комедия", Duration = 98, AgeRating = 6, Premiere = DateTime.Parse("2026-07-03"), Is3D = false, Category = "Комедия", Photo = "v02_card3.png" },
        new() { Title = "Шеф на кухне", Genre = "комедия", Duration = 102, AgeRating = 12, Premiere = DateTime.Parse("2026-10-09"), Is3D = false, Category = "Комедия", Photo = "v02_card1.png" },
        new() { Title = "Глубина", Genre = "фантастика", Duration = 126, AgeRating = 16, Premiere = DateTime.Parse("2026-11-06"), Is3D = true, Category = "Фантастика", Photo = "v02_card2.png" },
        new() { Title = "Письма отцу", Genre = "драма", Duration = 115, AgeRating = 12, Premiere = DateTime.Parse("2026-10-23"), Is3D = false, Category = "Драма", Photo = "v02_card3.png" },
    };
}
