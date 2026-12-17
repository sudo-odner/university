Console.WriteLine("Лабораторная 3. Планировщик недели");

var first = new OneTimeTask(11) { Title = "Сдать отчёт", Priority = 4, Estimate = (Minutes)30 };
var weekly = new WeeklyTask(12, 3) { Title = "Изучать C#", Estimate = (Minutes)20 };
var catalog = new Catalog<PlannerTask>();
catalog.Add(first);
catalog.Add(weekly);
catalog.Add(new OneTimeTask(13) { Title = "Записаться к врачу", Estimate = (Minutes)10 });
catalog.Add(new WeeklyTask(14, 2) { Title = "Тренировка", Estimate = (Minutes)45 });

Console.WriteLine("Основной сценарий. Добавлены четыре задачи, завершаем задачу «Записаться к врачу».");
catalog[2].Complete();
// Ожидается: готово, 180 минут (30 + 60 + 90).
int remaining = catalog.Where(item => !item.IsDone).Sum(item => (int)item.WeeklyEstimate());
Console.WriteLine($"Статус: {catalog[2].Status}, открытый план на неделю: {remaining} мин");

LanguageExamples.Properties(first);
LanguageExamples.Inheritance(catalog);
LanguageExamples.Interfaces(first, weekly);
LanguageExamples.Indexers(catalog, first);
LanguageExamples.Variance(weekly);
LanguageExamples.Equality();
LanguageExamples.Operators();
LanguageExamples.ExtensionsAndPartial(first);
LanguageExamples.RecordsAndSummary(catalog);
