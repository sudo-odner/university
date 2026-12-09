package com.example.finance.presentation;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.Gravity;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.example.lab5.R;
import java.util.function.IntConsumer;

final class FinanceNavigation extends LinearLayout {
    private static final int[] ICONS = {R.drawable.ic_finance_home, R.drawable.ic_finance_wallet,
            R.drawable.ic_finance_limits, R.drawable.ic_finance_history};
    private static final String[] LABELS = {"Обзор", "Счета", "Лимиты", "История"};
    private final Destination[] items = new Destination[LABELS.length];

    FinanceNavigation(Context context, IntConsumer selectPage) {
        super(context);
        setOrientation(VERTICAL);
        setBackgroundColor(FinanceStyle.WHITE);
        View divider = new View(context);
        divider.setBackgroundColor(FinanceStyle.LINE);
        addView(divider, new LayoutParams(-1, FinanceStyle.dp(context, 1)));
        LinearLayout row = new LinearLayout(context);
        row.setPadding(FinanceStyle.dp(context, 8), FinanceStyle.dp(context, 5),
                FinanceStyle.dp(context, 8), FinanceStyle.dp(context, 5));
        for (int i = 0; i < items.length; i++) {
            int page = i;
            Destination item = new Destination(context, ICONS[i], LABELS[i]);
            item.setOnClickListener(view -> selectPage.accept(page));
            row.addView(item, new LayoutParams(0, -1, 1));
            items[i] = item;
        }
        addView(row);
    }

    void select(int page) {
        for (int i = 0; i < items.length; i++) items[i].showSelected(i == page);
    }

    private static final class Destination extends LinearLayout {
        private final FrameLayout background;
        private final TextView title;
        private final ImageView icon;

        Destination(Context context, int resource, String label) {
            super(context);
            setOrientation(VERTICAL);
            setGravity(Gravity.CENTER);
            setMinimumHeight(FinanceStyle.dp(context, 56));
            setPadding(0, FinanceStyle.dp(context, 2), 0, FinanceStyle.dp(context, 2));
            setFocusable(true);
            setContentDescription(label);
            setBackground(FinanceStyle.selectable(context, FinanceStyle.WHITE, 18));

            background = new FrameLayout(context);
            icon = FinanceStyle.icon(context, resource, FinanceStyle.MUTED);
            background.addView(icon, new FrameLayout.LayoutParams(-1, -1));
            addView(background, new LayoutParams(FinanceStyle.dp(context, 54), FinanceStyle.dp(context, 30)));
            title = FinanceStyle.label(context, label, 12, FinanceStyle.MUTED, true);
            title.setGravity(Gravity.CENTER);
            title.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            addView(title);
        }

        void showSelected(boolean selected) {
            setSelected(selected);
            int color = selected ? FinanceStyle.PRIMARY : FinanceStyle.MUTED;
            background.setBackground(selected ? FinanceStyle.shape(FinanceStyle.SURFACE, 16, getContext()) : null);
            icon.setImageTintList(ColorStateList.valueOf(color));
            title.setTextColor(color);
        }

        @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
            super.onInitializeAccessibilityNodeInfo(info);
            info.setClassName("android.widget.Button");
        }
    }
}
