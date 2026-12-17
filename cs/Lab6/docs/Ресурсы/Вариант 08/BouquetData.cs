// Замените пространство имён на пространство имён своего проекта.
namespace MyApp.Models;

public class Bouquet
{
    public string Name { get; set; } = "";
    public decimal Price { get; set; }
    public int FlowerCount { get; set; }
    public string Occasion { get; set; } = "";
    public bool InStock { get; set; }
    public DateTime AssembledOn { get; set; }
    public string Category { get; set; } = "";
    public string Photo { get; set; } = "";
}

public class BouquetGroup : List<Bouquet>
{
    public string Name { get; }

    public BouquetGroup(string name, IEnumerable<Bouquet> items) : base(items) => Name = name;
}

public static class BouquetData
{
    public static List<Bouquet> All { get; } = new()
    {
        new() { Name = "Нежность", Price = 3200m, FlowerCount = 15, Occasion = "день рождения", InStock = true, AssembledOn = DateTime.Parse("2026-10-25"), Category = "День рождения", Photo = "v08_card1.png" },
        new() { Name = "Весна", Price = 2800m, FlowerCount = 25, Occasion = "без повода", InStock = true, AssembledOn = DateTime.Parse("2026-10-25"), Category = "Без повода", Photo = "v08_card2.png" },
        new() { Name = "Поле", Price = 2100m, FlowerCount = 19, Occasion = "без повода", InStock = true, AssembledOn = DateTime.Parse("2026-10-24"), Category = "Без повода", Photo = "v08_card3.png" },
        new() { Name = "Пионы", Price = 3900m, FlowerCount = 9, Occasion = "свадьба", InStock = false, AssembledOn = DateTime.Parse("2026-10-23"), Category = "Свадьба", Photo = "v08_card1.png" },
        new() { Name = "Хризантемы", Price = 1700m, FlowerCount = 11, Occasion = "день рождения", InStock = true, AssembledOn = DateTime.Parse("2026-10-25"), Category = "День рождения", Photo = "v08_card2.png" },
        new() { Name = "Монобукет гербер", Price = 1500m, FlowerCount = 15, Occasion = "без повода", InStock = true, AssembledOn = DateTime.Parse("2026-10-24"), Category = "Без повода", Photo = "v08_card3.png" },
        new() { Name = "Белые розы", Price = 4500m, FlowerCount = 25, Occasion = "свадьба", InStock = true, AssembledOn = DateTime.Parse("2026-10-25"), Category = "Свадьба", Photo = "v08_card1.png" },
        new() { Name = "Невеста", Price = 5200m, FlowerCount = 31, Occasion = "свадьба", InStock = false, AssembledOn = DateTime.Parse("2026-10-22"), Category = "Свадьба", Photo = "v08_card2.png" },
        new() { Name = "Юбилейный", Price = 6100m, FlowerCount = 51, Occasion = "юбилей", InStock = true, AssembledOn = DateTime.Parse("2026-10-25"), Category = "Юбилей", Photo = "v08_card3.png" },
        new() { Name = "Золото осени", Price = 2600m, FlowerCount = 17, Occasion = "юбилей", InStock = true, AssembledOn = DateTime.Parse("2026-10-24"), Category = "Юбилей", Photo = "v08_card1.png" },
        new() { Name = "Спасибо", Price = 1900m, FlowerCount = 9, Occasion = "благодарность", InStock = true, AssembledOn = DateTime.Parse("2026-10-25"), Category = "Благодарность", Photo = "v08_card2.png" },
        new() { Name = "Учителю", Price = 2300m, FlowerCount = 13, Occasion = "благодарность", InStock = false, AssembledOn = DateTime.Parse("2026-10-21"), Category = "Благодарность", Photo = "v08_card3.png" },
    };
}
