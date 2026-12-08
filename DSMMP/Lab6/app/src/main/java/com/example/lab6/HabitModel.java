package com.example.lab6;

import android.app.Application;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class HabitModel extends AndroidViewModel {
    final HabitRepository store;
    final MutableLiveData<String> message = new MutableLiveData<>();
    String search = "", category = "", lastCategory = "Здоровье";
    int status, period = 30, limit = 40;
    boolean filtersExpanded;

    public HabitModel(Application app) {
        super(app);
        store = new HabitRepository(app);
        lastCategory = app.getSharedPreferences("entry", 0).getString("category", lastCategory);
    }

    void create(String name, String category, long day) {
        var habit = new HabitStore.Habit();
        habit.name = name;
        habit.searchName = HabitRepository.normalized(name);
        habit.category = category;
        habit.createdDay = day;
        lastCategory = category;
        getApplication().getSharedPreferences("entry", 0).edit().putString("category", category).apply();
        write(() -> store.data.add(habit) == -1 ? "Такая привычка уже есть" : "Привычка добавлена");
    }

    void mark(long id, long firstDay, long day) {
        write(() -> {
            if (day > Days.today() || day < firstDay) return "Дата вне периода привычки";
            if (store.data.add(new HabitStore.Mark(id, day, System.currentTimeMillis())) == -1)
                return "Этот день уже отмечен";
            return "День отмечен";
        });
    }

    void undo(long id, long day) {
        write(() -> store.data.undo(id, day) == 0 ? "Отметка уже снята" : "Отметка снята");
    }

    private void write(java.util.function.Supplier<String> action) {
        HabitStore.IO.execute(() -> {
            try { message.postValue(action.get()); }
            catch (RuntimeException failure) { message.postValue("Не удалось сохранить изменение. Попробуйте ещё раз."); }
        });
    }

    static final class Streak {
        int current, best, run;
        long last = Long.MIN_VALUE;
    }

    static Map<Long, Streak> streaks(List<HabitStore.MarkDay> rows, long today) {
        var result = new HashMap<Long, Streak>();
        for (var row : rows) {
            Streak streak = result.get(row.habitId);
            if (streak == null) {
                streak = new Streak();
                result.put(row.habitId, streak);
            }
            streak.run = streak.last == row.day - 1 ? streak.run + 1 : 1;
            streak.last = row.day;
            streak.best = Math.max(streak.best, streak.run);
            streak.current = row.day >= today-1 ? streak.run : 0;
        }
        return result;
    }
}
