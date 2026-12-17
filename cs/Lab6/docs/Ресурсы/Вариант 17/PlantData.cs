// Замените пространство имён на пространство имён своего проекта.
namespace MyApp.Models;

public class Plant
{
    public string Name { get; set; } = "";
    public string Kind { get; set; } = "";
    public int Height { get; set; }
    public bool LovesLight { get; set; }
    public decimal Price { get; set; }
    public DateTime ArrivedOn { get; set; }
    public string Category { get; set; } = "";
    public string Photo { get; set; } = "";
}

public class PlantGroup : List<Plant>
{
    public string Name { get; }

    public PlantGroup(string name, IEnumerable<Plant> items) : base(items) => Name = name;
}

public static class PlantData
{
    public static List<Plant> All { get; } = new()
    {
        new() { Name = "Монстера", Kind = "комнатное", Height = 60, LovesLight = false, Price = 1800m, ArrivedOn = DateTime.Parse("2026-09-01"), Category = "Комнатные", Photo = "v17_card1.png" },
        new() { Name = "Фикус Бенджамина", Kind = "комнатное", Height = 80, LovesLight = true, Price = 2100m, ArrivedOn = DateTime.Parse("2026-09-10"), Category = "Комнатные", Photo = "v17_card2.png" },
        new() { Name = "Замиокулькас", Kind = "комнатное", Height = 40, LovesLight = false, Price = 1300m, ArrivedOn = DateTime.Parse("2026-08-25"), Category = "Комнатные", Photo = "v17_card3.png" },
        new() { Name = "Сансевиерия", Kind = "комнатное", Height = 50, LovesLight = false, Price = 900m, ArrivedOn = DateTime.Parse("2026-10-01"), Category = "Комнатные", Photo = "v17_card1.png" },
        new() { Name = "Хлорофитум", Kind = "комнатное", Height = 25, LovesLight = false, Price = 400m, ArrivedOn = DateTime.Parse("2026-10-05"), Category = "Комнатные", Photo = "v17_card2.png" },
        new() { Name = "Эхеверия", Kind = "суккулент", Height = 10, LovesLight = true, Price = 350m, ArrivedOn = DateTime.Parse("2026-09-20"), Category = "Суккуленты", Photo = "v17_card3.png" },
        new() { Name = "Хавортия", Kind = "суккулент", Height = 8, LovesLight = true, Price = 300m, ArrivedOn = DateTime.Parse("2026-09-22"), Category = "Суккуленты", Photo = "v17_card1.png" },
        new() { Name = "Алоэ", Kind = "суккулент", Height = 30, LovesLight = true, Price = 600m, ArrivedOn = DateTime.Parse("2026-08-30"), Category = "Суккуленты", Photo = "v17_card2.png" },
        new() { Name = "Лаванда", Kind = "садовое", Height = 35, LovesLight = true, Price = 450m, ArrivedOn = DateTime.Parse("2026-04-15"), Category = "Садовые", Photo = "v17_card3.png" },
        new() { Name = "Гортензия", Kind = "садовое", Height = 70, LovesLight = false, Price = 1500m, ArrivedOn = DateTime.Parse("2026-04-20"), Category = "Садовые", Photo = "v17_card1.png" },
        new() { Name = "Туя Смарагд", Kind = "садовое", Height = 100, LovesLight = true, Price = 1900m, ArrivedOn = DateTime.Parse("2026-05-01"), Category = "Садовые", Photo = "v17_card2.png" },
        new() { Name = "Каланхоэ", Kind = "суккулент", Height = 20, LovesLight = true, Price = 380m, ArrivedOn = DateTime.Parse("2026-10-12"), Category = "Суккуленты", Photo = "v17_card3.png" },
    };
}
