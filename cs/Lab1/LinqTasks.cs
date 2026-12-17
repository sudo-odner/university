using System.Globalization;
using System.Text;

static class LinqTasks
{
    private static readonly StringComparer Alphabet =
        StringComparer.Create(CultureInfo.GetCultureInfo("ru-RU"), false);

    private sealed record Grade(int Score, int Class, string Surname, string Initials, string Subject);
    private sealed record Consumer(int Year, int Code, string Street);
    private sealed record Discount(int Code, string Store, decimal Percent);
    private sealed record Product(string Sku, decimal Price, string Store);
    private sealed record Purchase(string Sku, int Code, string Store);

    public static async Task RunAsync(bool empty)
    {
        Grade[] grades = empty ? [] :
        [
            new(5, 9, "Сидоров", "В.А.", "Алгебра"),
            new(5, 9, "Сидоров", "В.А.", "Геометрия"),
            new(5, 9, "Иванова", "А.Б.", "Информатика"),
            new(5, 9, "Иванова", "А.Б.", "Алгебра"),
            new(5, 9, "Петров", "А.А.", "Алгебра"),
            new(5, 9, "Петров", "А.А.", "Информатика"),
            new(5, 9, "Петров", "А.А.", "Геометрия"),
            new(3, 9, "Петров", "А.А.", "Геометрия"),
            new(4, 10, "Орлов", "Б.И.", "Алгебра"),
            new(5, 8, "Яковлева", "Е.В.", "Геометрия")
        ];
        Consumer[] consumers = [new(2000, 10, "Лесная"), new(2000, 20, "Лесная"), new(1998, 30, "Садовая")];
        Discount[] discounts = empty ? [] :
            [new(10, "Альфа", 15), new(20, "Альфа", 5), new(30, "Бета", 10)];
        Product[] products = [new("A1", 19.99m, "Альфа"), new("A1", 30.99m, "Бета"), new("B2", 8.50m, "Бета")];
        Purchase[] purchases =
            [new("A1", 10, "Альфа"), new("A1", 10, "Альфа"), new("A1", 20, "Бета"), new("B2", 30, "Бета")];

        var best = grades.GroupBy(item => new { item.Class, item.Surname, item.Initials })
            .Where(student => student.All(grade => grade.Score >= 4))
            .Select(student => new { Student = student.Key, Fives = student.Count(grade => grade.Score == 5) })
            .Where(student => student.Fives > 0)
            .GroupBy(student => student.Student.Class)
            .SelectMany(group =>
            {
                int max = group.Max(student => student.Fives);
                return group.Where(student => student.Fives == max);
            })
            .OrderBy(item => item.Student.Class)
            .ThenBy(item => item.Student.Surname, Alphabet)
            .ThenBy(item => item.Student.Initials, Alphabet)
            .Select(item => $"{item.Student.Class} {item.Student.Surname} {item.Student.Initials} {item.Fives}");
        await WriteResultAsync("17. Лучшие ученики", "task17.txt", best, "Требуемые учащиеся не найдены");

        var streets = consumers.Join(discounts.Where(item => item.Percent > 0), item => item.Code, item => item.Code,
                (consumer, discount) => new { discount.Store, consumer.Street, consumer.Code })
            .GroupBy(item => new { item.Store, item.Street })
            .OrderBy(group => group.Key.Store, Alphabet)
            .ThenBy(group => group.Key.Street, Alphabet)
            .Select(group => $"{group.Key.Store} | {group.Key.Street} | {group.Select(item => item.Code).Distinct().Count()}");
        Console.WriteLine("18. Потребители со скидкой по улицам");
        foreach (var street in streets)
            Console.WriteLine(street);

        var pricedPurchases = purchases.Join(products,
                purchase => (purchase.Sku, purchase.Store), product => (product.Sku, product.Store),
                (purchase, product) => new { purchase.Code, purchase.Store, product.Price })
            .GroupJoin(discounts.Where(item => item.Percent > 0),
                purchase => (purchase.Code, purchase.Store), discount => (discount.Code, discount.Store),
                (purchase, matchingDiscounts) => new { Purchase = purchase, Discount = matchingDiscounts.SingleOrDefault() })
            .Select(item => new
            {
                item.Purchase.Code, item.Purchase.Store, item.Purchase.Price,
                HasDiscount = item.Discount is not null,
                Saved = decimal.Truncate(item.Purchase.Price * (item.Discount?.Percent ?? 0) / 100)
            }).ToArray();

        var savings = pricedPurchases.Where(item => item.HasDiscount)
            .GroupBy(item => new { item.Code, item.Store })
            .OrderBy(group => group.Key.Code)
            .ThenBy(group => group.Key.Store, Alphabet)
            .Select(group => $"{group.Key.Code} | {group.Key.Store} | {group.Sum(item => item.Saved)}");
        await WriteResultAsync("19. Суммарные скидки", "task19.txt", savings, "Требуемые данные не найдены");

        var spent = pricedPurchases.Join(consumers, item => item.Code, item => item.Code,
                (purchase, consumer) => new { consumer.Year, purchase.Store, Paid = purchase.Price - purchase.Saved })
            .GroupBy(item => new { item.Year, item.Store })
            .OrderBy(group => group.Key.Year)
            .ThenBy(group => group.Key.Store, Alphabet)
            .Select(group => FormattableString.Invariant($"{group.Key.Year} | {group.Key.Store} | {group.Sum(item => item.Paid):F2}"));
        Console.WriteLine("20. Стоимость покупок по году рождения");
        foreach (var line in spent)
            Console.WriteLine(line);
    }

    private static async Task WriteResultAsync(string title, string path, IEnumerable<string> rows, string emptyMessage)
    {
        Console.WriteLine(title);
        string[] lines = rows.DefaultIfEmpty(emptyMessage).ToArray();
        await File.WriteAllLinesAsync(path, lines, Encoding.UTF8);
        foreach (var line in lines)
            Console.WriteLine(line);
    }
}
