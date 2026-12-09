package com.example.lab4.presentation.common;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.Window;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.example.lab4.R;
import com.google.android.material.button.MaterialButton;

public final class Ui {
    public static final int INK = 0xFF30241E;
    public static final int MUTED = 0xFF6D554A;
    public static final int ACCENT = 0xFF8A3627;
    public static final int CREAM = 0xFFFFF8EF;
    public static final int SAND = 0xFFF3E4D5;
    public static final int DARK = 0xFF4A231D;
    public static final int ON_DARK = 0xFFFFF4E5;

    public static void fitSystemBars(Window window, View surface, boolean dark) {
        WindowCompat.setDecorFitsSystemWindows(window, false);
        window.setStatusBarColor(Color.TRANSPARENT);
        window.setNavigationBarColor(Color.TRANSPARENT);
        WindowCompat.getInsetsController(window, surface).setAppearanceLightStatusBars(!dark);
        WindowCompat.getInsetsController(window, surface).setAppearanceLightNavigationBars(!dark);
        ViewCompat.setOnApplyWindowInsetsListener(surface, (view, insets) -> {
            Insets safe = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout() | WindowInsetsCompat.Type.ime());
            view.setPadding(safe.left, safe.top, safe.right, safe.bottom);
            return insets;
        });
    }

    public static TextView heading(Context context, String value, int size) {
        TextView title = text(context, value, size, false);
        title.setTypeface(Typeface.create("serif", Typeface.NORMAL));
        return title;
    }

    public static MaterialButton secondary(Context context, String label) {
        MaterialButton button = button(context, label);
        button.setTextColor(ACCENT);
        button.setBackgroundTintList(android.content.res.ColorStateList.valueOf(SAND));
        return button;
    }
    public static int dp(Context c, int n) { return Math.round(n * c.getResources().getDisplayMetrics().density); }
    public static GradientDrawable rounded(Context c, int color, int radius) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(c, radius)); return d;
    }
    public static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c); l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(c, 20), dp(c, 16), dp(c, 20), dp(c, 24)); l.setBackgroundColor(CREAM); return l;
    }
    public static TextView text(Context c, String value, int size, boolean bold) {
        TextView t = new TextView(c); t.setText(value); t.setTextSize(size); t.setTextColor(INK);
        if (bold) t.setTypeface(null, Typeface.BOLD); t.setLineSpacing(dp(c, 2), 1f); return t;
    }
    public static TextView muted(Context c, String value, int size) {
        TextView t = text(c, value, size, false); t.setTextColor(MUTED); return t;
    }
    public static MaterialButton button(Context c, String label) {
        MaterialButton b = new MaterialButton(c); b.setText(label); b.setAllCaps(false); b.setTextSize(16);
        b.setLetterSpacing(0); b.setStateListAnimator(null);
        b.setCornerRadius(dp(c, 16)); b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        b.setTextColor(Color.WHITE); b.setMinHeight(dp(c, 54)); return b;
    }
    public static MaterialButton backButton(Context context) {
        MaterialButton back = new MaterialButton(context);
        back.setText("Все рецепты");
        back.setAllCaps(false);
        back.setTextSize(15);
        back.setLetterSpacing(0);
        back.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        back.setTextColor(ACCENT);
        back.setIconResource(R.drawable.ic_arrow_back);
        back.setIconTint(ColorStateList.valueOf(ACCENT));
        back.setIconGravity(MaterialButton.ICON_GRAVITY_TEXT_START);
        back.setIconPadding(dp(context, 8));
        back.setStateListAnimator(null);
        back.setElevation(0);
        back.setBackgroundTintList(ColorStateList.valueOf(CREAM));
        back.setStrokeColor(ColorStateList.valueOf(0xFFE2CDBD));
        back.setStrokeWidth(dp(context, 1));
        back.setRippleColor(ColorStateList.valueOf(0x228A3627));
        back.setCornerRadius(dp(context, 14));
        back.setInsetTop(dp(context, 2));
        back.setInsetBottom(dp(context, 2));
        back.setMinWidth(0);
        back.setMinHeight(dp(context, 48));
        back.setPaddingRelative(dp(context, 12), 0, dp(context, 15), 0);
        back.setContentDescription("Вернуться ко всем рецептам");
        return back;
    }

    public static void space(LinearLayout l, int dp) {
        View v = new View(l.getContext()); l.addView(v, new LinearLayout.LayoutParams(1, Ui.dp(l.getContext(), dp)));
    }
    private Ui() { }
}
