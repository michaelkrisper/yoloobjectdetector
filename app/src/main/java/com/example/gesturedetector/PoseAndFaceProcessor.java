package com.example.gesturedetector;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;

import com.google.mlkit.vision.common.PointF3D;
import com.google.mlkit.vision.face.Face;
import com.google.mlkit.vision.face.FaceContour;
import com.google.mlkit.vision.face.FaceLandmark;
import com.google.mlkit.vision.pose.Pose;
import com.google.mlkit.vision.pose.PoseLandmark;

import java.util.List;

public class PoseAndFaceProcessor extends GraphicOverlay.Graphic {
    private static final float STROKE_WIDTH = 10.0f;
    private static final float DOT_RADIUS = 8.0f;

    private final Pose pose;
    private final Face face;

    private final Paint paint;

    public PoseAndFaceProcessor(GraphicOverlay overlay, Pose pose, Face face) {
        super(overlay);
        this.pose = pose;
        this.face = face;

        paint = new Paint();
        paint.setColor(Color.WHITE);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(STROKE_WIDTH);
    }

    @Override
    public void draw(Canvas canvas) {
        if (pose != null) {
            drawPose(canvas);
        }
        if (face != null) {
            drawFace(canvas);
        }
    }

    private void drawPose(Canvas canvas) {
        List<PoseLandmark> landmarks = pose.getAllPoseLandmarks();
        if (landmarks.isEmpty()) {
            return;
        }

        // Draw all the points
        for (PoseLandmark landmark : landmarks) {
            drawPoint(canvas, landmark.getPosition3D());
        }

        // Draw the lines
        PoseLandmark leftShoulder = pose.getPoseLandmark(PoseLandmark.LEFT_SHOULDER);
        PoseLandmark rightShoulder = pose.getPoseLandmark(PoseLandmark.RIGHT_SHOULDER);
        PoseLandmark leftElbow = pose.getPoseLandmark(PoseLandmark.LEFT_ELBOW);
        PoseLandmark rightElbow = pose.getPoseLandmark(PoseLandmark.RIGHT_ELBOW);
        PoseLandmark leftWrist = pose.getPoseLandmark(PoseLandmark.LEFT_WRIST);
        PoseLandmark rightWrist = pose.getPoseLandmark(PoseLandmark.RIGHT_WRIST);
        PoseLandmark leftHip = pose.getPoseLandmark(PoseLandmark.LEFT_HIP);
        PoseLandmark rightHip = pose.getPoseLandmark(PoseLandmark.RIGHT_HIP);
        PoseLandmark leftKnee = pose.getPoseLandmark(PoseLandmark.LEFT_KNEE);
        PoseLandmark rightKnee = pose.getPoseLandmark(PoseLandmark.RIGHT_KNEE);
        PoseLandmark leftAnkle = pose.getPoseLandmark(PoseLandmark.LEFT_ANKLE);
        PoseLandmark rightAnkle = pose.getPoseLandmark(PoseLandmark.RIGHT_ANKLE);

        drawLine(canvas, leftShoulder, rightShoulder);
        drawLine(canvas, leftShoulder, leftElbow);
        drawLine(canvas, leftElbow, leftWrist);
        drawLine(canvas, rightShoulder, rightElbow);
        drawLine(canvas, rightElbow, rightWrist);
        drawLine(canvas, leftShoulder, leftHip);
        drawLine(canvas, rightShoulder, rightHip);
        drawLine(canvas, leftHip, rightHip);
        drawLine(canvas, leftHip, leftKnee);
        drawLine(canvas, leftKnee, leftAnkle);
        drawLine(canvas, rightHip, rightKnee);
        drawLine(canvas, rightKnee, rightAnkle);
    }

    private void drawFace(Canvas canvas) {
        // Draws a circle around the face.
        float x = translateX(face.getBoundingBox().centerX());
        float y = translateY(face.getBoundingBox().centerY());
        float xOffset = scale(face.getBoundingBox().width() / 2.0f);
        float yOffset = scale(face.getBoundingBox().height() / 2.0f);
        float left = x - xOffset;
        float top = y - yOffset;
        float right = x + xOffset;
        float bottom = y + yOffset;
        canvas.drawRect(left, top, right, bottom, paint);

        // Draw all face contours.
        for (FaceContour contour : face.getAllContours()) {
            for (com.google.mlkit.vision.common.PointF point : contour.getPoints()) {
                canvas.drawCircle(translateX(point.x), translateY(point.y), DOT_RADIUS, paint);
            }
        }

        // Draw smiling or frowning status
        if (face.getSmilingProbability() != null) {
            if (face.getSmilingProbability() > 0.5) {
                paint.setColor(Color.GREEN);
                canvas.drawText("Smiling", x, y - yOffset - 10, paint);
            } else {
                paint.setColor(Color.RED);
                canvas.drawText("Frowning", x, y - yOffset - 10, paint);
            }
            paint.setColor(Color.WHITE); // Reset color
        }
    }

    void drawPoint(Canvas canvas, PointF3D point) {
        canvas.drawCircle(translateX(point.getX()), translateY(point.getY()), DOT_RADIUS, paint);
    }

    void drawLine(Canvas canvas, PoseLandmark start, PoseLandmark end) {
        if (start != null && end != null) {
            canvas.drawLine(
                    translateX(start.getPosition3D().getX()),
                    translateY(start.getPosition3D().getY()),
                    translateX(end.getPosition3D().getX()),
                    translateY(end.getPosition3D().getY()),
                    paint);
        }
    }
}
