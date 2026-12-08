package com.example.lab7;

import android.app.Dialog;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputFilter;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;

abstract class Screen extends AppCompatActivity {
    LinearLayout root, body, navigation;
    ScrollView scroll;
    int ink, muted, paper, surface, accent, tint, onAccent, danger, onDanger;
    int tab;
    private final java.util.ArrayList<Dialog> activePanels = new java.util.ArrayList<>();
    abstract void open(int page);
    abstract String[] tabs();
    abstract int[] tabIcons();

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
        danger = Color.parseColor(night ? "#FFB4AB" : "#9A352C");
        onDanger = night ? paper : Color.WHITE;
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
        navigation.setPadding(dp(10),dp(5),dp(10),dp(5));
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
            item.setIconResource(tabIcons()[i]);
            item.setIconGravity(MaterialButton.ICON_GRAVITY_TEXT_TOP);
            item.setIconTint(ColorStateList.valueOf(i == tab ? onAccent : accent));
            item.setIconSize(dp(19));
            item.setIconPadding(dp(3));
            item.setTextSize(12);
            item.setPadding(dp(4),0,dp(4),0);
            item.setSelected(i == tab);
            var params = new LinearLayout.LayoutParams(0,-2,1);
            params.setMargins(dp(2), 0, dp(2), 0);
            navigation.addView(item, params);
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
        text.setLineSpacing(dp(2), 1);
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
        button.setLetterSpacing(0.01f);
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

    MaterialButton iconButton(MaterialButton button, int resource) {
        button.setIconResource(resource);
        button.setIconSize(dp(19));
        button.setIconGravity(MaterialButton.ICON_GRAVITY_TEXT_START);
        button.setIconTint(button.getTextColors());
        return button;
    }

    LinearLayout dialogBody() { return column(); }

    void insetField(EditText input) {
        var idle = round(paper, 13);
        var focused = round(paper, 13);
        focused.setStroke(dp(2), accent);
        var states = new android.graphics.drawable.StateListDrawable();
        states.addState(new int[]{android.R.attr.state_focused}, focused);
        states.addState(new int[]{}, idle);
        input.setBackground(states);
    }

    TextView detail(LinearLayout parent, int resource, String text, int color) {
        var caption = label(parent, text, 15, color, false);
        var icon = androidx.appcompat.content.res.AppCompatResources.getDrawable(this, resource);
        if (icon != null) {
            icon.mutate().setTint(color);
            icon.setBounds(0,0,dp(20),dp(20));
            caption.setCompoundDrawablesRelative(icon, null, null, null);
            caption.setCompoundDrawablePadding(dp(10));
        }
        return caption;
    }

    Dialog panel(int icon, String title, LinearLayout content, String secondary, String positive,
                 boolean destructive, java.util.function.BooleanSupplier save) {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        var wrapper = new ScrollView(this);
        wrapper.setBackground(round(surface, 24));
        wrapper.setClipToOutline(true);
        var inner = column();
        inner.setPadding(dp(22),dp(20),dp(22),dp(14));
        inner.setFocusableInTouchMode(true);
        wrapper.addView(inner);

        var badge = new ImageView(this);
        badge.setImageResource(icon);
        badge.setColorFilter(destructive ? danger : accent);
        badge.setPadding(dp(10), dp(10), dp(10), dp(10));
        badge.setBackground(round(paper, 14));
        inner.addView(badge, new LinearLayout.LayoutParams(dp(44), dp(44)));
        space(inner, 9);
        var heading = label(inner, title, 25, ink, true);
        ViewCompat.setAccessibilityHeading(heading, true);
        space(inner, 13);
        inner.addView(content, new LinearLayout.LayoutParams(-1,-2));
        space(inner, 10);

        var primary = action(inner, positive, true, () -> {
            if (save.getAsBoolean()) dialog.dismiss();
        });
        if (destructive) {
            primary.setBackgroundTintList(ColorStateList.valueOf(danger));
            primary.setTextColor(onDanger);
        }
        var cancel = action(inner, secondary, false, dialog::dismiss);
        cancel.setBackgroundTintList(ColorStateList.valueOf(surface));
        ViewCompat.setAccessibilityPaneTitle(wrapper, title);
        dialog.setContentView(wrapper);
        afterPanelDismiss(dialog, () -> {});
        dialog.show();
        activePanels.add(dialog);
        var window = dialog.getWindow();
        window.setBackgroundDrawableResource(android.R.color.transparent);
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        window.setDimAmount(0.48f);
        window.setGravity(Gravity.CENTER);
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                | WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        int width = Math.min(dp(480), getResources().getDisplayMetrics().widthPixels - dp(28));
        window.setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);
        inner.requestFocus();
        return dialog;
    }

    void afterPanelDismiss(Dialog dialog, Runnable callback) {
        dialog.setOnDismissListener(d -> {
            activePanels.remove(dialog);
            callback.run();
        });
    }

    @Override protected void onDestroy() {
        for (Dialog panel : new java.util.ArrayList<>(activePanels)) panel.dismiss();
        if (feedback != null) feedback.dismiss();
        super.onDestroy();
    }

    private Snackbar feedback;

    void toast(String message) {
        if (feedback != null) feedback.dismiss();
        feedback = Snackbar.make(root, message, Snackbar.LENGTH_LONG);
        if (navigation.getVisibility() == View.VISIBLE) feedback.setAnchorView(navigation);
        feedback.setBackgroundTint(ink).setTextColor(paper).show();
    }
}
