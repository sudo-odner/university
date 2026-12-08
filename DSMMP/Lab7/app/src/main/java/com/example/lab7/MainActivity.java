package com.example.lab7;

import android.app.Dialog;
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
    private LinearLayout coachFeedback;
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

    @Override int[] tabIcons() { return new int[]{R.drawable.ic_weights, R.drawable.ic_spark, R.drawable.ic_calendar}; }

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
        iconButton(action(body, "Новая тренировка", true, this::newWorkout), R.drawable.ic_add);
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
            space(block, 6);
            detail(block, R.drawable.ic_calendar, date(session.workout.date, "d MMMM yyyy"), muted);
            space(block, 8);
            if (session.exercises.isEmpty()) label(block, "Пока без упражнений", 15, muted, false);
            session.exercises.sort(java.util.Comparator.comparingLong(exercise -> exercise.id));
            for (var exercise : session.exercises) {
                divider(block);
                var line = new LinearLayout(this);
                line.setPadding(0,dp(8),0,dp(8));
                line.setGravity(android.view.Gravity.CENTER_VERTICAL);
                var details = column();
                label(details, exercise.name, 16, ink, true);
                space(details, 5);
                label(details, exercise.sets + " × " + exercise.reps + " · " + (exercise.grams == 0
                        ? "без доп. веса" : mass(exercise.grams) + " кг"), 14, muted, false);
                line.addView(details, new LinearLayout.LayoutParams(0,-2,1));
                var remove = iconButton(button("", false, () -> confirm("Удалить упражнение?", exercise.name,
                        "Это упражнение будет удалено из тренировки.",
                        () -> model.removeExercise(exercise.id))), R.drawable.ic_delete);
                remove.setIconPadding(0);
                remove.setPadding(0,0,0,0);
                remove.setContentDescription("Удалить упражнение " + exercise.name);
                line.addView(remove, new LinearLayout.LayoutParams(dp(52),-2));
                block.addView(line);
            }
            iconButton(action(block, "Добавить упражнение", true, () -> newExercise(session.workout)),
                    R.drawable.ic_add);
            textAction(iconButton(action(block, "Удалить тренировку", false, () -> confirm("Удалить тренировку?",
                    session.workout.title, "Все упражнения этой тренировки будут удалены из журнала.",
                    () -> model.removeWorkout(session.workout.id))), R.drawable.ic_delete));
        }
        if (all.size() > model.workoutLimit) action(list, "Показать ещё", false, () -> {
            model.workoutLimit += 20;
            observeWorkouts();
        });
    }

    private void newWorkout() {
        var content = dialogBody();
        fieldLabel(content, "Название");
        EditText title = field(content, "Название тренировки", 80, TEXT);
        insetField(title);
        title.setSingleLine(true);
        title.setText("Тренировка");
        title.selectAll();
        var when = Calendar.getInstance();
        fieldLabel(content, "Дата тренировки");
        var pick = iconButton(action(content, date(when.getTimeInMillis(), "d MMMM yyyy"),
                false, () -> {}), R.drawable.ic_calendar);
        pick.setOnClickListener(view -> selectDate(when, false,
                () -> pick.setText(date(when.getTimeInMillis(), "d MMMM yyyy"))));
        panel(R.drawable.ic_weights, "Новая тренировка", content, "Отмена", "Сохранить", false, () -> {
            String name = title.getText().toString().trim();
            if (name.isEmpty()) {
                title.setError("Укажите название");
                return false;
            }
            model.addWorkout(name, when.getTimeInMillis());
            return true;
        });
    }

    private void newExercise(TrainingStore.Workout workout) {
        var content = dialogBody();
        detail(content, R.drawable.ic_weights, workout.title, accent);
        space(content, 16);
        fieldLabel(content, "Упражнение");
        EditText name = field(content, "Например, жим гантелей", 80, TEXT);
        name.setSingleLine(true);
        name.setText(model.lastExercise);
        insetField(name);
        var load = new LinearLayout(this);
        var setsColumn = column();
        var repsColumn = column();
        var left = new LinearLayout.LayoutParams(0,-2,1);
        left.setMarginEnd(dp(10));
        load.addView(setsColumn, left);
        load.addView(repsColumn, new LinearLayout.LayoutParams(0,-2,1));
        content.addView(load);
        EditText sets = number(setsColumn, "Подходы", model.lastSets);
        EditText reps = number(repsColumn, "Повторения", model.lastReps);
        fieldLabel(content, "Дополнительный вес, кг");
        EditText weight = field(content, "0", 9, NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        insetField(weight);
        weight.setText(mass(model.lastGrams).replace(',', '.'));
        label(content, "0 кг — упражнение без отягощения", 13, muted, false);
        panel(R.drawable.ic_add, "Добавить упражнение", content, "Отмена", "Записать", false, () -> {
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
                model.addExercise(workout.id, name.getText().toString().trim(), s, r, grams);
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
        space(block, 12);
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
        label(block, "Тренер получит вопрос и до четырёх предыдущих пар сообщений.", 13, muted, false);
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
        space(block, 8);
        coachFeedback = card(block, false);
        progress = new ProgressBar(this);
        progress.setContentDescription("Ожидаем ответ тренера");
        coachFeedback.addView(progress, new LinearLayout.LayoutParams(dp(25),dp(25)));
        status = label(coachFeedback, "", 15, ink, false);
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
        coachFeedback.setVisibility(state.loading() || state.error() != null ? View.VISIBLE : View.GONE);
        status.setTextColor(state.error() == null ? ink : danger);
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
                space(user, 6);
                label(user, pair.question, 16, ink, false);
                var reply = card(list, true);
                detail(reply, R.drawable.ic_spark, "Рекомендация ИИ", accent);
                space(reply, 6);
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
        space(block, 8);
        detail(block, R.drawable.ic_calendar, "Выберите день и время", muted);
        detail(block, R.drawable.ic_clock, "Настройте напоминание при сохранении", muted);
        space(block, 10);
        iconButton(action(block, "Запланировать тренировку", true, () -> plan("Тренировка", 45)),
                R.drawable.ic_calendar);
    }

    private void plan(String suggestedTitle, int minutes) {
        var content = dialogBody();
        fieldLabel(content, "Название события");
        EditText title = field(content, "Тренировка", 80, TEXT);
        title.setSingleLine(true);
        title.setText(suggestedTitle);
        insetField(title);
        var when = Calendar.getInstance();
        when.add(Calendar.DAY_OF_MONTH, 1);
        when.set(Calendar.HOUR_OF_DAY, 18);
        when.set(Calendar.MINUTE, 0);
        when.set(Calendar.SECOND, 0);
        when.set(Calendar.MILLISECOND, 0);
        fieldLabel(content, "Начало");
        var slot = new LinearLayout(this);
        boolean wide = getResources().getConfiguration().screenWidthDp >= 380
                && getResources().getConfiguration().fontScale <= 1.2f;
        slot.setOrientation(wide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        content.addView(slot);
        var day = iconButton(button(date(when.getTimeInMillis(), "d MMMM yyyy"),
                false, () -> {}), R.drawable.ic_calendar);
        day.setOnClickListener(v -> selectDate(when, true,
                () -> day.setText(date(when.getTimeInMillis(), "d MMMM yyyy"))));
        var hour = iconButton(button("18:00", false, () -> {}), R.drawable.ic_clock);
        if (wide) {
            var placement = new LinearLayout.LayoutParams(0,-2,2);
            placement.setMarginEnd(dp(8));
            slot.addView(day, placement);
            slot.addView(hour, new LinearLayout.LayoutParams(0,-2,1));
        } else {
            slot.addView(day, new LinearLayout.LayoutParams(-1,-2));
            space(slot, 8);
            slot.addView(hour, new LinearLayout.LayoutParams(-1,-2));
        }
        space(content, 16);
        hour.setOnClickListener(v -> selectTime(when,
                () -> hour.setText(date(when.getTimeInMillis(), "HH:mm"))));
        EditText duration = number(content, "Длительность, мин", minutes);
        var error = label(content, "", 14, danger, true);
        error.setVisibility(View.GONE);
        var form = new Dialog[1];
        form[0] = panel(R.drawable.ic_calendar, "План тренировки", content, "Отмена", "Предпросмотр",
                false, () -> {
            String name = title.getText().toString().trim();
            if (name.isEmpty()) {
                title.setError("Укажите название события");
                return false;
            }
            int minutesChosen = bounded(duration, 15, 180);
            if (minutesChosen < 0) return false;
            long start = when.getTimeInMillis();
            if (start <= System.currentTimeMillis()) {
                error.setText("Выберите время в будущем");
                error.setVisibility(View.VISIBLE);
                return false;
            }
            error.setVisibility(View.GONE);
            preview(name, start, minutesChosen, form[0]);
            return false;
        });
    }

    private void preview(String title, long start, int minutes, Dialog form) {
        long end = start + minutes * 60_000L;
        boolean sameDay = date(start, "yyyyMMdd").equals(date(end, "yyyyMMdd"));
        var content = dialogBody();
        var event = card(content, true);
        label(event, title, 22, ink, true);
        space(event, 8);
        detail(event, R.drawable.ic_calendar, date(start, "d MMMM yyyy"), ink);
        space(event, 10);
        detail(event, R.drawable.ic_clock, date(start, "HH:mm") + " — "
                + date(end, sameDay ? "HH:mm" : "d MMMM, HH:mm") + " · " + minutes + " мин", ink);
        label(content, "Выберите напоминание и сохраните событие в календаре.", 15, muted, false);
        var error = label(content, "", 14, danger, true);
        error.setVisibility(View.GONE);
        form.hide();
        var preview = panel(R.drawable.ic_calendar, "Проверьте событие", content, "Изменить", "Открыть календарь",
                false, () -> {
            if (start <= System.currentTimeMillis()) {
                error.setText("Это время уже прошло. Нажмите «Изменить» и выберите новое.");
                error.setVisibility(View.VISIBLE);
                return false;
            }
            var intent = new Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)
                    .putExtra(CalendarContract.Events.TITLE, title)
                    .putExtra(CalendarContract.Events.DESCRIPTION, "Тренировка из журнала «Темп»")
                    .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start)
                    .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, end)
                    .putExtra(CalendarContract.Events.HAS_ALARM, true);
            try {
                startActivity(intent);
                form.dismiss();
                return true;
            } catch (ActivityNotFoundException | SecurityException unavailable) {
                error.setText("Не удалось открыть приложение календаря.");
                error.setVisibility(View.VISIBLE);
                return false;
            }
        });
        afterPanelDismiss(preview, () -> {
            if (form.getWindow().getDecorView().isAttachedToWindow()) form.show();
        });
    }

    private void selectTime(Calendar when, Runnable changed) {
        var content = dialogBody();
        var fields = new LinearLayout(this);
        var hours = column();
        var minutes = column();
        var placement = new LinearLayout.LayoutParams(0,-2,1);
        placement.setMarginEnd(dp(10));
        fields.addView(hours, placement);
        fields.addView(minutes, new LinearLayout.LayoutParams(0,-2,1));
        content.addView(fields);
        var hour = number(hours, "Часы", when.get(Calendar.HOUR_OF_DAY));
        var minute = number(minutes, "Минуты", when.get(Calendar.MINUTE));
        minute.setText(String.format(Locale.ROOT, "%02d", when.get(Calendar.MINUTE)));
        var error = label(content, "", 14, danger, true);
        panel(R.drawable.ic_clock, "Время начала", content, "Отмена", "Выбрать", false, () -> {
            int h = bounded(hour, 0, 23);
            int m = bounded(minute, 0, 59);
            if (h < 0 || m < 0) return false;
            if (!setLocalTime(when, h, m)) {
                error.setText("Это время пропущено при переводе часов.");
                return false;
            }
            changed.run();
            return true;
        });
    }

    private boolean setLocalTime(Calendar when, int hour, int minute) {
        Calendar candidate = (Calendar) when.clone();
        candidate.setLenient(false);
        candidate.set(Calendar.HOUR_OF_DAY, hour);
        candidate.set(Calendar.MINUTE, minute);
        try {
            when.setTimeInMillis(candidate.getTimeInMillis());
            return true;
        } catch (IllegalArgumentException invalid) {
            return false;
        }
    }

    private void selectDate(Calendar when, boolean future, Runnable changed) {
        var content = dialogBody();
        var now = Calendar.getInstance();
        var picker = new DayGrid(this, when, future ? now : null, future ? null : now);
        content.addView(picker);
        var error = label(content, "", 14, danger, true);
        panel(R.drawable.ic_calendar, "Дата тренировки", content, "Отмена", "Выбрать", false, () -> {
            var chosen = picker.selection();
            var candidate = (Calendar) when.clone();
            candidate.setLenient(false);
            candidate.set(chosen.get(Calendar.YEAR), chosen.get(Calendar.MONTH), chosen.get(Calendar.DAY_OF_MONTH));
            try { when.setTimeInMillis(candidate.getTimeInMillis()); }
            catch (IllegalArgumentException invalid) {
                error.setText("В этот день выбранное время пропущено. Сначала измените время.");
                return false;
            }
            changed.run();
            return true;
        });
    }

    private EditText number(LinearLayout parent, String name, int value) {
        fieldLabel(parent, name);
        EditText input = field(parent, name, 4, NUMBER);
        insetField(input);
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

    private void confirm(String title, String name, String consequence, Runnable confirmed) {
        var content = dialogBody();
        var recap = card(content, true);
        label(recap, name, 18, ink, true);
        space(recap, 4);
        label(recap, consequence, 15, muted, false);
        panel(R.drawable.ic_delete, title, content, "Оставить", "Удалить", true, () -> {
            confirmed.run();
            return true;
        });
    }

    private static String date(long value, String pattern) {
        return new SimpleDateFormat(pattern, Locale.forLanguageTag("ru")).format(value);
    }

    private static String mass(int grams) {
        return BigDecimal.valueOf(grams, 3).stripTrailingZeros().toPlainString().replace('.', ',');
    }
}
