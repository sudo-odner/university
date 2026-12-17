// Замените пространство имён на пространство имён своего проекта.
namespace MyApp.Models;

public class Quest
{
    public string Name { get; set; } = "";
    public string Genre { get; set; } = "";
    public int Players { get; set; }
    public int Difficulty { get; set; }
    public DateTime NextSlot { get; set; }
    public bool WithActor { get; set; }
    public string Category { get; set; } = "";
    public string Photo { get; set; } = "";
}

public class QuestGroup : List<Quest>
{
    public string Name { get; }

    public QuestGroup(string name, IEnumerable<Quest> items) : base(items) => Name = name;
}

public static class QuestData
{
    public static List<Quest> All { get; } = new()
    {
        new() { Name = "Сокровища пиратов", Genre = "приключения", Players = 5, Difficulty = 2, NextSlot = DateTime.Parse("2026-10-26T12:00"), WithActor = false, Category = "Приключения", Photo = "v15_card1.png" },
        new() { Name = "Палата № 6", Genre = "хоррор", Players = 6, Difficulty = 4, NextSlot = DateTime.Parse("2026-10-26T20:00"), WithActor = true, Category = "Хоррор", Photo = "v15_card2.png" },
        new() { Name = "Шерлок", Genre = "детектив", Players = 4, Difficulty = 3, NextSlot = DateTime.Parse("2026-10-26T15:00"), WithActor = false, Category = "Детектив", Photo = "v15_card3.png" },
        new() { Name = "Побег из Алькатраса", Genre = "приключения", Players = 6, Difficulty = 5, NextSlot = DateTime.Parse("2026-10-26T18:00"), WithActor = true, Category = "Приключения", Photo = "v15_card1.png" },
        new() { Name = "Школа волшебства", Genre = "приключения", Players = 5, Difficulty = 2, NextSlot = DateTime.Parse("2026-10-27T11:00"), WithActor = false, Category = "Приключения", Photo = "v15_card2.png" },
        new() { Name = "Бункер", Genre = "хоррор", Players = 5, Difficulty = 4, NextSlot = DateTime.Parse("2026-10-26T22:00"), WithActor = true, Category = "Хоррор", Photo = "v15_card3.png" },
        new() { Name = "Убийство в поезде", Genre = "детектив", Players = 6, Difficulty = 3, NextSlot = DateTime.Parse("2026-10-27T17:00"), WithActor = true, Category = "Детектив", Photo = "v15_card1.png" },
        new() { Name = "Проклятие дома", Genre = "хоррор", Players = 4, Difficulty = 5, NextSlot = DateTime.Parse("2026-10-28T21:00"), WithActor = true, Category = "Хоррор", Photo = "v15_card2.png" },
        new() { Name = "Тайна старого маяка", Genre = "детектив", Players = 5, Difficulty = 3, NextSlot = DateTime.Parse("2026-10-28T16:00"), WithActor = false, Category = "Детектив", Photo = "v15_card3.png" },
        new() { Name = "Затерянный храм", Genre = "приключения", Players = 6, Difficulty = 3, NextSlot = DateTime.Parse("2026-10-29T13:00"), WithActor = false, Category = "Приключения", Photo = "v15_card1.png" },
        new() { Name = "Лаборатория", Genre = "хоррор", Players = 5, Difficulty = 4, NextSlot = DateTime.Parse("2026-10-29T20:00"), WithActor = false, Category = "Хоррор", Photo = "v15_card2.png" },
        new() { Name = "Агент 007", Genre = "детектив", Players = 4, Difficulty = 4, NextSlot = DateTime.Parse("2026-10-30T18:00"), WithActor = true, Category = "Детектив", Photo = "v15_card3.png" },
    };
}
