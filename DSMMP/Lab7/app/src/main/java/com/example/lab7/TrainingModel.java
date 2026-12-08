package com.example.lab7;

import android.app.Application;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Locale;
import java.util.concurrent.Executors;

public final class TrainingModel extends AndroidViewModel {
    private static final java.util.concurrent.ExecutorService NETWORK = Executors.newSingleThreadExecutor();
    final TrainingStore.Data data;
    final MutableLiveData<String> notice = new MutableLiveData<>();
    final MutableLiveData<CoachState> coach = new MutableLiveData<>(new CoachState(false, null));
    String draft;
    boolean includeHistory, includeConversation;
    final java.util.Map<Long, Boolean> workoutExpanded = new java.util.HashMap<>();
    int workoutLimit = 20, chatLimit = 10;
    String lastExercise = "";
    int lastSets = 3, lastReps = 10, lastGrams = 0;

    public TrainingModel(Application app) {
        super(app);
        data = TrainingStore.data(app);
        var prefs = preferences();
        draft = prefs.getString("draft", "");
        includeHistory = prefs.getBoolean("include", false);
        includeConversation = prefs.getBoolean("includeConversation", true);
        lastExercise = prefs.getString("name", lastExercise);
        lastSets = prefs.getInt("sets", lastSets);
        lastReps = prefs.getInt("reps", lastReps);
        lastGrams = prefs.getInt("grams", lastGrams);
    }

    record CoachState(boolean loading, String error) {}

    void saveDraft() {
        preferences().edit().putString("draft", draft).putBoolean("include", includeHistory)
                .putBoolean("includeConversation", includeConversation).apply();
    }

    private android.content.SharedPreferences preferences() {
        return getApplication().getSharedPreferences("tempo", 0);
    }

    void addWorkout(String title, long date) {
        var workout = new TrainingStore.Workout();
        workout.title = title;
        workout.date = date;
        write(() -> data.insert(workout), "Тренировка создана");
    }

    void addExercise(long id, String name, int sets, int reps, int grams) {
        var exercise = new TrainingStore.Exercise();
        exercise.workoutId = id;
        exercise.name = name;
        exercise.sets = sets;
        exercise.reps = reps;
        exercise.grams = grams;
        write(() -> {
            data.insert(exercise);
            preferences().edit().putString("name", name).putInt("sets", sets).putInt("reps", reps)
                    .putInt("grams", grams).apply();
        }, "Упражнение записано");
        lastExercise = name;
        lastSets = sets;
        lastReps = reps;
        lastGrams = grams;
    }

    void removeWorkout(long id) { write(() -> data.deleteWorkout(id), "Тренировка удалена"); }
    void removeExercise(long id) { write(() -> data.deleteExercise(id), "Упражнение удалено"); }

    private void write(Runnable action, String success) {
        TrainingStore.IO.execute(() -> {
            try {
                action.run();
                notice.postValue(success);
            } catch (RuntimeException failure) {
                notice.postValue("Изменение не сохранено. Проверьте хранилище и повторите.");
            }
        });
    }

    void send() {
        String question = draft.trim();
        if (coach.getValue().loading() || question.isEmpty()) return;
        boolean include = includeHistory;
        boolean includeChat = includeConversation;
        saveDraft();
        coach.setValue(new CoachState(true, null));
        NETWORK.execute(() -> {
            try {
                var answer = CoachApi.ask(messagesFor(data, question, include, includeChat));
                var pair = new TrainingStore.Exchange();
                pair.question = question;
                pair.answer = answer.answer;
                pair.includedHistory = include;
                pair.nextTitle = answer.nextTitle;
                pair.nextMinutes = answer.nextMinutes;
                data.insert(pair);
                finish(null);
            } catch (CoachApi.Failure failure) {
                finish(failure.getMessage());
            } catch (RuntimeException failure) {
                finish("Не удалось завершить запрос. Проверьте настройки и свободное место.");
            }
        });
    }

    static java.util.List<CoachApi.Message> messagesFor(TrainingStore.Data data, String question,
                                                     boolean include, boolean includeChat) {
        var messages = new ArrayList<CoachApi.Message>();
        messages.add(new CoachApi.Message("system", CoachApi.PROMPT));
        if (includeChat) {
            var previous = data.chatContext(include);
            Collections.reverse(previous);
            for (var pair : previous) {
                messages.add(new CoachApi.Message("user", pair.question));
                messages.add(new CoachApi.Message("assistant", pair.answer));
            }
        }
        StringBuilder prompt = new StringBuilder(question);
        if (include) {
            prompt.append("\n\nНедавние упражнения из журнала (до 20):\n");
            var format = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
            var rows = data.context();
            if (rows.isEmpty()) prompt.append("Записей пока нет.");
            for (var row : rows)
                prompt.append(format.format(row.date)).append(" · ").append(row.title).append(" · ")
                        .append(row.name).append(" · ").append(row.sets).append("×").append(row.reps)
                        .append(" · ").append(row.grams / 1000.0).append(" кг\n");
        }
        messages.add(new CoachApi.Message("user", prompt.toString()));
        return messages;
    }

    private void finish(String error) {
        new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
            if (error == null) {
                draft = "";
                saveDraft();
            }
            coach.setValue(new CoachState(false, error));
        });
    }
}
