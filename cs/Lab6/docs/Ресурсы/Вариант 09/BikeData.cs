// Замените пространство имён на пространство имён своего проекта.
namespace MyApp.Models;

public class Bike
{
    public string Model { get; set; } = "";
    public string Type { get; set; } = "";
    public int Gears { get; set; }
    public decimal PricePerHour { get; set; }
    public bool IsElectric { get; set; }
    public DateTime LastService { get; set; }
    public string Category { get; set; } = "";
    public string Photo { get; set; } = "";
}

public class BikeGroup : List<Bike>
{
    public string Name { get; }

    public BikeGroup(string name, IEnumerable<Bike> items) : base(items) => Name = name;
}

public static class BikeData
{
    public static List<Bike> All { get; } = new()
    {
        new() { Model = "Stels Navigator", Type = "городской", Gears = 7, PricePerHour = 250m, IsElectric = false, LastService = DateTime.Parse("2026-09-12"), Category = "Городской", Photo = "v09_card1.png" },
        new() { Model = "Forward Sporting", Type = "горный", Gears = 21, PricePerHour = 300m, IsElectric = false, LastService = DateTime.Parse("2026-09-20"), Category = "Горный", Photo = "v09_card2.png" },
        new() { Model = "Merida Big.Nine", Type = "горный", Gears = 24, PricePerHour = 400m, IsElectric = false, LastService = DateTime.Parse("2026-10-01"), Category = "Горный", Photo = "v09_card3.png" },
        new() { Model = "Eltreco XT", Type = "электро", Gears = 7, PricePerHour = 500m, IsElectric = true, LastService = DateTime.Parse("2026-10-05"), Category = "Электро", Photo = "v09_card1.png" },
        new() { Model = "Stels Pilot", Type = "детский", Gears = 1, PricePerHour = 150m, IsElectric = false, LastService = DateTime.Parse("2026-08-30"), Category = "Детский", Photo = "v09_card2.png" },
        new() { Model = "Тандем Schwinn", Type = "городской", Gears = 3, PricePerHour = 450m, IsElectric = false, LastService = DateTime.Parse("2026-09-02"), Category = "Городской", Photo = "v09_card3.png" },
        new() { Model = "Format 5222", Type = "городской", Gears = 8, PricePerHour = 280m, IsElectric = false, LastService = DateTime.Parse("2026-09-18"), Category = "Городской", Photo = "v09_card1.png" },
        new() { Model = "Cube Reaction", Type = "горный", Gears = 22, PricePerHour = 420m, IsElectric = false, LastService = DateTime.Parse("2026-10-10"), Category = "Горный", Photo = "v09_card2.png" },
        new() { Model = "Xiaomi Himo", Type = "электро", Gears = 6, PricePerHour = 550m, IsElectric = true, LastService = DateTime.Parse("2026-10-12"), Category = "Электро", Photo = "v09_card3.png" },
        new() { Model = "Kugoo V1", Type = "электро", Gears = 7, PricePerHour = 520m, IsElectric = true, LastService = DateTime.Parse("2026-09-28"), Category = "Электро", Photo = "v09_card1.png" },
        new() { Model = "Forward Unit", Type = "детский", Gears = 1, PricePerHour = 150m, IsElectric = false, LastService = DateTime.Parse("2026-08-25"), Category = "Детский", Photo = "v09_card2.png" },
        new() { Model = "Stinger Element", Type = "горный", Gears = 21, PricePerHour = 350m, IsElectric = false, LastService = DateTime.Parse("2026-09-30"), Category = "Горный", Photo = "v09_card3.png" },
    };
}
