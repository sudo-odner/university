package com.example.finance.presentation;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.example.finance.data.CategoryDetails;
import com.example.finance.data.Operation;
import java.math.BigInteger;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

final class FinanceCharts {
    private static final Locale RUSSIAN = new Locale("ru", "RU");
    private static final int DAYS = 7;

    static void add(LinearLayout body, List<CategoryDetails> categories, List<Operation> uncategorized,
                    long now, long monthStart, Function<BigInteger, String> money) {
        long[] boundaries = new long[DAYS + 1];
        boundaries[DAYS] = HistoryFilter.nextDay(now);
        BigInteger[] daily = new BigInteger[DAYS];
        Arrays.fill(daily, BigInteger.ZERO);
        for (int i = DAYS - 1; i >= 0; i--) boundaries[i] = HistoryFilter.previousDay(boundaries[i + 1]);

        List<CategoryTotal> totals = new ArrayList<>();
        totals.add(new CategoryTotal(HistoryScreen.UNCATEGORIZED,
                collect(uncategorized, boundaries, daily, now, monthStart)));
        for (CategoryDetails category : categories) {
            totals.add(new CategoryTotal(category.category.name, collect(category.operations,
                    boundaries, daily, now, monthStart)));
        }
        totals.removeIf(total -> total.amount.signum() == 0);
        totals.sort(Comparator.comparing((CategoryTotal category) -> category.amount).reversed());

        FinanceStyle.addCard(body, weeklyChart(body.getContext(), boundaries, daily, money));
        FinanceStyle.addCard(body, categoryChart(body.getContext(), totals, money));
    }

    private static BigInteger collect(List<Operation> operations, long[] boundaries, BigInteger[] daily,
                                      long now, long monthStart) {
        BigInteger monthly = BigInteger.ZERO;
        for (Operation expense : operations) {
            long time = expense.createdAt;
            if (time > now || time < Math.min(boundaries[0], monthStart)) continue;
            BigInteger amount = BigInteger.valueOf(expense.amount);
            if (time >= monthStart) monthly = monthly.add(amount);
            for (int day = DAYS - 1; day >= 0; day--) {
                if (time >= boundaries[day]) {
                    daily[day] = daily[day].add(amount);
                    break;
                }
            }
        }
        return monthly;
    }

    private static LinearLayout weeklyChart(Context context, long[] boundaries, BigInteger[] daily,
                                            Function<BigInteger, String> money) {
        LinearLayout card = card(context, "Расходы за 7 дней");
        BigInteger max = BigInteger.ZERO;
        for (BigInteger total : daily) max = max.max(total);
        if (max.signum() == 0) {
            card.addView(FinanceStyle.label(context, "За эти дни расходов пока нет", 14, FinanceStyle.MUTED, false));
            return card;
        }

        SimpleDateFormat weekDay = new SimpleDateFormat("EEE", RUSSIAN);
        SimpleDateFormat fullDate = new SimpleDateFormat("d MMMM", RUSSIAN);
        int height = FinanceStyle.dp(context, 76);
        LinearLayout chart = new LinearLayout(context);
        for (int i = 0; i < DAYS; i++) {
            LinearLayout column = new LinearLayout(context);
            column.setOrientation(LinearLayout.VERTICAL);
            column.setGravity(Gravity.CENTER_HORIZONTAL);
            FrameLayout track = new FrameLayout(context);
            track.setBackground(FinanceStyle.shape(FinanceStyle.SURFACE, 7, context));
            column.addView(track, new LinearLayout.LayoutParams(FinanceStyle.dp(context, 19), height));
            if (daily[i].signum() > 0) {
                View fill = new View(context);
                fill.setBackground(FinanceStyle.shape(i == DAYS - 1 ? FinanceStyle.PRIMARY : 0xFF8E78D6, 7, context));
                int length = Math.max(FinanceStyle.dp(context, 3), fraction(daily[i], max, height));
                track.addView(fill, new FrameLayout.LayoutParams(-1, length, Gravity.BOTTOM));
            }
            Date date = new Date(boundaries[i]);
            FinanceStyle.addSpace(column, 5);
            TextView label = FinanceStyle.label(context, weekDay.format(date), 12, FinanceStyle.MUTED, i == DAYS - 1);
            label.setGravity(Gravity.CENTER);
            column.addView(label);
            column.setContentDescription(fullDate.format(date) + " · " + money.apply(daily[i]));
            chart.addView(column, new LinearLayout.LayoutParams(0, -2, 1));
        }
        card.addView(chart);
        return card;
    }

    private static LinearLayout categoryChart(Context context, List<CategoryTotal> totals,
                                              Function<BigInteger, String> money) {
        LinearLayout card = card(context, "Категории месяца");
        if (totals.isEmpty()) {
            card.addView(FinanceStyle.label(context, "За этот месяц расходов пока нет", 14, FinanceStyle.MUTED, false));
            return card;
        }
        BigInteger sum = BigInteger.ZERO;
        for (CategoryTotal entry : totals) sum = sum.add(entry.amount);
        for (int i = 0; i < Math.min(3, totals.size()); i++) {
            CategoryTotal entry = totals.get(i);
            LinearLayout values = new LinearLayout(context);
            values.addView(FinanceStyle.label(context, entry.name, 14, FinanceStyle.INK, true),
                    new LinearLayout.LayoutParams(0, -2, 1));
            values.addView(FinanceStyle.label(context, money.apply(entry.amount), 14, FinanceStyle.MUTED, false));
            card.addView(values);
            FinanceStyle.addSpace(card, 5);
            LinearLayout track = new LinearLayout(context);
            track.setBackground(FinanceStyle.shape(FinanceStyle.SURFACE, 5, context));
            int percent = Math.max(1, fraction(entry.amount, sum, 100));
            View bar = new View(context);
            bar.setBackground(FinanceStyle.shape(FinanceStyle.PRIMARY, 5, context));
            track.setWeightSum(100);
            track.addView(bar, new LinearLayout.LayoutParams(0, -1, percent));
            track.setContentDescription(percent + "% расходов за месяц");
            card.addView(track, new LinearLayout.LayoutParams(-1, FinanceStyle.dp(context, 7)));
            if (i + 1 < Math.min(3, totals.size())) FinanceStyle.addSpace(card, 10);
        }
        return card;
    }

    private static int fraction(BigInteger value, BigInteger total, int scale) {
        return value.multiply(BigInteger.valueOf(scale)).divide(total).intValue();
    }

    private static LinearLayout card(Context context, String title) {
        LinearLayout card = FinanceStyle.column(context, FinanceStyle.WHITE, 16);
        TextView heading = FinanceStyle.label(context, title, 18, FinanceStyle.INK, true);
        card.addView(heading);
        FinanceStyle.addSpace(card, 10);
        return card;
    }

    private static final class CategoryTotal {
        private final String name;
        private final BigInteger amount;

        private CategoryTotal(String name, BigInteger amount) {
            this.name = name;
            this.amount = amount;
        }
    }
}
