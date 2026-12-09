package com.example.lab6;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.room.*;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

final class HabitStore {
    static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private static Database instance, demoInstance;

    static synchronized Database db(Context context) {
        if (instance == null) instance = Room.databaseBuilder(context.getApplicationContext(),
                Database.class, "rhythm.db").build();
        return instance;
    }

    static synchronized Database demoDb(Context context) {
        if (demoInstance == null) demoInstance = Room.databaseBuilder(context.getApplicationContext(),
                Database.class, "rhythm-demo.db").build();
        return demoInstance;
    }

    @Entity(indices = {@Index(value = "searchName", unique = true), @Index("category")})
    public static class Habit {
        @PrimaryKey(autoGenerate = true) public long id;
        @NonNull public String name = "";
        @NonNull public String searchName = "";
        @NonNull public String category = "";
        public long createdDay;
    }

    @Entity(primaryKeys = {"habitId", "day"}, indices = @Index("day"),
            foreignKeys = @ForeignKey(entity = Habit.class, parentColumns = "id",
                    childColumns = "habitId", onDelete = ForeignKey.CASCADE))
    public static class Mark {
        public long habitId;
        public long day;
        public long recordedAt;

        public Mark(long habitId, long day, long recordedAt) {
            this.habitId = habitId;
            this.day = day;
            this.recordedAt = recordedAt;
        }
    }

    public static class Progress {
        public long id, createdDay, done, eligible, today;
        public String name, category;
    }

    public static class History {
        public long habitId, day, recordedAt;
        public String name, category;
    }

    public static class DayCount {
        public long day;
        public int total;
    }

    @Dao
    interface Data {
        @Insert(onConflict = OnConflictStrategy.IGNORE) long add(Habit habit);
        @Insert(onConflict = OnConflictStrategy.IGNORE) long add(Mark mark);
        @Insert void addMarks(List<Mark> marks);
        @Query("DELETE FROM Habit") void deleteHabits();
        @Query("DELETE FROM Mark WHERE habitId=:id AND day=:day") int undo(long id, long day);
        @Query("SELECT recordedAt FROM Mark WHERE habitId=:id AND day=:day")
        Long markTimestamp(long id, long day);

        @Query("""
            SELECT h.id, h.name, h.category, h.createdDay, COUNT(m.day) AS done,
                   max(0, :today-max(h.createdDay,:start)+1) AS eligible,
                   coalesce(max(m.day=:today),0) AS today
              FROM Habit h LEFT JOIN Mark m ON h.id=m.habitId AND m.day BETWEEN :start AND :today
             WHERE (:category='' OR h.category=:category)
               AND h.searchName LIKE :pattern ESCAPE char(92)
             GROUP BY h.id
            HAVING :status=0 OR today=CASE :status WHEN 1 THEN 1 ELSE 0 END
             ORDER BY 1.0 * done / max(eligible, 1) DESC, done DESC, h.id DESC
            """)
        LiveData<List<Progress>> progress(long start, long today, String pattern, String category, int status);

        @Query("SELECT habitId, day FROM Mark WHERE day<=:today ORDER BY habitId, day")
        LiveData<List<MarkDay>> days(long today);

        @Query("""
            SELECT m.habitId, m.day, m.recordedAt, h.name, h.category FROM Mark m
              JOIN Habit h ON h.id=m.habitId
             WHERE h.searchName LIKE :pattern ESCAPE char(92) AND (:category='' OR h.category=:category)
             ORDER BY m.day DESC, m.habitId DESC LIMIT :limit
            """)
        LiveData<List<History>> history(String pattern, String category, int limit);

        @Query("""
            SELECT m.habitId, m.day, m.recordedAt, h.name, h.category FROM Mark m JOIN Habit h ON h.id=m.habitId
            ORDER BY m.day DESC, m.habitId DESC
            """)
        List<History> export();

        @Query("SELECT day, COUNT(*) AS total FROM Mark WHERE day BETWEEN :start AND :end GROUP BY day ORDER BY day")
        LiveData<List<DayCount>> dynamics(long start, long end);

        @Query("SELECT COUNT(*) FROM Mark WHERE day < :cutoff") int expired(long cutoff);
        @Query("DELETE FROM Mark WHERE day < :cutoff AND recordedAt <= :announced")
        int clear(long cutoff, long announced);
    }

    public static class MarkDay {
        public long habitId, day;
    }

    @androidx.room.Database(entities = {Habit.class, Mark.class}, version = 1, exportSchema = false)
    public abstract static class Database extends RoomDatabase {
        abstract Data data();
    }
}
