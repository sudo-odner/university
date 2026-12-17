using Newtonsoft.Json;
using Newtonsoft.Json.Linq;
using Newtonsoft.Json.Serialization;

static class CatalogJson
{
    private static readonly JsonSerializerSettings Settings = new()
    {
        ContractResolver = new CamelCasePropertyNamesContractResolver(),
        Formatting = Formatting.Indented,
        DateParseHandling = DateParseHandling.None,
        Converters = { new MoneyConverter() }
    };

    public static async Task ExportAsync(string path, IReadOnlyList<CategoryData> groups)
    {
        string absolutePath = Path.GetFullPath(path);
        Directory.CreateDirectory(Path.GetDirectoryName(absolutePath)!);
        string json = JsonConvert.SerializeObject(groups, Settings);
        await File.WriteAllTextAsync(absolutePath, json);
    }

    public static async Task<(IReadOnlyList<CategoryData> Groups, int Invalid)> ImportAsync(string path)
    {
        string json = await File.ReadAllTextAsync(path);
        if (JsonConvert.DeserializeObject<JToken>(json, Settings) is not JArray categories)
            throw new JsonSerializationException("В корне JSON ожидается массив категорий.");

        var serializer = JsonSerializer.Create(Settings);
        var groups = new List<CategoryData>();
        int invalid = 0;
        foreach (var group in categories)
        {
            if (group is not JObject category || category["books"] is not JArray items)
            {
                invalid++;
                continue;
            }

            string? name = category["name"] is JValue { Type: JTokenType.String, Value: string text } ? text : null;
            if (string.IsNullOrWhiteSpace(name))
            {
                invalid += Math.Max(1, items.Count);
                continue;
            }

            var books = new List<BookData>();
            foreach (var item in items)
            {
                if (item is not JObject bookObject ||
                    bookObject["url"]?.Type != JTokenType.String ||
                    bookObject["title"]?.Type != JTokenType.String ||
                    bookObject["imageUrl"]?.Type != JTokenType.String ||
                    bookObject["rating"] is not JValue { Type: JTokenType.Integer, Value: long rating } ||
                    rating is < 1 or > 5 ||
                    bookObject["availability"]?.Type != JTokenType.String ||
                    bookObject["price"]?.Type != JTokenType.String)
                {
                    invalid++;
                    continue;
                }

                try
                {
                    BookData? book = bookObject.ToObject<BookData>(serializer);
                    if (book is null || !book.IsValid())
                        invalid++;
                    else
                        books.Add(book);
                }
                catch (JsonException)
                {
                    invalid++;
                }
            }
            groups.Add(new CategoryData(name.Trim(), books));
        }
        return (groups, invalid);
    }
}

sealed class MoneyConverter : JsonConverter<Money>
{
    public override Money ReadJson(JsonReader reader, Type objectType, Money existingValue,
        bool hasExistingValue, JsonSerializer serializer)
    {
        if (reader.TokenType == JsonToken.String && reader.Value is string text &&
            text.EndsWith(" GBP", StringComparison.Ordinal) && Money.TryParseAmount(text[..^4], out var value))
            return value;
        throw new JsonSerializationException("Цена должна иметь формат «51.77 GBP».");
    }

    public override void WriteJson(JsonWriter writer, Money value, JsonSerializer serializer) =>
        writer.WriteValue(value.ToString());
}
