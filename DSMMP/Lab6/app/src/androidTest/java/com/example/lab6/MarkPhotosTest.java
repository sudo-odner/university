package com.example.lab6;

import android.content.ContextWrapper;
import android.graphics.Bitmap;
import android.net.Uri;
import androidx.room.Room;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import java.io.File;
import java.io.FileOutputStream;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class MarkPhotosTest {
    @Test public void savedPhotoIsPrivateAndCleanupKeepsOnlyExistingMarks() throws Exception {
        var app = InstrumentationRegistry.getInstrumentation().getTargetContext();
        var directory = new File(app.getCacheDir(), "photo-test-" + System.nanoTime());
        assertTrue(directory.mkdirs());
        var context = new ContextWrapper(app) {
            @Override public File getFilesDir() { return directory; }
        };
        var source = new File(directory, "source.png");
        var bitmap = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888);
        try (var output = new FileOutputStream(source)) {
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output));
        } finally {
            bitmap.recycle();
        }
        var db = Room.inMemoryDatabaseBuilder(app, HabitStore.Database.class).build();
        try {
            var data = db.data();
            var habit = new HabitStore.Habit();
            habit.name = "Прогулка";
            habit.searchName = "прогулка";
            long id = data.add(habit);
            data.add(new HabitStore.Mark(id, 1, 10));
            data.add(new HabitStore.Mark(id, 2, 20));
            var photos = new MarkPhotos(context);
            photos.save(context, Uri.fromFile(source), id, 1, 10);
            photos.save(context, Uri.fromFile(source), id, 2, 20);
            assertTrue(source.delete());
            var loaded = photos.load(id, 1, 10);
            assertNotNull(loaded);
            loaded.recycle();
            assertEquals(1, data.clear(2, 10));
            assertTrue(photos.removeOrphans(data));
            assertNull(photos.load(id, 1, 10));
            loaded = photos.load(id, 2, 20);
            assertNotNull(loaded);
            loaded.recycle();
            assertEquals(1, data.undo(id, 2));
            photos.delete(id, 2, 20);
            assertNull(photos.load(id, 2, 20));
        } finally {
            db.close();
            var copyDirectory = new File(directory, "mark-photos");
            var copies = copyDirectory.listFiles();
            if (copies != null) for (var copy : copies) copy.delete();
            copyDirectory.delete();
            source.delete();
            directory.delete();
        }
    }
}
