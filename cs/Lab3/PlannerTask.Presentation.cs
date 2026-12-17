abstract partial class PlannerTask
{
    public partial string CardTitle => $"{Title} [{FormatPriority()}]";
    private partial string FormatPriority() => $"приоритет {Priority}";
}

static class PlannerTaskExtensions
{
    public static string ShortLabel(this PlannerTask task) => $"#{task.Id} {task.Title}";

    extension(PlannerTask task)
    {
        public bool IsHighPriority => task.Priority >= 4;
    }
}
