package com.example.lab4.presentation.catalog;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.ScrollView;
import android.widget.Button;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.example.lab4.R;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.lab4.domain.model.Recipe;
import com.example.lab4.presentation.common.AppGraph;
import com.example.lab4.presentation.common.Ui;
import com.example.lab4.presentation.detail.DetailActivity;
import com.example.lab4.presentation.editor.EditorActivity;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CatalogActivity extends AppCompatActivity {
    private RecipeAdapter adapter;
    private RecyclerView list;
    private LinearLayout empty;
    private TextView count, emptyTitle, emptyHint;
    private View emptyPanel;
    private Button emptyAction;
    private ExtendedFloatingActionButton add;
    private EditText search;
    private boolean gridMode, loaded;
    private com.google.android.material.button.MaterialButton layoutToggle;
    private List<Recipe> all = new ArrayList<>();
    private android.os.Parcelable scrollState;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        FrameLayout frame = new FrameLayout(this);
        frame.setBackgroundColor(Ui.CREAM);
        Ui.fitSystemBars(getWindow(), frame, false);
        LinearLayout root = Ui.column(this); frame.addView(root, new FrameLayout.LayoutParams(-1, -1));
        root.setFocusableInTouchMode(true);
        LinearLayout cover = new LinearLayout(this);
        cover.setOrientation(LinearLayout.VERTICAL);
        cover.setBackground(Ui.rounded(this, Ui.DARK, 24));
        cover.setPadding(Ui.dp(this, 20), Ui.dp(this, 14), Ui.dp(this, 20), Ui.dp(this, 15));
        TextView title = Ui.heading(this, "Книга рецептов", 34);
        title.setTextColor(Ui.ON_DARK);
        cover.addView(title);
        root.addView(cover);
        Ui.space(root, 12);
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            cover.setVisibility(insets.isVisible(WindowInsetsCompat.Type.ime()) ? View.GONE : View.VISIBLE);
            return insets;
        });
        search = new EditText(this); search.setSingleLine(true); search.setTextSize(16); search.setHint("Название или категория");
        search.setPadding(Ui.dp(this, 18), 0, Ui.dp(this, 18), 0);
        search.setBackground(Ui.rounded(this, 0xffffffff, 16)); search.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_search, 0, 0, 0);
        search.setCompoundDrawablePadding(Ui.dp(this, 10)); root.addView(search, new LinearLayout.LayoutParams(-1, Ui.dp(this, 54)));
        Ui.space(root, 12);
        LinearLayout heading = new LinearLayout(this); heading.setGravity(Gravity.CENTER_VERTICAL);
        TextView label = Ui.text(this, "Коллекция", 22, true); heading.addView(label, new LinearLayout.LayoutParams(0, -2, 1));
        count = Ui.muted(this, "", 14); heading.addView(count);
        layoutToggle = new com.google.android.material.button.MaterialButton(this);
        layoutToggle.setAllCaps(false); layoutToggle.setTextSize(14);
        layoutToggle.setLetterSpacing(0); layoutToggle.setStateListAnimator(null); layoutToggle.setTextColor(Ui.ACCENT);
        layoutToggle.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Ui.SAND));
        layoutToggle.setCornerRadius(Ui.dp(this, 14)); layoutToggle.setInsetTop(0); layoutToggle.setInsetBottom(0);
        layoutToggle.setContentDescription("Переключить список и сетку");
        LinearLayout.LayoutParams toggleParams = new LinearLayout.LayoutParams(Ui.dp(this, 88), Ui.dp(this, 48));
        toggleParams.leftMargin = Ui.dp(this, 12); heading.addView(layoutToggle, toggleParams);
        layoutToggle.setOnClickListener(v -> setGridMode(!gridMode));
        root.addView(heading); Ui.space(root, 8);
        FrameLayout content = new FrameLayout(this); root.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));
        list = new RecyclerView(this);
        gridMode = getPreferences(MODE_PRIVATE).getBoolean("grid", false);
        list.setLayoutManager(gridMode ? new GridLayoutManager(this, gridColumns()) : new LinearLayoutManager(this)); list.setClipToPadding(false);
        list.setPadding(0, 0, 0, Ui.dp(this, 84));
        adapter = new RecipeAdapter(id -> startActivity(new Intent(this, DetailActivity.class).putExtra("id", id)));
        list.setAdapter(adapter); adapter.setGridMode(gridMode);
        layoutToggle.setText(gridMode ? "Список" : "Сетка"); content.addView(list, new FrameLayout.LayoutParams(-1, -1));
        ScrollView emptyScroll = new ScrollView(this);
        emptyScroll.setFillViewport(false);
        empty = new LinearLayout(this);
        empty.setOrientation(LinearLayout.VERTICAL);
        empty.setGravity(Gravity.CENTER);
        empty.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16));
        empty.setBackground(Ui.rounded(this, Ui.SAND, 24));
        emptyTitle = Ui.heading(this, "Загрузка рецептов…", 23);
        emptyTitle.setGravity(Gravity.CENTER);
        empty.addView(emptyTitle);
        Ui.space(empty, 6);
        emptyHint = Ui.muted(this, "", 15);
        emptyHint.setGravity(Gravity.CENTER);
        empty.addView(emptyHint);
        Ui.space(empty, 8);
        emptyAction = Ui.button(this, "Добавить рецепт");
        empty.addView(emptyAction);
        emptyAction.setVisibility(View.GONE);
        emptyScroll.addView(empty);
        emptyPanel = emptyScroll;
        content.addView(emptyPanel, new FrameLayout.LayoutParams(-1, -2, Gravity.TOP));
        add = new ExtendedFloatingActionButton(this); add.setText("Новый рецепт"); add.setIconResource(android.R.drawable.ic_input_add);
        add.setIconTint(android.content.res.ColorStateList.valueOf(Ui.ON_DARK));
        add.setVisibility(View.GONE);
        add.setTextColor(0xffffffff); add.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Ui.ACCENT));
        FrameLayout.LayoutParams fab = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.END);
        fab.setMargins(0, 0, Ui.dp(this, 20), Ui.dp(this, 20)); frame.addView(add, fab); add.setOnClickListener(v -> openEditor());
        setContentView(frame);
        root.requestFocus();
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                scrollState = null;
                showFiltered();
            }
            public void afterTextChanged(Editable s) { }
        });
        if (state != null) {
            search.setText(state.getString("query", ""));
            scrollState = state.getParcelable("scroll");
        }
    }
    private int gridColumns() {
        int width = getResources().getConfiguration().screenWidthDp;
        return Math.max(1, Math.min(4, (width - 40) / 140));
    }

    private void setGridMode(boolean value) {
        gridMode = value; getPreferences(MODE_PRIVATE).edit().putBoolean("grid", value).apply();
        int position = ((LinearLayoutManager)list.getLayoutManager()).findFirstVisibleItemPosition();
        list.setLayoutManager(value ? new GridLayoutManager(this, gridColumns()) : new LinearLayoutManager(this));
        adapter.setGridMode(value); layoutToggle.setText(value ? "Список" : "Сетка");
        list.getLayoutManager().scrollToPosition(Math.max(0, position));
    }
    private void openEditor() { startActivity(new Intent(this, EditorActivity.class)); }
    private void showFiltered() {
        if (!loaded) return;
        String q = search.getText().toString().trim().toLowerCase(Locale.ROOT);
        List<Recipe> filtered = new ArrayList<>();
        for (Recipe r : all) if (r.title.toLowerCase(Locale.ROOT).contains(q) || r.category.toLowerCase(Locale.ROOT).contains(q)) filtered.add(r);
        adapter.submitList(filtered, () -> {
            if (scrollState != null && !filtered.isEmpty()) {
                list.getLayoutManager().onRestoreInstanceState(scrollState);
                scrollState = null;
            }
        });
        boolean searching = !q.isEmpty();
        count.setText(searching ? filtered.size() + " из " + all.size() : String.valueOf(all.size()));
        count.setVisibility(all.isEmpty() ? View.GONE : View.VISIBLE);
        layoutToggle.setVisibility(all.isEmpty() ? View.GONE : View.VISIBLE);
        emptyPanel.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
        add.setVisibility(filtered.isEmpty() ? View.GONE : View.VISIBLE);
        emptyTitle.setText(searching ? "Ничего не найдено" : "Пока нет рецептов");
        emptyHint.setText(searching ? "Измените название или категорию." : "Сохраните фото блюда, ингредиенты и шаги приготовления.");
        emptyAction.setVisibility(View.VISIBLE);
        emptyAction.setText(searching ? "Очистить поиск" : "Добавить рецепт");
        emptyAction.setOnClickListener(v -> {
            if (searching) {
                search.setText("");
                search.clearFocus();
                androidx.core.view.WindowCompat.getInsetsController(getWindow(), search)
                        .hide(androidx.core.view.WindowInsetsCompat.Type.ime());
            } else openEditor();
        });
    }
    @Override protected void onResume() {
        super.onResume();
        loadRecipes();
    }

    private void loadRecipes() {
        AppGraph.IO.execute(() -> {
            try {
                List<Recipe> recipes = AppGraph.actions(this).all();
                runOnUiThread(() -> {
                    if (isDestroyed() || isFinishing()) return;
                    all = recipes;
                    loaded = true;
                    showFiltered();
                });
            } catch (Exception error) {
                runOnUiThread(() -> {
                    if (isDestroyed() || isFinishing()) return;
                    loaded = false;
                    adapter.submitList(java.util.Collections.emptyList());
                    count.setText("");
                    add.setVisibility(View.GONE);
                    emptyPanel.setVisibility(View.VISIBLE);
                    emptyTitle.setText("Не удалось открыть рецепты");
                    emptyHint.setText("");
                    emptyAction.setVisibility(View.VISIBLE);
                    emptyAction.setText("Повторить");
                    emptyAction.setOnClickListener(v -> loadRecipes());
                });
            }
        });
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out); out.putParcelable("scroll", list.getLayoutManager().onSaveInstanceState()); out.putString("query", search.getText().toString());
    }
}
