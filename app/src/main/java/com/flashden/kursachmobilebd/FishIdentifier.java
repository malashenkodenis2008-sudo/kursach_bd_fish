package com.flashden.kursachmobilebd;

import android.content.Context;
import android.graphics.Bitmap;
import android.util.Log;

import org.tensorflow.lite.DataType;
import org.tensorflow.lite.Interpreter;
import org.tensorflow.lite.support.common.FileUtil;
import org.tensorflow.lite.support.image.ImageProcessor;
import org.tensorflow.lite.support.image.TensorImage;
import org.tensorflow.lite.support.image.ops.ResizeOp;
import org.tensorflow.lite.support.tensorbuffer.TensorBuffer;

import java.io.IOException;
import java.nio.MappedByteBuffer;
import java.util.List;

public class FishIdentifier {

    private static final String TAG = "FishIdentifier";

    private static final String MODEL_FILE = "fish_model.tflite";
    private static final String LABELS_FILE = "labels.txt";
    private static final int INPUT_SIZE = 224;
    private static final float CONFIDENCE_THRESHOLD = 0.60f;
    private static final String NEGATIVE_CLASS = "not_fish";

    private Interpreter tflite;
    private List<String> labels;

    public FishIdentifier(Context context) {
        try {
            MappedByteBuffer tfliteModel = FileUtil.loadMappedFile(context, MODEL_FILE);
            Interpreter.Options tfliteOptions = new Interpreter.Options();
            tflite = new Interpreter(tfliteModel, tfliteOptions);
            labels = FileUtil.loadLabels(context, LABELS_FILE);
        } catch (IOException e) {
            Log.e(TAG, "Ошибка загрузки модели!", e);
        }
    }

    public String identify(Bitmap bitmap) {
        if (tflite == null) {
            return "Ошибка: модель не готова";
        }

        try {
            // 1. Подготовка картинки (Только ресайз, без нормализации, т.к. она внутри модели)
            TensorImage inputImageBuffer = loadImage(bitmap);

            // 2. Буфер для результата
            TensorBuffer outputProbabilityBuffer = TensorBuffer.createFixedSize(
                    new int[]{1, labels.size()},
                    DataType.FLOAT32
            );

            // 3. Запуск
            tflite.run(inputImageBuffer.getBuffer(), outputProbabilityBuffer.getBuffer().rewind());

            // 4. Поиск лучшего результата
            float[] probabilities = outputProbabilityBuffer.getFloatArray();
            int maxIndex = -1;
            float maxScore = 0.0f;

            for (int i = 0; i < probabilities.length; i++) {
                if (probabilities[i] > maxScore) {
                    maxScore = probabilities[i];
                    maxIndex = i;
                }
            }

            if (maxIndex == -1) return "Не удалось определить, повторите попытку";

            String resultLabel = labels.get(maxIndex);

            // Логируем для проверки (видно только программисту)
            Log.d(TAG, "Распознано: " + resultLabel + " с точностью: " + maxScore);

            // === ЖЕСТКАЯ ЛОГИКА ===

            // 1. Если точность низкая (меньше 60%)
            if (maxScore < CONFIDENCE_THRESHOLD) {
                return "Не удалось определить, повторите попытку";
            }

            // 2. Если это класс "не рыба" (сравнение без учета регистра)
            if (resultLabel.trim().equalsIgnoreCase(NEGATIVE_CLASS)) {
                return "Объект не является рыбой";
            }

            // 3. Если всё ок - просто возвращаем название
            return resultLabel;

        } catch (Exception e) {
            Log.e(TAG, "Критическая ошибка распознавания", e);
            return "Не удалось определить, повторите попытку";
        }
    }

    private TensorImage loadImage(final Bitmap bitmap) {
        TensorImage tImage = new TensorImage(DataType.FLOAT32);
        tImage.load(bitmap);
        ImageProcessor imageProcessor = new ImageProcessor.Builder()
                .add(new ResizeOp(INPUT_SIZE, INPUT_SIZE, ResizeOp.ResizeMethod.BILINEAR))
                .build();
        return imageProcessor.process(tImage);
    }
}