package com.example.finance.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.database.Cursor;
import androidx.room.Room;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class DemoDataTest {
    @Test public void createsTenThousandOperationsWithoutDuplicatesOrBalanceDrift() {
        FinanceDatabase demo = Room.inMemoryDatabaseBuilder(
                ApplicationProvider.getApplicationContext(), FinanceDatabase.class)
                .allowMainThreadQueries().build();
        try {
            long now = System.currentTimeMillis();
            DemoData.generate(demo, now);
            DemoData.generate(demo, now + 60_000);
            SupportSQLiteDatabase db = demo.getOpenHelper().getReadableDatabase();
            assertEquals(DemoData.ENTRY_COUNT, scalar(db,
                    "SELECT (SELECT COUNT(*) FROM operations) + (SELECT COUNT(*) FROM account_movements)"));
            assertTrue(scalar(db, "SELECT COUNT(*) FROM operations WHERE categoryId IS NULL") > 0);
            assertTrue(scalar(db, "SELECT COUNT(*) FROM account_movements WHERE sourceId IS NULL") > 0);
            assertTrue(scalar(db, "SELECT COUNT(*) FROM account_movements WHERE sourceId IS NOT NULL") > 0);
            assertEquals(0, scalar(db, """
                    SELECT COUNT(*) FROM accounts a WHERE a.balance <> (
                        COALESCE((SELECT SUM(m.amount) FROM account_movements m WHERE m.destinationId = a.id), 0)
                        - COALESCE((SELECT SUM(m.amount) FROM account_movements m WHERE m.sourceId = a.id), 0)
                        - COALESCE((SELECT SUM(o.amount) FROM operations o WHERE o.accountId = a.id), 0)
                    ) OR a.balance < 0
                    """));
            try (Cursor invalid = db.query("PRAGMA foreign_key_check")) {
                assertEquals(0, invalid.getCount());
            }
        } finally {
            demo.close();
        }
    }

    private long scalar(SupportSQLiteDatabase db, String query) {
        try (Cursor result = db.query(query)) {
            assertTrue(result.moveToFirst());
            return result.getLong(0);
        }
    }
}
