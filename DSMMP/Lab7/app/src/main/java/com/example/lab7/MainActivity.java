package com.example.lab7;

import android.app.DatePickerDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Bundle;
import android.provider.CalendarContract;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.widget.*;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public final class MainActivity extends Screen {
    private static final int TEXT = InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES;
    private static final int NUMBER = InputType.TYPE_CLASS_NUMBER;
    private TrainingModel model;
    private LiveData<?> rows;
    private LinearLayout list;
    private EditText question;
    private CheckBox history;
    private TextView status;
    private ProgressBar progress;
    private com.google.android.material.button.MaterialButton send;
    private boolean updatingQuestion;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        model = new ViewModelProvider(this).get(TrainingModel.class);
        model.notice.observe(this, value -> {
            if (value != null) {
                toast(value);
                model.notice.setValue(null);
            }
        });
        model.coach.observe(this, this::renderCoachState);
        open(state == null ? 0 : state.getInt("tab"));
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putInt("tab", tab);
        super.onSaveInstanceState(state);
    }

    @Override protected void onPause() {
        super.onPause();
        model.saveDraft();
    }

    @Override String[] tabs() { return new String[]{"Журнал","ИИ-тренер","Календарь"}; }

    @Override void open(int index) {
        if (rows != null) rows.removeObservers(this);
        rows = null;
        tab = index;
        question = null;
        switch (tab) {
            case 0 -> journal();
            case 1 -> coach();
            case 2 -> planning();
        }
    }

    private void journal() {
        page("Темп", "Журнал тренировок");
        action(body, "+ Новая тренировка", true, this::newWorkout);
        space(body, 12);
        list = column();
        body.addView(list);
        observeWorkouts();
    }

    private void observeWorkouts() {
        if (rows != null) rows.removeObservers(this);
        var source = model.data.sessions(model.workoutLimit + 1);
        rows = source;
        source.observe(this, this::renderWorkoutList);
    }

    private void renderWorkoutList(List<TrainingStore.Session> all) {
        list.removeAllViews();
        if (all.isEmpty()) {
            var empty = card(list, true);
            label(empty, "Начните с первой тренировки", 21, ink, true);
            label(empty, "Создайте тренировку и добавьте упражнения с подходами, повторениями и весом.", 15, muted, false);
        }
        for (int i = 0; i < Math.min(all.size(), model.workoutLimit); i++) {
            var session = all.get(i);
            var block = card(list, i == 0);
            label(block, session.workout.title, 23, ink, true);
            label(block, date(session.workout.date, "d MMMM yyyy"), 14, muted, false);
            if (session.exercises.isEmpty()) label(block, "Пока без упражнений", 15, muted, false);
            session.exercises.sort(java.util.Comparator.comparingLong(exercise -> exercise.id));
            for (var exercise : session.exercises) {
                var line = new LinearLayout(this);
                line.setGravity(android.view.Gravity.CENTER_VERTICAL);
                var details = column();
                label(details, exercise.name, 16, ink, true);
                label(details, exercise.sets + " × " + exercise.reps + " · " + (exercise.grams == 0
                        ? "без доп. веса" : mass(exercise.grams) + " кг"), 14, muted, false);
                line.addView(details, new LinearLayout.LayoutParams(0,-2,1));
                var remove = button("×", false, () -> confirm("Удалить упражнение?", exercise.name,
                        () -> model.removeExercise(exercise.id)));
                remove.setContentDescription("Удалить упражнение " + exercise.name);
                line.addView(remove, new LinearLayout.LayoutParams(dp(52),-2));
                block.addView(line);
            }
            action(block, "+ Упражнение", true, () -> newExercise(session.workout.id));
            action(block, "Удалить тренировку", false, () -> confirm("Удалить тренировку?",
                    "Будут удалены «" + session.workout.title + "» и все её упражнения.",
                    () -> model.removeWorkout(session.workout.id)));
        }
        if (all.size() > model.workoutLimit) action(list, "Показать ещё", false, () -> {
            model.workoutLimit += 20;
            observeWorkouts();
        });
    }

    private void newWorkout() {
        var content = dialogBody();
        EditText title = field(content, "Название тренировки", 80, TEXT);
        title.setSingleLine(true);
        title.setText("Тренировка");
        title.selectAll();
        var when = Calendar.getInstance();
        var pick = action(content, date(when.getTimeInMillis(), "d MMMM yyyy"), false, () -> {});
        pick.setOnClickListener(view -> selectDate(when, false,
                () -> pick.setText(date(when.getTimeInMillis(), "d MMMM yyyy"))));
        dialog("Новая тренировка", content, "Сохранить", () -> {
            String name = title.getText().toString().trim();
            if (name.isEmpty()) {
                title.setError("Укажите название");
                return false;
            }
            model.addWorkout(name, when.getTimeInMillis());
            return true;
        });
    }

    private void newExercise(long id) {
        var content = dialogBody();
        label(content, "Упражнение", 14, muted, true);
        EditText name = field(content, "Например, жим гантелей", 80, TEXT);
        name.setSingleLine(true);
        name.setText(model.lastExercise);
        EditText sets = number(content, "Подходы", model.lastSets);
        EditText reps = number(content, "Повторения в подходе", model.lastReps);
        label(content, "Дополнительный вес, кг (0 — без веса)", 14, muted, true);
        EditText weight = field(content, "0", 9, NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        weight.setText(mass(model.lastGrams).replace(',', '.'));
        dialog("Добавить упражнение", content, "Записать", () -> {
            if (name.getText().toString().trim().isEmpty()) {
                name.setError("Укажите упражнение");
                return false;
            }
            int s = bounded(sets, 1, 50);
            int r = bounded(reps, 1, 500);
            if (s < 0 || r < 0) return false;
            try {
                String decimal = weight.getText().toString().trim().replace(',', '.');
                int grams = new BigDecimal(decimal).movePointRight(3).intValueExact();
                if (grams < 0 || grams > 1_000_000) throw new ArithmeticException();
                model.addExercise(id, name.getText().toString().trim(), s, r, grams);
                return true;
            } catch (IllegalArgumentException | ArithmeticException invalid) {
                weight.setError("От 0 до 1000 кг, до трёх знаков после запятой");
                return false;
            }
        });
    }

    private void coach() {
        page("ИИ-тренер", "Техника упражнений и рекомендации по нагрузке");
        var block = card(body, true);
        label(block, "Задайте вопрос", 22, ink, true);
        question = field(block, "Например, как удерживать спину в приседе?", 800,
                TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        question.setMaxLines(5);
        question.setText(model.draft);
        history = new CheckBox(this);
        history.setText("Передать до 20 недавних записей журнала");
        history.setTextColor(ink);
        history.setMinHeight(dp(48));
        history.setChecked(model.includeHistory);
        block.addView(history);
        label(block, "Тренер получает вопрос и до четырёх предыдущих пар сообщений. Записи журнала передаются по выбору.", 13, muted, false);
        history.setOnCheckedChangeListener((button, checked) -> {
            model.includeHistory = checked;
            model.saveDraft();
        });
        send = action(block, "Отправить вопрос", true, () -> {
            var keyboard = (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            keyboard.hideSoftInputFromWindow(question.getWindowToken(), 0);
            question.clearFocus();
            model.send();
        });
        question.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (!updatingQuestion) model.draft = s.toString();
                send.setEnabled(!model.coach.getValue().loading() && !model.draft.trim().isEmpty());
            }
            public void afterTextChanged(Editable s) {}
        });
        progress = new ProgressBar(this);
        progress.setContentDescription("Ожидаем ответ тренера");
        var params = new LinearLayout.LayoutParams(dp(30),dp(30));
        params.gravity = android.view.Gravity.CENTER_HORIZONTAL;
        block.addView(progress, params);
        status = label(block, "", 15, ink, false);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        renderCoachState(model.coach.getValue());
        label(body, "История диалога", 21, ink, true);
        space(body, 8);
        list = column();
        body.addView(list);
        observeChat();
    }

    private void renderCoachState(TrainingModel.CoachState state) {
        if (tab != 1 || question == null || send == null || state == null) return;
        if (!question.getText().toString().equals(model.draft)) {
            updatingQuestion = true;
            question.setText(model.draft);
            updatingQuestion = false;
        }
        question.setEnabled(!state.loading());
        history.setEnabled(!state.loading());
        send.setEnabled(!state.loading() && !model.draft.trim().isEmpty());
        send.setText(state.error() == null ? "Отправить вопрос" : "Повторить запрос");
        progress.setVisibility(state.loading() ? View.VISIBLE : View.GONE);
        status.setVisibility(state.loading() || state.error() != null ? View.VISIBLE : View.GONE);
        status.setText(state.loading() ? "Тренер готовит ответ…" : state.error());
    }

    private void observeChat() {
        if (rows != null) rows.removeObservers(this);
        var source = model.data.chat(model.chatLimit + 1);
        rows = source;
        source.observe(this, all -> {
            list.removeAllViews();
            if (all.isEmpty()) label(card(list, false), "Здесь появятся сохранённые ответы тренера.", 15, muted, false);
            for (int i = 0; i < Math.min(model.chatLimit, all.size()); i++) {
                var pair = all.get(i);
                var user = card(list, false);
                label(user, "Вы", 13, muted, true);
                label(user, pair.question, 16, ink, false);
                var reply = card(list, true);
                label(reply, "Рекомендация ИИ", 14, accent, true);
                label(reply, pair.answer, 16, ink, false);
                if (pair.nextTitle != null) action(reply, "Запланировать · " + pair.nextMinutes + " мин", false,
                        () -> plan(pair.nextTitle, pair.nextMinutes));
            }
            if (all.size() > model.chatLimit) action(list, "Более ранние ответы", false, () -> {
                model.chatLimit += 10;
                observeChat();
            });
        });
    }

    private void planning() {
        page("Календарь", "План следующей тренировки");
        var block = card(body, true);
        label(block, "Следующая тренировка", 22, ink, true);
        label(block, "Выберите дату и длительность. Затем проверьте событие и настройте напоминание в календаре.", 16, muted, false);
        action(block, "Запланировать тренировку", true, () -> plan("Тренировка", 45));
    }

    private void plan(String suggestedTitle, int minutes) {
        var content = dialogBody();
        label(content, "Название события", 14, muted, true);
        EditText title = field(content, "Тренировка", 80, TEXT);
        title.setSingleLine(true);
        title.setText(suggestedTitle);
        EditText duration = number(content, "Длительность, мин", minutes);
        var when = Calendar.getInstance();
        when.add(Calendar.DAY_OF_MONTH, 1);
        when.set(Calendar.HOUR_OF_DAY, 18);
        when.set(Calendar.MINUTE, 0);
        when.set(Calendar.SECOND, 0);
        when.set(Calendar.MILLISECOND, 0);
        var day = action(content, date(when.getTimeInMillis(), "d MMMM yyyy"), false, () -> {});
        day.setOnClickListener(v -> selectDate(when, true,
                () -> day.setText(date(when.getTimeInMillis(), "d MMMM yyyy"))));
        var hour = action(content, "18:00", false, () -> {});
        hour.setOnClickListener(v -> new android.app.TimePickerDialog(this, (view, h, m) -> {
            setLocalTime(when, h, m);
            hour.setText(date(when.getTimeInMillis(), "HH:mm"));
        }, when.get(Calendar.HOUR_OF_DAY), when.get(Calendar.MINUTE), true).show());
        dialog("Запланировать тренировку", content, "Предпросмотр", () -> {
            String name = title.getText().toString().trim();
            if (name.isEmpty()) {
                title.setError("Укажите название события");
                return false;
            }
            int minutesChosen = bounded(duration, 15, 180);
            if (minutesChosen < 0) return false;
            long start = when.getTimeInMillis();
            if (start <= System.currentTimeMillis()) {
                toast("Выберите время в будущем");
                return false;
            }
            preview(name, start, minutesChosen);
            return true;
        });
    }

    private void preview(String title, long start, int minutes) {
        long end = start + minutes * 60_000L;
        String info = title + "\n" + date(start, "d MMMM yyyy, HH:mm") + " — "
                + date(end, date(start, "yyyyMMdd").equals(date(end, "yyyyMMdd")) ? "HH:mm" : "d MMMM, HH:mm")
                + "\n\nВ календаре проверьте напоминание и нажмите «Сохранить».";
        new MaterialAlertDialogBuilder(this).setTitle("Проверьте событие").setMessage(info)
                .setNegativeButton("Отмена", null).setPositiveButton("Открыть календарь", (d, w) -> {
                    if (start <= System.currentTimeMillis()) {
                        toast("Это время уже прошло. Выберите новое.");
                        return;
                    }
                    var intent = new Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)
                            .putExtra(CalendarContract.Events.TITLE, title)
                            .putExtra(CalendarContract.Events.DESCRIPTION, "Тренировка из журнала «Темп»")
                            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start)
                            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, end)
                            .putExtra(CalendarContract.Events.HAS_ALARM, true);
                    try { startActivity(intent); }
                    catch (ActivityNotFoundException | SecurityException unavailable) {
                        toast("Не найден календарь, который умеет создавать события.");
                    }
                }).show();
    }

    private void setLocalTime(Calendar when, int hour, int minute) {
        Calendar candidate = (Calendar) when.clone();
        candidate.setLenient(false);
        candidate.set(Calendar.HOUR_OF_DAY, hour);
        candidate.set(Calendar.MINUTE, minute);
        try { when.setTimeInMillis(candidate.getTimeInMillis()); }
        catch (IllegalArgumentException invalid) { toast("Это местное время пропущено при переводе часов."); }
    }

    private void selectDate(Calendar when, boolean future, Runnable changed) {
        var picker = new DatePickerDialog(this, (v, y, m, d) -> {
            when.set(y, m, d);
            changed.run();
        }, when.get(Calendar.YEAR), when.get(Calendar.MONTH), when.get(Calendar.DAY_OF_MONTH));
        if (future) picker.getDatePicker().setMinDate(System.currentTimeMillis());
        else picker.getDatePicker().setMaxDate(System.currentTimeMillis());
        picker.show();
    }

    private EditText number(LinearLayout parent, String name, int value) {
        label(parent, name, 14, muted, true);
        EditText input = field(parent, name, 4, NUMBER);
        input.setText(Integer.toString(value));
        return input;
    }

    private static int bounded(EditText field, int min, int max) {
        try {
            int value = Integer.parseInt(field.getText().toString());
            if (value >= min && value <= max) return value;
        } catch (NumberFormatException invalid) {
            // One message covers missing and out-of-range values.
        }
        field.setError("Введите число от " + min + " до " + max);
        return -1;
    }

    private void confirm(String title, String detail, Runnable confirmed) {
        new MaterialAlertDialogBuilder(this).setTitle(title).setMessage(detail)
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Удалить", (d, w) -> confirmed.run()).show();
    }

    private static String date(long value, String pattern) {
        return new SimpleDateFormat(pattern, Locale.forLanguageTag("ru")).format(value);
    }

    private static String mass(int grams) {
        return BigDecimal.valueOf(grams, 3).stripTrailingZeros().toPlainString().replace('.', ',');
    }
}
