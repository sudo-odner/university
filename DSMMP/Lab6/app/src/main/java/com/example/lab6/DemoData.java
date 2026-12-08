package com.example.lab6;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Random;

final class DemoData {
    static final int TOTAL = 10_000;
    private static final int DAYS = 650;
    private static final String[][] GROUPS = {
        {"Здоровье", "Утренняя прогулка", "Стакан воды утром", "Дыхательная пауза", "Сон до полуночи"},
        {"Учёба", "Чтение книги", "Английские слова", "Конспект лекции", "Решение задач"},
        {"Спорт", "Разминка", "Растяжка", "Упражнения на баланс", "Ходьба по лестнице"},
        {"Дом", "Разобрать стол", "Уход за растениями", "Приготовить завтрак", "Уборка кухни"},
        {"Другое", "Запись в дневнике", "План на завтра", "Практика рисования", "Время без телефона"}
    };

    static void replace(HabitStore.Database db, long today) {
        db.runInTransaction(() -> {
            var data = db.data();
            data.deleteHabits();
            long first = today - DAYS + 1;
            long recordedAt = System.currentTimeMillis();
            var offsets = new ArrayList<Integer>(DAYS);
            for (int day = 0; day < DAYS; day++) offsets.add(day);
            var random = new Random(6);
            int marksPerHabit = TOTAL / (GROUPS.length * (GROUPS[0].length - 1));
            for (var group : GROUPS) {
                for (int i = 1; i < group.length; i++) {
                    var habit = new HabitStore.Habit();
                    habit.name = group[i];
                    habit.searchName = HabitRepository.normalized(habit.name);
                    habit.category = group[0];
                    habit.createdDay = first;
                    long id = data.add(habit);
                    Collections.shuffle(offsets, random);
                    var marks = new ArrayList<HabitStore.Mark>(marksPerHabit);
                    for (int j = 0; j < marksPerHabit; j++)
                        marks.add(new HabitStore.Mark(id, first + offsets.get(j), recordedAt));
                    data.addMarks(marks);
                }
            }
        });
    }

    private DemoData() {}
}
