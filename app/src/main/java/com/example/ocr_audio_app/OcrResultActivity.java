// OcrResultActivity.java
package com.example.ocr_audio_app;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.os.Bundle;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.exifinterface.media.ExifInterface;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.io.File;

public class OcrResultActivity extends AppCompatActivity {

    private TextView resultTextView;
    private File imgFile;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ocr_result);

        // Prevent screen from sleeping
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        resultTextView = findViewById(R.id.resultTextView);
        ImageView thumbnailImageView = findViewById(R.id.thumbnailImageView);
        Button copyWithPromptButton = findViewById(R.id.copyWithPromptButton);
        Button copyPlainButton = findViewById(R.id.copyPlainButton);

        Intent intent = getIntent();
        String selectedOcrText = intent.getStringExtra("selectedOcrText");
        String transcribedText = intent.getStringExtra("transcribedText");
        String imagePath = intent.getStringExtra("imagePath");

        if (imagePath != null) {
            imgFile = new File(imagePath);
            if (imgFile.exists()) {
                Bitmap bitmap = BitmapFactory.decodeFile(imgFile.getAbsolutePath());
                Bitmap rotatedBitmap = rotateBitmapIfNeeded(bitmap, imgFile.getAbsolutePath());
                thumbnailImageView.setImageBitmap(rotatedBitmap);

                thumbnailImageView.setOnClickListener(v -> {
                    Intent fullImageIntent = new Intent(OcrResultActivity.this, FullImageActivity.class);
                    fullImageIntent.putExtra("imagePath", imgFile.getAbsolutePath());
                    startActivity(fullImageIntent);
                });
            }
        }

        if (selectedOcrText != null && !selectedOcrText.isEmpty()) {
            resultTextView.setText(selectedOcrText);
        } else if (transcribedText != null && !transcribedText.isEmpty()) {
            resultTextView.setText(transcribedText);
        } else if (imgFile != null && imgFile.exists()) {
            Bitmap fallbackBitmap = BitmapFactory.decodeFile(imgFile.getAbsolutePath());
            runOcr(rotateBitmapIfNeeded(fallbackBitmap, imgFile.getAbsolutePath()));
        } else {
            resultTextView.setText("No image or transcribed text received.");
        }

        copyWithPromptButton.setOnClickListener(v -> {
            String text = resultTextView.getText().toString().trim();
            String text1 = "1. Below is a question from a LIVE interview. What are some questions to ask the interviewer for a start? Begin by putting down some assumptions if any. \n" +
                    "\n" +
                    "2. Create 2 strategies. First is the naïve/inefficient method. I want two naïve/inefficient methods. Of the two naïve/inefficient methods, recommend which one is 'better' and explain in detail why. Add the pros and cons of the two naïve/inefficient methods given. Calculate the time and space complexity of both naïve/inefficient methods and explain in detail on how you got it.\n" +
                    "\n" +
                    "3. The second is the efficient one. Create 2 efficient methods. Of the two efficient methods, recommend which one is 'better' and explain in detail why. Add the pros and cons of the two efficient methods given. Calculate the time and space complexity of both efficient methods and explain in detail on how you got it.\n" +
                    "\n" +
                    "GENERAL RULES:\n" +
                    "4. For all, if you choose a data structure or algorithm, explain why you chose them, and why not other close ones (e.g. why a stack and not a queue? Why DFS and not BFS?)\n" +
                    "5. For all codes generated, comment every single line to explain what that line does\n" +
                    "6. Sometimes, I may include test cases. Use them, and generate 3 more of your own testcases.\n" +
                    "7. Answer all questions in Python only.   \n" +
                    "8. Explain in very simple english, do not use English higher than a 6th grader.\n" +
                    "9. Clarifying questions in one section, assumptions in another section. \n" +
                    "10. Use basic python built-in libraries for all solutions. \n" +
                    "11. Write the full code for all solutions, DO NOT truncate even if the code is repetitive. (multiple if,else, multiple switch case, etc)\n" +
                    "12. Comment every single line of code at the side in detail. Explain for code blocks, ( e.g. why nested? why add/subtract the variable by 1 ? ) . \n" +
                    "14. Give all time and space complexity in terms of n (e.g.  O(n), O(n+1), etc.\n" +
                    "15. for all solutions given, draw ascii diagrams on how all solutions work, all steps must be labelled. If using specific data structures, it must be drawn. (e.g. graph and connectors, queues and arrays must be drawn)\n" +
                    "16. Do not use any pythonic code. Write very simple code that is understood in most languages.";
            String formatted = text1 + "   \n\n\n Question below: \n\n\n" + " \" " +  text + " \" ";
            copyToClipboard(formatted, "Copied with prompt");
        });

        copyPlainButton.setOnClickListener(v -> {
            String text = resultTextView.getText().toString().trim();
            copyToClipboard(text, "OCR text copied");
        });

        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }


    private void runOcr(Bitmap bitmap) {
        InputImage image = InputImage.fromBitmap(bitmap, 0);
        TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);

        recognizer.process(image)
                .addOnSuccessListener(visionText -> {
                    resultTextView.setText(visionText.getText().isEmpty() ? "No text detected." : visionText.getText());
                })
                .addOnFailureListener(e -> {
                    resultTextView.setText("OCR failed: " + e.getMessage());
                    Toast.makeText(this, "OCR failed", Toast.LENGTH_SHORT).show();
                });
    }

    private void copyToClipboard(String text, String toastMsg) {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        clipboard.setPrimaryClip(ClipData.newPlainText("OCR", text));
        Toast.makeText(this, toastMsg, Toast.LENGTH_SHORT).show();
    }

    private Bitmap rotateBitmapIfNeeded(Bitmap bitmap, String path) {
        try {
            ExifInterface exif = new ExifInterface(path);
            int orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);

            switch (orientation) {
                case ExifInterface.ORIENTATION_ROTATE_90: return rotateBitmap(bitmap, 90);
                case ExifInterface.ORIENTATION_ROTATE_180: return rotateBitmap(bitmap, 180);
                case ExifInterface.ORIENTATION_ROTATE_270: return rotateBitmap(bitmap, 270);
                default: return bitmap;
            }
        } catch (Exception e) {
            return bitmap;
        }
    }

    private Bitmap rotateBitmap(Bitmap bitmap, int degree) {
        Matrix matrix = new Matrix();
        matrix.postRotate(degree);
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
    }
}
