package com.example.lab7;

import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputFilter;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

abstract class Screen extends AppCompatActivity {
    LinearLayout root, body, navigation;
    ScrollView scroll;
    int ink, muted, paper, surface, accent, tint, onAccent;
    int tab;
    abstract void open(int page);
    abstract String[] tabs();

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        boolean night = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        ink = Color.parseColor(night ? "#F1F1F5" : "#202530");
        muted = Color.parseColor(night ? "#BFC3CC" : "#505B69");
        paper = Color.parseColor(night ? "#171926" : "#F2F3FA");
        surface = Color.parseColor(night ? "#222538" : "#FFFFFF");
        accent = Color.parseColor(night ? "#BFC1FF" : "#454A91");
        tint = Color.parseColor(night ? "#333656" : "#E5E6FA");
        onAccent = night ? paper : Color.WHITE;
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        root = column();
        root.setBackgroundColor(paper);
        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        body = column();
        body.setPadding(dp(20),dp(18),dp(20),dp(20));
        scroll.addView(body);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        navigation = new LinearLayout(this);
        navigation.setPadding(dp(10),dp(4),dp(10),dp(4));
        navigation.setBackgroundColor(surface);
        root.addView(navigation, new LinearLayout.LayoutParams(-1,-2));
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            var safe = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            var ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            v.setPadding(safe.left, safe.top, safe.right, Math.max(safe.bottom, ime.bottom));
            navigation.setVisibility(ime.bottom > safe.bottom ? View.GONE : View.VISIBLE);
            return insets;
        });
        setContentView(root);
    }

    void page(String title, String subtitle) {
        body.removeAllViews();
        navigation.removeAllViews();
        label(body, title, 32, ink, true);
        label(body, subtitle, 15, muted, false);
        space(body, 18);
        String[] labels = tabs();
        for (int i = 0; i < labels.length; i++) {
            int page = i;
            MaterialButton item = button(labels[i], i == tab, () -> open(page));
            item.setTextSize(13);
            item.setPadding(dp(4),0,dp(4),0);
            item.setSelected(i == tab);
            navigation.addView(item, new LinearLayout.LayoutParams(0,-2,1));
        }
        scroll.scrollTo(0, 0);
    }

    int dp(float value) { return Math.round(value * getResources().getDisplayMetrics().density); }

    LinearLayout column() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        return layout;
    }

    LinearLayout card(LinearLayout parent, boolean highlighted) {
        LinearLayout layout = column();
        layout.setBackground(round(highlighted ? tint : surface, 20));
        layout.setPadding(dp(16),dp(13),dp(16),dp(13));
        var params = new LinearLayout.LayoutParams(-1,-2);
        params.bottomMargin = dp(10);
        parent.addView(layout, params);
        return layout;
    }

    GradientDrawable round(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        return drawable;
    }

    TextView label(LinearLayout parent, String value, int size, int color, boolean bold) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextSize(size);
        text.setTextColor(color);
        if (bold) text.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        parent.addView(text, new LinearLayout.LayoutParams(-1,-2));
        return text;
    }

    void space(LinearLayout parent, int amount) {
        parent.addView(new View(this), new LinearLayout.LayoutParams(1, dp(amount)));
    }

    MaterialButton button(String text, boolean filled, Runnable action) {
        MaterialButton button = new MaterialButton(this, null,
                com.google.android.material.R.attr.borderlessButtonStyle);
        button.setText(text);
        button.setAllCaps(false);
        button.setMinHeight(dp(48));
        button.setMinimumHeight(dp(48));
        button.setCornerRadius(dp(16));
        int[][] states = {{-android.R.attr.state_enabled}, {}};
        button.setBackgroundTintList(new ColorStateList(states, new int[]{surface, filled ? accent : tint}));
        button.setTextColor(new ColorStateList(states, new int[]{muted, filled ? onAccent : accent}));
        button.setOnClickListener(v -> action.run());
        return button;
    }

    MaterialButton action(LinearLayout parent, String title, boolean filled, Runnable click) {
        MaterialButton button = button(title, filled, click);
        parent.addView(button, new LinearLayout.LayoutParams(-1,-2));
        return button;
    }

    EditText field(LinearLayout parent, String hint, int maxLength, int type) {
        EditText input = new EditText(this);
        input.setHint(hint);
        input.setTextColor(ink);
        input.setHintTextColor(muted);
        input.setInputType(type);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(maxLength)});
        input.setBackground(round(surface, 12));
        input.setPadding(dp(13),dp(11),dp(13),dp(11));
        input.setMinHeight(dp(48));
        var params = new LinearLayout.LayoutParams(-1,-2);
        params.bottomMargin = dp(8);
        parent.addView(input,params);
        return input;
    }

    LinearLayout dialogBody() {
        LinearLayout content = column();
        content.setPadding(dp(20),dp(8),dp(20),dp(12));
        return content;
    }

    void dialog(String title, LinearLayout content, String positive,
                java.util.function.BooleanSupplier save) {
        ScrollView wrapper = new ScrollView(this);
        wrapper.addView(content);
        var dialog = new MaterialAlertDialogBuilder(this).setTitle(title)
                .setView(wrapper).setNegativeButton("Отмена", null)
                .setPositiveButton(positive, null).create();
        dialog.setOnShowListener(v -> dialog.getButton(-1).setOnClickListener(b -> {
            if (save.getAsBoolean()) dialog.dismiss();
        }));
        dialog.show();
    }

    void toast(String message) { Toast.makeText(this, message, Toast.LENGTH_LONG).show(); }
}
