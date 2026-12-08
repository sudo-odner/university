package com.example.lab6;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import java.util.List;

final class WeekChart extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int[] counts = new int[7];
    private final int accent, muted;
    private long today;

    WeekChart(Context context, int accent, int muted) {
        super(context);
        this.accent = accent;
        this.muted = muted;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
    }

    void setDays(long today, List<HabitStore.DayCount> rows) {
        this.today = today;
        java.util.Arrays.fill(counts, 0);
        for (var day : rows) counts[(int)(day.day - today + 6)] = day.total;
        StringBuilder description = new StringBuilder("Отметки за неделю. ");
        for (int i = 0; i < 7; i++)
            description.append(Days.display(today - 6 + i)).append(" — ").append(counts[i]).append(". ");
        setContentDescription(description);
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (today == 0) return;
        int max = 1;
        for (int count : counts) max = Math.max(max, count);
        float step = getWidth()/7f;
        float baseline = getHeight() * .74f;
        paint.setTextSize(Math.min(step * .35f, 14 * getResources().getDisplayMetrics().scaledDensity));
        paint.setTextAlign(Paint.Align.CENTER);
        for (int i = 0; i < 7; i++) {
            float x = step * (i + .5f);
            float top = baseline - Math.max(3, baseline * .68f * counts[i]/max);
            paint.setColor(accent);
            canvas.drawRoundRect(x-step*.21f, top, x+step*.21f, baseline, 6, 6, paint);
            canvas.drawText(Integer.toString(counts[i]), x, top-4, paint);
            paint.setColor(muted);
            canvas.drawText(Integer.toString(Days.calendar(today-6+i).get(java.util.Calendar.DAY_OF_MONTH)),
                    x, getHeight() * .96f, paint);
        }
    }
}
