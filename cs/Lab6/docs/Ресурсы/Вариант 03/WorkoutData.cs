// Замените пространство имён на пространство имён своего проекта.
namespace MyApp.Models;

public class Workout
{
    public string Name { get; set; } = "";
    public string Coach { get; set; } = "";
    public int Duration { get; set; }
    public int Intensity { get; set; }
    public DateTime StartsAt { get; set; }
    public bool NeedsBooking { get; set; }
    public string Category { get; set; } = "";
    public string Photo { get; set; } = "";
}

public class WorkoutGroup : List<Workout>
{
    public string Name { get; }

    public WorkoutGroup(string name, IEnumerable<Workout> items) : base(items) => Name = name;
}

public static class WorkoutData
{
    public static List<Workout> All { get; } = new()
    {
        new() { Name = "Йога", Coach = "А. Ветрова", Duration = 60, Intensity = 2, StartsAt = DateTime.Parse("2026-10-26T08:00"), NeedsBooking = true, Category = "Йога", Photo = "v03_card1.png" },
        new() { Name = "Пилатес", Coach = "А. Ветрова", Duration = 55, Intensity = 2, StartsAt = DateTime.Parse("2026-10-26T09:30"), NeedsBooking = true, Category = "Йога", Photo = "v03_card2.png" },
        new() { Name = "Кроссфит", Coach = "И. Соколов", Duration = 60, Intensity = 5, StartsAt = DateTime.Parse("2026-10-26T11:00"), NeedsBooking = true, Category = "Силовые", Photo = "v03_card3.png" },
        new() { Name = "Аквааэробика", Coach = "О. Белова", Duration = 45, Intensity = 3, StartsAt = DateTime.Parse("2026-10-26T13:00"), NeedsBooking = false, Category = "Кардио", Photo = "v03_card1.png" },
        new() { Name = "Зумба", Coach = "М. Ким", Duration = 55, Intensity = 4, StartsAt = DateTime.Parse("2026-10-26T18:30"), NeedsBooking = false, Category = "Танцы", Photo = "v03_card2.png" },
        new() { Name = "Силовая тренировка", Coach = "И. Соколов", Duration = 60, Intensity = 4, StartsAt = DateTime.Parse("2026-10-26T20:00"), NeedsBooking = false, Category = "Силовые", Photo = "v03_card3.png" },
        new() { Name = "Растяжка", Coach = "А. Ветрова", Duration = 45, Intensity = 1, StartsAt = DateTime.Parse("2026-10-27T08:00"), NeedsBooking = false, Category = "Йога", Photo = "v03_card1.png" },
        new() { Name = "Сайклинг", Coach = "Д. Орлов", Duration = 50, Intensity = 5, StartsAt = DateTime.Parse("2026-10-27T10:00"), NeedsBooking = true, Category = "Кардио", Photo = "v03_card2.png" },
        new() { Name = "Хип-хоп", Coach = "М. Ким", Duration = 60, Intensity = 4, StartsAt = DateTime.Parse("2026-10-27T19:00"), NeedsBooking = true, Category = "Танцы", Photo = "v03_card3.png" },
        new() { Name = "Функциональный тренинг", Coach = "Д. Орлов", Duration = 50, Intensity = 4, StartsAt = DateTime.Parse("2026-10-27T20:00"), NeedsBooking = false, Category = "Силовые", Photo = "v03_card1.png" },
        new() { Name = "Степ", Coach = "О. Белова", Duration = 45, Intensity = 3, StartsAt = DateTime.Parse("2026-10-28T09:00"), NeedsBooking = false, Category = "Кардио", Photo = "v03_card2.png" },
        new() { Name = "Латина", Coach = "М. Ким", Duration = 55, Intensity = 3, StartsAt = DateTime.Parse("2026-10-28T19:00"), NeedsBooking = false, Category = "Танцы", Photo = "v03_card3.png" },
    };
}
