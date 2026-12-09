package com.example.finance.presentation;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Context;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import com.example.finance.data.Account;
import com.example.finance.data.CategoryDetails;
import com.example.finance.data.HistoryEntry;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.LongConsumer;

final class HistoryFilterDialog {
    static void show(Context context, HistoryFilter current, List<Account> accounts,
                     List<CategoryDetails> categories, Consumer<HistoryFilter> apply) {
        List<Long> accountIds = new ArrayList<>();
        List<String> accountNames = new ArrayList<>();
        accountIds.add(HistoryFilter.ALL);
        accountNames.add("Все счета");
        for (Account account : accounts) {
            accountIds.add(account.id);
            accountNames.add(account.closed ? account.name + " · закрыт" : account.name);
        }

        List<Long> categoryIds = new ArrayList<>();
        List<String> categoryNames = new ArrayList<>();
        categoryIds.add(HistoryFilter.ALL);
        categoryIds.add(HistoryFilter.UNCATEGORIZED);
        categoryNames.add("Все категории");
        categoryNames.add(HistoryScreen.UNCATEGORIZED);
        for (CategoryDetails category : categories) {
            categoryIds.add(category.category.id);
            categoryNames.add(category.category.name);
        }
        LinearLayout form = FinanceStyle.column(context, FinanceStyle.WHITE, 20);
        Spinner kind = field(form, "Тип операции", Arrays.asList(HistoryScreen.KINDS), current.kind);
        Spinner account = field(form, "Счёт", accountNames, accountIds.indexOf(current.accountId));
        Spinner category = field(form, "Категория расхода", categoryNames, categoryIds.indexOf(current.categoryId));
        Spinner period = field(form, "Период", Arrays.asList(HistoryFilter.PERIODS), current.period);

        long today = HistoryFilter.midnight(System.currentTimeMillis());
        long[] range = current.period == HistoryFilter.CUSTOM
                ? new long[]{current.start, current.end} : new long[]{today, HistoryFilter.nextDay(today)};
        Button dates = FinanceStyle.action(context, label(range), false, () -> {});
        dates.setOnClickListener(view -> {
            pickDate(context, "Начало периода", range[0], 0, start -> {
                long previousEnd = HistoryFilter.previousDay(range[1]);
                pickDate(context, "Конец периода", Math.max(start, previousEnd), start, end -> {
                    range[0] = start;
                    range[1] = HistoryFilter.nextDay(end);
                    dates.setText(label(range));
                });
            });
        });
        form.addView(dates);
        dates.setVisibility(current.period == HistoryFilter.CUSTOM ? View.VISIBLE : View.GONE);
        category.setEnabled(current.kind == 0 || current.kind == HistoryEntry.EXPENSE);
        onSelection(period, position -> dates.setVisibility(
                position == HistoryFilter.CUSTOM ? View.VISIBLE : View.GONE));
        onSelection(kind, position -> category.setEnabled(position == 0 || position == HistoryEntry.EXPENSE));

        ScrollView scroll = new ScrollView(context);
        scroll.addView(form);
        new AlertDialog.Builder(context).setTitle("Фильтры истории").setView(scroll)
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Показать", (dialog, which) -> apply.accept(new HistoryFilter(
                        accountIds.get(account.getSelectedItemPosition()),
                        category.isEnabled() ? categoryIds.get(category.getSelectedItemPosition()) : HistoryFilter.ALL,
                        kind.getSelectedItemPosition(), period.getSelectedItemPosition(), range[0], range[1])))
                .show();
    }

    private static Spinner field(LinearLayout form, String title, List<String> items, int position) {
        Context context = form.getContext();
        form.addView(FinanceStyle.label(context, title, 14, FinanceStyle.INK, true));
        Spinner spinner = FinanceStyle.spinner(context, items);
        spinner.setSelection(Math.max(0, position));
        form.addView(spinner);
        FinanceStyle.addSpace(form, 6);
        return spinner;
    }

    private static void onSelection(Spinner spinner, java.util.function.IntConsumer changed) {
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                changed.accept(position);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        });
    }

    private static String label(long[] range) {
        return HistoryScreen.dateLabel(range[0]) + " — " + HistoryScreen.dateLabel(HistoryFilter.previousDay(range[1]));
    }

    private static void pickDate(Context context, String title, long initial, long minimum, LongConsumer accept) {
        Calendar date = Calendar.getInstance();
        date.setTimeInMillis(initial);
        DatePickerDialog dialog = new DatePickerDialog(context, (view, year, month, day) -> {
            Calendar chosen = Calendar.getInstance();
            chosen.clear();
            chosen.set(year, month, day);
            accept.accept(chosen.getTimeInMillis());
        }, date.get(Calendar.YEAR), date.get(Calendar.MONTH), date.get(Calendar.DAY_OF_MONTH));
        dialog.setTitle(title);
        if (minimum > 0) dialog.getDatePicker().setMinDate(minimum);
        dialog.show();
    }

    private HistoryFilterDialog() {}
}
