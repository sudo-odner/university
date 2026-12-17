readonly struct Minutes
{
    private readonly int value;

    private Minutes(int value)
    {
        ArgumentOutOfRangeException.ThrowIfNegative(value);
        this.value = value;
    }

    public static Minutes operator +(Minutes left, Minutes right) => new(checked(left.value + right.value));
    public static bool operator >(Minutes left, Minutes right) => left.value > right.value;
    public static bool operator <(Minutes left, Minutes right) => left.value < right.value;
    public static implicit operator int(Minutes minutes) => minutes.value;
    public static explicit operator Minutes(int value) => new(value);
    public override string ToString() => $"{value} мин";
}

sealed class Category(string code, string name) : IEquatable<Category>
{
    public string Code { get; } = code;
    public string Name { get; } = name;

    public bool Equals(Category? other) => other is not null && StringComparer.Ordinal.Equals(Code, other.Code);
    public override bool Equals(object? obj) => Equals(obj as Category);
    public override int GetHashCode() => StringComparer.Ordinal.GetHashCode(Code);
    public static bool operator ==(Category? left, Category? right) =>
        ReferenceEquals(left, right) || (left?.Equals(right) ?? false);
    public static bool operator !=(Category? left, Category? right) => !(left == right);
}

sealed record PlanFilter(int MinimumPriority, bool IncludeDone);
