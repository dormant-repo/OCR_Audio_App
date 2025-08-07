package com.example.ocr_audio_app;
import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.util.Size;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.Camera;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.ImageCapture.OutputFileOptions;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import com.google.common.util.concurrent.ListenableFuture;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.Executor;

public class MainActivity extends AppCompatActivity {

    private PreviewView cameraPreview;
    private TextView zoomLevelText;
    private ImageCapture imageCapture;
    private float currentZoom = 1.0f;
    private Camera camera;
    private Handler zoomHandler = new Handler();
    private Runnable zoomRunnable;
    private boolean isZoomingIn = false;
    private SpeechRecognizer speechRecognizer;
    private Intent speechIntent;
    private boolean isRecording = false;
    private SeekBar zoomSeekBar;
    private final float minZoom = 0.6f;
    private final float maxZoom = 6.0f;
    private boolean sliderAdjusting = false;

    private static final int REQUEST_CODE_PERMISSIONS = 1001;
    private static final String[] REQUIRED_PERMISSIONS = new String[]{
            Manifest.permission.CAMERA,
            Manifest.permission.RECORD_AUDIO
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Prevent screen from sleeping
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        cameraPreview = findViewById(R.id.cameraPreview);
        zoomLevelText = findViewById(R.id.zoomLevelText);
        zoomLevelText.setTextColor(getResources().getColor(android.R.color.white));
        zoomSeekBar = findViewById(R.id.zoomSeekBar);

        if (allPermissionsGranted()) {
            startCamera();
        } else {
            ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, REQUEST_CODE_PERMISSIONS);
        }

        setupListeners();
        setupSpeechRecognition();



        zoomSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (camera != null && fromUser) {
                    sliderAdjusting = true;
                    float ratio = minZoom + (progress / 100f) * (maxZoom - minZoom);
                    camera.getCameraControl().setZoomRatio(ratio);
                    currentZoom = ratio;
                    zoomLevelText.setText("Zoom: " + String.format(Locale.US, "%.1f", currentZoom) + "x");
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
                sliderAdjusting = true;
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                sliderAdjusting = false;
            }
        });

    }



    private void setupListeners() {
        Button zoomInButton = findViewById(R.id.zoomInButton);
        Button zoomOutButton = findViewById(R.id.zoomOutButton);
        Button captureButton = findViewById(R.id.snapButton);
        Button micButton = findViewById(R.id.micButton);

        View.OnTouchListener zoomTouchListener = (v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    isZoomingIn = (v.getId() == R.id.zoomInButton);
                    zoomRunnable = new Runnable() {
                        @Override
                        public void run() {
                            adjustZoom(isZoomingIn ? 0.05f : -0.05f);
                            zoomHandler.postDelayed(this, 100);
                        }
                    };
                    zoomHandler.post(zoomRunnable);
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    zoomHandler.removeCallbacks(zoomRunnable);
                    return true;
            }
            return false;
        };

        zoomInButton.setOnTouchListener(zoomTouchListener);
        zoomOutButton.setOnTouchListener(zoomTouchListener);

        captureButton.setOnClickListener(v -> takePhoto());
        micButton.setOnClickListener(v -> toggleRecording());
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture = ProcessCameraProvider.getInstance(this);
        Executor executor = ContextCompat.getMainExecutor(this);

        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();

                Preview preview = new Preview.Builder().build();

                imageCapture = new ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                        .setTargetRotation(Surface.ROTATION_90)  // force portrait orientation
                        .build();

                CameraSelector cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA;

                cameraProvider.unbindAll();
                camera = cameraProvider.bindToLifecycle(this, cameraSelector, preview, imageCapture);
                preview.setSurfaceProvider(cameraPreview.getSurfaceProvider());

            } catch (Exception e) {
                e.printStackTrace();
            }
        }, executor);
    }


    private void takePhoto() {
        if (imageCapture == null) return;

        File photoFile = new File(getExternalFilesDir(null),
                "IMG_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date()) + ".jpg");

        OutputFileOptions outputOptions = new OutputFileOptions.Builder(photoFile).build();

        imageCapture.takePicture(outputOptions, ContextCompat.getMainExecutor(this),
                new ImageCapture.OnImageSavedCallback() {
                    @Override
                    public void onImageSaved(@NonNull ImageCapture.OutputFileResults outputFileResults) {

                        Intent intent = new Intent(MainActivity.this, FullImageActivity.class);
                        intent.putExtra("imagePath", photoFile.getAbsolutePath());
                        startActivity(intent);

                    }

                    @Override
                    public void onError(@NonNull ImageCaptureException exception) {
                        Toast.makeText(MainActivity.this, "Photo capture failed: " + exception.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void setupSpeechRecognition() {
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
        speechIntent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        speechIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        speechIntent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        speechIntent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault());

        speechRecognizer.setRecognitionListener(new RecognitionListener() {
            @Override public void onReadyForSpeech(Bundle params) {}
            @Override public void onBeginningOfSpeech() {}
            @Override public void onRmsChanged(float rmsdB) {}
            @Override public void onBufferReceived(byte[] buffer) {}
            @Override public void onEndOfSpeech() {}
            @Override public void onError(int error) {
                Toast.makeText(MainActivity.this, "Speech error: " + error, Toast.LENGTH_SHORT).show();
                isRecording = false;
            }

            @Override
            public void onResults(Bundle results) {
                ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                float[] scores = results.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES);
                if (matches != null && scores != null) {
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < matches.size(); i++) {
                        sb.append("• ").append(matches.get(i)).append(" (Confidence: ")
                                .append(String.format(Locale.US, "%.2f", scores[i])).append(")\n");
                    }
                    Intent intent = new Intent(MainActivity.this, OcrResultActivity.class);
                    intent.putExtra("transcribedText", sb.toString());
                    startActivity(intent);
                }
                isRecording = false;
            }

            @Override public void onPartialResults(Bundle partialResults) {}
            @Override public void onEvent(int eventType, Bundle params) {}
        });
    }

    private void toggleRecording() {
        if (!isRecording) {
            speechRecognizer.startListening(speechIntent);
            isRecording = true;
            Toast.makeText(this, "Recording started", Toast.LENGTH_SHORT).show();
        } else {
            speechRecognizer.stopListening();
            isRecording = false;
            Toast.makeText(this, "Recording stopped", Toast.LENGTH_SHORT).show();
        }
    }

    private void adjustZoom(float delta) {
        if (camera != null) {
            float maxRatio = camera.getCameraInfo().getZoomState().getValue().getMaxZoomRatio();
            float boundedMax = Math.min(maxRatio, maxZoom);
            float newZoom = Math.max(minZoom, Math.min(currentZoom + delta, boundedMax));
            camera.getCameraControl().setZoomRatio(newZoom);
            currentZoom = newZoom;
            zoomLevelText.setText("Zoom: " + String.format(Locale.US, "%.1f", currentZoom) + "x");

            if (!sliderAdjusting) {
                int progress = (int) ((currentZoom - minZoom) / (maxZoom - minZoom) * 100);
                zoomSeekBar.setProgress(Math.min(progress, 100));
            }
        }
    }


    private boolean allPermissionsGranted() {
        for (String permission : REQUIRED_PERMISSIONS) {
            if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED)
                return false;
        }
        return true;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CODE_PERMISSIONS) {
            if (allPermissionsGranted()) {
                startCamera();
            } else {
                Toast.makeText(this, "Permissions denied", Toast.LENGTH_SHORT).show();
                finish();
            }
        }
    }
}
