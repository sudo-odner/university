// Замените пространство имён на пространство имён своего проекта.
namespace MyApp.Models;

public class Room
{
    public string Type { get; set; } = "";
    public int Capacity { get; set; }
    public double Area { get; set; }
    public decimal PricePerNight { get; set; }
    public bool SeaView { get; set; }
    public DateTime RenovatedOn { get; set; }
    public string Category { get; set; } = "";
    public string Photo { get; set; } = "";
}

public class RoomGroup : List<Room>
{
    public string Name { get; }

    public RoomGroup(string name, IEnumerable<Room> items) : base(items) => Name = name;
}

public static class RoomData
{
    public static List<Room> All { get; } = new()
    {
        new() { Type = "Стандарт", Capacity = 2, Area = 18.5, PricePerNight = 4500m, SeaView = false, RenovatedOn = DateTime.Parse("2024-05-01"), Category = "Стандарт", Photo = "v11_card1.png" },
        new() { Type = "Стандарт с видом на море", Capacity = 2, Area = 18.5, PricePerNight = 5600m, SeaView = true, RenovatedOn = DateTime.Parse("2024-05-01"), Category = "Стандарт", Photo = "v11_card2.png" },
        new() { Type = "Стандарт одноместный", Capacity = 1, Area = 14.0, PricePerNight = 3800m, SeaView = false, RenovatedOn = DateTime.Parse("2023-04-15"), Category = "Стандарт", Photo = "v11_card3.png" },
        new() { Type = "Комфорт", Capacity = 3, Area = 24.0, PricePerNight = 6900m, SeaView = false, RenovatedOn = DateTime.Parse("2025-03-10"), Category = "Комфорт", Photo = "v11_card1.png" },
        new() { Type = "Комфорт с балконом", Capacity = 3, Area = 26.5, PricePerNight = 7600m, SeaView = true, RenovatedOn = DateTime.Parse("2025-03-10"), Category = "Комфорт", Photo = "v11_card2.png" },
        new() { Type = "Семейный", Capacity = 4, Area = 32.0, PricePerNight = 8200m, SeaView = false, RenovatedOn = DateTime.Parse("2025-04-01"), Category = "Комфорт", Photo = "v11_card3.png" },
        new() { Type = "Семейный с видом", Capacity = 4, Area = 34.0, PricePerNight = 9100m, SeaView = true, RenovatedOn = DateTime.Parse("2025-04-01"), Category = "Комфорт", Photo = "v11_card1.png" },
        new() { Type = "Студия", Capacity = 2, Area = 28.0, PricePerNight = 8800m, SeaView = true, RenovatedOn = DateTime.Parse("2026-02-01"), Category = "Люкс", Photo = "v11_card2.png" },
        new() { Type = "Люкс", Capacity = 2, Area = 45.0, PricePerNight = 12500m, SeaView = true, RenovatedOn = DateTime.Parse("2026-02-01"), Category = "Люкс", Photo = "v11_card3.png" },
        new() { Type = "Президентский люкс", Capacity = 4, Area = 80.0, PricePerNight = 25000m, SeaView = true, RenovatedOn = DateTime.Parse("2026-03-01"), Category = "Люкс", Photo = "v11_card1.png" },
        new() { Type = "Стандарт двухместный", Capacity = 2, Area = 17.0, PricePerNight = 4300m, SeaView = false, RenovatedOn = DateTime.Parse("2023-04-15"), Category = "Стандарт", Photo = "v11_card2.png" },
        new() { Type = "Апартаменты", Capacity = 4, Area = 52.0, PricePerNight = 14800m, SeaView = false, RenovatedOn = DateTime.Parse("2026-01-15"), Category = "Люкс", Photo = "v11_card3.png" },
    };
}
