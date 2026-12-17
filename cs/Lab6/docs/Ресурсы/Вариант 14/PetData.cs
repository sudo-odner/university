// Замените пространство имён на пространство имён своего проекта.
namespace MyApp.Models;

public class Pet
{
    public string Name { get; set; } = "";
    public string Species { get; set; } = "";
    public int AgeMonths { get; set; }
    public double Weight { get; set; }
    public bool IsVaccinated { get; set; }
    public DateTime ArrivedOn { get; set; }
    public string Category { get; set; } = "";
    public string Photo { get; set; } = "";
}

public class PetGroup : List<Pet>
{
    public string Name { get; }

    public PetGroup(string name, IEnumerable<Pet> items) : base(items) => Name = name;
}

public static class PetData
{
    public static List<Pet> All { get; } = new()
    {
        new() { Name = "Барсик", Species = "кошка", AgeMonths = 24, Weight = 4.2, IsVaccinated = true, ArrivedOn = DateTime.Parse("2026-03-12"), Category = "Кошки", Photo = "v14_card1.png" },
        new() { Name = "Мурка", Species = "кошка", AgeMonths = 4, Weight = 1.8, IsVaccinated = true, ArrivedOn = DateTime.Parse("2026-09-01"), Category = "Кошки", Photo = "v14_card2.png" },
        new() { Name = "Дружок", Species = "собака", AgeMonths = 60, Weight = 18.0, IsVaccinated = true, ArrivedOn = DateTime.Parse("2025-11-20"), Category = "Собаки", Photo = "v14_card3.png" },
        new() { Name = "Снежок", Species = "кошка", AgeMonths = 12, Weight = 3.5, IsVaccinated = false, ArrivedOn = DateTime.Parse("2026-10-02"), Category = "Кошки", Photo = "v14_card1.png" },
        new() { Name = "Тиша", Species = "собака", AgeMonths = 36, Weight = 9.5, IsVaccinated = true, ArrivedOn = DateTime.Parse("2026-01-15"), Category = "Собаки", Photo = "v14_card2.png" },
        new() { Name = "Рекс", Species = "собака", AgeMonths = 84, Weight = 27.0, IsVaccinated = true, ArrivedOn = DateTime.Parse("2025-06-30"), Category = "Собаки", Photo = "v14_card3.png" },
        new() { Name = "Плюша", Species = "кролик", AgeMonths = 6, Weight = 1.6, IsVaccinated = false, ArrivedOn = DateTime.Parse("2026-08-14"), Category = "Другие", Photo = "v14_card1.png" },
        new() { Name = "Кеша", Species = "попугай", AgeMonths = 18, Weight = 0.1, IsVaccinated = false, ArrivedOn = DateTime.Parse("2026-07-21"), Category = "Другие", Photo = "v14_card2.png" },
        new() { Name = "Рыжик", Species = "кошка", AgeMonths = 8, Weight = 2.9, IsVaccinated = true, ArrivedOn = DateTime.Parse("2026-06-05"), Category = "Кошки", Photo = "v14_card3.png" },
        new() { Name = "Бублик", Species = "собака", AgeMonths = 5, Weight = 4.0, IsVaccinated = false, ArrivedOn = DateTime.Parse("2026-10-10"), Category = "Собаки", Photo = "v14_card1.png" },
        new() { Name = "Хома", Species = "хомяк", AgeMonths = 10, Weight = 0.2, IsVaccinated = false, ArrivedOn = DateTime.Parse("2026-09-18"), Category = "Другие", Photo = "v14_card2.png" },
        new() { Name = "Лайма", Species = "собака", AgeMonths = 30, Weight = 12.5, IsVaccinated = true, ArrivedOn = DateTime.Parse("2026-02-28"), Category = "Собаки", Photo = "v14_card3.png" },
    };
}
