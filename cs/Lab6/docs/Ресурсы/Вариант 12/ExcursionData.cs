// Замените пространство имён на пространство имён своего проекта.
namespace MyApp.Models;

public class Excursion
{
    public string Name { get; set; } = "";
    public string Hall { get; set; } = "";
    public int Duration { get; set; }
    public decimal Price { get; set; }
    public DateTime StartsAt { get; set; }
    public bool HasAudioGuide { get; set; }
    public string Category { get; set; } = "";
    public string Photo { get; set; } = "";
}

public class ExcursionGroup : List<Excursion>
{
    public string Name { get; }

    public ExcursionGroup(string name, IEnumerable<Excursion> items) : base(items) => Name = name;
}

public static class ExcursionData
{
    public static List<Excursion> All { get; } = new()
    {
        new() { Name = "Древний Египет", Hall = "зал 3", Duration = 60, Price = 500m, StartsAt = DateTime.Parse("2026-10-26T11:00"), HasAudioGuide = true, Category = "Зал 3", Photo = "v12_card1.png" },
        new() { Name = "Русский авангард", Hall = "зал 7", Duration = 45, Price = 400m, StartsAt = DateTime.Parse("2026-10-26T12:30"), HasAudioGuide = true, Category = "Зал 7", Photo = "v12_card2.png" },
        new() { Name = "Обзорная", Hall = "все залы", Duration = 90, Price = 600m, StartsAt = DateTime.Parse("2026-10-26T14:00"), HasAudioGuide = false, Category = "Все залы", Photo = "v12_card3.png" },
        new() { Name = "Тайны музея", Hall = "зал 1", Duration = 40, Price = 0m, StartsAt = DateTime.Parse("2026-10-26T15:00"), HasAudioGuide = false, Category = "Зал 1", Photo = "v12_card1.png" },
        new() { Name = "Ночь в музее", Hall = "все залы", Duration = 120, Price = 900m, StartsAt = DateTime.Parse("2026-10-31T21:00"), HasAudioGuide = false, Category = "Все залы", Photo = "v12_card2.png" },
        new() { Name = "Реставрация", Hall = "зал 1", Duration = 50, Price = 450m, StartsAt = DateTime.Parse("2026-10-27T11:00"), HasAudioGuide = true, Category = "Зал 1", Photo = "v12_card3.png" },
        new() { Name = "Иконопись", Hall = "зал 5", Duration = 45, Price = 400m, StartsAt = DateTime.Parse("2026-10-27T13:00"), HasAudioGuide = true, Category = "Зал 5", Photo = "v12_card1.png" },
        new() { Name = "Мумии и обряды", Hall = "зал 3", Duration = 50, Price = 500m, StartsAt = DateTime.Parse("2026-10-28T12:00"), HasAudioGuide = true, Category = "Зал 3", Photo = "v12_card2.png" },
        new() { Name = "Малевич и ученики", Hall = "зал 7", Duration = 60, Price = 450m, StartsAt = DateTime.Parse("2026-10-28T15:00"), HasAudioGuide = false, Category = "Зал 7", Photo = "v12_card3.png" },
        new() { Name = "Детская мастерская", Hall = "зал 1", Duration = 60, Price = 0m, StartsAt = DateTime.Parse("2026-10-29T11:00"), HasAudioGuide = false, Category = "Зал 1", Photo = "v12_card1.png" },
        new() { Name = "Древнерусское искусство", Hall = "зал 5", Duration = 60, Price = 400m, StartsAt = DateTime.Parse("2026-10-29T14:00"), HasAudioGuide = true, Category = "Зал 5", Photo = "v12_card2.png" },
        new() { Name = "Музей за час", Hall = "все залы", Duration = 60, Price = 350m, StartsAt = DateTime.Parse("2026-10-30T16:00"), HasAudioGuide = true, Category = "Все залы", Photo = "v12_card3.png" },
    };
}
