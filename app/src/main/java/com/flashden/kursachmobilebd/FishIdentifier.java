package com.flashden.kursachmobilebd;

import android.content.Context;
import android.graphics.Bitmap;
import android.util.Log;

import org.tensorflow.lite.DataType;
import org.tensorflow.lite.Interpreter;
import org.tensorflow.lite.support.common.FileUtil;
import org.tensorflow.lite.support.common.ops.NormalizeOp;
import org.tensorflow.lite.support.image.ImageProcessor;
import org.tensorflow.lite.support.image.TensorImage;
import org.tensorflow.lite.support.image.ops.ResizeOp;
import org.tensorflow.lite.support.tensorbuffer.TensorBuffer;

import java.io.IOException;
import java.nio.MappedByteBuffer;
import java.util.List;
import java.util.Locale;

public class FishIdentifier {

    private static final String TAG = "FishIdentifier";
    private static final String MODEL_FILE = "fish_model.tflite";
    private static final String LABELS_FILE = "labels.txt";

    private int imageSizeX = 0;
    private int imageSizeY = 0;

    private Interpreter tflite;
    private List<String> labels;

    public FishIdentifier(Context context) {
        try {
            MappedByteBuffer tfliteModel = FileUtil.loadMappedFile(context, MODEL_FILE);
            Interpreter.Options tfliteOptions = new Interpreter.Options();
            tflite = new Interpreter(tfliteModel, tfliteOptions);

            labels = FileUtil.loadLabels(context, LABELS_FILE);

            int[] imageShape = tflite.getInputTensor(0).shape();
            imageSizeY = imageShape[1];
            imageSizeX = imageShape[2];

        } catch (IOException e) {
            Log.e(TAG, "Ошибка загрузки модели или меток!", e);
        }
    }

    public String identify(Bitmap bitmap) {
        if (tflite == null || imageSizeX == 0 || imageSizeY == 0) {
            return "Ошибка: модель не загружена";
        }

        TensorImage inputImageBuffer = loadImage(bitmap);

        int[] probabilityShape = tflite.getOutputTensor(0).shape();
        DataType probabilityDataType = tflite.getOutputTensor(0).dataType();
        TensorBuffer outputProbabilityBuffer = TensorBuffer.createFixedSize(probabilityShape, probabilityDataType);

        tflite.run(inputImageBuffer.getBuffer(), outputProbabilityBuffer.getBuffer().rewind());

        float[] probabilities = outputProbabilityBuffer.getFloatArray();
        int maxIndex = -1;
        float maxScore = 0.0f;
        for (int i = 0; i < probabilities.length; i++) {
            if (probabilities[i] > maxScore) {
                maxScore = probabilities[i];
                maxIndex = i;
            }
        }

        // =======================================================
        //     ГЛАВНОЕ ИЗМЕНЕНИЕ: УБИРАЕМ ПРОЦЕНТЫ И ЛИШНИЕ ЦИФРЫ
        // =======================================================
        if (maxIndex != -1 && maxScore > 0.6) { // Порог уверенности 60%
            String rawLabel = labels.get(maxIndex); // Получаем "сырую" метку, например "1 Окунь"

            // Проверяем, есть ли в начале метки цифра и пробел
            if (Character.isDigit(rawLabel.charAt(0)) && rawLabel.contains(" ")) {
                // Если да, то отрезаем все до первого пробела и возвращаем чистое имя
                return rawLabel.substring(rawLabel.indexOf(" ") + 1);
            } else {
                // Если цифры нет, возвращаем метку как есть
                return rawLabel;
            }
        } else {
            return "Не удалось определить вид";
        }
        // =======================================================
    }

    private TensorImage loadImage(final Bitmap bitmap) {
        TensorImage tImage = new TensorImage(tflite.getInputTensor(0).dataType());
        tImage.load(bitmap);

        ImageProcessor imageProcessor = new ImageProcessor.Builder()
                .add(new ResizeOp(imageSizeY, imageSizeX, ResizeOp.ResizeMethod.NEAREST_NEIGHBOR))
                .add(new NormalizeOp(0.0f, 255.0f))
                .build();

        return imageProcessor.process(tImage);
    }
}