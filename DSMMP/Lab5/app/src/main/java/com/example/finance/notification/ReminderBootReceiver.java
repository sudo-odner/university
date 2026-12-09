package com.example.finance.notification;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import androidx.core.content.ContextCompat;
import androidx.work.WorkManager;

public class ReminderBootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (!Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) return;

        // Startup reconciles WorkManager's stored work with Android's now-empty job scheduler.
        // Keep the process alive until WorkManager has opened and queried the database.
        WorkManager workManager = WorkManager.getInstance(context);
        PendingResult boot = goAsync();
        workManager.getWorkInfosByTag(ReminderWorker.PAYMENT_TAG)
                .addListener(boot::finish, ContextCompat.getMainExecutor(context));
    }
}
