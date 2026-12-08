package com.example.lab6;

import android.content.Context;
import androidx.lifecycle.LiveData;
import java.util.List;
import java.util.Locale;

final class HabitRepository {
    final HabitStore.Data data;
    HabitRepository(Context context) { data = HabitStore.db(context).data(); }

    static String normalized(String text) {
        return text.trim().toLowerCase(Locale.ROOT).replace('ё', 'е');
    }
    static String pattern(String text) {
        return "%" + normalized(text).replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }

    LiveData<List<HabitStore.Progress>> progress(long today, int period, String search, String category, int status) {
        return data.progress(today-period+1, today, pattern(search), category, status);
    }
}
