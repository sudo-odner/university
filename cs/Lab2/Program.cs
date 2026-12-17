using System.Collections.Concurrent;
using System.Runtime.CompilerServices;

(string Title, Func<Task> Run)[] exercises =
[
    ("Два независимых потока", Threads),
    ("Получение данных и вычисление результата", SourcesAsync),
    ("Ошибки и отмена группы операций", ErrorsAsync),
    ("Доступ к ограниченному ресурсу", AccountAsync),
    ("Очередь работы и общая статистика", QueueAsync),
    ("Независимые вычисления через Parallel", ParallelSums),
    ("Данные по мере поступления", StreamAsync),
    ("Готовый результат и внешний сигнал", ValueTasksAsync),
    ("Контекст продолжения", ContextAsync)
];

if (args.Length > 0)
{
    if (args.Length != 1 || !int.TryParse(args[0], out int number) || number < 1 || number > exercises.Length)
    {
        Console.Error.WriteLine("Укажите номер задания от 1 до 9 или запустите без аргументов.");
        return 1;
    }

    await RunExercise(number);
}
else
{
    for (int number = 1; number <= exercises.Length; number++)
        await RunExercise(number);
}
return 0;

async Task RunExercise(int number)
{
    var exercise = exercises[number - 1];
    Console.WriteLine($"\n{number}. {exercise.Title} (вариант 1)");
    await exercise.Run();
}

static Task Threads()
{
    int[] numbers = Enumerable.Range(1, 100).ToArray();
    long sum = 0, squares = 0;

    var first = new Thread(() =>
    {
        Console.WriteLine("Сумма: начало");
        Thread.Sleep(100);
        foreach (long number in numbers)
            sum += number;
        Console.WriteLine("Сумма: конец");
    });
    var second = new Thread(() =>
    {
        Console.WriteLine("Квадраты: начало");
        Thread.Sleep(100);
        foreach (long number in numbers)
            squares += number * number;
        Console.WriteLine("Квадраты: конец");
    });

    first.Start();
    second.Start();
    first.Join();
    second.Join();
    Console.WriteLine($"Сумма: {sum}, сумма квадратов: {squares}");
    return Task.CompletedTask;
}

static async Task SourcesAsync()
{
    static async Task<int[]> ReadAsync(int delay, int[] data)
    {
        await Task.Delay(delay);
        return data;
    }

    Task<int[]>[] sources = [ReadAsync(300, [1, 2]), ReadAsync(100, [3, 4]), ReadAsync(200, [5, 6])];
    Task<int[]> first = await Task.WhenAny(sources);
    Console.WriteLine($"Первый набор: {string.Join(", ", await first)}");
    int[][] all = await Task.WhenAll(sources);
    long sum = await Task.Run(() => all.SelectMany(part => part).Sum(number => (long)number * number));
    Console.WriteLine($"WhenAll → Task.Run: {sum}");

    var asTheyFinish = new List<int>();
    var pending = new List<Task<int[]>> { ReadAsync(300, [1, 2]), ReadAsync(100, [3, 4]), ReadAsync(200, [5, 6]) };
    while (pending.Count > 0)
    {
        Task<int[]> completed = await Task.WhenAny(pending);
        pending.Remove(completed);
        asTheyFinish.AddRange(await completed);
    }
    long second = await Task.Run(() => asTheyFinish.Sum(number => (long)number * number));
    Console.WriteLine($"Повторный WhenAny → Task.Run: {second}");
}

static async Task ErrorsAsync()
{
    static async Task<int> ParseAsync(string value, CancellationToken token)
    {
        await Task.Delay(100, token);
        return int.Parse(value);
    }

    foreach (string mode in new[] { "Без отмены", "Cancel до запуска", "CancelAfter(50)" })
    {
        using var cancellation = new CancellationTokenSource();
        if (mode == "Cancel до запуска")
            cancellation.Cancel();

        Console.WriteLine(mode);
        Task<int>[] tasks = [ParseAsync("12", cancellation.Token), ParseAsync("abc", cancellation.Token),
            ParseAsync("30", cancellation.Token)];
        Task<int[]> group = Task.WhenAll(tasks);
        if (mode == "CancelAfter(50)")
            cancellation.CancelAfter(50);

        try
        {
            await group;
        }
        catch (FormatException error)
        {
            Console.WriteLine($"Перехвачено: {error.GetType().Name}");
        }
        catch (OperationCanceledException)
        {
            Console.WriteLine("Группа отменена.");
        }

        for (int index = 0; index < tasks.Length; index++)
        {
            Task<int> task = tasks[index];
            Console.WriteLine($"Задача {index + 1}: {task.Status}");
            if (task.IsCompletedSuccessfully)
                Console.WriteLine($"  Результат: {await task}");
        }

        if (group.Exception is { } errors)
            foreach (var error in errors.InnerExceptions)
                Console.WriteLine($"  Ошибка группы: {error.GetType().Name}: {error.Message}");
    }
}

