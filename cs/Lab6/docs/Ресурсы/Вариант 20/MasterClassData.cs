// Замените пространство имён на пространство имён своего проекта.
namespace MyApp.Models;

public class MasterClass
{
    public string Name { get; set; } = "";
    public string Cuisine { get; set; } = "";
    public DateTime Date { get; set; }
    public int Seats { get; set; }
    public decimal Price { get; set; }
    public bool ForKids { get; set; }
    public string Category { get; set; } = "";
    public string Photo { get; set; } = "";
}

public class MasterClassGroup : List<MasterClass>
{
    public string Name { get; }

    public MasterClassGroup(string name, IEnumerable<MasterClass> items) : base(items) => Name = name;
}

public static class MasterClassData
{
    public static List<MasterClass> All { get; } = new()
    {
        new() { Name = "Паста", Cuisine = "итальянская", Date = DateTime.Parse("2026-10-25T18:00"), Seats = 10, Price = 3500m, ForKids = false, Category = "Итальянская", Photo = "v20_card1.png" },
        new() { Name = "Роллы", Cuisine = "японская", Date = DateTime.Parse("2026-10-26T18:00"), Seats = 8, Price = 3200m, ForKids = false, Category = "Японская", Photo = "v20_card2.png" },
        new() { Name = "Хинкали", Cuisine = "грузинская", Date = DateTime.Parse("2026-10-27T18:00"), Seats = 10, Price = 3000m, ForKids = false, Category = "Грузинская", Photo = "v20_card3.png" },
        new() { Name = "Тирамису", Cuisine = "итальянская", Date = DateTime.Parse("2026-10-29T18:00"), Seats = 12, Price = 2800m, ForKids = false, Category = "Итальянская", Photo = "v20_card1.png" },
        new() { Name = "Рамен", Cuisine = "японская", Date = DateTime.Parse("2026-10-30T18:00"), Seats = 8, Price = 3400m, ForKids = false, Category = "Японская", Photo = "v20_card2.png" },
        new() { Name = "Хачапури", Cuisine = "грузинская", Date = DateTime.Parse("2026-10-31T18:00"), Seats = 10, Price = 2900m, ForKids = false, Category = "Грузинская", Photo = "v20_card3.png" },
        new() { Name = "Пицца для детей", Cuisine = "итальянская", Date = DateTime.Parse("2026-11-01T12:00"), Seats = 12, Price = 1800m, ForKids = true, Category = "Итальянская", Photo = "v20_card1.png" },
        new() { Name = "Онигири", Cuisine = "японская", Date = DateTime.Parse("2026-11-02T12:00"), Seats = 10, Price = 1600m, ForKids = true, Category = "Японская", Photo = "v20_card2.png" },
        new() { Name = "Пхали", Cuisine = "грузинская", Date = DateTime.Parse("2026-11-03T18:00"), Seats = 10, Price = 2600m, ForKids = false, Category = "Грузинская", Photo = "v20_card3.png" },
        new() { Name = "Ризотто", Cuisine = "итальянская", Date = DateTime.Parse("2026-11-05T18:00"), Seats = 10, Price = 3300m, ForKids = false, Category = "Итальянская", Photo = "v20_card1.png" },
        new() { Name = "Моти", Cuisine = "японская", Date = DateTime.Parse("2026-11-06T12:00"), Seats = 12, Price = 1700m, ForKids = true, Category = "Японская", Photo = "v20_card2.png" },
        new() { Name = "Чурчхела", Cuisine = "грузинская", Date = DateTime.Parse("2026-11-07T12:00"), Seats = 12, Price = 1500m, ForKids = true, Category = "Грузинская", Photo = "v20_card3.png" },
    };
}
