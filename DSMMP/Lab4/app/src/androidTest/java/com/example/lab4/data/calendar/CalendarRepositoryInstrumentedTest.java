package com.example.lab4.data.calendar;

import android.Manifest;
import android.app.UiAutomation;
import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CalendarContract;
import android.provider.CalendarContract.Calendars;
import android.provider.CalendarContract.Events;
import android.provider.CalendarContract.Reminders;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.filters.SdkSuppress;
import androidx.test.platform.app.InstrumentationRegistry;
import java.util.Calendar;
import java.util.TimeZone;
import java.util.UUID;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

@RunWith(AndroidJUnit4.class)
@SdkSuppress(minSdkVersion = 28)
public class CalendarRepositoryInstrumentedTest {
    @Test public void schedulesWeeklyInstancesAndRemovesThemWithTheirReminder() throws Exception {
        Context context = ApplicationProvider.getApplicationContext();
        UiAutomation automation = InstrumentationRegistry.getInstrumentation().getUiAutomation();
        automation.grantRuntimePermission(context.getPackageName(), Manifest.permission.READ_CALENDAR);
        automation.grantRuntimePermission(context.getPackageName(), Manifest.permission.WRITE_CALENDAR);
        AndroidCalendarRepository repository = new AndroidCalendarRepository(context);
        ContentResolver resolver = context.getContentResolver();

        try (Cursor writable = resolver.query(Calendars.CONTENT_URI, new String[]{Calendars._ID},
                Calendars.CALENDAR_ACCESS_LEVEL + ">=? AND " + Calendars.VISIBLE + "=1",
                new String[]{String.valueOf(Calendars.CAL_ACCESS_CONTRIBUTOR)}, null)) {
            assertNotNull(writable);
            assumeTrue("Run the calendar fixture on an emulator without configured writable calendars",
                    writable.getCount() == 0);
        }

        String account = "Lab4 test " + UUID.randomUUID();
        Uri calendars = syncAdapterUri(Calendars.CONTENT_URI, account);
        ContentValues fixture = new ContentValues();
        fixture.put(Calendars.ACCOUNT_NAME, account);
        fixture.put(Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL);
        fixture.put(Calendars.NAME, account);
        fixture.put(Calendars.CALENDAR_DISPLAY_NAME, account);
        fixture.put(Calendars.OWNER_ACCOUNT, account);
        fixture.put(Calendars.CALENDAR_COLOR, 0xFF8A3627);
        fixture.put(Calendars.CALENDAR_ACCESS_LEVEL, Calendars.CAL_ACCESS_OWNER);
        fixture.put(Calendars.VISIBLE, 1);
        fixture.put(Calendars.SYNC_EVENTS, 1);
        fixture.put(Calendars.CALENDAR_TIME_ZONE, TimeZone.getDefault().getID());
        Uri calendar = resolver.insert(calendars, fixture);
        assertNotNull(calendar);

        Long event = null;
        try {
            Calendar first = Calendar.getInstance();
            first.add(Calendar.DAY_OF_YEAR, 2);
            first.set(Calendar.HOUR_OF_DAY, 14);
            first.set(Calendar.MINUTE, 0);
            first.set(Calendar.SECOND, 0);
            first.set(Calendar.MILLISECOND, 0);
            Calendar second = (Calendar) first.clone();
            second.add(Calendar.WEEK_OF_YEAR, 1);

            String title = "Проверка серии " + UUID.randomUUID();
            event = repository.schedule(title, first.getTimeInMillis(), true);
            Uri eventUri = ContentUris.withAppendedId(Events.CONTENT_URI, event);
            try (Cursor row = resolver.query(eventUri,
                    new String[]{Events.RRULE, Events.DURATION}, null, null, null)) {
                assertNotNull(row);
                assertTrue(row.moveToFirst());
                assertTrue(row.getString(0).contains("FREQ=WEEKLY"));
                assertEquals("PT1H", row.getString(1));
            }
            try (Cursor reminders = resolver.query(Reminders.CONTENT_URI,
                    new String[]{Reminders.MINUTES, Reminders.METHOD}, Reminders.EVENT_ID + "=?",
                    new String[]{event.toString()}, null)) {
                assertNotNull(reminders);
                assertEquals(1, reminders.getCount());
                assertTrue(reminders.moveToFirst());
                assertEquals(60, reminders.getInt(0));
                assertEquals(Reminders.METHOD_ALERT, reminders.getInt(1));
            }
            assertEquals(1, instances(resolver, event, first.getTimeInMillis()));
            assertEquals(1, instances(resolver, event, second.getTimeInMillis()));
            assertEquals(title, repository.findConflict(second.getTimeInMillis(), null));
            assertNull(repository.findConflict(second.getTimeInMillis(), event));
            repository.delete(event);
            assertEquals(0, instances(resolver, event, first.getTimeInMillis()));
            assertEquals(0, instances(resolver, event, second.getTimeInMillis()));
            try (Cursor reminders = resolver.query(Reminders.CONTENT_URI, new String[]{Reminders._ID},
                    Reminders.EVENT_ID + "=?", new String[]{event.toString()}, null)) {
                assertNotNull(reminders);
                assertEquals(0, reminders.getCount());
            }
        } finally {
            try {
                if (event != null) repository.delete(event);
            } finally {
                resolver.delete(syncAdapterUri(calendar, account), null, null);
            }
        }
    }

    private int instances(ContentResolver resolver, long event, long startsAt) {
        try (Cursor rows = CalendarContract.Instances.query(resolver,
                new String[]{CalendarContract.Instances.EVENT_ID}, startsAt, startsAt + 3_600_000L)) {
            assertNotNull(rows);
            int count = 0;
            while (rows.moveToNext()) {
                if (rows.getLong(0) == event) count++;
            }
            return count;
        }
    }

    private Uri syncAdapterUri(Uri uri, String account) {
        return uri.buildUpon()
                .appendQueryParameter(CalendarContract.CALLER_IS_SYNCADAPTER, "true")
                .appendQueryParameter(Calendars.ACCOUNT_NAME, account)
                .appendQueryParameter(Calendars.ACCOUNT_TYPE, CalendarContract.ACCOUNT_TYPE_LOCAL)
                .build();
    }
}
