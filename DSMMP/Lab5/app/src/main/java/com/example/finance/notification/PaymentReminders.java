package com.example.finance.notification;

import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;
import androidx.lifecycle.LiveData;
import androidx.work.Data;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;
import androidx.work.WorkRequest;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

public final class PaymentReminders {
    private static final String MANAGED_PREFIX = "payment-managed-";
    private final WorkManager manager;
    private final SharedPreferences names;
    private final NotificationManager notifications;

    public PaymentReminders(Context context) {
        Context app = context.getApplicationContext();
        manager = WorkManager.getInstance(app);
        names = app.getSharedPreferences("payment_reminders", Context.MODE_PRIVATE);
        notifications = app.getSystemService(NotificationManager.class);
    }

    public LiveData<List<WorkInfo>> observe() {
        return manager.getWorkInfosByTagLiveData(ReminderWorker.PAYMENT_TAG);
    }

    public String title(WorkInfo reminder) {
        return names.getString(reminder.getId().toString(), "");
    }

    /** Runs on the repository executor so waiting for WorkManager never blocks the UI. */
    public void save(WorkInfo previous, String title, long time, boolean repeat) throws Exception {
        long delay = time - System.currentTimeMillis();
        if (delay <= 0) throw new IllegalArgumentException("Выберите будущее время");
        String previousKey = previous == null ? null : managedKey(previous);
        String key = previousKey == null ? MANAGED_PREFIX + UUID.randomUUID() : previousKey;
        Data input = new Data.Builder().putString("key", key).putLong("category", -1)
                .putString("title", "Напоминание о платеже").putString("text", title).build();
        WorkRequest request = repeat
                ? new PeriodicWorkRequest.Builder(ReminderWorker.class, 30, TimeUnit.DAYS)
                        .setInitialDelay(delay, TimeUnit.MILLISECONDS).setInputData(input)
                        .addTag(ReminderWorker.PAYMENT_TAG).addTag(key).build()
                : new OneTimeWorkRequest.Builder(ReminderWorker.class)
                        .setInitialDelay(delay, TimeUnit.MILLISECONDS).setInputData(input)
                        .addTag(ReminderWorker.PAYMENT_TAG).addTag(key).build();
        String id = request.getId().toString();
        if (!names.edit().putString(id, title).commit()) {
            throw new IllegalStateException("Не удалось сохранить название напоминания");
        }
        try {
            if (request instanceof PeriodicWorkRequest) {
                manager.enqueueUniquePeriodicWork(key, ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,
                        (PeriodicWorkRequest) request).getResult().get();
            } else {
                manager.enqueueUniqueWork(key, ExistingWorkPolicy.REPLACE,
                        (OneTimeWorkRequest) request).getResult().get();
            }
        } catch (Exception error) {
            names.edit().remove(id).apply();
            throw error;
        }
        if (previous != null && previousKey == null) {
            try {
                manager.cancelWorkById(previous.getId()).getResult().get();
            } catch (Exception error) {
                try {
                    manager.cancelUniqueWork(key).getResult().get();
                    names.edit().remove(id).apply();
                } catch (Exception rollbackError) {
                    error.addSuppressed(rollbackError);
                }
                throw error;
            }
        }
        if (previous != null) names.edit().remove(previous.getId().toString()).apply();
        if (previousKey != null) notifications.cancel(previousKey, 1);
    }

    public void delete(WorkInfo reminder) throws Exception {
        String key = managedKey(reminder);
        if (key == null) {
            manager.cancelWorkById(reminder.getId()).getResult().get();
        } else {
            manager.cancelUniqueWork(key).getResult().get();
            notifications.cancel(key, 1);
        }
        names.edit().remove(reminder.getId().toString()).apply();
    }

    public void deleteAll() throws Exception {
        List<WorkInfo> previous = manager.getWorkInfosByTag(ReminderWorker.PAYMENT_TAG).get();
        manager.cancelAllWorkByTag(ReminderWorker.PAYMENT_TAG).getResult().get();
        for (WorkInfo reminder : previous) {
            String key = managedKey(reminder);
            if (key != null) notifications.cancel(key, 1);
        }
        names.edit().clear().apply();
    }

    private String managedKey(WorkInfo reminder) {
        for (String tag : reminder.getTags()) {
            if (tag.startsWith(MANAGED_PREFIX)) return tag;
        }
        return null;
    }
}
