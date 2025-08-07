package com.example.ocr_audio_app;

import android.graphics.ImageFormat;
import android.media.Image;

import androidx.annotation.NonNull;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

public class OCRAnalyzer implements ImageAnalysis.Analyzer {

    public interface OCRResultListener {
        void onResult(String text);
    }

    private final OCRResultListener listener;
    private final TextRecognizer recognizer;

    public OCRAnalyzer(OCRResultListener listener) {
        this.listener = listener;
        this.recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
    }

    @Override
    public void analyze(@NonNull ImageProxy imageProxy) {
        Image mediaImage = imageProxy.getImage();
        if (mediaImage != null && imageProxy.getFormat() == ImageFormat.YUV_420_888) {
            InputImage image = InputImage.fromMediaImage(mediaImage, imageProxy.getImageInfo().getRotationDegrees());

            recognizer.process(image)
                    .addOnSuccessListener(result -> {
                        if (result != null) {
                            listener.onResult(result.getText());
                        } else {
                            listener.onResult("");
                        }
                        imageProxy.close();
                    })
                    .addOnFailureListener(e -> {
                        listener.onResult("");
                        imageProxy.close();
                    });
        } else {
            imageProxy.close();
        }
    }
}

