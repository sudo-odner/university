// Замените пространство имён на пространство имён своего проекта.
namespace MyApp.Models;

public class Workspace
{
    public string Name { get; set; } = "";
    public string Type { get; set; } = "";
    public int Seats { get; set; }
    public decimal PricePerHour { get; set; }
    public bool HasProjector { get; set; }
    public DateTime BookableFrom { get; set; }
    public string Category { get; set; } = "";
    public string Photo { get; set; } = "";
}

public class WorkspaceGroup : List<Workspace>
{
    public string Name { get; }

    public WorkspaceGroup(string name, IEnumerable<Workspace> items) : base(items) => Name = name;
}

public static class WorkspaceData
{
    public static List<Workspace> All { get; } = new()
    {
        new() { Name = "Открытое место", Type = "открытое", Seats = 1, PricePerHour = 300m, HasProjector = false, BookableFrom = DateTime.Parse("2026-10-26T08:00"), Category = "Открытое", Photo = "v18_card1.png" },
        new() { Name = "Фиксированное место", Type = "открытое", Seats = 1, PricePerHour = 450m, HasProjector = false, BookableFrom = DateTime.Parse("2026-10-26T08:00"), Category = "Открытое", Photo = "v18_card2.png" },
        new() { Name = "Место у окна", Type = "открытое", Seats = 1, PricePerHour = 350m, HasProjector = false, BookableFrom = DateTime.Parse("2026-10-26T09:00"), Category = "Открытое", Photo = "v18_card3.png" },
        new() { Name = "Кабинет на 2", Type = "кабинет", Seats = 2, PricePerHour = 500m, HasProjector = false, BookableFrom = DateTime.Parse("2026-10-26T09:00"), Category = "Кабинет", Photo = "v18_card1.png" },
        new() { Name = "Кабинет на 4", Type = "кабинет", Seats = 4, PricePerHour = 600m, HasProjector = true, BookableFrom = DateTime.Parse("2026-10-26T10:00"), Category = "Кабинет", Photo = "v18_card2.png" },
        new() { Name = "Кабинет на 6", Type = "кабинет", Seats = 6, PricePerHour = 800m, HasProjector = true, BookableFrom = DateTime.Parse("2026-10-26T10:00"), Category = "Кабинет", Photo = "v18_card3.png" },
        new() { Name = "Переговорная на 8", Type = "переговорная", Seats = 8, PricePerHour = 900m, HasProjector = true, BookableFrom = DateTime.Parse("2026-10-26T11:00"), Category = "Переговорная", Photo = "v18_card1.png" },
        new() { Name = "Переговорная на 12", Type = "переговорная", Seats = 12, PricePerHour = 1300m, HasProjector = true, BookableFrom = DateTime.Parse("2026-10-26T12:00"), Category = "Переговорная", Photo = "v18_card2.png" },
        new() { Name = "Зал на 30", Type = "переговорная", Seats = 30, PricePerHour = 2500m, HasProjector = true, BookableFrom = DateTime.Parse("2026-10-27T10:00"), Category = "Переговорная", Photo = "v18_card3.png" },
        new() { Name = "Тихая комната", Type = "кабинет", Seats = 1, PricePerHour = 400m, HasProjector = false, BookableFrom = DateTime.Parse("2026-10-26T08:00"), Category = "Кабинет", Photo = "v18_card1.png" },
        new() { Name = "Лаунж", Type = "открытое", Seats = 1, PricePerHour = 250m, HasProjector = false, BookableFrom = DateTime.Parse("2026-10-26T08:00"), Category = "Открытое", Photo = "v18_card2.png" },
        new() { Name = "Подкаст-студия", Type = "переговорная", Seats = 3, PricePerHour = 1100m, HasProjector = false, BookableFrom = DateTime.Parse("2026-10-26T12:00"), Category = "Переговорная", Photo = "v18_card3.png" },
    };
}
