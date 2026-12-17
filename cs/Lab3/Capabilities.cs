interface IDescribable
{
    string Describe();
    string DescribeForConsole() => $"Планировщик → {Describe()}";
}

interface ICompletable
{
    void MarkDone();
}

interface ISource<out T>
{
    T Get();
}

interface IHandler<in T>
{
    void Handle(T item);
}

sealed class WeeklySource(WeeklyTask item) : ISource<WeeklyTask>
{
    public WeeklyTask Get() => item;
}

sealed class PlannerTaskHandler : IHandler<PlannerTask>
{
    public void Handle(PlannerTask item) => Console.WriteLine($"Обработано: {item.ShortLabel()}");
}
