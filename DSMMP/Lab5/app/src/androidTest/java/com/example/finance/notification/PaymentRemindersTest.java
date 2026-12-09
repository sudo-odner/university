package com.example.finance.notification;

import android.content.Context;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class PaymentRemindersTest {
    private final Context context = ApplicationProvider.getApplicationContext();
    private final WorkManager manager = WorkManager.getInstance(context);
    private final PaymentReminders reminders = new PaymentReminders(context);

    @Test public void replacesTheScheduleAndDeletesOnlyTheSelectedReminder() throws Exception {
        String prefix = "Настройка " + UUID.randomUUID();
        String separate = prefix + " второй";
        long date = System.currentTimeMillis() + TimeUnit.HOURS.toMillis(6);

        try {
            reminders.save(null, prefix, date, false);
            reminders.save(null, separate, date, false);
            WorkInfo original = find(prefix);
            assertNull(original.getPeriodicityInfo());

            String updatedTitle = prefix + " изменён";
            long newDate = date + TimeUnit.HOURS.toMillis(2);
            reminders.save(original, updatedTitle, newDate, true);
            WorkInfo revised = find(updatedTitle);
            assertNotEquals(original.getId(), revised.getId());
            assertNotNull(revised.getPeriodicityInfo());
            assertTrue(Math.abs(revised.getNextScheduleTimeMillis() - newDate) < 5_000);
            assertEquals(0, activeWithTitle(prefix));
            assertInactive(original);

            reminders.save(revised, updatedTitle, date, false);
            WorkInfo single = find(updatedTitle);
            assertNull(single.getPeriodicityInfo());
            assertInactive(revised);
            assertTrue(Math.abs(single.getNextScheduleTimeMillis() - date) < 5_000);
            reminders.delete(single);
            assertEquals(0, activeWithTitle(updatedTitle));
            assertFalse(find(separate).getState().isFinished());
        } finally {
            for (WorkInfo entry : entries()) {
                if (reminders.title(entry).startsWith(prefix)) reminders.delete(entry);
            }
        }
    }

    @Test public void editsAnExistingReminderThatHasNoManagedMetadata() throws Exception {
        OneTimeWorkRequest oldRequest = new OneTimeWorkRequest.Builder(ReminderWorker.class)
                .setInitialDelay(5, TimeUnit.HOURS).addTag(ReminderWorker.PAYMENT_TAG).build();
        manager.enqueue(oldRequest).getResult().get(10, TimeUnit.SECONDS);
        String title = "Старое напоминание " + UUID.randomUUID();
        try {
            WorkInfo old = manager.getWorkInfoById(oldRequest.getId()).get(10, TimeUnit.SECONDS);
            reminders.save(old, title, System.currentTimeMillis() + TimeUnit.HOURS.toMillis(6), false);
            assertEquals(WorkInfo.State.CANCELLED,
                    manager.getWorkInfoById(old.getId()).get(10, TimeUnit.SECONDS).getState());
            assertNotNull(find(title));
        } finally {
            manager.cancelWorkById(oldRequest.getId()).getResult().get(10, TimeUnit.SECONDS);
            for (WorkInfo entry : entries()) {
                if (reminders.title(entry).equals(title)) reminders.delete(entry);
            }
        }
    }

    private void assertInactive(WorkInfo previous) throws Exception {
        WorkInfo stored = manager.getWorkInfoById(previous.getId()).get(10, TimeUnit.SECONDS);
        assertTrue(stored == null || stored.getState().isFinished());
    }

    private List<WorkInfo> entries() throws Exception {
        return manager.getWorkInfosByTag(ReminderWorker.PAYMENT_TAG).get(10, TimeUnit.SECONDS);
    }

    private int activeWithTitle(String title) throws Exception {
        int count = 0;
        for (WorkInfo entry : entries()) {
            if (!entry.getState().isFinished() && reminders.title(entry).equals(title)) count++;
        }
        return count;
    }

    private WorkInfo find(String title) throws Exception {
        assertEquals(1, activeWithTitle(title));
        for (WorkInfo entry : entries()) {
            if (!entry.getState().isFinished() && reminders.title(entry).equals(title)) return entry;
        }
        throw new AssertionError(title);
    }
}