static async Task AccountAsync()
{
    decimal balance = 500m;
    var gate = new object();
    Task<bool>[] withdrawals = Enumerable.Range(1, 8).Select(id => Task.Run(() =>
    {
        bool accepted;
        lock (gate)
        {
            accepted = balance >= 80m;
            if (accepted)
                balance -= 80m;
        }
        Console.WriteLine($"Операция {id}: {(accepted ? "списано" : "отказ")}");
        return accepted;
    })).ToArray();

    bool[] results = await Task.WhenAll(withdrawals);
    Console.WriteLine($"Успешно: {results.Count(value => value)}, отказов: {results.Count(value => !value)}, баланс: {balance}");
}

static async Task QueueAsync()
{
    var queue = new ConcurrentQueue<int>(Enumerable.Range(1, 100));
    var statistics = new ConcurrentDictionary<string, int>(StringComparer.Ordinal);
    int processed = 0;
    Task[] workers = Enumerable.Range(1, 3).Select(_ => Task.Run(() =>
    {
        while (queue.TryDequeue(out int number))
        {
            string category = number % 2 == 0 ? "чётные" : "нечётные";
            statistics.AddOrUpdate(category, 1, (_, count) => count + 1);
            Interlocked.Increment(ref processed);
        }
    })).ToArray();

    await Task.WhenAll(workers);
    Console.WriteLine($"Обработано: {processed}");
    foreach (var (category, count) in statistics.OrderBy(pair => pair.Key, StringComparer.Ordinal))
        Console.WriteLine($"{category}: {count}");
}

static Task ParallelSums()
{
    long[] sequential = new long[100];
    long[] parallel = new long[100];
    for (int index = 0; index < sequential.Length; index++)
        sequential[index] = (index + 1L) * (index + 1L);
    Parallel.For(0, parallel.Length, index => parallel[index] = (index + 1L) * (index + 1L));

    long total = 0;
    Parallel.ForEach(parallel, number => Interlocked.Add(ref total, number));
    Console.WriteLine($"Массивы совпадают: {sequential.SequenceEqual(parallel)}, сумма: {total}");
    return Task.CompletedTask;
}

static async IAsyncEnumerable<int> ReadStreamAsync([EnumeratorCancellation] CancellationToken token = default)
{
    for (int number = 1; number <= 5; number++)
    {
        await Task.Delay(100, token);
        yield return number;
    }
}

static async Task StreamAsync()
{
    foreach (string mode in new[] { "Полный проход", "break после 3", "CancelAfter(250)" })
    {
        using var cancellation = new CancellationTokenSource();
        Console.WriteLine(mode);
        if (mode == "CancelAfter(250)")
            cancellation.CancelAfter(250);
        int sum = 0;
        try
        {
            await foreach (int number in ReadStreamAsync().WithCancellation(cancellation.Token))
            {
                sum += number;
                Console.WriteLine($"Получено {number}, текущая сумма: {sum}");
                if (mode == "break после 3" && number == 3)
                    break;
            }
        }
        catch (OperationCanceledException)
        {
            Console.WriteLine("Поток данных отменён.");
        }
        Console.WriteLine($"Итог: {sum}");
    }
}

static ValueTask<int> GetValueAsync(bool cached) =>
    cached ? ValueTask.FromResult(42) : new ValueTask<int>(ComputeAsync());

static async Task<int> ComputeAsync()
{
    await Task.Delay(100);
    return 84;
}

static ValueTask FinishAsync() => ValueTask.CompletedTask;

static async Task ValueTasksAsync()
{
    Console.WriteLine($"Готовый ValueTask: {await GetValueAsync(true)}");
    Console.WriteLine($"Отложенный ValueTask: {await GetValueAsync(false)}");
    await FinishAsync();
    Console.WriteLine("ValueTask без результата завершён.");

    var source = new TaskCompletionSource<int>(TaskCreationOptions.RunContinuationsAsynchronously);
    var worker = new Thread(() =>
    {
        Thread.Sleep(100);
        source.TrySetResult(123);
    });
    worker.Start();
    Console.WriteLine($"Внешний сигнал: {await source.Task}");
    worker.Join();
}

static async Task ContextAsync()
{
    static void Log(string stage) =>
        Console.WriteLine($"{stage}: поток {Environment.CurrentManagedThreadId}, " +
            $"контекст {SynchronizationContext.Current?.GetType().Name ?? "null"}");

    static async Task<int> InspectAsync(bool capture)
    {
        Log($"ConfigureAwait({capture}) до await");
        await Task.Delay(100).ConfigureAwait(capture);
        Log($"ConfigureAwait({capture}) после await");
        return 42;
    }

    Console.WriteLine($"Результат true: {await InspectAsync(true)}");
    Console.WriteLine($"Результат false: {await InspectAsync(false).ConfigureAwait(false)}");
    Console.WriteLine("Настройка действует на конкретное ожидание, номера потоков могут совпадать.");
}
