package com.example.lab6;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.*;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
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
    private com.google.android.material.button.MaterialButton filterToggle;
    private LiveData<?> listSource, streakSource, chartSource;
    private List<HabitStore.Progress> progress;
    private Map<Long, HabitModel.Streak> streaks = Collections.emptyMap();

    private final androidx.activity.result.ActivityResultLauncher<String> permission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> open(2));
    private final androidx.activity.result.ActivityResultLauncher<String> export =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("text/csv"), uri -> {
                if (uri == null) return;
                var app = getApplicationContext();
                HabitStore.IO.execute(() -> {
                    try {
                        var rows = model.store.data.export();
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
        model.message.observe(this, message -> {
            if (message != null) {
                toast(message);
                model.message.setValue(null);
            }
        });
        open(getIntent().getBooleanExtra("settings", false) ? 2 : state == null ? 0 : state.getInt("tab"));
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        state.putInt("tab", tab);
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

    @Override void open(int pageIndex) {
        handler.removeCallbacks(refresh);
        unbind(listSource);
        unbind(streakSource);
        unbind(chartSource);
        tab = pageIndex;
        filterToggle = null;
        today = Days.today();
        if (tab == 2) {
            settings();
            return;
        }
        if (tab == 0) {
            page("Ритм", Days.display(today) + " · Трекер привычек");
            action(body, "+ Новая привычка", true, this::addHabit);
            space(body, 10);
            chart();
        } else {
            page("История", "Отметки выполнения, начиная с последних");
        }
        filters();
        list = column();
        body.addView(list);
        label(list, "Загружаем данные…", 15, muted, false);
        if (tab == 0) {
            progress = null;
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
            toggle.setContentDescription("Показать или скрыть фильтры");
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
            var feature = card(list, true);
            label(feature, "Самая стабильная в этой выборке", 13, muted, true);
            label(feature, leader.name + " · " + percent(leader) + "%", 22, accent, true);
        }
        for (var item : progress) {
            var block = card(list, item.today == 1);
            label(block, item.name, 21, ink, true);
            label(block, item.category + " · " + percent(item) + "% за " + model.period + " дн.", 14, muted, false);
            HabitModel.Streak streak = streaks.get(item.id);
            if (streak != null) {
                label(block, "Серия " + streak.current + " · Рекорд " + streak.best + " дн.", 15, ink, true);
                if (streak.current > 1 && streak.current == streak.best && item.today == 1)
                    label(block, "Вы на уровне личного рекорда", 14, accent, true);
            } else label(block, "Серия 0 · Рекорд 0 дн.", 15, ink, true);
            if (item.today == 0)
                action(block, "Отметить сегодня", true, () -> model.mark(item.id, item.createdDay, today));
            else
                action(block, "Сегодня выполнено · снять отметку", false, () -> confirmUndo(item.id, today));
            action(block, "Выбрать дату", false, () -> pickDay(item));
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
        for (int i = 0; i < Math.min(rows.size(), model.limit); i++) {
            var row = rows.get(i);
            var block = card(list, false);
            label(block, row.name, 18, ink, true);
            label(block, Days.display(row.day) + " · " + row.category, 14, muted, false);
            action(block, "Снять отметку", false, () -> confirmUndo(row.habitId, row.day));
        }
        if (rows.size() > model.limit) action(list, "Показать ещё", false, () -> {
            model.limit += 40;
            bindList();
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
        var block = card(body, true);
        label(block, "Отметки за последние 7 дней", 19, ink, true);
        var chart = new WeekChart(this, accent, muted);
        block.addView(chart, new LinearLayout.LayoutParams(-1, dp(91)));
        chips(body, new String[]{"7 дней","30 дней","90 дней"}, model.period == 7 ? 0 : model.period == 30 ? 1 : 2, i -> {
            model.period = new int[]{7,30,90}[i];
            bindList();
        });
        var source = model.store.data.dynamics(today-6, today);
        chartSource = source;
        source.observe(this, rows -> chart.setDays(today, rows));
    }

    private void addHabit() {
        var content = dialogBody();
        EditText name = field(content, "Название привычки", 80, android.text.InputType.TYPE_CLASS_TEXT);
        label(content, "Категория", 14, muted, true);
        Spinner spinner = new Spinner(this);
        spinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, CATEGORIES));
        spinner.setSelection(Math.max(0, Arrays.asList(CATEGORIES).indexOf(model.lastCategory)));
        content.addView(spinner, new LinearLayout.LayoutParams(-1,dp(48)));
        dialog("Новая привычка", content, "Добавить", () -> {
            String value = name.getText().toString().trim();
            if (value.isEmpty()) {
                name.setError("Введите название");
                return false;
            }
            model.create(value, spinner.getSelectedItem().toString(), Days.today());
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
        var date = new DatePickerDialog(this, (view, y, m, d) -> {
            Calendar utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
            utc.clear();
            utc.set(y,m,d);
            model.mark(habit.id, habit.createdDay, utc.getTimeInMillis()/86_400_000L);
        }, now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH));
        date.getDatePicker().setMinDate(Days.calendar(habit.createdDay).getTimeInMillis());
        date.getDatePicker().setMaxDate(now.getTimeInMillis());
        date.show();
    }

    private void confirmUndo(long id, long day) {
        new MaterialAlertDialogBuilder(this).setTitle("Снять отметку?")
                .setMessage("Дата выполнения · " + Days.display(day))
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Снять", (dialog, which) -> model.undo(id, day)).show();
    }

    private void settings() {
        page("Хранение", "История хранится на этом устройстве");
        var prefs = CleanupWorker.prefs(this);
        int days = prefs.getInt("days", 0);
        var block = card(body, true);
        label(block, "Автоочистка отметок", 22, ink, true);
        label(block, days == 0 ? "Выключена · отметки хранятся бессрочно" : "Текущий срок · " + days + " дней", 16, accent, true);
        label(block, "Перед удалением придёт уведомление минимум за сутки. При отключённых уведомлениях очистка приостановлена. Привычки сохранятся, серии и проценты пересчитаются.", 15, muted, false);
        long pending = prefs.getLong("cutoff", Long.MIN_VALUE);
        if (pending != Long.MIN_VALUE)
            label(block, "Объявлено удаление отметок раньше " + Days.display(pending), 15, ink, true);
        if (!CleanupWorker.canNotify(this)) {
            label(block, "Уведомления об очистке отключены", 15, ink, true);
            action(block, "Настроить уведомления", false, () -> {
                if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                        != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    permission.launch(android.Manifest.permission.POST_NOTIFICATIONS);
                } else {
                    startActivity(new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, getPackageName()));
                }
            });
        }
        action(block, "Изменить срок", true, () -> new MaterialAlertDialogBuilder(this)
                .setTitle("Сколько хранить отметки?")
                .setItems(new String[]{"Бессрочно","30 дней","90 дней","365 дней"}, (dialog, i) -> {
                    int value = new int[]{0,30,90,365}[i];
                    if (value == 0) {
                        CleanupWorker.setDays(this, 0);
                        open(2);
                    } else new MaterialAlertDialogBuilder(this).setTitle("Хранить " + value + " дней?")
                            .setMessage("Могут быть удалены старые отметки. До удаления можно выключить очистку или сохранить историю в CSV.")
                            .setNegativeButton("Отмена", null)
                            .setPositiveButton("Включить", (d, w) -> {
                                CleanupWorker.setDays(this, value);
                                open(2);
                            }).show();
                }).show());
        var archive = card(body, false);
        label(archive, "Резервная копия истории", 20, ink, true);
        label(archive, "CSV содержит даты, названия и категории всех сохранённых отметок.", 15, muted, false);
        action(archive, "Сохранить и поделиться CSV", false, () -> export.launch("rhythm-" + Days.iso(today) + ".csv"));
    }
}
