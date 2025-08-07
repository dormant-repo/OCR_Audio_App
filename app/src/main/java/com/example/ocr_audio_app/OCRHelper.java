
package com.example.ocr_audio_app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.util.Log;

import androidx.camera.core.ImageProxy;
import androidx.camera.view.PreviewView;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

public class OCRHelper {
    private final TextRecognizer recognizer;
    private String lastRecognizedText = "";

    public OCRHelper(Context context) {
        recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);

    }

    @androidx.camera.core.ExperimentalGetImage

    public void processImageProxy(ImageProxy imageProxy) {
        if (imageProxy == null || imageProxy.getImage() == null) {
            imageProxy.close();
            return;
        }

        InputImage image = InputImage.fromMediaImage(imageProxy.getImage(), imageProxy.getImageInfo().getRotationDegrees());
        recognizer.process(image)
            .addOnSuccessListener(visionText -> {
                lastRecognizedText = visionText.getText();
                Log.d("OCR", "Recognized: " + lastRecognizedText);
                imageProxy.close();
            })
            .addOnFailureListener(e -> {
                lastRecognizedText = "";
                Log.e("OCR", "Error: " + e.getMessage());
                imageProxy.close();
            });
    }

    public String getLastRecognizedText() {
        return lastRecognizedText;
    }


    public static File captureAndSavePreview(Context context, PreviewView previewView) {
        Bitmap bitmap = Bitmap.createBitmap(
                previewView.getWidth(),
                previewView.getHeight(),
                Bitmap.Config.ARGB_8888
        );
        Canvas canvas = new Canvas(bitmap);
        previewView.draw(canvas);

        File imageFile = new File(context.getExternalFilesDir(null),
                "snap_" + System.currentTimeMillis() + ".jpg");
        try (FileOutputStream out = new FileOutputStream(imageFile)) {
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out);
            return imageFile;
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }


}
