static class LanguageExamples
{
    public static void Properties(OneTimeTask item)
    {
        Console.WriteLine("\n1. Свойства. Начальный приоритет 4, устанавливаем 5 и затем 0.");
        item.Priority = 5;
        Expect<ArgumentOutOfRangeException>(() => item.Priority = 0);
        var explicitField = new PriorityWithBackingField { Priority = 5 };
        Expect<ArgumentOutOfRangeException>(() => explicitField.Priority = 0);
        // Ожидается: 5 в обоих случаях, значение 0 отклонено.
        Console.WriteLine($"Приоритет сохранился: {item.Priority}; явное поле: {explicitField.Priority}");
        // var missing = new OneTimeTask(500) { Estimate = (Minutes)10 }; // CS9035: не задан Title.
        // item.Title = "Новое имя"; // CS8852: init доступен при инициализации.
    }

    public static void Inheritance(Catalog<PlannerTask> catalog)
    {
        Console.WriteLine("\n2. Полиморфизм. Четыре задачи с разной периодичностью.");
        foreach (PlannerTask item in catalog)
        {
            Console.WriteLine($"{item}: план на неделю {item.WeeklyEstimate()}");
            if (item is WeeklyTask weekly)
                Console.WriteLine($"  Число повторений: {weekly.Repetitions}");
        }

        var derived = new DerivedLabel();
        BaseLabel asBase = derived;
        // Ожидаются две разные строки для new; override выше выбирается по типу объекта.
        Console.WriteLine($"Скрытие new: {asBase.Label()} / {derived.Label()}");
    }

    public static void Interfaces(OneTimeTask one, WeeklyTask weekly)
    {
        Console.WriteLine("\n3. Интерфейсы. Описываем разовую и еженедельную задачи, завершаем разовую.");
        PrintDescription(one);
        PrintDescription(weekly);
        IDescribable described = one;
        Console.WriteLine(described.DescribeForConsole());
        ICompletable action = one;
        action.MarkDone();
        // Ожидается: готово; повторное завершение отклонено.
        Console.WriteLine($"Статус после явной реализации: {one.Status}");
        Expect<InvalidOperationException>(action.MarkDone);
    }

    public static void Indexers(Catalog<PlannerTask> catalog, OneTimeTask one)
    {
        Console.WriteLine("\n4. Каталог. Позиция 0, ID 12 и 999, позиция 99 и повторный ID.");
        // Ожидаются ID 11 и 12, затем null и два обработанных исключения.
        Console.WriteLine($"Позиция 0: {catalog[0].Id}, идентификатор 12: {catalog[new TaskId(12)]?.Id}");
        Console.WriteLine($"По ID 999: {catalog[new TaskId(999)]?.Title ?? "отсутствует"}");
        Expect<ArgumentOutOfRangeException>(() => _ = catalog[99]);
        Expect<ArgumentException>(() => catalog.Add(one));
        // var invalid = new Catalog<string>(); // string не наследует PlannerTask.
    }

    public static void Variance(WeeklyTask weekly)
    {
        Console.WriteLine("\n5. Вариантность. Источник WeeklyTask и обработчик PlannerTask.");
        ISource<WeeklyTask> weeklySource = new WeeklySource(weekly);
        ISource<PlannerTask> plannerSource = weeklySource;
        IHandler<PlannerTask> plannerHandler = new PlannerTaskHandler();
        IHandler<WeeklyTask> weeklyHandler = plannerHandler;
        // Оба обработчика выводят задачу #12.
        plannerHandler.Handle(plannerSource.Get());
        weeklyHandler.Handle(weeklySource.Get());
    }

    public static void Equality()
    {
        Console.WriteLine("\n6. Равенство. Две категории home с разными названиями и одна work.");
        var first = new Category("home", "Дом");
        var equal = new Category("home", "Домашнее");
        var other = new Category("work", "Работа");
        Category? missing = null;
        // Ожидается: Equals, ==, !=, сравнение с null, совпадение хешей — True; в множестве 2.
        Console.WriteLine($"Equals: {first.Equals(equal)}, ==: {first == equal}, !=: {first != other}, " +
            $"null: {missing == null && first != missing}, хеши равны: {first.GetHashCode() == equal.GetHashCode()}, " +
            $"HashSet.Count: {new HashSet<Category> { first, equal, other }.Count}");
    }

    public static void Operators()
    {
        Console.WriteLine("\n7. Операторы. 20 и 30 минут, преобразование −1 и переполнение.");
        Minutes first = (Minutes)20, second = (Minutes)30;
        Minutes total = first + second;
        int raw = total;
        // Ожидается: 50, 20/30, True/True; отрицательное значение и переполнение отклонены.
        Console.WriteLine($"Сумма в int: {raw}, операнды: {first} и {second}, сравнения: {first < second}/{second > first}");
        Expect<ArgumentOutOfRangeException>(() => _ = (Minutes)(-1));
        Expect<OverflowException>(() => _ = (Minutes)int.MaxValue + (Minutes)1);
    }

    public static void ExtensionsAndPartial(OneTimeTask item)
    {
        Console.WriteLine("\n8. Расширения и partial. Задача #11 после увеличения приоритета до 5.");
        // Ожидаются подпись #11, True и заголовок с приоритетом 5.
        Console.WriteLine($"Расширения: {item.ShortLabel()}, высокий приоритет: {item.IsHighPriority}");
        Console.WriteLine($"Составной класс: {item.CardTitle}");
    }

    public static void RecordsAndSummary(Catalog<PlannerTask> catalog)
    {
        Console.WriteLine("\n9. Record и сводка. Порог фильтра 3, в копии 4, четыре задачи.");
        var filter = new PlanFilter(3, false);
        var copy = filter with { MinimumPriority = 4 };
        // Ожидаются равенство True, пороги 3 и 4 и четыре строки сводки.
        Console.WriteLine($"Равенство по данным: {filter == new PlanFilter(3, false)}, исходный порог: {filter.MinimumPriority}, новый: {copy.MinimumPriority}");
        var summary = catalog.Select(item => new { item.Title, item.Status, WeeklyMinutes = (int)item.WeeklyEstimate() });
        foreach (var row in summary)
            Console.WriteLine($"{row.Title} — {row.Status} — {row.WeeklyMinutes} мин/нед.");
    }

    private static void PrintDescription(IDescribable item) => Console.WriteLine(item.Describe());

    private static void Expect<T>(Action action) where T : Exception
    {
        try
        {
            action();
            Console.WriteLine($"Ожидалось исключение {typeof(T).Name}.");
        }
        catch (T error)
        {
            Console.WriteLine($"Отклонено ({typeof(T).Name}): {error.Message}");
        }
    }

    private class BaseLabel
    {
        public string Label() => "базовая метка";
    }

    private sealed class DerivedLabel : BaseLabel
    {
        public new string Label() => "производная метка";
    }

    private sealed class PriorityWithBackingField
    {
        private int priority = 3;

        public int Priority
        {
            get => priority;
            set
            {
                if (value is < 1 or > 5)
                    throw new ArgumentOutOfRangeException(nameof(value));
                priority = value;
            }
        }
    }
}
