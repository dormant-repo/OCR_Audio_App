package com.example.ocr_audio_app;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.graphics.RectF;
import android.os.Bundle;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.exifinterface.media.ExifInterface;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.io.File;

public class FullImageActivity extends AppCompatActivity {

    private ImageView fullImageView;
    private Button ocrSelectedButton;
    private SelectionOverlayView selectionOverlay;
    private Bitmap bitmap;
    private float displayedImageWidth;
    private float displayedImageHeight;
    private float imageViewOffsetX;
    private float imageViewOffsetY;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_full_image);

        // Prevent screen from sleeping
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        fullImageView = findViewById(R.id.fullImageView);
        ocrSelectedButton = findViewById(R.id.ocrSelectedButton);
        selectionOverlay = findViewById(R.id.selectionOverlay);

        String imagePath = getIntent().getStringExtra("imagePath");
        if (imagePath != null) {
            File imageFile = new File(imagePath);
            if (imageFile.exists()) {
                Bitmap original = BitmapFactory.decodeFile(imagePath);



                int exifOrientation = -1;
                try {
                    ExifInterface exif = new ExifInterface(imagePath);
                    exifOrientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
                    Log.d("EXIF", "Orientation: " + exifOrientation);

                    // Copy to clipboard
                    android.content.ClipboardManager clipboard = (android.content.ClipboardManager)
                            getSystemService(CLIPBOARD_SERVICE);
                    android.content.ClipData clip = android.content.ClipData.newPlainText("EXIF Orientation", "EXIF Orientation: " + exifOrientation);
                    clipboard.setPrimaryClip(clip);

//                    Toast.makeText(this, "EXIF orientation copied to clipboard", Toast.LENGTH_SHORT).show();

                    // Apply rotation if needed
                    bitmap = rotateBitmapIfNeeded(original, imagePath);

                } catch (Exception e) {
                    Log.e("EXIF", "Failed to read EXIF", e);
                    bitmap = original;
                }





                if (bitmap.getWidth() > bitmap.getHeight()) {
                    bitmap = rotateBitmap(bitmap, 90);
                }

                fullImageView.setImageBitmap(bitmap);

                fullImageView.post(() -> calculateImageOffset(bitmap));
            }
        }

        fullImageView.setOnTouchListener((v, event) -> {
            float touchX = event.getX();
            float touchY = event.getY();
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    selectionOverlay.setStart(touchX, touchY);
                    return true;
                case MotionEvent.ACTION_MOVE:
                case MotionEvent.ACTION_UP:
                    selectionOverlay.setEnd(touchX, touchY);
                    return true;
            }
            return false;
        });

        ocrSelectedButton.setOnClickListener(v -> performOcrOnSelectedRegion());
    }

    private void calculateImageOffset(Bitmap bitmap) {
        float viewWidth = fullImageView.getWidth();
        float viewHeight = fullImageView.getHeight();
        float imageRatio = (float) bitmap.getWidth() / bitmap.getHeight();
        float viewRatio = viewWidth / viewHeight;

        if (imageRatio > viewRatio) {
            // Image is constrained by width
            displayedImageWidth = viewWidth;
            displayedImageHeight = viewWidth / imageRatio;
        } else {
            // Image is constrained by height
            displayedImageHeight = viewHeight;
            displayedImageWidth = viewHeight * imageRatio;
        }

        imageViewOffsetX = (viewWidth - displayedImageWidth) / 2f;
        imageViewOffsetY = (viewHeight - displayedImageHeight) / 2f;
    }

    private void performOcrOnSelectedRegion() {
        RectF rect = selectionOverlay.getRect();
        if (bitmap == null || rect == null) {
            finish();
            return;
        }

        // Convert overlay rect (view coords) → image bitmap coords
        float scaleX = bitmap.getWidth() / displayedImageWidth;
        float scaleY = bitmap.getHeight() / displayedImageHeight;

        float left = (rect.left - imageViewOffsetX) * scaleX;
        float top = (rect.top - imageViewOffsetY) * scaleY;
        float right = (rect.right - imageViewOffsetX) * scaleX;
        float bottom = (rect.bottom - imageViewOffsetY) * scaleY;

        int x = Math.max(0, (int) left);
        int y = Math.max(0, (int) top);
        int width = Math.min(bitmap.getWidth() - x, (int) (right - left));
        int height = Math.min(bitmap.getHeight() - y, (int) (bottom - top));

        if (width <= 0 || height <= 0) {
            finish();
            return;
        }

        Bitmap cropped = Bitmap.createBitmap(bitmap, x, y, width, height);
        InputImage image = InputImage.fromBitmap(cropped, 0);
        TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);

        recognizer.process(image)
                .addOnSuccessListener(result -> {
                    Intent intent = new Intent(FullImageActivity.this, OcrResultActivity.class);
                    intent.putExtra("selectedOcrText", result.getText());
                    intent.putExtra("imagePath", getIntent().getStringExtra("imagePath"));
                    startActivity(intent);
                })
                .addOnFailureListener(e -> finish());
    }

    private Bitmap rotateBitmapIfNeeded(Bitmap bitmap, String path) {
        try {
            ExifInterface exif = new ExifInterface(path);
            int orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            switch (orientation) {
                case ExifInterface.ORIENTATION_ROTATE_90:
                    return rotateBitmap(bitmap, 90);
                case ExifInterface.ORIENTATION_ROTATE_180:
                    return rotateBitmap(bitmap, 180);
                case ExifInterface.ORIENTATION_ROTATE_270:
                    return rotateBitmap(bitmap, 270);
                default:
                    return bitmap;
            }
        } catch (Exception e) {
            Log.e("FullImageActivity", "Failed to read EXIF", e);
            return bitmap;
        }
    }

    private Bitmap rotateBitmap(Bitmap src, int degrees) {
        Matrix matrix = new Matrix();
        matrix.postRotate(degrees);
        return Bitmap.createBitmap(src, 0, 0, src.getWidth(), src.getHeight(), matrix, true);
    }
}
