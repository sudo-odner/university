// Замените пространство имён на пространство имён своего проекта.
namespace MyApp.Models;

public class Pizza
{
    public string Name { get; set; } = "";
    public decimal Price { get; set; }
    public int Diameter { get; set; }
    public int Weight { get; set; }
    public bool IsSpicy { get; set; }
    public DateTime AddedOn { get; set; }
    public string Category { get; set; } = "";
    public string Photo { get; set; } = "";
}

public class PizzaGroup : List<Pizza>
{
    public string Name { get; }

    public PizzaGroup(string name, IEnumerable<Pizza> items) : base(items) => Name = name;
}

public static class PizzaData
{
    public static List<Pizza> All { get; } = new()
    {
        new() { Name = "Маргарита", Price = 590m, Diameter = 30, Weight = 560, IsSpicy = false, AddedOn = DateTime.Parse("2025-12-01"), Category = "Вегетарианские", Photo = "v10_card1.png" },
        new() { Name = "Пепперони", Price = 690m, Diameter = 30, Weight = 610, IsSpicy = true, AddedOn = DateTime.Parse("2025-12-01"), Category = "Мясные", Photo = "v10_card2.png" },
        new() { Name = "Четыре сыра", Price = 750m, Diameter = 30, Weight = 590, IsSpicy = false, AddedOn = DateTime.Parse("2025-12-01"), Category = "Вегетарианские", Photo = "v10_card3.png" },
        new() { Name = "Гавайская", Price = 650m, Diameter = 30, Weight = 640, IsSpicy = false, AddedOn = DateTime.Parse("2026-02-14"), Category = "Мясные", Photo = "v10_card1.png" },
        new() { Name = "Овощная", Price = 560m, Diameter = 30, Weight = 620, IsSpicy = false, AddedOn = DateTime.Parse("2026-03-01"), Category = "Вегетарианские", Photo = "v10_card2.png" },
        new() { Name = "Диабло", Price = 720m, Diameter = 30, Weight = 600, IsSpicy = true, AddedOn = DateTime.Parse("2026-05-20"), Category = "Острые", Photo = "v10_card3.png" },
        new() { Name = "Барбекю", Price = 740m, Diameter = 30, Weight = 680, IsSpicy = false, AddedOn = DateTime.Parse("2026-06-01"), Category = "Мясные", Photo = "v10_card1.png" },
        new() { Name = "Мексиканская", Price = 710m, Diameter = 30, Weight = 650, IsSpicy = true, AddedOn = DateTime.Parse("2026-07-15"), Category = "Острые", Photo = "v10_card2.png" },
        new() { Name = "Грибная", Price = 620m, Diameter = 30, Weight = 580, IsSpicy = false, AddedOn = DateTime.Parse("2026-09-01"), Category = "Вегетарианские", Photo = "v10_card3.png" },
        new() { Name = "Карбонара", Price = 700m, Diameter = 30, Weight = 630, IsSpicy = false, AddedOn = DateTime.Parse("2026-09-10"), Category = "Мясные", Photo = "v10_card1.png" },
        new() { Name = "Халапеньо", Price = 690m, Diameter = 30, Weight = 590, IsSpicy = true, AddedOn = DateTime.Parse("2026-10-01"), Category = "Острые", Photo = "v10_card2.png" },
        new() { Name = "Ветчина и грибы", Price = 660m, Diameter = 30, Weight = 620, IsSpicy = false, AddedOn = DateTime.Parse("2026-10-12"), Category = "Мясные", Photo = "v10_card3.png" },
    };
}
