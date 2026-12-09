package com.example.lab6;

import android.app.Application;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class HabitModel extends AndroidViewModel {
    final HabitRepository personalStore;
    HabitRepository store;
    final MutableLiveData<Boolean> demoLoading = new MutableLiveData<>(false);
    final MutableLiveData<Boolean> demoMode = new MutableLiveData<>(false);
    private final android.os.Handler main = new android.os.Handler(android.os.Looper.getMainLooper());
    final MutableLiveData<String> message = new MutableLiveData<>();
    String search = "", category = "", lastCategory = "Здоровье";
    int status, period = 30, limit = 40;
    boolean filtersExpanded;

    public HabitModel(Application app) {
        super(app);
        personalStore = new HabitRepository(HabitStore.db(app).data());
        store = personalStore;
        HabitStore.IO.execute(() -> {
            synchronized (CleanupWorker.LOCK) {
                try { new MarkPhotos(app).removeOrphans(personalStore.data); }
                catch (RuntimeException failure) {
                    android.util.Log.w("MarkPhotos", "Photo cleanup will be retried later", failure);
                }
            }
        });
        lastCategory = app.getSharedPreferences("entry", 0).getString("category", lastCategory);
    }

    void enterDemo() {
        if (Boolean.TRUE.equals(demoLoading.getValue()) || isDemo()) return;
        demoLoading.setValue(true);
        HabitStore.IO.execute(() -> {
            try {
                var db = HabitStore.demoDb(getApplication());
                DemoData.replace(db, Days.today());
                main.post(() -> {
                    store = new HabitRepository(db.data());
                    demoLoading.setValue(false);
                    demoMode.setValue(true);
                });
            } catch (RuntimeException failure) {
                main.post(() -> {
                    demoLoading.setValue(false);
                    message.setValue("Не удалось загрузить демо. Попробуйте ещё раз.");
                });
            }
        });
    }

    boolean isDemo() { return Boolean.TRUE.equals(demoMode.getValue()); }

    void leaveDemo() {
        if (!isDemo()) return;
        store = personalStore;
        demoMode.setValue(false);
        HabitStore.IO.execute(() -> {
            try { HabitStore.demoDb(getApplication()).data().deleteHabits(); }
            catch (RuntimeException failure) { message.postValue("Не удалось очистить демо. При следующем входе оно будет пересоздано."); }
        });
    }

    void create(String name, String category, long day) {
        var habit = new HabitStore.Habit();
        habit.name = name;
        habit.searchName = HabitRepository.normalized(name);
        habit.category = category;
        habit.createdDay = day;
        if (!isDemo()) {
            lastCategory = category;
            getApplication().getSharedPreferences("entry", 0).edit().putString("category", category).apply();
        }
        var data = store.data;
        write(() -> data.add(habit) == -1 ? "Такая привычка уже есть" : "Привычка добавлена");
    }

    void mark(long id, long firstDay, long day) {
        var data = store.data;
        write(() -> {
            if (day > Days.today() || day < firstDay) return "Дата вне периода привычки";
            if (data.add(new HabitStore.Mark(id, day, System.currentTimeMillis())) == -1)
                return "Этот день уже отмечен";
            return "День отмечен";
        });
    }

    void undo(long id, long day) {
        var data = store.data;
        write(() -> {
            if (data != personalStore.data)
                return data.undo(id, day) == 0 ? "Отметка уже снята" : "Отметка снята";
            synchronized (CleanupWorker.LOCK) {
                Long recordedAt = data.markTimestamp(id, day);
                if (recordedAt == null || data.undo(id, day) == 0) return "Отметка уже снята";
                new MarkPhotos(getApplication()).delete(id, day, recordedAt);
                return "Отметка снята";
            }
        });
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
