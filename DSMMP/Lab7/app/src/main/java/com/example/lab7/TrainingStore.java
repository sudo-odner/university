package com.example.lab7;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.room.*;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

final class TrainingStore {
    static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private static Database database;

    static synchronized Data data(Context context) {
        if (database == null) database = Room.databaseBuilder(context.getApplicationContext(),
                Database.class, "tempo.db").build();
        return database.data();
    }

    @Entity
    public static class Workout {
        @PrimaryKey(autoGenerate = true) public long id;
        @NonNull public String title = "";
        public long date;
    }

    @Entity(indices = {@Index("workoutId"), @Index("name")},
            foreignKeys = @ForeignKey(entity = Workout.class, parentColumns = "id",
                    childColumns = "workoutId", onDelete = ForeignKey.CASCADE))
    public static class Exercise {
        @PrimaryKey(autoGenerate = true) public long id;
        public long workoutId;
        @NonNull public String name = "";
        public int sets, reps, grams;
    }

    public static class Session {
        @Embedded public Workout workout;
        @Relation(parentColumn = "id", entityColumn = "workoutId")
        public List<Exercise> exercises;
    }

    public static class Recent {
        public String title, name;
        public long date;
        public int sets, reps, grams;
    }

    @Entity
    public static class Exchange {
        @PrimaryKey(autoGenerate = true) public long id;
        @NonNull public String question = "", answer = "";
        public boolean includedHistory;
        public String nextTitle;
        public int nextMinutes;
    }

    @Dao
    interface Data {
        @Insert long insert(Workout workout);
        @Insert long insert(Exercise exercise);
        @Insert long insert(Exchange exchange);
        @Query("DELETE FROM Workout WHERE id=:id") int deleteWorkout(long id);
        @Query("DELETE FROM Exercise WHERE id=:id") int deleteExercise(long id);

        @Transaction
        @Query("SELECT * FROM Workout ORDER BY date DESC,id DESC LIMIT :limit")
        LiveData<List<Session>> sessions(int limit);

        @Query("""
            SELECT w.title, w.date, e.name, e.sets, e.reps, e.grams
            FROM Exercise e JOIN Workout w ON w.id=e.workoutId
            ORDER BY w.date DESC,e.id DESC LIMIT 20
            """)
        List<Recent> context();

        @Query("SELECT * FROM Exchange ORDER BY id")
        List<Exchange> exportChat();

        @Query("""
            SELECT w.title, w.date, e.name, coalesce(e.sets,0) AS sets,
                   coalesce(e.reps,0) AS reps, coalesce(e.grams,0) AS grams
            FROM Workout w LEFT JOIN Exercise e ON e.workoutId=w.id
            ORDER BY w.date DESC,w.id DESC,e.id
            """)
        List<Recent> exportWorkouts();

        @Query("SELECT * FROM Exchange ORDER BY id DESC LIMIT :limit")
        LiveData<List<Exchange>> chat(int limit);

    }

    @androidx.room.Database(entities = {Workout.class, Exercise.class, Exchange.class}, version = 1, exportSchema = false)
    public abstract static class Database extends RoomDatabase {
        abstract Data data();
    }
}
