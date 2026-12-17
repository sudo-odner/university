// Замените пространство имён на пространство имён своего проекта.
namespace MyApp.Models;

public class BoardGame
{
    public string Name { get; set; } = "";
    public int MaxPlayers { get; set; }
    public int Minutes { get; set; }
    public DateTime AddedOn { get; set; }
    public decimal Price { get; set; }
    public bool InStock { get; set; }
    public string Category { get; set; } = "";
    public string Photo { get; set; } = "";
}

public class BoardGameGroup : List<BoardGame>
{
    public string Name { get; }

    public BoardGameGroup(string name, IEnumerable<BoardGame> items) : base(items) => Name = name;
}

public static class BoardGameData
{
    public static List<BoardGame> All { get; } = new()
    {
        new() { Name = "Каркассон", MaxPlayers = 5, Minutes = 45, AddedOn = DateTime.Parse("2025-09-01"), Price = 2900m, InStock = true, Category = "Стратегии", Photo = "v16_card1.png" },
        new() { Name = "Кодовые имена", MaxPlayers = 8, Minutes = 20, AddedOn = DateTime.Parse("2025-10-15"), Price = 1900m, InStock = true, Category = "Вечеринки", Photo = "v16_card2.png" },
        new() { Name = "Колонизаторы", MaxPlayers = 4, Minutes = 90, AddedOn = DateTime.Parse("2025-09-01"), Price = 4200m, InStock = false, Category = "Стратегии", Photo = "v16_card3.png" },
        new() { Name = "Диксит", MaxPlayers = 6, Minutes = 30, AddedOn = DateTime.Parse("2025-11-20"), Price = 3100m, InStock = true, Category = "Вечеринки", Photo = "v16_card1.png" },
        new() { Name = "Шакал", MaxPlayers = 4, Minutes = 60, AddedOn = DateTime.Parse("2026-01-10"), Price = 2400m, InStock = true, Category = "Стратегии", Photo = "v16_card2.png" },
        new() { Name = "Пандемия", MaxPlayers = 4, Minutes = 45, AddedOn = DateTime.Parse("2026-02-01"), Price = 3500m, InStock = false, Category = "Кооперативные", Photo = "v16_card3.png" },
        new() { Name = "Мафия", MaxPlayers = 12, Minutes = 40, AddedOn = DateTime.Parse("2025-09-01"), Price = 900m, InStock = true, Category = "Вечеринки", Photo = "v16_card1.png" },
        new() { Name = "Остров Духов", MaxPlayers = 4, Minutes = 120, AddedOn = DateTime.Parse("2026-05-05"), Price = 6900m, InStock = true, Category = "Кооперативные", Photo = "v16_card2.png" },
        new() { Name = "Ужас Аркхэма", MaxPlayers = 6, Minutes = 180, AddedOn = DateTime.Parse("2026-04-12"), Price = 7400m, InStock = false, Category = "Кооперативные", Photo = "v16_card3.png" },
        new() { Name = "Билет на поезд", MaxPlayers = 5, Minutes = 60, AddedOn = DateTime.Parse("2026-06-01"), Price = 4100m, InStock = true, Category = "Стратегии", Photo = "v16_card1.png" },
        new() { Name = "Имаджинариум", MaxPlayers = 7, Minutes = 40, AddedOn = DateTime.Parse("2026-03-18"), Price = 2800m, InStock = true, Category = "Вечеринки", Photo = "v16_card2.png" },
        new() { Name = "Ханаби", MaxPlayers = 5, Minutes = 25, AddedOn = DateTime.Parse("2026-09-09"), Price = 900m, InStock = true, Category = "Кооперативные", Photo = "v16_card3.png" },
    };
}
