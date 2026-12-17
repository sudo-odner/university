try
{
    bool demo = args.Contains("--demo");
    Console.WriteLine("Лабораторная 1. Объекты, коллекции и LINQ");
    Expedition root = demo
        ? new Expedition(0, "К озеру", Terrain.Лес, new DateTime(2026, 8, 15), 10m, ["карта"])
        : Expedition.Read(0);
    Console.WriteLine(root);

    int count = demo ? 6 : int.Parse(Expedition.Prompt("N (от 3 до 100)",
        value => int.TryParse(value, out int number) && number is >= 3 and <= 100));
    var generator = Expedition.Generate(demo ? new Random(10) : Random.Shared);
    using var enumerator = generator.GetEnumerator();
    var routes = new List<Expedition>();
    for (int index = 0; index < count; index++)
    {
        enumerator.MoveNext();
        routes.Add(enumerator.Current);
    }

    routes.Add(root);
    Console.WriteLine($"Add: #{root.Id:D3}");
    int removed = demo ? 1 : int.Parse(Expedition.Prompt($"Индекс удаления (0–{routes.Count - 1})",
        value => int.TryParse(value, out int index) && index >= 0 && index < routes.Count));
    bool removesRoot = routes[removed] == root;
    Console.WriteLine($"RemoveAt({removed}): #{routes[removed].Id:D3}");
    routes.RemoveAt(removed);
    if (removesRoot)
        root = routes[0];
    int insertion = demo ? 1 : int.Parse(Expedition.Prompt($"Индекс вставки (0–{routes.Count})",
        value => int.TryParse(value, out int index) && index >= 0 && index <= routes.Count));
    enumerator.MoveNext();
    routes.Insert(insertion, enumerator.Current);
    Print($"Insert({insertion}), текущий список", routes);

    var shortRoutes = routes.Where(item => item.Distance <= 15).ToHashSet();
    var longRoutes = routes.Where(item => item.Distance >= 10).ToHashSet();
    Print("A: до 15 км включительно", shortRoutes);
    Print("B: от 10 км включительно", longRoutes);
    Print("Объединение", shortRoutes.Union(longRoutes));
    Print("Пересечение", shortRoutes.Intersect(longRoutes));
    Print("Разность A − B", shortRoutes.Except(longRoutes));

    var history = routes.ToDictionary(item => item, item => new Stack<decimal>([item.Distance]));
    decimal original = root.Distance;
    ChangeDistance(root, original + 1, history);
    ChangeDistance(root, original + 3, history);
    Console.WriteLine($"История (новые первыми): {string.Join(" → ", history[root])}");
    Console.WriteLine($"Отмена: {UndoDistance(root, history)}, расстояние {root.Distance:F1} км");
    Console.WriteLine($"Отмена: {UndoDistance(root, history)}, расстояние {root.Distance:F1} км");
    Console.WriteLine($"Отмена при единственном значении: {UndoDistance(root, history)}");

    var others = routes.Where(item => item != root).ToArray();
    for (int index = 0; index < others.Length; index++)
        (index < 2 ? root : others[(index - 2) / 2]).AddChild(others[index]);

    Print("Обход в ширину", BreadthFirst(root));
    var depth = DepthFirst(root).ToArray();
    Print("Обход в глубину", depth);
    Console.WriteLine($"Иерархия: {depth.Length} объектов, поздний #{depth.MaxBy(item => item.Date)!.Id:D3}, " +
        $"ранний #{depth.MinBy(item => item.Date)!.Id:D3}, всего {depth.Sum(item => item.Distance):F1} км");

    Print("Where (до 15 км)", routes.Where(item => item.Distance <= 15));
    Print("OrderBy (дата)", routes.OrderBy(item => item.Date));
    Print("OrderBy + ThenBy (местность, расстояние)", routes.OrderBy(item => item.Terrain).ThenBy(item => item.Distance));
    Console.WriteLine($"Select (названия): {string.Join(", ", routes.Select(item => item.Name))}");
    Console.WriteLine($"First: #{routes.First(item => item.Parent is not null).Id:D3}, Single: #{routes.Single(item => item.Id == root.Id).Id:D3}");
    Console.WriteLine($"Count: {routes.Count()}, Min: {routes.Min(item => item.Distance):F1}, " +
        $"Max: {routes.Max(item => item.Distance):F1}, Average: {routes.Average(item => item.Distance):F1}, " +
        $"Sum: {routes.Sum(item => item.Distance):F1}");
    Console.WriteLine($"Distinct (местность): {string.Join(", ", routes.Select(item => item.Terrain).Distinct())}");
    foreach (var group in routes.GroupBy(item => item.Terrain))
    {
        Print($"Группа {group.Key}, count {group.Count()}, min {group.Min(item => item.Distance):F1}, " +
            $"max {group.Max(item => item.Distance):F1}, avg {group.Average(item => item.Distance):F1}", group);
    }

    await LinqTasks.RunAsync(args.Contains("--empty"));
}
catch (EndOfStreamException)
{
    Console.WriteLine("\nВвод завершён.");
}

static void ChangeDistance(Expedition route, decimal distance, Dictionary<Expedition, Stack<decimal>> history)
{
    route.Distance = distance;
    history[route].Push(distance);
}

static bool UndoDistance(Expedition route, Dictionary<Expedition, Stack<decimal>> history)
{
    Stack<decimal> values = history[route];
    if (values.Count <= 1)
        return false;
    values.Pop();
    route.Distance = values.Peek();
    return true;
}

static IEnumerable<Expedition> BreadthFirst(Expedition root)
{
    var pending = new Queue<Expedition>();
    pending.Enqueue(root);
    while (pending.TryDequeue(out var current))
    {
        yield return current;
        foreach (var child in current.Children)
            pending.Enqueue(child);
    }
}

static IEnumerable<Expedition> DepthFirst(Expedition root)
{
    yield return root;
    foreach (var child in root.Children)
        foreach (var descendant in DepthFirst(child))
            yield return descendant;
}

static void Print(string title, IEnumerable<Expedition> items)
{
    Console.WriteLine(title);
    foreach (var item in items)
        Console.WriteLine($"  {item}");
}
