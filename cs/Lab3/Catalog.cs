using System.Collections;

sealed class Catalog<T> : IEnumerable<T> where T : PlannerTask
{
    private readonly List<T> items = [];
    private readonly Dictionary<int, T> byId = [];

    public T this[int index] => items[index];
    public T? this[TaskId id] => byId.GetValueOrDefault(id.Value);

    public void Add(T item)
    {
        if (!byId.TryAdd(item.Id, item))
            throw new ArgumentException($"Идентификатор {item.Id} уже существует.", nameof(item));
        items.Add(item);
    }

    public IEnumerator<T> GetEnumerator() => items.GetEnumerator();
    IEnumerator IEnumerable.GetEnumerator() => GetEnumerator();
}

readonly record struct TaskId(int Value);
