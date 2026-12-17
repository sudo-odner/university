// Замените пространство имён на пространство имён своего проекта.
namespace MyApp.Models;

public class ServiceItem
{
    public string Name { get; set; } = "";
    public decimal PriceFrom { get; set; }
    public double Hours { get; set; }
    public int WarrantyMonths { get; set; }
    public bool NeedsBooking { get; set; }
    public DateTime UpdatedOn { get; set; }
    public string Category { get; set; } = "";
    public string Photo { get; set; } = "";
}

public class ServiceItemGroup : List<ServiceItem>
{
    public string Name { get; }

    public ServiceItemGroup(string name, IEnumerable<ServiceItem> items) : base(items) => Name = name;
}

public static class ServiceItemData
{
    public static List<ServiceItem> All { get; } = new()
    {
        new() { Name = "Замена масла", PriceFrom = 1200m, Hours = 0.5, WarrantyMonths = 6, NeedsBooking = false, UpdatedOn = DateTime.Parse("2026-09-01"), Category = "ТО", Photo = "v06_card1.png" },
        new() { Name = "Замена фильтров", PriceFrom = 900m, Hours = 0.5, WarrantyMonths = 6, NeedsBooking = false, UpdatedOn = DateTime.Parse("2026-09-01"), Category = "ТО", Photo = "v06_card2.png" },
        new() { Name = "Шиномонтаж", PriceFrom = 1600m, Hours = 1.0, WarrantyMonths = 3, NeedsBooking = false, UpdatedOn = DateTime.Parse("2026-10-01"), Category = "Шины", Photo = "v06_card3.png" },
        new() { Name = "Балансировка", PriceFrom = 800m, Hours = 0.5, WarrantyMonths = 3, NeedsBooking = false, UpdatedOn = DateTime.Parse("2026-10-01"), Category = "Шины", Photo = "v06_card1.png" },
        new() { Name = "Развал-схождение", PriceFrom = 2000m, Hours = 1.0, WarrantyMonths = 6, NeedsBooking = true, UpdatedOn = DateTime.Parse("2026-08-15"), Category = "Шины", Photo = "v06_card2.png" },
        new() { Name = "Замена колодок", PriceFrom = 900m, Hours = 1.0, WarrantyMonths = 12, NeedsBooking = true, UpdatedOn = DateTime.Parse("2026-09-10"), Category = "ТО", Photo = "v06_card3.png" },
        new() { Name = "Диагностика", PriceFrom = 1000m, Hours = 0.5, WarrantyMonths = 1, NeedsBooking = true, UpdatedOn = DateTime.Parse("2026-07-01"), Category = "Электрика", Photo = "v06_card1.png" },
        new() { Name = "Замена аккумулятора", PriceFrom = 500m, Hours = 0.3, WarrantyMonths = 12, NeedsBooking = false, UpdatedOn = DateTime.Parse("2026-09-20"), Category = "Электрика", Photo = "v06_card2.png" },
        new() { Name = "Ремонт генератора", PriceFrom = 3500m, Hours = 3.0, WarrantyMonths = 12, NeedsBooking = true, UpdatedOn = DateTime.Parse("2026-08-01"), Category = "Электрика", Photo = "v06_card3.png" },
        new() { Name = "Покраска детали", PriceFrom = 7000m, Hours = 8.0, WarrantyMonths = 24, NeedsBooking = true, UpdatedOn = DateTime.Parse("2026-06-01"), Category = "Кузов", Photo = "v06_card1.png" },
        new() { Name = "Удаление вмятин", PriceFrom = 3000m, Hours = 2.5, WarrantyMonths = 12, NeedsBooking = true, UpdatedOn = DateTime.Parse("2026-06-01"), Category = "Кузов", Photo = "v06_card2.png" },
        new() { Name = "Полировка", PriceFrom = 4500m, Hours = 4.0, WarrantyMonths = 6, NeedsBooking = true, UpdatedOn = DateTime.Parse("2026-10-10"), Category = "Кузов", Photo = "v06_card3.png" },
    };
}
