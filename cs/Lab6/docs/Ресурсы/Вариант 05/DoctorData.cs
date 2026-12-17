// Замените пространство имён на пространство имён своего проекта.
namespace MyApp.Models;

public class Doctor
{
    public string Name { get; set; } = "";
    public string Specialty { get; set; } = "";
    public int Experience { get; set; }
    public decimal Price { get; set; }
    public bool WorksToday { get; set; }
    public DateTime NextVisit { get; set; }
    public string Category { get; set; } = "";
    public string Photo { get; set; } = "";
}

public class DoctorGroup : List<Doctor>
{
    public string Name { get; }

    public DoctorGroup(string name, IEnumerable<Doctor> items) : base(items) => Name = name;
}

public static class DoctorData
{
    public static List<Doctor> All { get; } = new()
    {
        new() { Name = "Е. Орлова", Specialty = "терапевт", Experience = 12, Price = 1200m, WorksToday = true, NextVisit = DateTime.Parse("2026-10-26T10:00"), Category = "Терапия", Photo = "v05_card1.png" },
        new() { Name = "Д. Белов", Specialty = "хирург", Experience = 8, Price = 1800m, WorksToday = false, NextVisit = DateTime.Parse("2026-10-28T09:00"), Category = "Хирургия", Photo = "v05_card2.png" },
        new() { Name = "С. Лим", Specialty = "дерматолог", Experience = 5, Price = 1500m, WorksToday = true, NextVisit = DateTime.Parse("2026-10-26T14:00"), Category = "Дерматология", Photo = "v05_card3.png" },
        new() { Name = "А. Ковалёва", Specialty = "терапевт", Experience = 3, Price = 1000m, WorksToday = true, NextVisit = DateTime.Parse("2026-10-26T16:30"), Category = "Терапия", Photo = "v05_card1.png" },
        new() { Name = "П. Демин", Specialty = "хирург", Experience = 15, Price = 2200m, WorksToday = true, NextVisit = DateTime.Parse("2026-10-26T12:00"), Category = "Хирургия", Photo = "v05_card2.png" },
        new() { Name = "Н. Ушакова", Specialty = "офтальмолог", Experience = 9, Price = 1600m, WorksToday = false, NextVisit = DateTime.Parse("2026-10-29T11:00"), Category = "Офтальмология", Photo = "v05_card3.png" },
        new() { Name = "Р. Ахмедов", Specialty = "кардиолог", Experience = 11, Price = 1900m, WorksToday = true, NextVisit = DateTime.Parse("2026-10-26T15:00"), Category = "Кардиология", Photo = "v05_card1.png" },
        new() { Name = "Т. Гусева", Specialty = "дерматолог", Experience = 7, Price = 1500m, WorksToday = false, NextVisit = DateTime.Parse("2026-10-30T10:00"), Category = "Дерматология", Photo = "v05_card2.png" },
        new() { Name = "В. Фролов", Specialty = "терапевт", Experience = 20, Price = 1400m, WorksToday = false, NextVisit = DateTime.Parse("2026-10-27T09:30"), Category = "Терапия", Photo = "v05_card3.png" },
        new() { Name = "Л. Мирон", Specialty = "кардиолог", Experience = 6, Price = 1900m, WorksToday = true, NextVisit = DateTime.Parse("2026-10-26T17:00"), Category = "Кардиология", Photo = "v05_card1.png" },
        new() { Name = "К. Зуев", Specialty = "офтальмолог", Experience = 4, Price = 1300m, WorksToday = true, NextVisit = DateTime.Parse("2026-10-26T11:30"), Category = "Офтальмология", Photo = "v05_card2.png" },
        new() { Name = "М. Широва", Specialty = "хирург", Experience = 10, Price = 2000m, WorksToday = false, NextVisit = DateTime.Parse("2026-10-31T13:00"), Category = "Хирургия", Photo = "v05_card3.png" },
    };
}
