package com.example.lab6;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import androidx.room.Room;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class HabitAnalyticsTest {
    @Test public void analyticsAndRetentionWithSeveralThousandMarks() throws Exception {
        var context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        var db = Room.inMemoryDatabaseBuilder(context, HabitStore.Database.class).build();
        try {
            var data = db.data();
            long today = 3000;
            long id = add(data, "Ходьба 100%", "Спорт", today-1100);
            long inactive = add(data, "Ходьба 1000", "Спорт", today-4);
            long other = add(data, "Ходьба 100% дома", "Дом", today-2);
            long second = add(data, "Чтение", "Учёба", today-1100);
            long third = add(data, "Сон", "Здоровье", today-1100);
            db.runInTransaction(() -> {
                for (long day = today-1100; day <= today; day++) {
                    if (day != today-4) data.add(new HabitStore.Mark(id, day, 10));
                    data.add(new HabitStore.Mark(second, day, 10));
                    data.add(new HabitStore.Mark(third, day, 10));
                }
                data.add(new HabitStore.Mark(other, today, 10));
            });
            assertEquals(-1, data.add(new HabitStore.Mark(id, today, 11)));
            long elapsed = SystemClock.elapsedRealtime();
            var rows = read(data.progress(today-6, today, HabitRepository.pattern("ХОДЬБА 100%"), "Спорт", 1));
            Log.i("HabitAnalyticsTest", "Room search on 3303 marks: " + (SystemClock.elapsedRealtime()-elapsed) + " ms");
            assertEquals(1, rows.size());
            assertEquals(id, rows.get(0).id);
            assertEquals(6, rows.get(0).done);
            assertEquals(7, rows.get(0).eligible);
            var unmarked = read(data.progress(today-6, today, HabitRepository.pattern("100"), "Спорт", 2));
            assertEquals(inactive, unmarked.get(0).id);
            assertEquals(5, unmarked.get(0).eligible);
            var streaks = HabitModel.streaks(read(data.days(today)), today);
            assertEquals(4, streaks.get(id).current);
            assertEquals(1096, streaks.get(id).best);
            assertEquals(2, read(data.dynamics(today-4, today-4)).get(0).total);
            assertEquals(other, read(data.history(HabitRepository.pattern("% дома"), "", 5)).get(0).habitId);

            data.add(new HabitStore.Mark(inactive, today-4, 20));
            data.clear(today-3, 10);
            assertEquals(1, data.expired(today-3));
            assertEquals(14, data.export().size());
        } finally {
            db.close();
        }
    }

    @Test public void demoCreatesExactlyTenThousandMarksAndCanBeReset() throws Exception {
        var context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        var db = Room.inMemoryDatabaseBuilder(context, HabitStore.Database.class).build();
        try {
            long today = Days.today();
            DemoData.replace(db, today);
            assertEquals(10_000, db.data().expired(today + 1));
            var search = HabitRepository.pattern("ПРОГУЛКА");
            assertEquals(1, read(db.data().progress(today - 29, today, search, "Здоровье", 0)).size());
            assertEquals(41, read(db.data().history(search, "Здоровье", 41)).size());
            DemoData.replace(db, today);
            assertEquals(10_000, db.data().expired(today + 1));
            db.data().deleteHabits();
            assertEquals(0, db.data().expired(today + 1));
        } finally {
            db.close();
        }
    }

    private long add(HabitStore.Data data, String name, String category, long created) {
        var habit = new HabitStore.Habit();
        habit.name = name;
        habit.searchName = HabitRepository.normalized(name);
        habit.category = category;
        habit.createdDay = created;
        return data.add(habit);
    }

    private static <T> T read(LiveData<T> source) throws Exception {
        var handler = new Handler(Looper.getMainLooper());
        var value = new AtomicReference<T>();
        var ready = new CountDownLatch(1);
        Observer<T> observer = result -> {
            value.set(result);
            ready.countDown();
        };
        handler.post(() -> source.observeForever(observer));
        try {
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            return value.get();
        } finally {
            handler.post(() -> source.removeObserver(observer));
        }
    }
}
