package com.example.lab4.presentation.photo;

import android.content.Context;
import android.graphics.Matrix;
import android.graphics.RectF;
import android.view.GestureDetector;
import android.graphics.drawable.Drawable;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import androidx.appcompat.widget.AppCompatImageView;

public class ZoomImageView extends AppCompatImageView {
    private final Matrix matrix = new Matrix();
    private final ScaleGestureDetector detector;
    private final GestureDetector taps;
    private int activePointer = MotionEvent.INVALID_POINTER_ID;
    private float scale = 1f, lastX, lastY;
    public ZoomImageView(Context context) {
        super(context); setScaleType(ScaleType.MATRIX);
        detector = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScale(ScaleGestureDetector d) {
                float next = Math.max(1f, Math.min(5f, scale * d.getScaleFactor()));
                float factor = next / scale; scale = next;
                matrix.postScale(factor, factor, d.getFocusX(), d.getFocusY());
                applyBounds();
                return true;
            }
        });
        taps = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent event) { return true; }

            @Override public boolean onDoubleTap(MotionEvent event) {
                if (scale > 1f) fit();
                else {
                    scale = 2.5f;
                    matrix.postScale(scale, scale, event.getX(), event.getY());
                    applyBounds();
                }
                return true;
            }
        });
    }
    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) { super.onSizeChanged(w,h,oldw,oldh); fit(); }
    @Override public void setImageDrawable(Drawable drawable) { super.setImageDrawable(drawable); fit(); }
    private void fit() {
        Drawable d = getDrawable();
        if (matrix == null || d == null || getWidth() == 0 || getHeight() == 0 || d.getIntrinsicWidth() <= 0 || d.getIntrinsicHeight() <= 0) return;
        matrix.reset(); scale = 1f;
        float fit = Math.min((float)getWidth()/d.getIntrinsicWidth(), (float)getHeight()/d.getIntrinsicHeight());
        matrix.postScale(fit, fit);
        matrix.postTranslate((getWidth()-d.getIntrinsicWidth()*fit)/2f, (getHeight()-d.getIntrinsicHeight()*fit)/2f);
        setImageMatrix(matrix);
    }
    private void applyBounds() {
        Drawable image = getDrawable();
        if (image == null) return;
        RectF bounds = new RectF(0, 0, image.getIntrinsicWidth(), image.getIntrinsicHeight());
        matrix.mapRect(bounds);
        matrix.postTranslate(correction(bounds.left, bounds.right, getWidth()),
                correction(bounds.top, bounds.bottom, getHeight()));
        setImageMatrix(matrix);
    }

    private float correction(float start, float end, int size) {
        if (end - start <= size) return (size - start - end) / 2f;
        if (start > 0) return -start;
        return Math.max(0, size - end);
    }

    private void track(MotionEvent event, int index) {
        activePointer = event.getPointerId(index);
        lastX = event.getX(index);
        lastY = event.getY(index);
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        detector.onTouchEvent(event);
        taps.onTouchEvent(event);
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                track(event, 0);
                break;
            case MotionEvent.ACTION_POINTER_UP:
                track(event, event.getActionIndex() == 0 ? 1 : 0);
                break;
            case MotionEvent.ACTION_MOVE:
                int index = event.findPointerIndex(activePointer);
                if (index >= 0 && event.getPointerCount() == 1 && !detector.isInProgress()) {
                    if (scale > 1f) {
                        matrix.postTranslate(event.getX(index) - lastX, event.getY(index) - lastY);
                        applyBounds();
                    }
                    track(event, index);
                }
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                activePointer = MotionEvent.INVALID_POINTER_ID;
                break;
        }
        return true;
    }
}
