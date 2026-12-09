package com.example.lab6;

import android.content.Intent;
import android.os.Build;
import android.provider.CalendarContract;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.*;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class MainActivity extends Screen {
    private static final String[] CATEGORIES = {"Здоровье","Учёба","Спорт","Дом","Другое"};
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable refresh = this::bindList;
    private HabitModel model;
    private long today;
    private LinearLayout list;
    private com.google.android.material.button.MaterialButton filterToggle, demoButton;
    private boolean showingDemo;
    private LiveData<?> listSource, streakSource, chartSource;
    private List<HabitStore.Progress> progress;
    private Map<Long, HabitModel.Streak> streaks = Collections.emptyMap();

    private long photoHabit, photoDay, photoTimestamp;

    private final androidx.activity.result.ActivityResultLauncher<PickVisualMediaRequest> photoPicker =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri == null || photoHabit == 0) return;
                long id = photoHabit, day = photoDay, stamp = photoTimestamp;
                photoHabit = 0;
                var app = getApplicationContext();
                var data = model.personalStore.data;
                HabitStore.IO.execute(() -> {
                    String result;
                    synchronized (CleanupWorker.LOCK) {
                        try {
                            if (!Objects.equals(data.markTimestamp(id, day), stamp))
                                result = "Отметка уже удалена";
                            else {
                                new MarkPhotos(app).save(app, uri, id, day, stamp);
                                result = "Фото сохранено в отметке";
                            }
                        } catch (Exception failure) {
                            result = "Не удалось сохранить фото. Выберите изображение до 12 МБ.";
                        }
                    }
                    model.message.postValue(result);
                });
            });

    private final androidx.activity.result.ActivityResultLauncher<String> permission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> open(2));
    private final androidx.activity.result.ActivityResultLauncher<String> export =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("text/csv"), uri -> {
                if (uri == null) return;
                var app = getApplicationContext();
                HabitStore.IO.execute(() -> {
                    try {
                        var rows = model.personalStore.data.export();
                        try (var out = app.getContentResolver().openOutputStream(uri);
                             var writer = new OutputStreamWriter(Objects.requireNonNull(out), StandardCharsets.UTF_8)) {
                            writer.write("\uFEFFДата,Привычка,Категория\r\n");
                            for (var item : rows)
                                writer.write(Days.iso(item.day) + "," + csv(item.name) + "," + csv(item.category) + "\r\n");
                        }
                        runOnUiThread(() -> {
                            toast("История сохранена");
                            var share = new Intent(Intent.ACTION_SEND).setType("text/csv")
                                    .putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                            share.setClipData(android.content.ClipData.newUri(getContentResolver(), "История", uri));
                            startActivity(Intent.createChooser(share, "Поделиться историей"));
                        });
                    } catch (Exception failure) { runOnUiThread(() -> toast("Не удалось записать CSV. Выберите другой файл.")); }
                });
            });

    private static String csv(String value) {
        if (!value.isEmpty() && "=+-@\t\r\n".indexOf(value.charAt(0)) >= 0) value = "'" + value;
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        model = new ViewModelProvider(this).get(HabitModel.class);
        if (state != null) {
            photoHabit = state.getLong("photoHabit");
            photoDay = state.getLong("photoDay");
            photoTimestamp = state.getLong("photoTimestamp");
        }
        model.message.observe(this, message -> {
            if (message != null) {
                toast(message);
                model.message.setValue(null);
            }
        });
        showingDemo = model.isDemo();
        model.demoMode.observe(this, enabled -> {
            if (enabled == showingDemo) return;
            showingDemo = enabled;
            tab = enabled ? 0 : 2;
            resetFilters();
            if (enabled) toast("Загружено 10 000 демонстрационных отметок");
        });
        model.demoLoading.observe(this, loading -> updateDemoButton(loading));
        open(getIntent().getBooleanExtra("settings", false) ? 2 : state == null ? 0 : state.getInt("tab"));
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putInt("tab", tab);
        state.putLong("photoHabit", photoHabit);
        state.putLong("photoDay", photoDay);
        state.putLong("photoTimestamp", photoTimestamp);
        super.onSaveInstanceState(state);
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (intent.getBooleanExtra("settings", false)) open(2);
    }

    @Override protected void onResume() {
        super.onResume();
        if (today != Days.today() || tab == 2) open(tab);
        handler.postDelayed(midnight, 15_000);
    }

    private final Runnable midnight = new Runnable() {
        @Override public void run() {
            if (today != Days.today()) open(tab);
            handler.postDelayed(this, 15_000);
        }
    };

    @Override protected void onPause() {
        super.onPause();
        handler.removeCallbacks(midnight);
    }

    @Override protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    @Override String[] tabs() { return new String[]{"Привычки","История","Хранение"}; }

    @Override int[] tabIcons() { return new int[]{R.drawable.ic_check, R.drawable.ic_history, R.drawable.ic_storage}; }

    @Override void open(int pageIndex) {
        handler.removeCallbacks(refresh);
        unbind(listSource);
        unbind(streakSource);
        unbind(chartSource);
        tab = pageIndex;
        filterToggle = null;
        demoButton = null;
        today = Days.today();
        if (tab == 2) {
            settings();
            return;
        }
        if (tab == 0) {
            page("Ритм", Days.display(today) + " · Трекер привычек");
            demoBanner();
            iconButton(action(body, "Новая привычка", true, this::addHabit), R.drawable.ic_add);
            space(body, 10);
            chart();
        } else {
            page("История", "Отметки выполнения, начиная с последних");
            demoBanner();
        }
        filters();
        list = column();
        body.addView(list);
        label(list, "Загружаем данные…", 15, muted, false);
        if (tab == 0) {
            progress = null;
            streaks = Collections.emptyMap();
            var source = model.store.data.days(today);
            streakSource = source;
            source.observe(this, rows -> {
                streaks = HabitModel.streaks(rows, today);
                if (progress != null) renderProgress();
            });
        }
        bindList();
    }

    private void unbind(LiveData<?> source) {
        if (source != null) source.removeObservers(this);
    }

    private void filters() {
        EditText search = field(body, "Поиск по названию", 80, android.text.InputType.TYPE_CLASS_TEXT);
        search.setSingleLine(true);
        search.setText(model.search);
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                model.search = s.toString();
                model.limit = 40;
                handler.removeCallbacks(refresh);
                handler.postDelayed(refresh, 250);
            }
            public void afterTextChanged(Editable s) {}
        });
        LinearLayout options = column();
        if (tab == 0) {
            var toggle = action(body, filterLabel(), false, () -> {
                model.filtersExpanded = !model.filtersExpanded;
                options.setVisibility(model.filtersExpanded ? View.VISIBLE : View.GONE);
            });
            iconButton(toggle, R.drawable.ic_filter);
            options.setVisibility(model.filtersExpanded ? View.VISIBLE : View.GONE);
            filterToggle = toggle;
        }
        body.addView(options);
        var categories = new ArrayList<String>();
        categories.add("Все категории");
        categories.addAll(Arrays.asList(CATEGORIES));
        chips(options, categories.toArray(new String[0]), model.category.isEmpty() ? 0 : categories.indexOf(model.category), i -> {
            model.category = i == 0 ? "" : categories.get(i);
            model.limit = 40;
            updateFilterLabel();
            bindList();
        });
        if (tab == 0) chips(options, new String[]{"Все","Сделано","Осталось"}, model.status, i -> {
            model.status = i;
            updateFilterLabel();
            bindList();
        });
        action(options, "Сбросить фильтры", false, this::resetFilters);
        space(body, 8);
    }

    private String filterLabel() {
        var label = new StringBuilder("Фильтры");
        if (!model.category.isEmpty()) label.append(" · ").append(model.category);
        if (model.status != 0) label.append(model.status == 1 ? " · Сделано" : " · Осталось");
        return label.toString();
    }

    private void updateFilterLabel() {
        if (filterToggle != null) filterToggle.setText(filterLabel());
    }

    private void resetFilters() {
        model.search = "";
        model.category = "";
        model.status = 0;
        model.limit = 40;
        open(tab);
    }

    private void chips(LinearLayout parent, String[] values, int selected, java.util.function.IntConsumer pick) {
        ChipGroup group = new ChipGroup(this);
        group.setSingleSelection(true);
        group.setSelectionRequired(true);
        for (int i = 0; i < values.length; i++) {
            Chip chip = new Chip(this);
            chip.setId(View.generateViewId());
            chip.setText(values[i]);
            chip.setCheckable(true);
            chip.setEnsureMinTouchTargetSize(true);
            group.addView(chip);
            if (i == selected) group.check(chip.getId());
        }
        group.setOnCheckedStateChangeListener((g, ids) -> {
            if (!ids.isEmpty()) pick.accept(g.indexOfChild(g.findViewById(ids.get(0))));
        });
        parent.addView(group);
    }

    private void bindList() {
        handler.removeCallbacks(refresh);
        if (tab == 2) return;
        unbind(listSource);
        if (tab == 0) {
            var source = model.store.progress(today, model.period, model.search, model.category, model.status);
            listSource = source;
            source.observe(this, rows -> {
                progress = rows;
                renderProgress();
            });
        } else {
            var source = model.store.data.history(HabitRepository.pattern(model.search), model.category, model.limit + 1);
            listSource = source;
            source.observe(this, this::renderHistory);
        }
    }

    private void renderProgress() {
        list.removeAllViews();
        if (progress.isEmpty()) {
            empty("Здесь появятся ваши привычки", "Добавьте первую привычку, чтобы начать отслеживать серию.");
            return;
        }
        HabitStore.Progress leader = progress.get(0);
        if (leader.done > 0) {
            var feature = row(group(list), false);
            rowCopy(feature, R.drawable.ic_check, leader.name + " · " + percent(leader) + "%",
                    "Самая стабильная в этой выборке");
        }
        section(list, "Привычки  ·  " + progress.size());
        var group = group(list);
        boolean separated = false;
        for (var item : progress) {
            var row = row(group, separated);
            separated = true;
            HabitModel.Streak streak = streaks.get(item.id);
            var copy = rowCopy(row, R.drawable.ic_history, item.name,
                    item.category + "  ·  " + percent(item) + "% за " + model.period + " дн.");
            space(copy, 6);
            int current = streak == null ? 0 : streak.current;
            int best = streak == null ? 0 : streak.best;
            label(copy, "Серия " + current + "  ·  Рекорд " + best + " дн.", 13, muted, false);
            if (current > 1 && current == best && item.today == 1) {
                space(copy, 4);
                label(copy, "На уровне личного рекорда", 13, accent, true);
            }
            boolean done = item.today == 1;
            rowIcon(row, done ? R.drawable.ic_check : R.drawable.ic_circle,
                    (done ? "Выполнено сегодня" : "Отметить сегодня") + ": " + item.name,
                    done, () -> {
                        if (done) confirmUndo(item.id, item.name, today);
                        else model.mark(item.id, item.createdDay, today);
                    });
            textAction(rowIcon(row, R.drawable.ic_calendar, "Выбрать дату: " + item.name,
                    false, () -> pickDay(item)));
        }
    }

    private static long percent(HabitStore.Progress row) {
        return row.eligible == 0 ? 0 : Math.round(row.done * 100.0 / row.eligible);
    }

    private void renderHistory(List<HabitStore.History> rows) {
        list.removeAllViews();
        if (rows.isEmpty()) {
            empty("История пока пуста", "Отметьте выполнение в разделе «Привычки».");
            return;
        }
        long currentDay = Long.MIN_VALUE;
        LinearLayout group = null;
        for (int i = 0; i < Math.min(rows.size(), model.limit); i++) {
            var item = rows.get(i);
            boolean sameDay = currentDay == item.day;
            if (!sameDay) {
                currentDay = item.day;
                section(list, Days.display(currentDay));
                group = group(list);
            }
            var entry = row(group, sameDay);
            rowCopy(entry, R.drawable.ic_check, item.name, item.category);
            if (!model.isDemo())
                textAction(rowIcon(entry, R.drawable.ic_photo, "Фото отметки: " + item.name,
                        false, () -> showMarkPhoto(item)));
            textAction(rowIcon(entry, R.drawable.ic_undo, "Снять отметку: " + item.name,
                    false, () -> confirmUndo(item.habitId, item.name, item.day)));
        }
        if (rows.size() > model.limit) action(list, "Показать ещё", false, () -> {
            model.limit += 40;
            bindList();
        });
    }

    private void showMarkPhoto(HabitStore.History item) {
        var data = model.personalStore.data;
        var photos = new MarkPhotos(getApplicationContext());
        HabitStore.IO.execute(() -> {
            android.graphics.Bitmap bitmap;
            synchronized (CleanupWorker.LOCK) {
                bitmap = photos.load(item.habitId, item.day, item.recordedAt);
            }
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed() || tab != 1 || model.isDemo()) return;
                var content = dialogBody();
                label(content, item.name + " · " + Days.display(item.day), 15, muted, true);
                space(content, 12);
                if (bitmap == null) {
                    label(content, "К отметке пока нет фото.", 15, muted, false);
                } else {
                    var preview = new ImageView(this);
                    preview.setImageBitmap(bitmap);
                    preview.setContentDescription("Фото отметки");
                    preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
                    content.addView(preview, new LinearLayout.LayoutParams(-1, dp(240)));
                }
                panel(R.drawable.ic_photo, "Фото отметки", content, "Закрыть",
                        bitmap == null ? "Добавить фото" : "Заменить фото", false, () -> {
                            photoHabit = item.habitId;
                            photoDay = item.day;
                            photoTimestamp = item.recordedAt;
                            photoPicker.launch(new PickVisualMediaRequest.Builder()
                                    .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE).build());
                            return true;
                        });
            });
        });
    }

    private void empty(String title, String description) {
        boolean filtered = !model.search.trim().isEmpty() || !model.category.isEmpty() || (tab == 0 && model.status != 0);
        var block = card(list, true);
        label(block, filtered ? "Ничего не найдено" : title, 20, ink, true);
        label(block, filtered ? "Измените запрос или сбросьте фильтры." : description, 15, muted, false);
        if (filtered) action(block, "Сбросить", false, this::resetFilters);
    }

    private void chart() {
        var block = card(body, false);
        var total = label(block, "—", 30, ink, true);
        space(block, 4);
        label(block, "Отметки за последние 7 дней", 14, muted, false);
        space(block, 8);
        var chart = new WeekChart(this, accent, muted);
        block.addView(chart, new LinearLayout.LayoutParams(-1, dp(91)));
        chips(body, new String[]{"7 дней","30 дней","90 дней"}, model.period == 7 ? 0 : model.period == 30 ? 1 : 2, i -> {
            model.period = new int[]{7,30,90}[i];
            bindList();
        });
        var source = model.store.data.dynamics(today-6, today);
        chartSource = source;
        source.observe(this, rows -> {
            int sum = 0;
            for (var day : rows) sum += day.total;
            total.setText(Integer.toString(sum));
            chart.setDays(today, rows);
        });
    }

    private void addHabit() {
        var content = dialogBody();
        fieldLabel(content, "Название");
        var name = field(content, "Например, прогулка", 80, android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        name.setSingleLine(true);
        insetField(name);
        fieldLabel(content, "Категория");
        int[] selected = {Math.max(0, Arrays.asList(CATEGORIES).indexOf(model.lastCategory))};
        chips(content, CATEGORIES, selected[0], i -> selected[0] = i);
        panel(R.drawable.ic_add, "Новая привычка", content, "Отмена", "Добавить", false, () -> {
            String value = name.getText().toString().trim();
            if (value.isEmpty()) {
                name.setError("Введите название");
                name.requestFocus();
                return false;
            }
            model.create(value, CATEGORIES[selected[0]], Days.today());
            resetFilters();
            return true;
        });
    }

    private void pickDay(HabitStore.Progress habit) {
        long latest = Days.today();
        if (habit.createdDay > latest) {
            toast("Проверьте дату устройства. Она раньше даты создания привычки.");
            return;
        }
        var now = Days.calendar(latest);
        var content = dialogBody();
        label(content, habit.name, 17, accent, true);
        var picker = new DayGrid(this, now, Days.calendar(habit.createdDay), now);
        content.addView(picker);
        if (!model.isDemo()) textAction(action(content, "Напомнить о привычке завтра", false,
                () -> planReminder(habit.name)));
        panel(R.drawable.ic_calendar, "Отметка за день", content, "Отмена", "Отметить", false, () -> {
            Calendar chosen = picker.selection();
            Calendar utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
            utc.clear();
            utc.set(chosen.get(Calendar.YEAR), chosen.get(Calendar.MONTH), chosen.get(Calendar.DAY_OF_MONTH));
            model.mark(habit.id, habit.createdDay, utc.getTimeInMillis()/86_400_000L);
            return true;
        });
    }

    private void planReminder(String habit) {
        var when = Calendar.getInstance();
        when.add(Calendar.DAY_OF_YEAR, 1);
        when.set(Calendar.HOUR_OF_DAY, 9);
        when.set(Calendar.MINUTE, 0);
        when.set(Calendar.SECOND, 0);
        when.set(Calendar.MILLISECOND, 0);
        long start = when.getTimeInMillis();
        var content = dialogBody();
        detail(content, R.drawable.ic_bell, habit, ink);
        space(content, 8);
        label(content, Days.display(Days.today() + 1) + " · 09:00", 16, accent, true);
        space(content, 8);
        label(content, "В календаре можно изменить время, выбрать напоминание и сохранить событие.",
                14, muted, false);
        var error = label(content, "", 14, danger, true);
        panel(R.drawable.ic_calendar, "Напоминание о привычке", content, "Отмена", "Открыть календарь", false, () -> {
            if (start <= System.currentTimeMillis()) {
                error.setText("Предложенное время прошло. Откройте форму заново.");
                return false;
            }
            var intent = new Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)
                    .putExtra(CalendarContract.Events.TITLE, habit)
                    .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start)
                    .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, start + 15 * 60_000L)
                    .putExtra(CalendarContract.Events.HAS_ALARM, true);
            try {
                startActivity(intent);
                return true;
            } catch (android.content.ActivityNotFoundException | SecurityException unavailable) {
                error.setText("Приложение календаря недоступно");
                return false;
            }
        });
    }

    private void confirmUndo(long id, String name, long day) {
        var content = dialogBody();
        var recap = card(content, true);
        label(recap, name, 18, ink, true);
        space(recap, 8);
        detail(recap, R.drawable.ic_calendar, Days.display(day), muted);
        panel(R.drawable.ic_undo, "Снять отметку?", content, "Оставить", "Снять отметку", true, () -> {
            model.undo(id, day);
            return true;
        });
    }

    private void retention(int current) {
        int[] values = {0, 30, 90, 365};
        int[] selection = {Math.max(0, Arrays.binarySearch(values, current))};
        var content = dialogBody();
        var options = column();
        content.addView(options);
        space(content, 12);
        var explanation = card(content, true);
        var summary = detail(explanation, R.drawable.ic_alert, retentionSummary(current), ink);
        chips(options, new String[]{"Бессрочно", "30 дней", "90 дней", "365 дней"}, selection[0], i -> {
            selection[0] = i;
            summary.setText(retentionSummary(values[i]));
        });
        panel(R.drawable.ic_storage, "Срок хранения", content, "Отмена", "Сохранить", false, () -> {
            int value = values[selection[0]];
            if (current != value) CleanupWorker.setDays(this, value);
            open(2);
            return true;
        });
    }

    private String retentionSummary(int days) {
        if (days == 0) return "Автоочистка выключена. Все отметки остаются в истории.";
        return "Отметки старше срока могут быть удалены. Предупреждение придёт минимум за сутки.";
    }

    private void demoBanner() {
        if (!model.isDemo()) return;
        var banner = row(group(body), false);
        rowCopy(banner, R.drawable.ic_history, "Демонстрационные данные", null);
        var exit = button("Выйти", false, model::leaveDemo);
        exit.setContentDescription("Выйти из деморежима");
        banner.addView(exit, new LinearLayout.LayoutParams(-2,-2));
    }

    private void updateDemoButton(boolean loading) {
        if (demoButton == null) return;
        demoButton.setText(loading ? "Загружаем отметки…" : "Загрузить 10 000 отметок");
        demoButton.setEnabled(!loading);
    }

    private void settings() {
        if (model.isDemo()) {
            page("Хранение", "Настройки личной истории доступны после выхода из деморежима");
            demoBanner();
            return;
        }
        page("Хранение", "История хранится на этом устройстве");
        section(body, "Демонстрация");
        var demo = card(body, false);
        label(demo, "10 000 отметок", 23, ink, true);
        space(demo, 6);
        label(demo, "20 привычек в пяти категориях", 14, muted, false);
        demoButton = iconButton(action(demo, "Загрузить 10 000 отметок", true, model::enterDemo), R.drawable.ic_history);
        updateDemoButton(Boolean.TRUE.equals(model.demoLoading.getValue()));

        var prefs = CleanupWorker.prefs(this);
        int days = prefs.getInt("days", 0);
        section(body, "Автоочистка");
        var settings = group(body);
        var retention = row(settings, false);
        rowCopy(retention, R.drawable.ic_storage, "Срок хранения",
                days == 0 ? "Бессрочно" : days + " дней");
        rowLink(retention, R.drawable.ic_arrow_right, "Изменить срок", () -> retention(days));

        boolean notifications = CleanupWorker.canNotify(this);
        var notice = row(settings, true);
        rowCopy(notice, R.drawable.ic_bell, "Уведомления", notifications ? "Включены" : "Отключены");
        rowLink(notice, R.drawable.ic_arrow_right, "Настроить уведомления", () -> {
            if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                permission.launch(android.Manifest.permission.POST_NOTIFICATIONS);
            } else {
                startActivity(new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, getPackageName()));
            }
        });
        long pending = prefs.getLong("cutoff", Long.MIN_VALUE);
        String status = pending == Long.MIN_VALUE
                ? "Предупреждение придёт минимум за сутки. Без уведомлений автоочистка приостановлена."
                : "Объявлено удаление отметок раньше " + Days.display(pending);
        label(body, status, 13, muted, false);
        space(body, 8);

        section(body, "Резервная копия");
        var archive = card(body, false);
        label(archive, "Экспорт истории", 17, ink, true);
        space(archive, 6);
        label(archive, "В CSV попадут все сохранённые отметки.", 14, muted, false);
        iconButton(action(archive, "Сохранить и поделиться CSV", false,
                () -> export.launch("rhythm-" + Days.iso(today) + ".csv")), R.drawable.ic_download);
    }
}
