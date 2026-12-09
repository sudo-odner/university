package com.example.finance.notification;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;
import androidx.work.Data;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import com.example.finance.presentation.MainActivity;
import com.example.lab5.R;

public class ReminderWorker extends Worker {
    public static final String PAYMENT_TAG = "payment-reminder";
    private static final String CHANNEL = "finance";

    public ReminderWorker(@NonNull Context context, @NonNull WorkerParameters parameters) {
        super(context, parameters);
    }

    @NonNull @Override public Result doWork() {
        Context context = getApplicationContext();
        NotificationManager notifications = context.getSystemService(NotificationManager.class);
        if (Build.VERSION.SDK_INT >= 26) {
            notifications.createNotificationChannel(new NotificationChannel(CHANNEL,
                    "Финансовые напоминания", NotificationManager.IMPORTANCE_DEFAULT));
        }
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context,
                Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return Result.success();
        }

        Data data = getInputData();
        String key = data.getString("key");
        long category = data.getLong("category", -1);
        Intent open = new Intent(context, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .setData(Uri.fromParts("finance", key == null ? getId().toString() : key, null));
        if (category > 0) {
            open.putExtra(MainActivity.EXTRA_CATEGORY, category);
        } else if (key != null) {
            open.putExtra(MainActivity.EXTRA_PAYMENTS, true);
        }
        PendingIntent target = PendingIntent.getActivity(context, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        notifications.notify(key, data.getInt("id", 1), new NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(data.getString("title"))
                .setContentText(data.getString("text"))
                .setContentIntent(target)
                .setAutoCancel(true)
                .build());
        return Result.success();
    }
}
