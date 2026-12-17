// Замените пространство имён на пространство имён своего проекта.
namespace MyApp.Models;

public class Concert
{
    public string Artist { get; set; } = "";
    public string Genre { get; set; } = "";
    public DateTime Date { get; set; }
    public int Duration { get; set; }
    public decimal PriceFrom { get; set; }
    public bool HasSeats { get; set; }
    public string Category { get; set; } = "";
    public string Photo { get; set; } = "";
}

public class ConcertGroup : List<Concert>
{
    public string Name { get; }

    public ConcertGroup(string name, IEnumerable<Concert> items) : base(items) => Name = name;
}

public static class ConcertData
{
    public static List<Concert> All { get; } = new()
    {
        new() { Artist = "Камерный оркестр", Genre = "классика", Date = DateTime.Parse("2026-11-12T19:00"), Duration = 120, PriceFrom = 1500m, HasSeats = true, Category = "Классика", Photo = "v19_card1.png" },
        new() { Artist = "Органный вечер", Genre = "классика", Date = DateTime.Parse("2026-11-15T19:00"), Duration = 90, PriceFrom = 1200m, HasSeats = true, Category = "Классика", Photo = "v19_card2.png" },
        new() { Artist = "Джаз-квартет «Синкопа»", Genre = "джаз", Date = DateTime.Parse("2026-11-18T20:00"), Duration = 100, PriceFrom = 1800m, HasSeats = false, Category = "Джаз", Photo = "v19_card3.png" },
        new() { Artist = "Рок-симфония", Genre = "рок", Date = DateTime.Parse("2026-11-20T19:30"), Duration = 140, PriceFrom = 2500m, HasSeats = true, Category = "Рок", Photo = "v19_card1.png" },
        new() { Artist = "Детская филармония", Genre = "детям", Date = DateTime.Parse("2026-11-23T12:00"), Duration = 60, PriceFrom = 600m, HasSeats = true, Category = "Детям", Photo = "v19_card2.png" },
        new() { Artist = "Хор «Вершина»", Genre = "классика", Date = DateTime.Parse("2026-11-28T18:00"), Duration = 80, PriceFrom = 900m, HasSeats = true, Category = "Классика", Photo = "v19_card3.png" },
        new() { Artist = "Биг-бэнд", Genre = "джаз", Date = DateTime.Parse("2026-12-02T20:00"), Duration = 110, PriceFrom = 2000m, HasSeats = true, Category = "Джаз", Photo = "v19_card1.png" },
        new() { Artist = "Гитарный вечер", Genre = "рок", Date = DateTime.Parse("2026-12-05T19:00"), Duration = 120, PriceFrom = 1700m, HasSeats = false, Category = "Рок", Photo = "v19_card2.png" },
        new() { Artist = "Щелкунчик для детей", Genre = "детям", Date = DateTime.Parse("2026-12-20T12:00"), Duration = 75, PriceFrom = 800m, HasSeats = true, Category = "Детям", Photo = "v19_card3.png" },
        new() { Artist = "Скрипка и фортепиано", Genre = "классика", Date = DateTime.Parse("2026-12-08T19:00"), Duration = 90, PriceFrom = 1400m, HasSeats = true, Category = "Классика", Photo = "v19_card1.png" },
        new() { Artist = "Блюз-клуб", Genre = "джаз", Date = DateTime.Parse("2026-12-12T21:00"), Duration = 120, PriceFrom = 1600m, HasSeats = true, Category = "Джаз", Photo = "v19_card2.png" },
        new() { Artist = "Новогодний рок", Genre = "рок", Date = DateTime.Parse("2026-12-27T20:00"), Duration = 150, PriceFrom = 3000m, HasSeats = true, Category = "Рок", Photo = "v19_card3.png" },
    };
}
