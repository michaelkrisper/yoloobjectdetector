package com.example.gesturedetector;

import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

public class GraphicOverlay extends View {
    private final Object lock = new Object();
    private final List<Graphic> graphics = new ArrayList<>();

    public static abstract class Graphic {
        private GraphicOverlay overlay;

        public Graphic(GraphicOverlay overlay) {
            this.overlay = overlay;
        }

        public abstract void draw(Canvas canvas);

        public float scale(float x) {
            return x * overlay.getWidthScaleFactor();
        }

        public float translateX(float x) {
            if (overlay.isFrontFacing()) {
                return overlay.getWidth() - scale(x);
            } else {
                return scale(x);
            }
        }

        public float translateY(float y) {
            return scale(y);
        }

        public GraphicOverlay getOverlay() {
            return overlay;
        }
    }

    public GraphicOverlay(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public void clear() {
        synchronized (lock) {
            graphics.clear();
        }
        postInvalidate();
    }

    public void add(Graphic graphic) {
        synchronized (lock) {
            graphics.add(graphic);
        }
    }

    public void remove(Graphic graphic) {
        synchronized (lock) {
            graphics.remove(graphic);
        }
        postInvalidate();
    }

    private int imageWidth;
    private int imageHeight;
    private boolean isFrontFacing;

    public void setCameraInfo(int width, int height, boolean isFrontFacing) {
        this.imageWidth = width;
        this.imageHeight = height;
        this.isFrontFacing = isFrontFacing;
        postInvalidate();
    }

    public float getWidthScaleFactor() {
        return (float) getWidth() / imageWidth;
    }

    public float getHeightScaleFactor() {
        return (float) getHeight() / imageHeight;
    }

    public boolean isFrontFacing() {
        return isFrontFacing;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        synchronized (lock) {
            for (Graphic graphic : graphics) {
                graphic.draw(canvas);
            }
        }
    }
}
