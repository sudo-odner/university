# Лабораторные работы по C#

Все команды ниже выполняются из папки `cs`. У каждой работы свой `Makefile`. Из её папки достаточно выполнить `make` или `make run`.

| Работа | Что показать | Команда |
| --- | --- | --- |
| [1. Коллекции и LINQ](Lab1/README.md) | Маршруты, обход дерева и запросы к коллекциям | `make -C Lab1 demo` |
| [2. Потоки и асинхронность](Lab2/README.md) | Девять сценариев. Для одного задания укажите `TASK=4` | `make -C Lab2 run` |
| [3. ООП и C# 14](Lab3/README.md) | Планировщик недели, классы, интерфейсы и обобщения | `make -C Lab3 run` |
| [4. SQLite и JSON](Lab4/README.md) | Загрузка книг, статистика, экспорт и импорт | `make -C Lab4 demo` |
| [5. Элементы и контейнеры MAUI](Lab5/README.md) | Магазин «Букет», события и взаимодействие с элементами | `make -C Lab5 run` |
| [6. Привязка данных и списки MAUI](Lab6/README.md) | «Букет» по макету варианта 08, MVVM, карусель и каталог | `make -C Lab6 run` |

[Короткий разбор типов, интерфейсов и сценариев для защиты](DEFENSE.md).

## Консольные работы 1–4

Запустите Docker Desktop. `make build` собирает образ, `make run` запускает программу. У №1 есть интерактивный ввод и готовый режим `demo`. У №4 режим `demo` использует отдельную базу в `data/lab4-demo` и обращается к Books to Scrape. Интерактивный режим №4 хранит данные в `data/lab4`. Файлы с результатами №1 лежат в `data/lab1`.

## Планшетные работы 5–6 на Mac

Откройте Docker Desktop. Android Studio должна иметь компоненты **Android Emulator**, **Android SDK Platform-Tools** и установленный системный образ Android для архитектуры Mac. По умолчанию Makefile ищет SDK по пути `$HOME/Library/Android/sdk`. Свой путь можно передать как `ANDROID_SDK=/путь/к/sdk`.

Для №7 нужен отдельный макет и задание.

`make run` при необходимости собирает APK в Docker и запускает приложение на Android-планшете. Подготовленный Makefile создаёт отдельный виртуальный планшет `CsLabsTablet` с экраном 1280 × 800 в альбомной ориентации. Docker хранит .NET 10, MAUI и инструменты сборки Android. Эмулятор использует ускорение macOS напрямую. [Установка .NET MAUI](https://learn.microsoft.com/en-us/dotnet/maui/get-started/installation) · [Ускорение Android Emulator](https://developer.android.com/studio/run/emulator-acceleration)

```sh
make -C Lab6 build         # собрать build/android/Lab6/Lab6.apk
make -C Lab6 tablet        # открыть планшет независимо от сборки
make -C Lab6 launch        # установить и открыть уже собранный APK
make -C Lab6 launch SERIAL=emulator-5554  # использовать свой запущенный AVD
```

Первая сборка загружает зависимости. Дальше Docker использует кэш. Для №5 также есть [запуск на Windows](Lab5/README.md#запуск-на-windows).
