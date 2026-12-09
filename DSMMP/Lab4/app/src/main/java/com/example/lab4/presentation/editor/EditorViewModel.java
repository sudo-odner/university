package com.example.lab4.presentation.editor;

import android.app.Application;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;
import com.example.lab4.data.media.PhotoStore;
import com.example.lab4.domain.model.Recipe;
import com.example.lab4.presentation.common.AppGraph;
import java.io.File;

public class EditorViewModel extends AndroidViewModel {
    static final String SAVING = "saving";
    static final String SAVED = "saved";
    final MutableLiveData<String> saving = new MutableLiveData<>();
    private final Handler main = new Handler(Looper.getMainLooper());
    private File discardedCameraFile;
    private Uri discardedGrant;

    public EditorViewModel(Application application) {
        super(application);
    }

    void save(Uri source, Recipe draft) {
        if (SAVING.equals(saving.getValue())) return;
        saving.setValue(SAVING);
        AppGraph.IO.execute(() -> {
            PhotoStore photos = new PhotoStore(getApplication());
            String path = null;
            String result = SAVED;
            try {
                path = photos.importPhoto(source);
                AppGraph.actions(getApplication()).add(new Recipe(0, draft.title, draft.category,
                        draft.minutes, draft.ingredients, draft.steps, path, null));
            } catch (Exception error) {
                if (path != null) photos.delete(path);
                result = "Не удалось сохранить рецепт. Проверьте фотографию и повторите попытку.";
            }
            String outcome = result;
            main.post(() -> {
                if (discardedCameraFile != null) discardedCameraFile.delete();
                if (discardedGrant != null) {
                    try {
                        getApplication().getContentResolver().releasePersistableUriPermission(
                                discardedGrant, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    } catch (SecurityException ignored) {
                        // The grant is already gone.
                    }
                }
                saving.setValue(outcome);
            });
        });
    }

    void discardSourceWhenFinished(File file, Uri grant) {
        discardedCameraFile = file;
        discardedGrant = grant;
    }
}
