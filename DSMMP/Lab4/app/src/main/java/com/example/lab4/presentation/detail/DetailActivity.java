package com.example.lab4.presentation.detail;

import android.Manifest;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import com.bumptech.glide.Glide;
import com.example.lab4.domain.model.Recipe;
import com.example.lab4.presentation.common.AppGraph;
import com.example.lab4.presentation.common.Ui;
import com.example.lab4.presentation.photo.PhotoActivity;
import java.io.File;
import java.util.Calendar;

public class DetailActivity extends AppCompatActivity {
    private long id;
    private Recipe recipe;
    private Button calendarButton, deleteButton;
    private boolean busy, openCalendarOnLoad;
    private ScrollView scroll;
    private int scrollPosition;
    private ActivityResultLauncher<String[]> permissionRequest;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state); id = getIntent().getLongExtra("id", -1);
        scrollPosition = state == null ? 0 : state.getInt("scroll");
        permissionRequest = registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
            if (hasCalendarPermission()) {
                if (recipe == null) openCalendarOnLoad = true;
                else pickDate();
            }
            else Toast.makeText(this, "Доступ к календарю отклонён. Рецепт доступен без него.", Toast.LENGTH_LONG).show();
        });
    }
    @Override protected void onResume() {
        super.onResume();
        loadRecipe();
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt("scroll", scroll == null ? scrollPosition : scroll.getScrollY());
    }

    private boolean visible() {
        return !isDestroyed() && !isFinishing();
    }

    private void loadRecipe() {
        if (busy) return;
        AppGraph.IO.execute(() -> {
            try {
                Recipe result = AppGraph.actions(this).get(id);
                runOnUiThread(() -> {
                    if (!visible()) return;
                    if (result == null) {
                        finish();
                        return;
                    }
                    recipe = result;
                    showRecipe();
                    if (openCalendarOnLoad) {
                        openCalendarOnLoad = false;
                        pickDate();
                    }
                });
            } catch (Exception error) {
                runOnUiThread(() -> {
                    if (!visible()) return;
                    new AlertDialog.Builder(this).setMessage("Не удалось открыть рецепт")
                            .setNegativeButton("Назад", (dialog, which) -> finish())
                            .setPositiveButton("Повторить", (dialog, which) -> loadRecipe()).show();
                });
            }
        });
    }

    private void showRecipe() {
        int offset = scroll == null ? scrollPosition : scroll.getScrollY();
        FrameLayout surface = new FrameLayout(this);
        surface.setBackgroundColor(Ui.CREAM);
        Ui.fitSystemBars(getWindow(), surface, false);
        scroll = new ScrollView(this);
        surface.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout root = Ui.column(this);
        scroll.addView(root);
        com.google.android.material.button.MaterialButton back = Ui.backButton(this);
        root.addView(back, new LinearLayout.LayoutParams(-2, Ui.dp(this, 52))); back.setOnClickListener(v -> finish()); Ui.space(root, 18);
        TextView category = Ui.muted(this, recipe.category, 14);
        category.setTextColor(Ui.ACCENT);
        root.addView(category);
        Ui.space(root, 4);
        root.addView(Ui.heading(this, recipe.title, 34));
        Ui.space(root, 6);
        root.addView(Ui.muted(this, "◷  " + recipe.minutes + " мин", 15));
        Ui.space(root, 14);
        File photo = new File(recipe.imagePath);
        ImageView image = new ImageView(this);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        image.setBackground(Ui.rounded(this, Ui.SAND, 22));
        image.setClipToOutline(true);
        root.addView(image, new LinearLayout.LayoutParams(-1, Ui.dp(this, 240)));
        Glide.with(this).load(photo).override(900, 900).centerCrop()
                .error(android.R.drawable.ic_menu_report_image).into(image);
        image.setContentDescription("Увеличить фотографию блюда");
        image.setOnClickListener(v -> {
            if (photo.isFile()) startActivity(new Intent(this, PhotoActivity.class).putExtra("path", recipe.imagePath));
            else Toast.makeText(this, "Фотография недоступна", Toast.LENGTH_LONG).show();
        });
        Ui.space(root, 26);
        section(root, "Ингредиенты", recipe.ingredients);
        Ui.space(root, 16);
        section(root, "Приготовление", recipe.steps);
        Ui.space(root, 28);
        root.addView(Ui.text(this, "План готовки", 20, true)); Ui.space(root, 7);
        root.addView(Ui.muted(this, recipe.calendarEventId == null
                ? "Добавьте блюдо в календарь и получите напоминание за час."
                : "Для этого рецепта уже есть событие. Можно выбрать новую дату.", 15));
        Ui.space(root, 13);
        calendarButton = Ui.button(this, recipe.calendarEventId == null ? "Запланировать готовку" : "Изменить дату готовки");
        root.addView(calendarButton, new LinearLayout.LayoutParams(-1, Ui.dp(this, 56)));
        calendarButton.setOnClickListener(v -> {
            if (hasCalendarPermission()) pickDate(); else permissionRequest.launch(new String[]{Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR});
        });
        Ui.space(root, 20);
        deleteButton = Ui.secondary(this, "Удалить рецепт");
        root.addView(deleteButton, new LinearLayout.LayoutParams(-1, -2));
        deleteButton.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle("Удалить рецепт?")
                .setMessage(recipe.calendarEventId == null ? "Фотография тоже будет удалена."
                        : "Фотография и связанное событие календаря тоже будут удалены.")
                .setNegativeButton("Отмена", null).setPositiveButton("Удалить", (d, w) -> deleteRecipe(false)).show());
        setContentView(surface);
        ScrollView current = scroll;
        current.post(() -> current.scrollTo(0, offset));
    }
    private void section(LinearLayout root, String heading, String body) {
        LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(Ui.dp(this, 18), Ui.dp(this, 17), Ui.dp(this, 18), Ui.dp(this, 18));
        card.setBackground(Ui.rounded(this, 0xffffffff, 20));
        card.addView(Ui.text(this, heading, 20, true)); Ui.space(card, 11);
        android.widget.TextView content = Ui.text(this, body, 16, false); content.setLineSpacing(Ui.dp(this, 4), 1f);
        card.addView(content); root.addView(card);
    }
    private boolean hasCalendarPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED;
    }
    private void pickDate() {
        if (recipe == null || busy) return;
        Calendar suggested = Calendar.getInstance();
        suggested.add(Calendar.HOUR_OF_DAY, 1);
        DatePickerDialog dateDialog = new DatePickerDialog(this, (picker, year, month, date) ->
                new TimePickerDialog(this, (timePicker, hour, minute) -> {
                    Calendar chosen = Calendar.getInstance();
                    chosen.clear();
                    chosen.setLenient(false);
                    chosen.set(year, month, date, hour, minute, 0);
                    try {
                        long time = chosen.getTimeInMillis();
                        if (time <= System.currentTimeMillis()) {
                            toast("Выберите будущее время");
                            return;
                        }
                        checkCalendar(chosen, time);
                    } catch (IllegalArgumentException error) {
                        toast("В это время часы переводятся. Выберите другое время.");
                    }
                }, suggested.get(Calendar.HOUR_OF_DAY), suggested.get(Calendar.MINUTE), true).show(),
                suggested.get(Calendar.YEAR), suggested.get(Calendar.MONTH), suggested.get(Calendar.DAY_OF_MONTH));
        dateDialog.getDatePicker().setMinDate(System.currentTimeMillis());
        dateDialog.show();
    }

    private void checkCalendar(Calendar chosen, long time) {
        setBusy(true);
        AppGraph.IO.execute(() -> {
            try {
                String conflict = AppGraph.actions(this).findCalendarConflict(id, time);
                runOnUiThread(() -> {
                    if (!visible()) return;
                    setBusy(false);
                    CheckBox weekly = new CheckBox(this);
                    weekly.setText("Повторять каждую неделю");
                    LinearLayout options = new LinearLayout(this);
                    options.setOrientation(LinearLayout.VERTICAL);
                    options.setPadding(Ui.dp(this, 24), 0, Ui.dp(this, 24), 0);
                    options.addView(weekly);
                    new AlertDialog.Builder(this).setTitle("План готовки")
                            .setMessage(recipe.title + "\n" + android.text.format.DateFormat.format("d MMMM yyyy, HH:mm", chosen)
                                    + "\nНапоминание за 1 час."
                                    + (conflict == null ? "" : "\n\nПересечение с событием «" + conflict + "»."))
                            .setView(options).setNegativeButton("Отмена", null)
                            .setPositiveButton(conflict == null ? "Запланировать" : "Всё равно запланировать",
                                    (dialog, which) -> schedule(time, weekly.isChecked())).show();
                });
            } catch (Exception error) {
                runOnUiThread(() -> reportError("Календарь", error));
            }
        });
    }

    private void schedule(long time, boolean weekly) {
        if (busy) return;
        setBusy(true);
        AppGraph.IO.execute(() -> {
            try {
                if (time <= System.currentTimeMillis()) throw new IllegalArgumentException("Выберите будущее время");
                AppGraph.actions(this).schedule(id, time, weekly);
                runOnUiThread(() -> {
                    if (!visible()) return;
                    setBusy(false);
                    toast("Готовка запланирована");
                    loadRecipe();
                });
            } catch (Exception error) {
                runOnUiThread(() -> reportError("Календарь", error));
            }
        });
    }

    private void deleteRecipe(boolean localOnly) {
        if (busy) return;
        if (!localOnly && recipe.calendarEventId != null && !hasCalendarPermission()) {
            new AlertDialog.Builder(this).setTitle("Календарь недоступен")
                    .setMessage("Для удаления события разрешите доступ к календарю в настройках. Можно удалить рецепт, сохранив событие.")
                    .setNegativeButton("Отмена", null)
                    .setNeutralButton("Настройки", (dialog, which) -> startActivity(new Intent(
                            android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            android.net.Uri.fromParts("package", getPackageName(), null))))
                    .setPositiveButton("Удалить рецепт", (dialog, which) -> deleteRecipe(true)).show();
            return;
        }
        setBusy(true);
        AppGraph.IO.execute(() -> {
            try {
                if (localOnly) AppGraph.actions(this).deleteLocal(id);
                else AppGraph.actions(this).delete(id);
                runOnUiThread(this::finish);
            } catch (Exception error) {
                runOnUiThread(() -> reportError("Не удалось удалить рецепт", error));
            }
        });
    }

    private void setBusy(boolean value) {
        busy = value;
        calendarButton.setEnabled(!value);
        deleteButton.setEnabled(!value);
    }

    private void reportError(String title, Exception error) {
        if (!visible()) return;
        setBusy(false);
        new AlertDialog.Builder(this).setTitle(title).setMessage(error.getMessage())
                .setPositiveButton("Закрыть", null).show();
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
