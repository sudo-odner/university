package com.example.lab4.presentation.editor;

import android.net.Uri;
import android.content.Intent;
import android.graphics.Rect;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.lifecycle.ViewModelProvider;
import com.bumptech.glide.Glide;
import com.example.lab4.domain.model.Recipe;
import com.example.lab4.presentation.common.Ui;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputLayout;
import java.io.File;

public class EditorActivity extends AppCompatActivity {
    private Uri selected, cameraUri;
    private EditText title, category, minutes, ingredients, steps;
    private TextInputLayout titleBox, categoryBox, minutesBox, ingredientsBox, stepsBox;
    private ImageView preview;
    private TextView photoHint;
    private ProgressBar progress;
    private MaterialButton save;
    private ActivityResultLauncher<PickVisualMediaRequest> picker;
    private ActivityResultLauncher<Uri> camera;
    private File cameraFile;
    private File selectedCameraFile;
    private Uri persistedPhoto;
    private ScrollView scroll;
    private EditorViewModel model;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        model = new ViewModelProvider(this).get(EditorViewModel.class);
        picker = registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
            if (uri == null) return;
            replacePhoto(uri, null);
            try {
                getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                persistedPhoto = uri;
            } catch (SecurityException ignored) {
                // Some providers offer only the temporary grant.
            }
        });
        camera = registerForActivityResult(new ActivityResultContracts.TakePicture(), ok -> {
            File capture = cameraFile;
            Uri captureUri = cameraUri;
            cameraFile = null;
            cameraUri = null;
            if (ok && capture != null && capture.length() > 0 && captureUri != null) {
                replacePhoto(captureUri, capture);
            } else if (capture != null) {
                capture.delete();
                if (ok) Toast.makeText(this, "Камера не сохранила фотографию", Toast.LENGTH_LONG).show();
            }
        });
        FrameLayout surface = new FrameLayout(this);
        surface.setBackgroundColor(Ui.CREAM);
        Ui.fitSystemBars(getWindow(), surface, false);
        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        surface.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout root = Ui.column(this);
        root.setFocusableInTouchMode(true);
        scroll.addView(root);
        MaterialButton back = Ui.backButton(this); root.addView(back, new LinearLayout.LayoutParams(-2, Ui.dp(this, 52))); back.setOnClickListener(v -> finish());
        Ui.space(root, 20); root.addView(Ui.heading(this, "Новый рецепт", 34));
        Ui.space(root, 26);
        root.addView(Ui.text(this, "Фотография блюда", 20, true)); Ui.space(root, 10);
        LinearLayout photoCard = new LinearLayout(this); photoCard.setOrientation(LinearLayout.VERTICAL); photoCard.setGravity(Gravity.CENTER);
        photoCard.setBackground(Ui.rounded(this, Ui.SAND, 20)); photoCard.setClipToOutline(true);
        preview = new ImageView(this); preview.setScaleType(ImageView.ScaleType.CENTER_CROP); preview.setVisibility(View.GONE);
        photoCard.addView(preview, new LinearLayout.LayoutParams(-1, Ui.dp(this, 210)));
        photoHint = Ui.muted(this, "Добавьте снимок готового блюда", 16); photoHint.setGravity(Gravity.CENTER);
        photoCard.addView(photoHint, new LinearLayout.LayoutParams(-1, Ui.dp(this, 210))); root.addView(photoCard);
        Ui.space(root, 10);
        LinearLayout photoActions = new LinearLayout(this); root.addView(photoActions);
        MaterialButton gallery = Ui.secondary(this, "Из галереи"); photoActions.addView(gallery, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams cameraParams = new LinearLayout.LayoutParams(0, -2, 1); cameraParams.leftMargin=Ui.dp(this, 8);
        MaterialButton take = Ui.secondary(this, "Снять фото"); photoActions.addView(take, cameraParams);
        gallery.setOnClickListener(v -> picker.launch(new PickVisualMediaRequest.Builder().setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE).build()));
        take.setOnClickListener(v -> {
            try { cameraFile = File.createTempFile("camera_", ".jpg", getCacheDir());
                cameraUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", cameraFile); camera.launch(cameraUri);
            } catch (Exception error) {
                if (cameraFile != null) cameraFile.delete();
                cameraFile = null;
                cameraUri = null;
                Toast.makeText(this, "Не удалось открыть камеру", Toast.LENGTH_LONG).show();
            }
        });
        Ui.space(root, 28); root.addView(Ui.text(this, "Основное", 20, true)); Ui.space(root, 12);
        titleBox = field(root, "Название блюда", "Например, паста с томатами", false); title = titleBox.getEditText();
        categoryBox = field(root, "Категория", "Завтрак, обед, ужин…", false); category = categoryBox.getEditText();
        minutesBox = field(root, "Время приготовления", "Минуты", false); minutes = minutesBox.getEditText(); minutes.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        Ui.space(root, 18); root.addView(Ui.text(this, "Как приготовить", 20, true)); Ui.space(root, 12);
        ingredientsBox = field(root, "Ингредиенты", "Каждый ингредиент с новой строки", true); ingredients = ingredientsBox.getEditText();
        stepsBox = field(root, "Пошаговое описание", "Опишите последовательность действий", true); steps = stepsBox.getEditText();
        EditText[] fields = {title, category, minutes, ingredients, steps};
        String[] keys = {"title", "category", "minutes", "ingredients", "steps"};
        int[] limits = {120, 60, 10, 10000, 10000};
        for (int i = 0; i < fields.length; i++) {
            fields[i].setFilters(new android.text.InputFilter[]{
                    new android.text.InputFilter.LengthFilter(limits[i])
            });
        }
        if (state != null) {
            selected = state.getParcelable("photo");
            persistedPhoto = state.getParcelable("persistedPhoto");
            cameraUri = state.getParcelable("cameraUri");
            cameraFile = restoreFile(state, "cameraFile");
            selectedCameraFile = restoreFile(state, "selectedCameraFile");
            for (int i = 0; i < fields.length; i++) fields[i].setText(state.getString(keys[i], ""));
            renderPhoto();
            scroll.post(() -> scroll.scrollTo(0, state.getInt("scroll")));
        }
        Ui.space(root, 12);
        progress = new ProgressBar(this);
        progress.setVisibility(View.GONE);
        LinearLayout.LayoutParams spinner = new LinearLayout.LayoutParams(Ui.dp(this, 32), Ui.dp(this, 32));
        spinner.gravity = Gravity.CENTER;
        root.addView(progress, spinner);
        TextView saveError = Ui.text(this, "", 14, false);
        saveError.setTextColor(Ui.ACCENT);
        saveError.setVisibility(View.GONE);
        root.addView(saveError);
        save = Ui.button(this, "Сохранить рецепт");
        root.addView(save, new LinearLayout.LayoutParams(-1, -2));
        save.setOnClickListener(v -> save());
        setContentView(surface);
        root.requestFocus();
        model.saving.observe(this, result -> {
            boolean working = result == EditorViewModel.SAVING;
            progress.setVisibility(working ? View.VISIBLE : View.GONE);
            save.setText(working ? "Сохраняем фото…" : "Сохранить рецепт");
            save.setEnabled(!working);
            gallery.setEnabled(!working);
            take.setEnabled(!working);
            for (EditText field : fields) field.setEnabled(!working);
            if (result == EditorViewModel.SAVED) {
                finish();
            } else {
                boolean failed = result != null && !working;
                saveError.setVisibility(failed ? View.VISIBLE : View.GONE);
                if (failed) saveError.setText(result);
            }
        });
    }

    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putString("title", title.getText().toString());
        state.putString("category", category.getText().toString());
        state.putString("minutes", minutes.getText().toString());
        state.putString("ingredients", ingredients.getText().toString());
        state.putString("steps", steps.getText().toString());
        state.putParcelable("photo", selected);
        state.putParcelable("persistedPhoto", persistedPhoto);
        state.putParcelable("cameraUri", cameraUri);
        if (cameraFile != null) state.putString("cameraFile", cameraFile.getAbsolutePath());
        if (selectedCameraFile != null) state.putString("selectedCameraFile", selectedCameraFile.getAbsolutePath());
        state.putInt("scroll", scroll.getScrollY());
    }

    private File restoreFile(Bundle state, String key) {
        String path = state.getString(key);
        return path == null ? null : new File(path);
    }

    private TextInputLayout field(LinearLayout root, String label, String hint, boolean multiline) {
        TextView caption = Ui.text(this, label, 15, true); root.addView(caption); Ui.space(root, 7);
        TextInputLayout box = new TextInputLayout(this);
        box.setHintEnabled(false);
        box.setBoxBackgroundMode(TextInputLayout.BOX_BACKGROUND_NONE);
        EditText input = new com.google.android.material.textfield.TextInputEditText(this);
        input.setTextSize(16); input.setHint(hint); input.setSingleLine(!multiline);
        input.setId(View.generateViewId());
        input.setSaveEnabled(false);
        caption.setLabelFor(input.getId());
        GradientDrawable focused = Ui.rounded(this, Color.WHITE, 14);
        focused.setStroke(Ui.dp(this, 1), Ui.ACCENT);
        StateListDrawable background = new StateListDrawable();
        background.addState(new int[]{android.R.attr.state_focused}, focused);
        background.addState(new int[0], Ui.rounded(this, Color.WHITE, 14));
        input.setBackground(background);
        input.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14));
        if (multiline) { input.setMinLines(3); input.setMaxLines(7); input.setGravity(Gravity.TOP); }
        else input.setMinHeight(Ui.dp(this, 54));
        box.addView(input); LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin=Ui.dp(this, 18); root.addView(box, params); return box;
    }
    private void replacePhoto(Uri uri, File capture) {
        if (uri.equals(selected)) return;
        releaseSelectedPhoto();
        selected = uri;
        selectedCameraFile = capture;
        renderPhoto();
    }

    private void renderPhoto() {
        if (selected == null) return;
        photoHint.setVisibility(View.GONE);
        preview.setVisibility(View.VISIBLE);
        Glide.with(this).load(selected).centerCrop()
                .error(android.R.drawable.ic_menu_report_image).into(preview);
    }

    private void releaseSelectedPhoto() {
        if (selectedCameraFile != null) selectedCameraFile.delete();
        if (persistedPhoto != null) {
            try {
                getContentResolver().releasePersistableUriPermission(persistedPhoto, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            } catch (SecurityException ignored) {
                // The grant may have been revoked while the draft was open.
            }
        }
        selectedCameraFile = null;
        persistedPhoto = null;
    }

    @Override protected void onDestroy() {
        if (isFinishing()) {
            if (cameraFile != null) cameraFile.delete();
            if (model.saving.getValue() == EditorViewModel.SAVING) {
                model.discardSourceWhenFinished(selectedCameraFile, persistedPhoto);
            } else {
                releaseSelectedPhoto();
            }
        }
        super.onDestroy();
    }

    private boolean valid() {
        validateText(titleBox, "Укажите название");
        validateText(categoryBox, "Укажите категорию");
        minutesBox.setError(null);
        try {
            if (Integer.parseInt(minutes.getText().toString().trim()) <= 0) {
                minutesBox.setError("Введите число больше нуля");
            }
        } catch (NumberFormatException error) {
            minutesBox.setError("Введите целое число от 1 до " + Integer.MAX_VALUE);
        }
        validateText(ingredientsBox, "Добавьте ингредиенты");
        validateText(stepsBox, "Опишите приготовление");
        if (selected == null) {
            photoHint.setText("Добавьте фотографию блюда");
            photoHint.setTextColor(Ui.ACCENT);
            reveal(photoHint);
            androidx.core.view.WindowCompat.getInsetsController(getWindow(), scroll)
                    .hide(androidx.core.view.WindowInsetsCompat.Type.ime());
            return false;
        }
        for (TextInputLayout box : new TextInputLayout[]{titleBox, categoryBox, minutesBox, ingredientsBox, stepsBox}) {
            if (box.getError() != null) {
                box.getEditText().requestFocus();
                reveal(box);
                return false;
            }
        }
        return true;
    }

    private void validateText(TextInputLayout box, String error) {
        box.setError(box.getEditText().getText().toString().trim().isEmpty() ? error : null);
    }

    private void reveal(View target) {
        target.post(() -> target.requestRectangleOnScreen(new Rect(0, 0, target.getWidth(), target.getHeight())));
    }

    private void save() {
        if (!valid()) return;
        Recipe draft = new Recipe(0, title.getText().toString().trim(), category.getText().toString().trim(),
                Integer.parseInt(minutes.getText().toString().trim()), ingredients.getText().toString().trim(),
                steps.getText().toString().trim(), "", null);
        model.save(selected, draft);
    }
}
