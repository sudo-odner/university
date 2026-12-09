package com.example.finance.presentation;

import android.os.Bundle;
import java.util.Calendar;

final class HistoryFilter {
    static final long ALL = 0, UNCATEGORIZED = -1;
    static final int ALL_DATES = 0, THIS_MONTH = 1, LAST_30_DAYS = 2, CUSTOM = 3;
    static final String[] PERIODS = {"Все даты", "Этот месяц", "Последние 30 дней", "Свой период"};

    final long accountId, categoryId, start, end;
    final int kind, period;

    HistoryFilter(long accountId, long categoryId, int kind, int period, long from, long until) {
        this.accountId = accountId;
        this.categoryId = categoryId;
        this.kind = kind;
        this.period = period;
        long today = midnight(System.currentTimeMillis());
        Calendar date = Calendar.getInstance();
        date.setTimeInMillis(today);
        switch (period) {
            case THIS_MONTH:
                date.set(Calendar.DAY_OF_MONTH, 1);
                start = date.getTimeInMillis();
                date.add(Calendar.MONTH, 1);
                end = date.getTimeInMillis();
                break;
            case LAST_30_DAYS:
                end = nextDay(today);
                date.add(Calendar.DAY_OF_YEAR, -29);
                start = date.getTimeInMillis();
                break;
            case CUSTOM:
                start = from;
                end = until;
                break;
            default:
                start = Long.MIN_VALUE;
                end = Long.MAX_VALUE;
        }
    }

    static HistoryFilter all() {
        return new HistoryFilter(ALL, ALL, 0, ALL_DATES, 0, 0);
    }

    static HistoryFilter restore(Bundle state) {
        if (state == null) return all();
        return new HistoryFilter(state.getLong("account"), state.getLong("category"),
                state.getInt("kind"), state.getInt("period"), state.getLong("start"), state.getLong("end"));
    }

    Bundle save() {
        Bundle state = new Bundle();
        state.putLong("account", accountId);
        state.putLong("category", categoryId);
        state.putInt("kind", kind);
        state.putInt("period", period);
        state.putLong("start", start);
        state.putLong("end", end);
        return state;
    }

    boolean isFiltered() {
        return accountId != ALL || categoryId != ALL || kind != 0 || period != ALL_DATES;
    }

    static long midnight(long time) {
        Calendar day = Calendar.getInstance();
        day.setTimeInMillis(time);
        day.set(Calendar.HOUR_OF_DAY, 0);
        day.set(Calendar.MINUTE, 0);
        day.set(Calendar.SECOND, 0);
        day.set(Calendar.MILLISECOND, 0);
        return day.getTimeInMillis();
    }

    static long nextDay(long time) {
        Calendar day = Calendar.getInstance();
        day.setTimeInMillis(time);
        day.add(Calendar.DAY_OF_YEAR, 1);
        return midnight(day.getTimeInMillis());
    }

    static long previousDay(long time) {
        Calendar day = Calendar.getInstance();
        day.setTimeInMillis(time);
        day.add(Calendar.DAY_OF_YEAR, -1);
        return midnight(day.getTimeInMillis());
    }
}
