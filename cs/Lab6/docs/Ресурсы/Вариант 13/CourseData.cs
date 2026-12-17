// Замените пространство имён на пространство имён своего проекта.
namespace MyApp.Models;

public class Course
{
    public string Language { get; set; } = "";
    public string Level { get; set; } = "";
    public int Lessons { get; set; }
    public decimal Price { get; set; }
    public DateTime StartsOn { get; set; }
    public bool IsOnline { get; set; }
    public string Category { get; set; } = "";
    public string Photo { get; set; } = "";
}

public class CourseGroup : List<Course>
{
    public string Name { get; }

    public CourseGroup(string name, IEnumerable<Course> items) : base(items) => Name = name;
}

public static class CourseData
{
    public static List<Course> All { get; } = new()
    {
        new() { Language = "Английский A2", Level = "A2", Lessons = 24, Price = 19200m, StartsOn = DateTime.Parse("2026-11-01"), IsOnline = false, Category = "Английский", Photo = "v13_card1.png" },
        new() { Language = "Английский B1", Level = "B1", Lessons = 24, Price = 21600m, StartsOn = DateTime.Parse("2026-11-01"), IsOnline = true, Category = "Английский", Photo = "v13_card2.png" },
        new() { Language = "Английский B2", Level = "B2", Lessons = 28, Price = 26600m, StartsOn = DateTime.Parse("2026-11-10"), IsOnline = false, Category = "Английский", Photo = "v13_card3.png" },
        new() { Language = "IELTS", Level = "B2", Lessons = 16, Price = 24000m, StartsOn = DateTime.Parse("2026-11-15"), IsOnline = true, Category = "Английский", Photo = "v13_card1.png" },
        new() { Language = "Немецкий A1", Level = "A1", Lessons = 20, Price = 16000m, StartsOn = DateTime.Parse("2026-11-01"), IsOnline = false, Category = "Немецкий", Photo = "v13_card2.png" },
        new() { Language = "Немецкий A2", Level = "A2", Lessons = 24, Price = 19200m, StartsOn = DateTime.Parse("2026-11-20"), IsOnline = true, Category = "Немецкий", Photo = "v13_card3.png" },
        new() { Language = "Китайский A1", Level = "A1", Lessons = 30, Price = 27000m, StartsOn = DateTime.Parse("2026-11-05"), IsOnline = false, Category = "Китайский", Photo = "v13_card1.png" },
        new() { Language = "Китайский A2", Level = "A2", Lessons = 30, Price = 28500m, StartsOn = DateTime.Parse("2026-12-01"), IsOnline = false, Category = "Китайский", Photo = "v13_card2.png" },
        new() { Language = "Испанский A1", Level = "A1", Lessons = 20, Price = 16000m, StartsOn = DateTime.Parse("2026-11-08"), IsOnline = true, Category = "Испанский", Photo = "v13_card3.png" },
        new() { Language = "Испанский B1", Level = "B1", Lessons = 24, Price = 21600m, StartsOn = DateTime.Parse("2026-11-22"), IsOnline = true, Category = "Испанский", Photo = "v13_card1.png" },
        new() { Language = "Английский для детей", Level = "A1", Lessons = 32, Price = 22400m, StartsOn = DateTime.Parse("2026-11-01"), IsOnline = false, Category = "Английский", Photo = "v13_card2.png" },
        new() { Language = "Разговорный немецкий", Level = "B1", Lessons = 16, Price = 14400m, StartsOn = DateTime.Parse("2026-11-12"), IsOnline = true, Category = "Немецкий", Photo = "v13_card3.png" },
    };
}
