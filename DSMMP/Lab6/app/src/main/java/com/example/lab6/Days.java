package com.example.lab6;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

final class Days {
    private static final long DAY_MS = 86_400_000L;

    static long today() {
        var calendar = Calendar.getInstance();
        return Math.floorDiv(calendar.getTimeInMillis()
                + calendar.getTimeZone().getOffset(calendar.getTimeInMillis()), DAY_MS);
    }

    static String display(long day) { return format(day, "d MMM yyyy"); }
    static String iso(long day) { return format(day, "yyyy-MM-dd"); }

    private static String format(long day, String pattern) {
        var format = new SimpleDateFormat(pattern, Locale.forLanguageTag("ru"));
        format.setTimeZone(TimeZone.getTimeZone("UTC"));
        return format.format(new Date(day * DAY_MS));
    }

    static Calendar calendar(long day) {
        var utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        utc.setTimeInMillis(day * DAY_MS);
        var local = Calendar.getInstance();
        local.clear();
        local.set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH), 12, 0);
        return local;
    }
}
