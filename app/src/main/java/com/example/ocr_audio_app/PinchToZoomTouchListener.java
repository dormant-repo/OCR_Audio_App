package com.example.ocr_audio_app;

import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

public class PinchToZoomTouchListener implements View.OnTouchListener {

    private ScaleGestureDetector scaleGestureDetector;
    private float scaleFactor = 1.0f;

    public PinchToZoomTouchListener() {
    }

    @Override
    public boolean onTouch(View view, MotionEvent event) {
        if (scaleGestureDetector == null) {
            scaleGestureDetector = new ScaleGestureDetector(view.getContext(), new ScaleListener(view));
        }
        scaleGestureDetector.onTouchEvent(event);
        return true;
    }

    private class ScaleListener extends ScaleGestureDetector.SimpleOnScaleGestureListener {
        private View view;

        ScaleListener(View view) {
            this.view = view;
        }

        @Override
        public boolean onScale(ScaleGestureDetector detector) {
            scaleFactor *= detector.getScaleFactor();
            scaleFactor = Math.max(0.5f, Math.min(scaleFactor, 5.0f));
            view.setScaleX(scaleFactor);
            view.setScaleY(scaleFactor);
            return true;
        }
    }
}
