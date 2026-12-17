// Замените пространство имён на пространство имён своего проекта.
namespace MyApp.Models;

public class Book
{
    public string Title { get; set; } = "";
    public string Author { get; set; } = "";
    public int Year { get; set; }
    public int Pages { get; set; }
    public bool IsAvailable { get; set; }
    public DateTime ArrivedOn { get; set; }
    public string Category { get; set; } = "";
    public string Photo { get; set; } = "";
}

public class BookGroup : List<Book>
{
    public string Name { get; }

    public BookGroup(string name, IEnumerable<Book> items) : base(items) => Name = name;
}

public static class BookData
{
    public static List<Book> All { get; } = new()
    {
        new() { Title = "Мастер и Маргарита", Author = "М. Булгаков", Year = 1967, Pages = 480, IsAvailable = true, ArrivedOn = DateTime.Parse("2026-09-01"), Category = "Классика", Photo = "v04_card1.png" },
        new() { Title = "Дюна", Author = "Ф. Герберт", Year = 1965, Pages = 704, IsAvailable = false, ArrivedOn = DateTime.Parse("2026-09-15"), Category = "Фантастика", Photo = "v04_card2.png" },
        new() { Title = "Краткая история времени", Author = "С. Хокинг", Year = 1988, Pages = 232, IsAvailable = true, ArrivedOn = DateTime.Parse("2026-10-01"), Category = "Нон-фикшн", Photo = "v04_card3.png" },
        new() { Title = "Война и мир", Author = "Л. Толстой", Year = 1869, Pages = 1300, IsAvailable = true, ArrivedOn = DateTime.Parse("2026-08-20"), Category = "Классика", Photo = "v04_card1.png" },
        new() { Title = "1984", Author = "Дж. Оруэлл", Year = 1949, Pages = 320, IsAvailable = false, ArrivedOn = DateTime.Parse("2026-09-10"), Category = "Классика", Photo = "v04_card2.png" },
        new() { Title = "Тимур и его команда", Author = "А. Гайдар", Year = 1940, Pages = 128, IsAvailable = true, ArrivedOn = DateTime.Parse("2026-07-12"), Category = "Детям", Photo = "v04_card3.png" },
        new() { Title = "Волшебник Земноморья", Author = "У. Ле Гуин", Year = 1968, Pages = 256, IsAvailable = true, ArrivedOn = DateTime.Parse("2026-10-05"), Category = "Фантастика", Photo = "v04_card1.png" },
        new() { Title = "Пикник на обочине", Author = "А. и Б. Стругацкие", Year = 1972, Pages = 224, IsAvailable = false, ArrivedOn = DateTime.Parse("2026-09-28"), Category = "Фантастика", Photo = "v04_card2.png" },
        new() { Title = "Sapiens", Author = "Ю. Харари", Year = 2011, Pages = 512, IsAvailable = true, ArrivedOn = DateTime.Parse("2026-10-12"), Category = "Нон-фикшн", Photo = "v04_card3.png" },
        new() { Title = "Денискины рассказы", Author = "В. Драгунский", Year = 1959, Pages = 192, IsAvailable = true, ArrivedOn = DateTime.Parse("2026-06-30"), Category = "Детям", Photo = "v04_card1.png" },
        new() { Title = "Евгений Онегин", Author = "А. Пушкин", Year = 1833, Pages = 288, IsAvailable = true, ArrivedOn = DateTime.Parse("2026-08-01"), Category = "Классика", Photo = "v04_card2.png" },
        new() { Title = "Мозг и тело", Author = "Д. Сапольски", Year = 2017, Pages = 768, IsAvailable = false, ArrivedOn = DateTime.Parse("2026-10-18"), Category = "Нон-фикшн", Photo = "v04_card3.png" },
    };
}
