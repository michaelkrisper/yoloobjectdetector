package com.example.gesturedetector;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import android.content.pm.PackageManager;
import android.os.Bundle;
import android.util.Log;
import android.util.Size;

import com.google.common.util.concurrent.ListenableFuture;

import java.util.concurrent.ExecutionException;

public class MainActivity extends AppCompatActivity {
    private static final String TAG = "MainActivity";
    private static final int PERMISSION_REQUEST_CODE = 100;
    private ListenableFuture<ProcessCameraProvider> cameraProviderFuture;
    private PreviewView previewView;
    private GraphicOverlay graphicOverlay;
    private ImageAnalysis imageAnalysis;
    private com.google.mlkit.vision.pose.PoseDetector poseDetector;
    private com.google.mlkit.vision.face.FaceDetector faceDetector;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        previewView = findViewById(R.id.preview_view);
        graphicOverlay = findViewById(R.id.graphic_overlay);

        poseDetector = com.google.mlkit.vision.pose.PoseDetection.getClient(
                new com.google.mlkit.vision.pose.defaults.PoseDetectorOptions.Builder()
                        .setDetectorMode(com.google.mlkit.vision.pose.defaults.PoseDetectorOptions.STREAM_MODE)
                        .build());

        faceDetector = com.google.mlkit.vision.face.FaceDetection.getClient(
                new com.google.mlkit.vision.face.FaceDetectorOptions.Builder()
                        .setPerformanceMode(com.google.mlkit.vision.face.FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                        .setClassificationMode(com.google.mlkit.vision.face.FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
                        .build());

        if (allPermissionsGranted()) {
            startCamera();
        } else {
            ActivityCompat.requestPermissions(
                    this, new String[]{"android.permission.CAMERA"}, PERMISSION_REQUEST_CODE);
        }
    }

    private void startCamera() {
        cameraProviderFuture = ProcessCameraProvider.getInstance(this);
        cameraProviderFuture.addListener(() -> {
            try {
                ProcessCameraProvider cameraProvider = cameraProviderFuture.get();
                bindPreview(cameraProvider);
            } catch (ExecutionException | InterruptedException e) {
                // No errors need to be handled for this Future.
                // This should never be reached.
            }
        }, ContextCompat.getMainExecutor(this));
    }

    void bindPreview(@NonNull ProcessCameraProvider cameraProvider) {
        Preview preview = new Preview.Builder()
                .build();

        CameraSelector cameraSelector = new CameraSelector.Builder()
                .requireLensFacing(CameraSelector.LENS_FACING_BACK)
                .build();

        preview.setSurfaceProvider(previewView.getSurfaceProvider());

        imageAnalysis =
                new ImageAnalysis.Builder()
                        .setTargetResolution(new Size(1280, 720))
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build();

        imageAnalysis.setAnalyzer(ContextCompat.getMainExecutor(this), imageProxy -> {
            graphicOverlay.clear();
            @androidx.camera.core.ExperimentalGetImage
            android.media.Image mediaImage = imageProxy.getImage();
            if (mediaImage != null) {
                com.google.mlkit.vision.common.InputImage image =
                        com.google.mlkit.vision.common.InputImage.fromMediaImage(mediaImage, imageProxy.getImageInfo().getRotationDegrees());

                com.google.android.gms.tasks.Task<com.google.mlkit.vision.pose.Pose> poseTask = poseDetector.process(image);
                com.google.android.gms.tasks.Task<java.util.List<com.google.mlkit.vision.face.Face>> faceTask = faceDetector.process(image);

                com.google.android.gms.tasks.Tasks.whenAll(poseTask, faceTask)
                        .addOnSuccessListener(
                                aVoid -> {
                                    com.google.mlkit.vision.pose.Pose pose = poseTask.getResult();
                                    java.util.List<com.google.mlkit.vision.face.Face> faces = faceTask.getResult();
                                    if (faces != null && !faces.isEmpty()) {
                                        graphicOverlay.add(new PoseAndFaceProcessor(graphicOverlay, pose, faces.get(0)));
                                    } else {
                                        graphicOverlay.add(new PoseAndFaceProcessor(graphicOverlay, pose, null));
                                    }
                                    imageProxy.close();
                                })
                        .addOnFailureListener(
                                e -> {
                                    Log.e(TAG, "Pose or face detection failed", e);
                                    imageProxy.close();
                                });
            }
        });

        cameraProvider.bindToLifecycle(this, cameraSelector, imageAnalysis, preview);
    }

    private boolean allPermissionsGranted() {
        return ContextCompat.checkSelfPermission(
                this, "android.permission.CAMERA") == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (allPermissionsGranted()) {
                startCamera();
            } else {
                Log.e(TAG, "Permissions not granted by the user.");
                finish();
            }
        }
    }
}
