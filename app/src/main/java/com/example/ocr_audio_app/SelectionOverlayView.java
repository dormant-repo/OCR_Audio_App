package com.example.ocr_audio_app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

public class SelectionOverlayView extends View {

    private RectF rect = null;
    private float startX, startY, endX, endY;
    private final Paint borderPaint;
    private final Paint fillPaint;

    public SelectionOverlayView(Context context) {
        this(context, null);
    }

    public SelectionOverlayView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);

        // Green solid border
        borderPaint = new Paint();
        borderPaint.setColor(0xFF00FF00); // Bright green
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(4f);

        // Transparent green fill
        fillPaint = new Paint();
        fillPaint.setColor(0x3300FF00); // Semi-transparent green (alpha = 0x33)
        fillPaint.setStyle(Paint.Style.FILL);
    }

    public void setStart(float x, float y) {
        startX = x;
        startY = y;
        endX = x;
        endY = y;
        updateRect();
    }

    public void setEnd(float x, float y) {
        endX = x;
        endY = y;
        updateRect();
    }

    private void updateRect() {
        rect = new RectF(
                Math.min(startX, endX),
                Math.min(startY, endY),
                Math.max(startX, endX),
                Math.max(startY, endY)
        );
        invalidate();
    }

    public RectF getRect() {
        return rect;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (rect != null) {
            canvas.drawRect(rect, fillPaint);   // Draw transparent fill first
            canvas.drawRect(rect, borderPaint); // Draw border on top
        }
    }
}
