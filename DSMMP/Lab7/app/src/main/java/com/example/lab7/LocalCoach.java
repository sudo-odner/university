package com.example.lab7;

import android.content.Context;
import android.net.Uri;
import android.util.AtomicFile;
import com.google.mediapipe.tasks.genai.llminference.LlmInference;
import java.io.File;
import java.io.IOException;
import java.util.List;

final class LocalCoach {
    static final String MODEL_FILE = "Gemma3-1B-IT_multi-prefill-seq_q4_ekv2048.task";
    private static final long MODEL_BYTES = 554_661_246L;
    private static final int MAX_TOKENS = 1536;

    private final Context app;
    private final AtomicFile model;

    LocalCoach(Context context) {
        app = context.getApplicationContext();
        model = new AtomicFile(new File(app.getFilesDir(), MODEL_FILE));
    }

    boolean available() {
        return model.getBaseFile().isFile() && model.getBaseFile().length() == MODEL_BYTES;
    }

    void importModel(Uri uri) throws IOException {
        var output = model.startWrite();
        try (var input = app.getContentResolver().openInputStream(uri)) {
            if (input == null) throw new IOException("Файл модели недоступен.");
            byte[] buffer = new byte[128 * 1024];
            long total = 0;
            for (int count; (count = input.read(buffer)) != -1;) {
                total += count;
                if (total > MODEL_BYTES) throw badModel();
                output.write(buffer, 0, count);
            }
            if (total != MODEL_BYTES) throw badModel();
            model.finishWrite(output);
        } catch (IOException | RuntimeException failure) {
            model.failWrite(output);
            throw failure;
        }
    }

    CoachApi.Suggestion ask(List<CoachApi.Message> messages, String question) throws CoachApi.Failure {
        var options = LlmInference.LlmInferenceOptions.builder()
                .setModelPath(model.getBaseFile().getAbsolutePath())
                .setMaxTokens(MAX_TOKENS)
                .setPreferredBackend(LlmInference.Backend.CPU)
                .build();
        try (var engine = LlmInference.createFromOptions(app, options)) {
            String instructions = "Ты помощник по тренировкам. Ответь кратко по-русски, только по технике "
                    + "или нагрузке. Не назначай лечение. При боли посоветуй остановиться и обратиться "
                    + "к специалисту. Не предлагай резко повышать нагрузку. Если данных мало, скажи об этом.\n\n";
            String full = messages.get(messages.size() - 1).content;
            String prompt = instructions + full;
            if (engine.sizeInTokens(prompt) > 1100) prompt = instructions + question;
            if (engine.sizeInTokens(prompt) > 1100)
                throw new CoachApi.Failure("Сократите вопрос для модели на телефоне.");
            return CoachApi.parse(engine.generateResponse(prompt));
        } catch (RuntimeException | LinkageError failure) {
            throw new CoachApi.Failure("Не удалось запустить Gemma на этом устройстве.");
        }
    }

    private static IOException badModel() {
        return new IOException("Выберите официальный файл " + MODEL_FILE + ".");
    }

}
