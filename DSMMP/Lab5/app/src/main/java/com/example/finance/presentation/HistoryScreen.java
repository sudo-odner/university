package com.example.finance.presentation;

import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import com.example.finance.data.HistoryEntry;
import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.LongFunction;

final class HistoryScreen extends LinearLayout {
    static final String UNCATEGORIZED = "Без категории";
    static final String[] KINDS = {"Все операции", "Расходы", "Пополнения", "Переводы"};
    private static final Locale RUSSIAN = new Locale("ru", "RU");

    private final TextView filters, empty, summary;
    private final Button reset;
    private final HistoryAdapter adapter;
    private boolean filtered;

    HistoryScreen(Context context, Runnable openFilters, Runnable resetFilters,
                  LongFunction<String> money, Consumer<HistoryEntry> openEntry) {
        super(context);
        setOrientation(VERTICAL);
        int gutter = FinanceStyle.dp(context, 20);
        setPadding(gutter, FinanceStyle.dp(context, 8), gutter, 0);

        LinearLayout heading = new LinearLayout(context);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        heading.addView(FinanceStyle.label(context, "Операции", 23, FinanceStyle.INK, true),
                new LayoutParams(0, -2, 1));
        heading.addView(FinanceStyle.action(context, "Фильтры", false, openFilters));
        addView(heading);

        filters = FinanceStyle.label(context, "", 14, FinanceStyle.MUTED, false);
        filters.setPadding(0, FinanceStyle.dp(context, 5), 0, FinanceStyle.dp(context, 6));
        addView(filters);
        LinearLayout detail = new LinearLayout(context);
        detail.setGravity(Gravity.CENTER_VERTICAL);
        summary = FinanceStyle.label(context, "", 14, FinanceStyle.MUTED, true);
        detail.addView(summary, new LayoutParams(0, -2, 1));
        reset = FinanceStyle.action(context, "Сбросить", false, resetFilters);
        detail.addView(reset);
        addView(detail);

        FrameLayout content = new FrameLayout(context);
        addView(content, new LayoutParams(-1, 0, 1));
        ListView list = new ListView(context);
        list.setDivider(null);
        list.setClipToPadding(false);
        list.setPadding(0, 0, 0, FinanceStyle.dp(context, 12));
        list.setDrawSelectorOnTop(true);
        adapter = new HistoryAdapter(context, money);
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) -> openEntry.accept(adapter.getItem(position)));
        content.addView(list, new FrameLayout.LayoutParams(-1, -1));

        empty = FinanceStyle.label(context, "Загрузка…", 16, FinanceStyle.MUTED, false);
        empty.setGravity(Gravity.CENTER);
        empty.setPadding(gutter, gutter, gutter, gutter);
        empty.setBackground(FinanceStyle.shape(FinanceStyle.WHITE, 20, context));
        FrameLayout.LayoutParams message = new FrameLayout.LayoutParams(-1, -2, Gravity.TOP);
        message.topMargin = FinanceStyle.dp(context, 14);
        content.addView(empty, message);
        list.setEmptyView(empty);
    }

    void showFilter(HistoryFilter filter, String description) {
        filtered = filter.isFiltered();
        filters.setText(description);
        reset.setVisibility(filtered ? VISIBLE : GONE);
        adapter.accountId = filter.accountId;
    }

    void loading() {
        showEntries(Collections.emptyList());
        summary.setText("");
        empty.setText("Загрузка…");
    }

    void showEntries(List<HistoryEntry> entries) {
        adapter.entries = entries;
        adapter.notifyDataSetChanged();
        summary.setText(entries.isEmpty() ? "" : "Найдено · " + entries.size());
        empty.setText(filtered ? "По этим фильтрам операций нет" : "Здесь появятся расходы, пополнения и переводы");
    }

    static String dateLabel(long time) {
        return new SimpleDateFormat("d MMM yyyy", RUSSIAN).format(new Date(time));
    }

    private static final class HistoryAdapter extends BaseAdapter {
        private final Context context;
        private final LongFunction<String> money;
        private final SimpleDateFormat day = new SimpleDateFormat("d MMMM yyyy", RUSSIAN);
        private final SimpleDateFormat clock = new SimpleDateFormat("HH:mm", RUSSIAN);
        private List<HistoryEntry> entries = Collections.emptyList();
        private long accountId;

        HistoryAdapter(Context context, LongFunction<String> money) {
            this.context = context;
            this.money = money;
        }

        @Override public int getCount() { return entries.size(); }
        @Override public HistoryEntry getItem(int position) { return entries.get(position); }
        @Override public long getItemId(int position) { return position; }

        @Override public View getView(int position, View existing, ViewGroup parent) {
            Row row = existing == null ? new Row(context) : (Row) existing;
            HistoryEntry entry = getItem(position);
            Date date = new Date(entry.createdAt);
            String dayLabel = day.format(date);
            boolean startsDay = position == 0 || !dayLabel.equals(day.format(new Date(getItem(position - 1).createdAt)));
            row.day.setText(dayLabel);
            row.day.setVisibility(startsDay ? VISIBLE : GONE);

            String title;
            String details;
            String sign = "";
            int accent = FinanceStyle.PRIMARY;
            if (entry.kind == HistoryEntry.EXPENSE) {
                title = entry.description.isEmpty() ? "Расход" : entry.description;
                details = entry.accountName + " · " + (entry.categoryName == null ? UNCATEGORIZED : entry.categoryName);
                sign = "−";
                accent = FinanceStyle.NEGATIVE;
            } else if (entry.kind == HistoryEntry.DEPOSIT) {
                title = "Пополнение";
                details = entry.destinationName;
                sign = "+";
                accent = FinanceStyle.POSITIVE;
            } else {
                title = entry.description;
                details = entry.accountName + " → " + entry.destinationName;
                if (accountId != HistoryFilter.ALL) {
                    boolean outgoing = entry.accountId != null && entry.accountId == accountId;
                    sign = outgoing ? "−" : "+";
                    if (outgoing) accent = FinanceStyle.NEGATIVE;
                }
            }
            row.title.setText(title);
            row.amount.setText(sign + money.apply(entry.amount));
            row.amount.setTextColor(accent);
            row.detail.setText(details);
            row.time.setText(clock.format(date));
            return row;
        }
    }

    private static final class Row extends LinearLayout {
        final TextView day, title, amount, detail, time;

        Row(Context context) {
            super(context);
            setOrientation(VERTICAL);
            setPadding(0, 0, 0, FinanceStyle.dp(context, 7));

            day = FinanceStyle.label(context, "", 14, FinanceStyle.MUTED, true);
            day.setPadding(0, FinanceStyle.dp(context, 12), 0, FinanceStyle.dp(context, 8));
            addView(day);
            LinearLayout card = FinanceStyle.column(context, Color.WHITE, 14);
            LinearLayout values = new LinearLayout(context);
            values.setBaselineAligned(false);
            title = FinanceStyle.label(context, "", 16, FinanceStyle.INK, true);
            values.addView(title, new LayoutParams(0, -2, 1));
            amount = FinanceStyle.label(context, "", 16, FinanceStyle.INK, true);
            amount.setGravity(Gravity.END);
            LayoutParams value = new LayoutParams(0, -2, 1);
            value.leftMargin = FinanceStyle.dp(context, 8);
            values.addView(amount, value);
            card.addView(values);
            FinanceStyle.addSpace(card, 5);
            LinearLayout metadata = new LinearLayout(context);
            detail = FinanceStyle.label(context, "", 14, FinanceStyle.MUTED, false);
            metadata.addView(detail, new LayoutParams(0, -2, 1));
            time = FinanceStyle.label(context, "", 13, FinanceStyle.MUTED, false);
            time.setPadding(FinanceStyle.dp(context, 8), 0, 0, 0);
            metadata.addView(time);
            card.addView(metadata);
            addView(card, new LayoutParams(-1, -2));
        }
    }
}
