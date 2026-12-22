
package com.alfamarket.stok;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import androidx.activity.ComponentActivity;

import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.barcode.BarcodeScanner;
import com.google.mlkit.vision.barcode.BarcodeScannerOptions;
import com.google.mlkit.vision.barcode.BarcodeScanning;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.common.InputImage;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;

public class ScannerActivity extends ComponentActivity {

    private static final int CAMERA_REQUEST = 2001;

    private PreviewView previewView;
    private BarcodeScanner scanner;
    private ProcessCameraProvider cameraProvider;

    private final AtomicBoolean scanning =
        new AtomicBoolean(false);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);

        createScreen();

        if (ContextCompat.checkSelfPermission(
                this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {

            startCamera();

        } else {

            requestPermissions(
                new String[]{Manifest.permission.CAMERA},
                CAMERA_REQUEST
            );
        }
    }

    private void createScreen() {

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);

        TextView title = new TextView(this);
        title.setText("BARKOD OKUT");
        title.setTextColor(Color.WHITE);
        title.setTextSize(20);
        title.setTypeface(null, Typeface.BOLD);
        title.setGravity(Gravity.CENTER);

        FrameLayout.LayoutParams titleParams =
            new FrameLayout.LayoutParams(
                -1, dp(65), Gravity.TOP
            );

        root.addView(title, titleParams);

        previewView = new PreviewView(this);

        // Kamera görüntüsü çerçevenin tamamını doldurur.
        previewView.setScaleType(
            PreviewView.ScaleType.FILL_CENTER
        );

        FrameLayout.LayoutParams cameraParams =
            new FrameLayout.LayoutParams(
                dp(310),
                dp(180),
                Gravity.CENTER
            );

        root.addView(previewView, cameraParams);

        // Tarama çerçevesi
        android.view.View frame = new android.view.View(this);

        GradientDrawable border = new GradientDrawable();
        border.setColor(Color.TRANSPARENT);
        border.setCornerRadius(dp(8));
        border.setStroke(dp(3), Color.WHITE);

        frame.setBackground(border);

        FrameLayout.LayoutParams frameParams =
            new FrameLayout.LayoutParams(
                dp(310),
                dp(180),
                Gravity.CENTER
            );

        root.addView(frame, frameParams);

        TextView info = new TextView(this);

        info.setText(
            "Barkodu ortadaki çerçevenin içine tutun"
        );

        info.setTextColor(Color.WHITE);
        info.setTextSize(14);
        info.setGravity(Gravity.CENTER);

        FrameLayout.LayoutParams infoParams =
            new FrameLayout.LayoutParams(
                -1,
                dp(55),
                Gravity.CENTER_HORIZONTAL | Gravity.TOP
            );

        infoParams.topMargin = dp(145);

        root.addView(info, infoParams);

        // İptal düğmesi
        TextView cancel = new TextView(this);

        cancel.setText("İPTAL");
        cancel.setTextColor(Color.WHITE);
        cancel.setTextSize(16);
        cancel.setGravity(Gravity.CENTER);
        cancel.setBackgroundColor(0xFF333333);

        cancel.setOnClickListener(v -> finish());

        FrameLayout.LayoutParams cancelParams =
            new FrameLayout.LayoutParams(
                dp(150),
                dp(48),
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL
            );

        cancelParams.bottomMargin = dp(35);

        root.addView(cancel, cancelParams);

        setContentView(root);
    }

    private void startCamera() {

        BarcodeScannerOptions options =
            new BarcodeScannerOptions.Builder()
                .setBarcodeFormats(
                    Barcode.FORMAT_EAN_13,
                    Barcode.FORMAT_EAN_8
                )
                .build();

        scanner = BarcodeScanning.getClient(options);

        ListenableFuture<ProcessCameraProvider> future =
            ProcessCameraProvider.getInstance(this);

        future.addListener(() -> {

            try {

                cameraProvider = future.get();

                Preview preview =
                    new Preview.Builder().build();

                preview.setSurfaceProvider(
                    previewView.getSurfaceProvider()
                );

                ImageAnalysis analysis =
                    new ImageAnalysis.Builder()
                        .setBackpressureStrategy(
                            ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST
                        )
                        .build();

                analysis.setAnalyzer(
                    ContextCompat.getMainExecutor(this),
                    this::analyzeImage
                );

                cameraProvider.unbindAll();

                cameraProvider.bindToLifecycle(
                    this,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    analysis
                );

            } catch (
                ExecutionException |
                InterruptedException e
            ) {

                Toast.makeText(
                    this,
                    "Kamera açılamadı: " + e.getMessage(),
                    Toast.LENGTH_LONG
                ).show();

                finish();
            }

        }, ContextCompat.getMainExecutor(this));
    }

    private void analyzeImage(ImageProxy imageProxy) {

        if (scanner == null || scanning.get()) {
            imageProxy.close();
            return;
        }

        android.media.Image mediaImage =
            imageProxy.getImage();

        if (mediaImage == null) {
            imageProxy.close();
            return;
        }

        InputImage image = InputImage.fromMediaImage(
            mediaImage,
            imageProxy.getImageInfo().getRotationDegrees()
        );

        scanner.process(image)

            .addOnSuccessListener(barcodes -> {

                for (Barcode barcode : barcodes) {

                    String value = barcode.getRawValue();

                    if (value != null &&
                        (value.length() == 8 ||
                         value.length() == 13) &&
                        scanning.compareAndSet(false, true)) {

                        Intent result = new Intent();

                        result.putExtra("barcode", value);

                        setResult(Activity.RESULT_OK, result);

                        finish();

                        break;
                    }
                }
            })

            .addOnCompleteListener(task -> {
                imageProxy.close();
            });
    }

    private int dp(int value) {

        return (int) (
            value *
            getResources().getDisplayMetrics().density
        );
    }

    @Override
    public void onRequestPermissionsResult(
        int requestCode,
        String[] permissions,
        int[] grantResults
    ) {

        super.onRequestPermissionsResult(
            requestCode,
            permissions,
            grantResults
        );

        if (requestCode == CAMERA_REQUEST) {

            if (grantResults.length > 0 &&
                grantResults[0] ==
                PackageManager.PERMISSION_GRANTED) {

                startCamera();

            } else {

                Toast.makeText(
                    this,
                    "Kamera izni verilmedi.",
                    Toast.LENGTH_LONG
                ).show();

                finish();
            }
        }
    }

    @Override
    protected void onDestroy() {

        if (cameraProvider != null) {
            cameraProvider.unbindAll();
        }

        if (scanner != null) {
            scanner.close();
        }

        super.onDestroy();
    }
}
