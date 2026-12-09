package com.example.lab6;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.util.AtomicFile;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;

final class MarkPhotos {
    private static final int MAX_SOURCE_BYTES = 12 * 1024 * 1024;
    private static final int MAX_SIDE = 1400;
    private final File directory;

    MarkPhotos(Context context) {
        directory = new File(context.getFilesDir(), "mark-photos");
    }

    void save(Context context, Uri uri, long habitId, long day, long recordedAt) throws IOException {
        if (!directory.isDirectory() && !directory.mkdirs()) throw new IOException("Photo directory");
        File raw = File.createTempFile("incoming-", ".tmp", directory);
        try {
            try (InputStream source = context.getContentResolver().openInputStream(uri);
                 var target = new java.io.FileOutputStream(raw)) {
                if (source == null) throw new IOException("Photo unavailable");
                byte[] buffer = new byte[8192];
                int total = 0;
                for (int read; (read = source.read(buffer)) != -1;) {
                    total += read;
                    if (total > MAX_SOURCE_BYTES) throw new IOException("Photo too large");
                    target.write(buffer, 0, read);
                }
            }
            Bitmap bitmap = decode(raw);
            if (bitmap == null) throw new IOException("Invalid photo");
            bitmap = orient(bitmap, raw);
            var scaled = bitmap;
            try {
                int side = Math.max(bitmap.getWidth(), bitmap.getHeight());
                if (side > MAX_SIDE) {
                    float scale = MAX_SIDE / (float) side;
                    scaled = Bitmap.createScaledBitmap(bitmap, Math.max(1, Math.round(bitmap.getWidth() * scale)),
                            Math.max(1, Math.round(bitmap.getHeight() * scale)), true);
                }
                AtomicFile photo = file(habitId, day, recordedAt);
                var output = photo.startWrite();
                try {
                    if (!scaled.compress(Bitmap.CompressFormat.JPEG, 82, output)) throw new IOException("Photo compression");
                    photo.finishWrite(output);
                } catch (IOException | RuntimeException failure) {
                    photo.failWrite(output);
                    throw failure;
                }
            } finally {
                if (scaled != bitmap) scaled.recycle();
                bitmap.recycle();
            }
        } finally {
            raw.delete();
        }
    }

    Bitmap load(long habitId, long day, long recordedAt) {
        var photo = file(habitId, day, recordedAt);
        try (var input = photo.openRead()) {
            return BitmapFactory.decodeStream(input);
        } catch (IOException unavailable) {
            return null;
        }
    }

    void delete(long habitId, long day, long recordedAt) {
        file(habitId, day, recordedAt).delete();
    }

    boolean removeOrphans(HabitStore.Data data) {
        File[] files = directory.listFiles();
        if (files == null) return true;
        boolean complete = true;
        for (File file : files) {
            String name = file.getName();
            boolean keep = false;
            if (name.endsWith(".jpg") || name.endsWith(".jpg.new") || name.endsWith(".jpg.bak")) {
                int extension = name.indexOf(".jpg");
                String[] key = name.substring(0, extension).split("_");
                try {
                    if (key.length == 3) {
                        Long recordedAt = data.markTimestamp(Long.parseLong(key[0]), Long.parseLong(key[1]));
                        keep = recordedAt != null && recordedAt == Long.parseLong(key[2]);
                    }
                } catch (NumberFormatException invalidName) {
                    // Stale file left by an interrupted or older write.
                }
            }
            if (!keep && !file.delete()) complete = false;
        }
        return complete;
    }

    private AtomicFile file(long habitId, long day, long recordedAt) {
        return new AtomicFile(new File(directory, habitId + "_" + day + "_" + recordedAt + ".jpg"));
    }

    private static Bitmap orient(Bitmap bitmap, File source) {
        int orientation;
        try {
            orientation = new ExifInterface(source.getPath()).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
        } catch (IOException unsupportedMetadata) {
            return bitmap;
        }
        var transform = new Matrix();
        switch (orientation) {
            case ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> transform.setScale(-1, 1);
            case ExifInterface.ORIENTATION_ROTATE_180 -> transform.setRotate(180);
            case ExifInterface.ORIENTATION_FLIP_VERTICAL -> transform.setScale(1, -1);
            case ExifInterface.ORIENTATION_TRANSPOSE -> {
                transform.setRotate(90);
                transform.postScale(-1, 1);
            }
            case ExifInterface.ORIENTATION_ROTATE_90 -> transform.setRotate(90);
            case ExifInterface.ORIENTATION_TRANSVERSE -> {
                transform.setRotate(-90);
                transform.postScale(-1, 1);
            }
            case ExifInterface.ORIENTATION_ROTATE_270 -> transform.setRotate(-90);
            default -> { return bitmap; }
        }
        Bitmap oriented = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), transform, true);
        if (oriented != bitmap) bitmap.recycle();
        return oriented;
    }

    private static Bitmap decode(File source) {
        var options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(source.getPath(), options);
        if (options.outWidth <= 0 || options.outHeight <= 0) return null;
        options.inSampleSize = 1;
        while (Math.max(options.outWidth, options.outHeight) / options.inSampleSize > MAX_SIDE * 2) {
            options.inSampleSize *= 2;
        }
        options.inJustDecodeBounds = false;
        return BitmapFactory.decodeFile(source.getPath(), options);
    }
}
