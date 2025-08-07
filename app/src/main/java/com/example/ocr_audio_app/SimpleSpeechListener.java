package com.example.ocr_audio_app;

import android.content.Context;
import android.speech.RecognitionListener;
import android.speech.SpeechRecognizer;
import android.os.Bundle;
import android.widget.Toast;

import java.util.ArrayList;

public class SimpleSpeechListener implements RecognitionListener {

    private final Context context;
    private final OnSpeechResultCallback callback;

    public interface OnSpeechResultCallback {
        void onResult(String textWithScores);
    }

    public SimpleSpeechListener(Context context, OnSpeechResultCallback callback) {
        this.context = context;
        this.callback = callback;
    }

    @Override
    public void onReadyForSpeech(Bundle params) {
        Toast.makeText(context, "Ready to listen...", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onBeginningOfSpeech() {
        Toast.makeText(context, "Recording started", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onEndOfSpeech() {
        Toast.makeText(context, "Recording stopped", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onResults(Bundle results) {
        ArrayList<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        float[] confidenceScores = results.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES);

        StringBuilder resultBuilder = new StringBuilder();

        if (matches != null && confidenceScores != null && matches.size() == confidenceScores.length) {
            for (int i = 0; i < matches.size(); i++) {
                resultBuilder
                        .append("• ")
                        .append(matches.get(i))
                        .append(" (Confidence: ")
                        .append(String.format("%.2f", confidenceScores[i] * 100))
                        .append("%)")
                        .append("\n");
            }
        } else if (matches != null) {
            for (String match : matches) {
                resultBuilder.append("• ").append(match).append("\n");
            }
        }

        callback.onResult(resultBuilder.toString().trim());
    }

    @Override
    public void onError(int error) {
        Toast.makeText(context, "Speech recognition error: " + error, Toast.LENGTH_SHORT).show();
        callback.onResult("Speech recognition error: " + error);
    }

    // Unused methods
    @Override public void onBufferReceived(byte[] buffer) {}
    @Override public void onPartialResults(Bundle partialResults) {}
    @Override public void onEvent(int eventType, Bundle params) {}
    @Override public void onRmsChanged(float rmsdB) {}
}
