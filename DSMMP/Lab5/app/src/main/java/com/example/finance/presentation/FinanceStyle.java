package com.example.finance.presentation;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.widget.ImageView;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import java.util.List;
import android.widget.LinearLayout;
import android.widget.TextView;

final class FinanceStyle {
    static final int BACKGROUND = 0xFFF5F4FA;
    static final int PRIMARY = 0xFF5136BA;
    static final int INK = 0xFF1B192C;
    static final int MUTED = 0xFF615E74;
    static final int SURFACE = 0xFFEBE7FB;
    static final int HERO = 0xFF201A3D;
    static final int ON_HERO = 0xFFDFD8FF;
    static final int LINE = 0xFFE5E1EF;
    static final int WHITE = Color.WHITE;
    static final int POSITIVE = 0xFF167050;
    static final int NEGATIVE = 0xFF9D3E55;

    static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    static GradientDrawable shape(int color, float radius, Context context) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(context, radius));
        return drawable;
    }

    static TextView label(Context context, String text, int size, int color, boolean bold) {
        TextView view = new TextView(context);
        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setTypeface(Typeface.create(bold ? "sans-serif-medium" : "sans-serif", Typeface.NORMAL));
        return view;
    }

    static LinearLayout column(Context context, int color, int padding) {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        int inset = dp(context, padding);
        layout.setPadding(inset, inset, inset, inset);
        layout.setBackground(shape(color, 22, context));
        return layout;
    }

    static void addSpace(LinearLayout parent, int height) {
        View spacer = new View(parent.getContext());
        parent.addView(spacer, new LinearLayout.LayoutParams(1, dp(parent.getContext(), height)));
    }

    static void addCard(LinearLayout parent, View card) {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.bottomMargin = dp(parent.getContext(), 10);
        parent.addView(card, params);
    }

    static Button action(Context context, String title, boolean primary, Runnable action) {
        Button button = new Button(context);
        button.setText(title);
        button.setAllCaps(false);
        button.setStateListAnimator(null);
        button.setElevation(0);
        button.setTextSize(14);
        button.setTextColor(primary ? WHITE : PRIMARY);
        button.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        button.setGravity(Gravity.CENTER);
        button.setMinimumHeight(dp(context, 48));
        button.setPadding(dp(context, 10), dp(context, 9), dp(context, 10), dp(context, 9));
        button.setBackground(selectable(context, primary ? PRIMARY : SURFACE, 14));
        button.setOnClickListener(view -> action.run());
        return button;
    }

    static ImageView icon(Context context, int resource, int color) {
        ImageView image = new ImageView(context);
        image.setImageResource(resource);
        image.setImageTintList(ColorStateList.valueOf(color));
        image.setScaleType(ImageView.ScaleType.CENTER);
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return image;
    }

    static Spinner spinner(Context context, List<String> labels) {
        Spinner spinner = new Spinner(context);
        spinner.setMinimumHeight(dp(context, 48));
        ArrayAdapter<String> adapter = new ArrayAdapter<>(context, android.R.layout.simple_spinner_item, labels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        return spinner;
    }

    static void cardAction(View card, Runnable action) {
        card.setForeground(new RippleDrawable(ColorStateList.valueOf(0x205136BA), null,
                shape(Color.WHITE, 20, card.getContext())));
        card.setFocusable(true);
        card.setOnClickListener(view -> action.run());
    }

    static RippleDrawable selectable(Context context, int color, int radius) {
        return new RippleDrawable(ColorStateList.valueOf(0x255136BA), shape(color, radius, context), null);
    }

    private FinanceStyle() {}
}
