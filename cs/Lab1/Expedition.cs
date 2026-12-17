using System.Globalization;

enum Terrain { Лес = 1, Горы, Побережье }

sealed class Expedition(int id, string name, Terrain terrain, DateTime date, decimal distance, string[] equipment)
{
    public int Id { get; } = id;
    public string Name { get; } = name;
    public Terrain Terrain { get; } = terrain;
    public DateTime Date { get; } = date;
    public decimal Distance { get; set; } = distance;
    public string[] Equipment { get; } = equipment;
    public Expedition? Parent { get; private set; }
    private readonly List<Expedition> children = [];
    public IReadOnlyList<Expedition> Children => children;

    public void AddChild(Expedition child)
    {
        if (child.Parent is not null)
            throw new InvalidOperationException("У маршрута уже есть родитель.");

        for (Expedition? ancestor = this; ancestor is not null; ancestor = ancestor.Parent)
            if (ReferenceEquals(ancestor, child))
                throw new InvalidOperationException("Иерархия маршрутов не может содержать цикл.");

        children.Add(child);
        child.Parent = this;
    }

    public override string ToString() =>
        $"#{Id:D3} {Name}, {Terrain}, {Date:dd.MM.yyyy}, {Distance:F1} км, " +
        $"снаряжение: [{string.Join(", ", Equipment)}], родитель: {Parent?.Id.ToString() ?? "—"}, " +
        $"дочерние: [{string.Join(", ", Children.Select(item => item.Id))}]";

    public static Expedition Read(int id)
    {
        var name = Prompt("Название маршрута", value => value.Length > 0);
        var terrain = Prompt("Местность (1 — лес, 2 — горы, 3 — побережье)",
            value => int.TryParse(value, out var number) && Enum.IsDefined((Terrain)number));
        var date = Prompt("Дата (дд.мм.гггг)",
            value => DateTime.TryParseExact(value, "dd.MM.yyyy", CultureInfo.InvariantCulture,
                DateTimeStyles.None, out _));
        var distance = Prompt("Расстояние в км (положительное число)", value =>
            decimal.TryParse(value.Replace(',', '.'), NumberStyles.AllowDecimalPoint,
                CultureInfo.InvariantCulture, out var number) && number > 0 && number <= 10000);
        var equipment = Prompt("Снаряжение через запятую (можно оставить пустым)", _ => true);
        return new Expedition(id, name, (Terrain)int.Parse(terrain),
            DateTime.ParseExact(date, "dd.MM.yyyy", CultureInfo.InvariantCulture),
            decimal.Parse(distance.Replace(',', '.'), CultureInfo.InvariantCulture),
            equipment.Split(',', StringSplitOptions.RemoveEmptyEntries | StringSplitOptions.TrimEntries));
    }

    public static IEnumerable<Expedition> Generate(Random random)
    {
        string[] names = ["Северный маршрут", "Тропа у озера", "Старый перевал", "Тропа к маяку"];
        string[] gear = ["карта", "фонарь", "компас", "аптечка"];
        for (int id = 1; ; id++)
        {
            yield return new Expedition(id, names[random.Next(names.Length)], (Terrain)random.Next(1, 4),
                new DateTime(2026, 1, 1).AddDays(random.Next(365)), random.Next(30, 300) / 10m,
                [gear[random.Next(2)], gear[random.Next(2, 4)]]);
        }
    }

    public static string Prompt(string message, Func<string, bool> isValid)
    {
        while (true)
        {
            Console.Write($"{message}: ");
            string value = (Console.ReadLine() ?? throw new EndOfStreamException()).Trim();
            if (isValid(value))
                return value;
            Console.WriteLine("Некорректный ввод. Повторите.");
        }
    }
}
