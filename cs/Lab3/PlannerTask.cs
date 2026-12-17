abstract partial class PlannerTask(int id)
{
    public int Id { get; } = id;
    public required string Title
    {
        get => field;
        init
        {
            ArgumentException.ThrowIfNullOrWhiteSpace(value);
            field = value.Trim();
        }
    }

    public int Priority
    {
        get => field;
        set
        {
            if (value is < 1 or > 5)
                throw new ArgumentOutOfRangeException(nameof(value), "Приоритет должен быть от 1 до 5.");
            field = value;
        }
    } = 3;

    public bool IsDone { get; private set; }
    public string Status => IsDone ? "готово" : "открыто";
    public required Minutes Estimate { get; init; }
    public partial string CardTitle { get; }

    public abstract Minutes WeeklyEstimate();
    public virtual string Schedule() => "один раз";

    public void Complete()
    {
        if (IsDone)
            throw new InvalidOperationException("Задача уже завершена.");
        IsDone = true;
    }

    public override string ToString() => $"#{Id} {CardTitle} — {Status}, {Schedule()}";
    private partial string FormatPriority();
}

sealed class OneTimeTask(int id) : PlannerTask(id), IDescribable, ICompletable
{
    public override Minutes WeeklyEstimate() => Estimate;
    public string Describe() => $"Разовая задача: {Title}";
    void ICompletable.MarkDone() => Complete();
}

sealed class WeeklyTask(int id, int repetitions) : PlannerTask(id), IDescribable
{
    public int Repetitions { get; } = repetitions is >= 1 and <= 7
        ? repetitions : throw new ArgumentOutOfRangeException(nameof(repetitions));
    public override Minutes WeeklyEstimate() => (Minutes)checked((int)Estimate * Repetitions);
    public override string Schedule() => $"{Repetitions} раза в неделю";
    public string Describe() => $"Повторяющаяся задача: {Title}";
}
