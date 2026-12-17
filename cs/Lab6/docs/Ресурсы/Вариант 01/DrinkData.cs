// Замените пространство имён на пространство имён своего проекта.
namespace MyApp.Models;

public class Drink
{
    public string Name { get; set; } = "";
    public decimal Price { get; set; }
    public int Volume { get; set; }
    public int Calories { get; set; }
    public bool LactoseFree { get; set; }
    public DateTime AddedOn { get; set; }
    public string Category { get; set; } = "";
    public string Photo { get; set; } = "";
}

public class DrinkGroup : List<Drink>
{
    public string Name { get; }

    public DrinkGroup(string name, IEnumerable<Drink> items) : base(items) => Name = name;
}

public static class DrinkData
{
    public static List<Drink> All { get; } = new()
    {
        new() { Name = "Эспрессо", Price = 150m, Volume = 40, Calories = 5, LactoseFree = true, AddedOn = DateTime.Parse("2026-01-10"), Category = "Кофе", Photo = "v01_card1.png" },
        new() { Name = "Американо", Price = 170m, Volume = 250, Calories = 10, LactoseFree = true, AddedOn = DateTime.Parse("2026-01-10"), Category = "Кофе", Photo = "v01_card2.png" },
        new() { Name = "Капучино", Price = 220m, Volume = 300, Calories = 130, LactoseFree = false, AddedOn = DateTime.Parse("2026-01-10"), Category = "Кофе", Photo = "v01_card3.png" },
        new() { Name = "Латте", Price = 240m, Volume = 350, Calories = 190, LactoseFree = false, AddedOn = DateTime.Parse("2026-01-10"), Category = "Кофе", Photo = "v01_card1.png" },
        new() { Name = "Раф", Price = 270m, Volume = 300, Calories = 260, LactoseFree = false, AddedOn = DateTime.Parse("2026-03-02"), Category = "Кофе", Photo = "v01_card2.png" },
        new() { Name = "Флэт уайт", Price = 250m, Volume = 250, Calories = 120, LactoseFree = false, AddedOn = DateTime.Parse("2026-05-15"), Category = "Кофе", Photo = "v01_card3.png" },
        new() { Name = "Чай улун", Price = 180m, Volume = 400, Calories = 2, LactoseFree = true, AddedOn = DateTime.Parse("2026-02-01"), Category = "Чай", Photo = "v01_card1.png" },
        new() { Name = "Матча латте", Price = 260m, Volume = 300, Calories = 150, LactoseFree = false, AddedOn = DateTime.Parse("2026-09-01"), Category = "Чай", Photo = "v01_card2.png" },
        new() { Name = "Какао", Price = 210m, Volume = 300, Calories = 220, LactoseFree = false, AddedOn = DateTime.Parse("2026-01-10"), Category = "Чай", Photo = "v01_card3.png" },
        new() { Name = "Чизкейк", Price = 290m, Volume = 120, Calories = 380, LactoseFree = false, AddedOn = DateTime.Parse("2026-01-10"), Category = "Десерты", Photo = "v01_card1.png" },
        new() { Name = "Круассан", Price = 160m, Volume = 80, Calories = 300, LactoseFree = false, AddedOn = DateTime.Parse("2026-04-20"), Category = "Десерты", Photo = "v01_card2.png" },
        new() { Name = "Брауни", Price = 190m, Volume = 90, Calories = 410, LactoseFree = true, AddedOn = DateTime.Parse("2026-10-01"), Category = "Десерты", Photo = "v01_card3.png" },
    };
}
