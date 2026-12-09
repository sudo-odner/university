package com.example.lab7;

import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.ContentUris;
import android.content.Context;
import android.os.Bundle;
import android.provider.CalendarContract;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.view.Gravity;
import android.widget.*;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatDelegate;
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
    private static final String APPEARANCE = "appearance";
    private static final String NIGHT_MODE = "night_mode";
    private TrainingModel model;
    private LiveData<?> rows;
    private LinearLayout list;
    private static final int WORKOUTS_PER_PAGE = 12;
    private final android.os.Handler journalHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable runJournalSearch = this::observeWorkouts;
    private LiveData<List<Long>> weekDates;
    private LinearLayout weekDays;
    private com.google.android.material.button.MaterialButton selectedDate;
    private com.google.android.material.button.MaterialButton nextWeek;
    private EditText journalInput;
    private CheckBox allDates;
    private EditText question;
    private LinearLayout composer;
    private Switch journalContext;
    private boolean loadingOlder, followNextReply;
    private TextView status;
    private ProgressBar progress;
    private LinearLayout coachFeedback;
    private com.google.android.material.button.MaterialButton send;
    private boolean updatingQuestion;

    private final androidx.activity.result.ActivityResultLauncher<String> exportChat =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("text/plain"),
                    uri -> saveExport(uri, true));
    private final androidx.activity.result.ActivityResultLauncher<String> exportWorkouts =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("text/csv"),
                    uri -> saveExport(uri, false));

    private void saveExport(android.net.Uri uri, boolean chat) {
        if (uri == null) return;
        var app = getApplicationContext();
        var data = model.data;
        TrainingStore.IO.execute(() -> {
            String result;
            try (var output = app.getContentResolver().openOutputStream(uri)) {
                if (output == null) throw new java.io.IOException("Output unavailable");
                try (var writer = new java.io.BufferedWriter(new java.io.OutputStreamWriter(output,
                        java.nio.charset.StandardCharsets.UTF_8))) {
                    if (chat) TrainingExport.chat(data, writer);
                    else TrainingExport.workouts(data, writer);
                }
                result = "Файл сохранён";
            } catch (java.io.IOException | RuntimeException failure) {
                result = "Не удалось сохранить файл. Выберите другое место.";
            }
            model.notice.postValue(result);
        });
    }

    @Override protected void attachBaseContext(Context base) {
        int savedMode = base.getSharedPreferences(APPEARANCE, MODE_PRIVATE)
                .getInt(NIGHT_MODE, AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        getDelegate().setLocalNightMode(savedMode);
        super.attachBaseContext(base);
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        model = new ViewModelProvider(this).get(TrainingModel.class);
        if (state != null && state.containsKey("journalDate")) {
            model.journalDay.setTimeInMillis(state.getLong("journalDate"));
            model.journalSearch = state.getString("journalSearch", "");
            model.searchAllDates = state.getBoolean("searchAllDates");
            model.journalPage = state.getInt("journalPage");
        }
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
        state.putLong("journalDate", model.journalDay.getTimeInMillis());
        state.putString("journalSearch", model.journalSearch);
        state.putBoolean("searchAllDates", model.searchAllDates);
        state.putInt("journalPage", model.journalPage);
        super.onSaveInstanceState(state);
    }

    @Override protected void onPause() {
        super.onPause();
        model.saveDraft();
    }

    @Override String[] tabs() { return new String[]{"Журнал","ИИ-тренер","Календарь","Настройки"}; }

    @Override int[] tabIcons() { return new int[]{R.drawable.ic_weights, R.drawable.ic_spark, R.drawable.ic_calendar, R.drawable.ic_settings}; }

    @Override protected void onDestroy() {
        journalHandler.removeCallbacks(runJournalSearch);
        super.onDestroy();
    }

    @Override void open(int index) {
        journalHandler.removeCallbacks(runJournalSearch);
        if (weekDates != null) weekDates.removeObservers(this);
        weekDates = null;
        if (rows != null) rows.removeObservers(this);
        rows = null;
        tab = index;
        question = null;
        body.setGravity(Gravity.TOP);
        loadingOlder = false;
        followNextReply = false;
        if (composer != null) {
            root.removeView(composer);
            composer = null;
        }
        switch (tab) {
            case 0 -> journal();
            case 1 -> coach();
            case 2 -> planning();
            case 3 -> settings();
        }
    }

    private void settings() {
        page("Настройки", "Внешний вид и данные");
        section(body, "Тема");
        var options = new RadioGroup(this);
        options.setOrientation(LinearLayout.VERTICAL);
        group(body).addView(options, new LinearLayout.LayoutParams(-1,-2));
        int[] modes = {AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
                AppCompatDelegate.MODE_NIGHT_NO, AppCompatDelegate.MODE_NIGHT_YES};
        String[] labels = {"Как в системе", "Светлая", "Тёмная"};
        int activeMode = getDelegate().getLocalNightMode();
        for (int i = 0; i < modes.length; i++) {
            var option = new androidx.appcompat.widget.AppCompatRadioButton(this);
            option.setId(View.generateViewId());
            option.setMinHeight(dp(56));
            option.setPaddingRelative(dp(16), dp(8), dp(16), dp(8));
            option.setCompoundDrawablePadding(dp(8));
            option.setText(labels[i]);
            option.setTextColor(ink);
            option.setTextSize(16);
            option.setSupportButtonTintList(android.content.res.ColorStateList.valueOf(accent));
            options.addView(option, new RadioGroup.LayoutParams(-1,-2));
            if (modes[i] == activeMode) options.check(option.getId());
        }
        options.setOnCheckedChangeListener((group, id) -> {
            if (id == View.NO_ID) return;
            int mode = modes[group.indexOfChild(group.findViewById(id))];
            getSharedPreferences(APPEARANCE, MODE_PRIVATE).edit().putInt(NIGHT_MODE, mode).apply();
            getDelegate().setLocalNightMode(mode);
        });
        section(body, "Данные");
        var exports = card(body, false);
        label(exports, "Сохранить копию", 17, ink, true);
        space(exports, 6);
        label(exports, "Выберите, куда сохранить файл.", 14, muted, false);
        String day = date(System.currentTimeMillis(), "yyyy-MM-dd");
        action(exports, "Журнал тренировок · CSV", false, () -> exportWorkouts.launch("tempo-workouts-" + day + ".csv"));
        action(exports, "История чата · TXT", false, () -> exportChat.launch("tempo-chat-" + day + ".txt"));
    }

    private void journal() {
        page("Темп", "Журнал тренировок");
        var calendar = card(body, false);
        var header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        calendar.addView(header, new LinearLayout.LayoutParams(-1,-2));
        textAction(rowIcon(header, R.drawable.ic_previous, "Предыдущая неделя", false,
                () -> moveWeek(-7)));
        selectedDate = iconButton(button("", false, () -> {
            var chosen = (Calendar) model.journalDay.clone();
            selectDate(chosen, false, () -> selectJournalDay(chosen));
        }), R.drawable.ic_calendar);
        textAction(selectedDate);
        selectedDate.setPaddingRelative(dp(4),dp(8),dp(4),dp(8));
        header.addView(selectedDate, new LinearLayout.LayoutParams(0,-2,1));
        nextWeek = rowIcon(header, R.drawable.ic_next, "Следующая неделя", false, () -> moveWeek(7));
        textAction(nextWeek);

        weekDays = new LinearLayout(this);
        calendar.addView(weekDays, new LinearLayout.LayoutParams(-1,-2));
        bindWeek();

        var searchLine = new LinearLayout(this);
        searchLine.setGravity(Gravity.CENTER_VERTICAL);
        body.addView(searchLine);
        var searchField = column();
        searchLine.addView(searchField, new LinearLayout.LayoutParams(0,-2,1));
        journalInput = field(searchField, "Поиск тренировки или упражнения", 80, TEXT);
        ((LinearLayout.LayoutParams) journalInput.getLayoutParams()).bottomMargin = 0;
        journalInput.setSingleLine(true);
        journalInput.setText(model.journalSearch);
        var clear = rowIcon(searchLine, R.drawable.ic_clear, "Очистить поиск", false,
                () -> journalInput.setText(""));
        clear.setVisibility(model.journalSearch.isEmpty() ? View.GONE : View.VISIBLE);
        allDates = new CheckBox(this);
        allDates.setText("Искать по всем датам");
        allDates.setTextColor(ink);
        allDates.setMinHeight(dp(48));
        allDates.setChecked(model.searchAllDates);
        allDates.setVisibility(model.journalSearch.trim().isEmpty() ? View.GONE : View.VISIBLE);
        body.addView(allDates);
        allDates.setOnCheckedChangeListener((button, enabled) -> {
            model.searchAllDates = enabled;
            model.journalPage = 0;
            observeWorkouts();
        });
        journalInput.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                model.journalSearch = s.toString();
                boolean empty = model.journalSearch.trim().isEmpty();
                allDates.setVisibility(empty ? View.GONE : View.VISIBLE);
                clear.setVisibility(s.length() == 0 ? View.GONE : View.VISIBLE);
                if (empty) allDates.setChecked(false);
                model.journalPage = 0;
                journalHandler.removeCallbacks(runJournalSearch);
                journalHandler.postDelayed(runJournalSearch, 220);
            }
            public void afterTextChanged(Editable s) {}
        });

        iconButton(action(body, "Новая тренировка", true, this::newWorkout), R.drawable.ic_add);
        space(body, 8);
        list = column();
        body.addView(list);
        observeWorkouts();
    }

    private void moveWeek(int delta) {
        var target = JournalQuery.plusDays(model.journalDay, delta);
        var today = JournalQuery.startOfDay(Calendar.getInstance());
        selectJournalDay(target.after(today) ? today : target);
    }

    private void selectJournalDay(Calendar day) {
        model.journalDay.setTimeInMillis(JournalQuery.startOfDay(day).getTimeInMillis());
        model.journalPage = 0;
        if (allDates.isChecked()) allDates.setChecked(false);
        else observeWorkouts();
        bindWeek();
    }

    private void bindWeek() {
        if (weekDates != null) weekDates.removeObservers(this);
        Calendar monday = JournalQuery.monday(model.journalDay);
        Calendar nextMonday = JournalQuery.plusDays(monday, 7);
        Calendar today = JournalQuery.startOfDay(Calendar.getInstance());
        selectedDate.setText(date(model.journalDay.getTimeInMillis(), "d MMMM yyyy"));
        selectedDate.setContentDescription("Выбрать дату, "
                + date(model.journalDay.getTimeInMillis(), "d MMMM yyyy"));
        nextWeek.setEnabled(!nextMonday.after(today));
        renderWeek(monday, today, java.util.Collections.emptySet());
        weekDates = model.data.workoutDates(monday.getTimeInMillis(), nextMonday.getTimeInMillis());
        weekDates.observe(this, dates -> {
            var marked = new java.util.HashSet<Long>();
            for (long millis : dates) {
                var day = Calendar.getInstance();
                day.setTimeInMillis(millis);
                marked.add(JournalQuery.startOfDay(day).getTimeInMillis());
            }
            renderWeek(monday, today, marked);
        });
    }

    private void renderWeek(Calendar monday, Calendar today, java.util.Set<Long> marked) {
        weekDays.removeAllViews();
        for (int i = 0; i < 7; i++) {
            Calendar day = JournalQuery.plusDays(monday, i);
            long millis = day.getTimeInMillis();
            boolean active = millis == model.journalDay.getTimeInMillis();
            boolean enabled = !day.after(today);
            boolean hasWorkouts = marked.contains(millis);
            var tile = column();
            tile.setGravity(Gravity.CENTER);
            tile.setPadding(0, dp(8), 0, dp(8));
            tile.setMinimumHeight(dp(64));
            tile.setBackground(new android.graphics.drawable.RippleDrawable(
                    android.content.res.ColorStateList.valueOf(tint),
                    round(active ? accent : surface, 14), null));
            int color = active ? onAccent : enabled ? ink : muted;
            var weekday = label(tile, date(millis, "EE"), 12, color, false);
            var number = label(tile, String.valueOf(day.get(Calendar.DAY_OF_MONTH)), 17, color, true);
            weekday.setGravity(Gravity.CENTER);
            number.setGravity(Gravity.CENTER);
            weekday.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            number.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            space(tile, 4);
            var dot = new View(this);
            dot.setBackground(round(active ? onAccent : accent, 4));
            dot.setVisibility(hasWorkouts ? View.VISIBLE : View.INVISIBLE);
            tile.addView(dot, new LinearLayout.LayoutParams(dp(5), dp(5)));
            tile.setContentDescription(date(millis, "EEEE, d MMMM yyyy")
                    + (hasWorkouts ? ", есть тренировки" : ""));
            tile.setSelected(active);
            if (enabled) {
                tile.setOnClickListener(view -> selectJournalDay(day));
                tile.setFocusable(true);
            }
            tile.setEnabled(enabled);
            tile.setAlpha(enabled ? 1f : .65f);
            weekDays.addView(tile, new LinearLayout.LayoutParams(0,-1,1));
        }
    }

    private void observeWorkouts() {
        if (tab != 0) return;
        journalHandler.removeCallbacks(runJournalSearch);
        if (rows != null) rows.removeObservers(this);
        String pattern = JournalQuery.pattern(model.journalSearch);
        boolean acrossDates = model.searchAllDates && !pattern.isEmpty();
        long start = acrossDates ? Long.MIN_VALUE : model.journalDay.getTimeInMillis();
        long end = acrossDates ? Long.MAX_VALUE : JournalQuery.plusDays(model.journalDay, 1).getTimeInMillis();
        var source = model.data.sessions(start, end, pattern, WORKOUTS_PER_PAGE + 1,
                model.journalPage * WORKOUTS_PER_PAGE);
        rows = source;
        source.observe(this, this::renderWorkoutList);
    }

    private void renderWorkoutList(List<TrainingStore.Session> all) {
        list.removeAllViews();
        if (all.isEmpty() && model.journalPage > 0) {
            model.journalPage--;
            observeWorkouts();
            return;
        }
        boolean searching = !model.journalSearch.trim().isEmpty();
        if (all.isEmpty()) {
            var empty = card(list, true);
            label(empty, searching ? "Ничего не найдено" : "В этот день тренировок нет", 20, ink, true);
            space(empty, 8);
            label(empty, searching ? "Попробуйте изменить запрос или выбрать другой день."
                    : "Выберите дату с отметкой в календаре или добавьте тренировку.", 15, muted, false);
            return;
        }
        boolean more = all.size() > WORKOUTS_PER_PAGE;
        if (model.journalPage > 0 || more) journalPagination(more);
        section(list, model.searchAllDates && searching ? "Результаты по всем датам" : "Тренировки за день");
        for (int i = 0; i < Math.min(all.size(), WORKOUTS_PER_PAGE); i++) {
            var session = all.get(i);
            var group = group(list);
            var header = row(group, false);
            int totalSets = 0;
            for (var exercise : session.exercises) totalSets += exercise.sets;
            var heading = rowCopy(header, R.drawable.ic_weights, session.workout.title,
                    date(session.workout.date, model.searchAllDates && searching ? "d MMMM yyyy" : "d MMMM") + "  ·  Упр. " + session.exercises.size());
            space(heading, 5);
            label(heading, "Подходы  " + totalSets, 13, accent, true);
            boolean expanded = Boolean.TRUE.equals(model.workoutExpanded.getOrDefault(session.workout.id, i == 0 || searching));
            textAction(rowIcon(header, R.drawable.ic_delete, "Удалить тренировку: " + session.workout.title,
                    false, () -> confirm("Удалить тренировку?", session.workout.title,
                            "Все упражнения этой тренировки будут удалены из журнала.",
                            () -> model.removeWorkout(session.workout.id))));
            var toggle = rowIcon(header, expanded ? R.drawable.ic_collapse : R.drawable.ic_expand,
                    "Упражнения: " + session.workout.title, false, () -> {});
            var exercises = column();
            group.addView(exercises);
            exercises.setVisibility(expanded ? View.VISIBLE : View.GONE);
            toggle.setSelected(expanded);
            toggle.setOnClickListener(view -> {
                boolean show = exercises.getVisibility() != View.VISIBLE;
                model.workoutExpanded.put(session.workout.id, show);
                exercises.setVisibility(show ? View.VISIBLE : View.GONE);
                toggle.setIconResource(show ? R.drawable.ic_collapse : R.drawable.ic_expand);
                toggle.setSelected(show);
            });
            session.exercises.sort(java.util.Comparator.comparingLong(exercise -> exercise.id));
            for (var exercise : session.exercises) {
                var entry = row(exercises, true);
                var contents = column();
                entry.addView(contents, new LinearLayout.LayoutParams(0,-2,1));
                label(contents, exercise.name, 16, ink, true);
                space(contents, 5);
                label(contents, exercise.sets + " × " + exercise.reps + "  ·  " + (exercise.grams == 0
                        ? "без доп. веса" : mass(exercise.grams) + " кг"), 14, muted, false);
                textAction(rowIcon(entry, R.drawable.ic_delete, "Удалить упражнение " + exercise.name,
                        false, () -> confirm("Удалить упражнение?", exercise.name,
                                "Это упражнение будет удалено из тренировки.",
                                () -> model.removeExercise(exercise.id))));
            }

            var footer = row(exercises, true);
            var add = iconButton(button("Добавить упражнение", false, () -> newExercise(session.workout)),
                    R.drawable.ic_add);
            textAction(add);
            footer.addView(add, new LinearLayout.LayoutParams(-1,-2));
        }
    }

    private void journalPagination(boolean more) {
        var navigation = new LinearLayout(this);
        navigation.setGravity(Gravity.CENTER_VERTICAL);
        list.addView(navigation, new LinearLayout.LayoutParams(-1,-2));
        var previous = rowIcon(navigation, R.drawable.ic_previous, "Предыдущая страница", false,
                () -> changeJournalPage(-1));
        previous.setEnabled(model.journalPage > 0);
        var page = new TextView(this);
        page.setText("Страница " + (model.journalPage + 1));
        page.setTextColor(muted);
        page.setGravity(Gravity.CENTER);
        navigation.addView(page, new LinearLayout.LayoutParams(0,-2,1));
        var next = rowIcon(navigation, R.drawable.ic_next, "Следующая страница", false,
                () -> changeJournalPage(1));
        next.setEnabled(more);
    }

    private void changeJournalPage(int delta) {
        model.journalPage += delta;
        observeWorkouts();
    }

    private void newWorkout() {
        var content = dialogBody();
        fieldLabel(content, "Название");
        EditText title = field(content, "Название тренировки", 80, TEXT);
        insetField(title);
        title.setSingleLine(true);
        title.setText("Тренировка");
        title.selectAll();
        var when = (Calendar) model.journalDay.clone();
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
            if (!model.journalSearch.isEmpty()) journalInput.setText("");
            selectJournalDay(when);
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
        page("ИИ-тренер", "Техника и нагрузка", true);
        body.setGravity(Gravity.BOTTOM);
        list = column();
        body.addView(list, new LinearLayout.LayoutParams(-1,-2));

        composer = column();
        composer.setBackground(round(surface, 22));
        composer.setPadding(dp(10),dp(6),dp(10),dp(10));
        var placement = new LinearLayout.LayoutParams(-1,-2);
        placement.setMargins(dp(16), dp(4), dp(16), 0);
        root.addView(composer, root.indexOfChild(navigation), placement);

        journalContext = new Switch(this);
        journalContext.setText("Учитывать журнал тренировок");
        journalContext.setTextColor(ink);
        journalContext.setTextSize(14);
        journalContext.setPadding(dp(4), 0, dp(4), 0);
        journalContext.setMinHeight(dp(48));
        journalContext.setChecked(model.includeHistory);
        journalContext.setOnCheckedChangeListener((button, checked) -> {
            model.includeHistory = checked;
            model.saveDraft();
        });
        composer.addView(journalContext, new LinearLayout.LayoutParams(-1,-2));

        var inputRow = new LinearLayout(this);
        inputRow.setGravity(Gravity.BOTTOM);
        composer.addView(inputRow, new LinearLayout.LayoutParams(-1,-2));
        var inputColumn = column();
        inputRow.addView(inputColumn, new LinearLayout.LayoutParams(0,-2,1));
        question = field(inputColumn, "Сообщение тренеру", 800,
                TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        insetField(question);
        question.setMaxLines(4);
        question.setText(model.draft);
        var inputMargins = (LinearLayout.LayoutParams)question.getLayoutParams();
        inputMargins.bottomMargin = 0;

        send = rowIcon(inputRow, R.drawable.ic_send, "Отправить вопрос", true, () -> {
            var keyboard = (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            keyboard.hideSoftInputFromWindow(question.getWindowToken(), 0);
            question.clearFocus();
            followNextReply = true;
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
        coachFeedback = new LinearLayout(this);
        coachFeedback.setPadding(dp(4),dp(8),dp(4),0);
        coachFeedback.setGravity(Gravity.CENTER_VERTICAL);
        composer.addView(coachFeedback);
        progress = new ProgressBar(this);
        progress.setContentDescription("Ожидаем ответ тренера");
        var indicator = new LinearLayout.LayoutParams(dp(18),dp(18));
        indicator.setMarginEnd(dp(8));
        coachFeedback.addView(progress, indicator);
        status = new TextView(this);
        status.setTextSize(13);
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        coachFeedback.addView(status, new LinearLayout.LayoutParams(0,-2,1));
        renderCoachState(model.coach.getValue());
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
        journalContext.setEnabled(!state.loading());
        send.setEnabled(!state.loading() && !model.draft.trim().isEmpty());
        send.setContentDescription(state.error() == null ? "Отправить вопрос" : "Повторить запрос");
        send.setIconResource(state.error() == null ? R.drawable.ic_send : R.drawable.ic_retry);
        if (state.error() != null) followNextReply = false;
        progress.setVisibility(state.loading() ? View.VISIBLE : View.GONE);
        coachFeedback.setVisibility(state.loading() || state.error() != null ? View.VISIBLE : View.GONE);
        status.setTextColor(state.error() == null ? muted : danger);
        status.setText(state.loading() ? "Тренер готовит ответ…" : state.error());
    }

    private void observeChat() {
        if (rows != null) rows.removeObservers(this);
        var source = model.data.chat(model.chatLimit + 1);
        rows = source;
        source.observe(this, all -> {
            var renderedList = list;
            int oldHeight = list.getHeight();
            int oldScroll = scroll.getScrollY();
            boolean follow = followNextReply || !scroll.canScrollVertically(1) || oldHeight == 0;
            boolean older = loadingOlder;
            if (!older) followNextReply = false;
            loadingOlder = false;
            list.removeAllViews();
            if (all.isEmpty()) {
                var welcome = card(list, false);
                detail(welcome, R.drawable.ic_spark, "С чего начнём?", accent);
                space(welcome, 8);
                label(welcome, "Спросите о технике упражнения или нагрузке на следующей тренировке.",
                        15, muted, false);
            }
            if (all.size() > model.chatLimit) {
                textAction(action(list, "Более ранние сообщения", false, () -> {
                    loadingOlder = true;
                    model.chatLimit += 10;
                    observeChat();
                }));
            }
            for (int i = Math.min(model.chatLimit, all.size()) - 1; i >= 0; i--) {
                var pair = all.get(i);
                var holder = new FrameLayout(this);
                list.addView(holder, new LinearLayout.LayoutParams(-1,-2));
                var user = column();
                user.setBackground(round(tint, 18));
                user.setPadding(dp(14),dp(10),dp(14),dp(10));
                var right = new FrameLayout.LayoutParams(-2,-2,Gravity.END);
                right.setMarginStart(dp(40));
                holder.addView(user, right);
                var questionText = label(user, pair.question, 16, ink, false);
                questionText.setMaxWidth(Math.max(dp(150), getResources().getDisplayMetrics().widthPixels - dp(110)));
                space(list, 12);
                var reply = card(list, false);
                detail(reply, R.drawable.ic_spark, "Рекомендация ИИ", accent);
                space(reply, 8);
                label(reply, pair.answer, 16, ink, false);
                if (pair.nextTitle != null) iconButton(
                        action(reply, "Запланировать · " + pair.nextMinutes + " мин", false,
                                () -> plan(pair.nextTitle, pair.nextMinutes)), R.drawable.ic_calendar);
                space(list, 8);
            }
            list.post(() -> {
                if (tab != 1 || list != renderedList) return;
                if (older) scroll.scrollTo(0, oldScroll + renderedList.getHeight() - oldHeight);
                else if (follow) scroll.scrollTo(0, body.getHeight());
            });
        });
    }

    private void planning() {
        page("Календарь", "План следующей тренировки");
        var group = group(body);
        rowCopy(row(group, false), R.drawable.ic_calendar, "Следующая тренировка",
                "Выберите дату, время и длительность");
        rowCopy(row(group, true), R.drawable.ic_clock, "Напоминание",
                "Настраивается при сохранении в календаре");
        iconButton(action(body, "Запланировать тренировку", true, () -> plan("Тренировка", 45)),
                R.drawable.ic_calendar);
        textAction(iconButton(action(body, "Открыть системный календарь", false, this::openCalendar),
                R.drawable.ic_calendar));
    }

    private void openCalendar() {
        var uri = ContentUris.withAppendedId(CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build(),
                System.currentTimeMillis());
        try { startActivity(new Intent(Intent.ACTION_VIEW, uri)); }
        catch (ActivityNotFoundException | SecurityException unavailable) {
            toast("Системный календарь недоступен");
        }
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
