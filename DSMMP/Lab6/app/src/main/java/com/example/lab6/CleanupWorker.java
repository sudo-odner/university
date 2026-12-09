package com.example.lab6;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.work.*;
import java.util.concurrent.TimeUnit;

public final class CleanupWorker extends Worker {
    static final Object LOCK = new Object();
    static final String CHANNEL = "retention", WORK = "retention";
    static final int NOTICE = 61;

    public CleanupWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("retention", Context.MODE_PRIVATE);
    }

    static boolean canNotify(Context context) {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false;
        if (Build.VERSION.SDK_INT >= 26) {
            var manager = context.getSystemService(NotificationManager.class);
            manager.createNotificationChannel(new NotificationChannel(CHANNEL, "Автоочистка",
                    NotificationManager.IMPORTANCE_DEFAULT));
            return manager.getNotificationChannel(CHANNEL).getImportance() != NotificationManager.IMPORTANCE_NONE;
        }
        return true;
    }

    static void setDays(Context context, int days) {
        synchronized (LOCK) {
            prefs(context).edit().clear().putInt("days", days).apply();
            NotificationManagerCompat.from(context).cancel(NOTICE);
            WorkManager work = WorkManager.getInstance(context);
            if (days == 0) work.cancelUniqueWork(WORK);
            else work.enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP,
                    new PeriodicWorkRequest.Builder(CleanupWorker.class, 1, TimeUnit.DAYS).build());
        }
    }

    @NonNull @Override public Result doWork() {
        Context context = getApplicationContext();
        synchronized (LOCK) {
            var prefs = prefs(context);
            var data = HabitStore.db(context).data();
            var photos = new MarkPhotos(context);
            try {
                if (!photos.removeOrphans(data)) return Result.retry();
            } catch (RuntimeException storageFailure) {
                return Result.retry();
            }
            int days = prefs.getInt("days", 0);
            if (days == 0 || !canNotify(context)) {
                prefs.edit().remove("announced").remove("cutoff").apply();
                return Result.success();
            }
            long cutoff = Days.today() - days + 1;
            long announced = prefs.getLong("announced", 0);
            long pending = prefs.getLong("cutoff", Long.MIN_VALUE);
            long now = System.currentTimeMillis();
            try {
                if (announced > 0 && now >= announced && pending <= cutoff) {
                    if (now - announced < TimeUnit.DAYS.toMillis(1)) return Result.success();
                    data.clear(pending, announced);
                    prefs.edit().remove("announced").remove("cutoff").apply();
                    NotificationManagerCompat.from(context).cancel(NOTICE);
                    if (!photos.removeOrphans(data)) return Result.retry();
                }
                int count = data.expired(cutoff);
                if (count == 0) return Result.success();
                Intent intent = new Intent(context, MainActivity.class).putExtra("settings", true)
                        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                var notification = new NotificationCompat.Builder(context, CHANNEL)
                        .setSmallIcon(R.drawable.ic_mark)
                        .setContentTitle("Предстоящая очистка отметок")
                        .setStyle(new NotificationCompat.BigTextStyle().bigText("Через сутки или позже будут удалены "
                                + "отметки до " + Days.display(cutoff) + " (дата не включена). Сейчас таких отметок " + count
                                + ". Нажмите, чтобы изменить срок или сохранить CSV."))
                        .setContentIntent(PendingIntent.getActivity(context, NOTICE, intent,
                                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE)).build();
                NotificationManagerCompat.from(context).notify(NOTICE, notification);
                prefs.edit().putLong("announced", now).putLong("cutoff", cutoff).apply();
                return Result.success();
            } catch (SecurityException denied) {
                prefs.edit().remove("announced").remove("cutoff").apply();
                return Result.success();
            } catch (RuntimeException storageFailure) {
                return Result.retry();
            }
        }
    }
}
