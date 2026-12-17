// Замените пространство имён на пространство имён своего проекта.
namespace MyApp.Models;

public class Tour
{
    public string Destination { get; set; } = "";
    public int Nights { get; set; }
    public decimal Price { get; set; }
    public DateTime DepartureOn { get; set; }
    public bool AllInclusive { get; set; }
    public double HotelRating { get; set; }
    public string Category { get; set; } = "";
    public string Photo { get; set; } = "";
}

public class TourGroup : List<Tour>
{
    public string Name { get; }

    public TourGroup(string name, IEnumerable<Tour> items) : base(items) => Name = name;
}

public static class TourData
{
    public static List<Tour> All { get; } = new()
    {
        new() { Destination = "Анталья", Nights = 7, Price = 58000m, DepartureOn = DateTime.Parse("2026-11-08"), AllInclusive = true, HotelRating = 4.5, Category = "Турция", Photo = "v07_card1.png" },
        new() { Destination = "Кемер", Nights = 10, Price = 76000m, DepartureOn = DateTime.Parse("2026-11-15"), AllInclusive = true, HotelRating = 4.2, Category = "Турция", Photo = "v07_card2.png" },
        new() { Destination = "Стамбул", Nights = 4, Price = 39000m, DepartureOn = DateTime.Parse("2026-11-20"), AllInclusive = false, HotelRating = 4.0, Category = "Турция", Photo = "v07_card3.png" },
        new() { Destination = "Гагра", Nights = 10, Price = 42000m, DepartureOn = DateTime.Parse("2026-11-02"), AllInclusive = false, HotelRating = 3.9, Category = "Абхазия", Photo = "v07_card1.png" },
        new() { Destination = "Пицунда", Nights = 7, Price = 35000m, DepartureOn = DateTime.Parse("2026-11-09"), AllInclusive = false, HotelRating = 4.1, Category = "Абхазия", Photo = "v07_card2.png" },
        new() { Destination = "Дубай", Nights = 6, Price = 89000m, DepartureOn = DateTime.Parse("2026-11-12"), AllInclusive = false, HotelRating = 4.7, Category = "ОАЭ", Photo = "v07_card3.png" },
        new() { Destination = "Абу-Даби", Nights = 7, Price = 97000m, DepartureOn = DateTime.Parse("2026-12-01"), AllInclusive = true, HotelRating = 4.8, Category = "ОАЭ", Photo = "v07_card1.png" },
        new() { Destination = "Шарм-эш-Шейх", Nights = 8, Price = 61000m, DepartureOn = DateTime.Parse("2026-11-18"), AllInclusive = true, HotelRating = 4.4, Category = "Египет", Photo = "v07_card2.png" },
        new() { Destination = "Хургада", Nights = 9, Price = 65000m, DepartureOn = DateTime.Parse("2026-11-25"), AllInclusive = true, HotelRating = 4.3, Category = "Египет", Photo = "v07_card3.png" },
        new() { Destination = "Пхукет", Nights = 11, Price = 112000m, DepartureOn = DateTime.Parse("2026-12-05"), AllInclusive = false, HotelRating = 4.6, Category = "Таиланд", Photo = "v07_card1.png" },
        new() { Destination = "Паттайя", Nights = 10, Price = 98000m, DepartureOn = DateTime.Parse("2026-12-10"), AllInclusive = false, HotelRating = 4.0, Category = "Таиланд", Photo = "v07_card2.png" },
        new() { Destination = "Сочи", Nights = 5, Price = 35000m, DepartureOn = DateTime.Parse("2026-11-03"), AllInclusive = false, HotelRating = 4.2, Category = "Россия", Photo = "v07_card3.png" },
    };
}
