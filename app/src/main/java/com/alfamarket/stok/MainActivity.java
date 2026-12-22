
package com.alfamarket.stok;

import android.app.Activity;
import android.os.Bundle;
import android.Manifest;
import android.content.pm.PackageManager;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebChromeClient;
import android.webkit.PermissionRequest;
import android.webkit.WebSettings;
import android.webkit.JavascriptInterface;
import android.widget.Toast;
import android.os.Environment;
import android.os.Build;
import android.content.ContentValues;
import android.provider.MediaStore;
import android.net.Uri;

import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanner;
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning;

import java.io.OutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {

    private WebView web;
    private PermissionRequest pendingPermissionRequest;

    private static final int CAMERA_PERMISSION_REQUEST = 1001;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);

        web = new WebView(this);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        s.setMediaPlaybackRequiresUserGesture(false);

        web.addJavascriptInterface(new Object() {

            @JavascriptInterface
            public void saveFile(String data, String name) {
                runOnUiThread(() -> saveBackup(data, name));
            }

            @JavascriptInterface
            public void startBarcodeScan() {
                runOnUiThread(() -> openBarcodeScanner());
            }

        }, "Android");

        web.setWebViewClient(new WebViewClient());

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(PermissionRequest request) {
                runOnUiThread(() -> {
                    if (Build.VERSION.SDK_INT >= 23 &&
                        checkSelfPermission(Manifest.permission.CAMERA)
                        != PackageManager.PERMISSION_GRANTED) {

                        pendingPermissionRequest = request;

                        requestPermissions(
                            new String[]{Manifest.permission.CAMERA},
                            CAMERA_PERMISSION_REQUEST
                        );

                    } else {
                        request.grant(request.getResources());
                    }
                });
            }
        });

        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
    }

    private void openBarcodeScanner() {

        GmsBarcodeScannerOptions options =
            new GmsBarcodeScannerOptions.Builder()
                .setBarcodeFormats(
                    Barcode.FORMAT_EAN_13,
                    Barcode.FORMAT_EAN_8
                )
                .enableAutoZoom()
                .build();

        GmsBarcodeScanner scanner =
            GmsBarcodeScanning.getClient(this, options);

        scanner.startScan()
            .addOnSuccessListener(barcode -> {

                String value = barcode.getRawValue();

                if (value != null && web != null) {
                    String safeValue =
                        org.json.JSONObject.quote(value);

                    web.post(() -> web.evaluateJavascript(
                        "if(window.onNativeBarcodeResult){" +
                        "window.onNativeBarcodeResult(" +
                        safeValue + ");}",
                        null
                    ));
                }

            })
            .addOnCanceledListener(() -> {

                if (web != null) {
                    web.post(() -> web.evaluateJavascript(
                        "if(window.onNativeBarcodeCancelled){" +
                        "window.onNativeBarcodeCancelled();}",
                        null
                    ));
                }

            })
            .addOnFailureListener(error -> {

                String message = error.getMessage();

                if (message != null &&
                    message.contains("Failed to scan code")) {

                    if (web != null) {
                        web.post(() -> web.evaluateJavascript(
                            "if(window.onNativeBarcodeCancelled){" +
                            "window.onNativeBarcodeCancelled();}",
                            null
                        ));
                    }

                    return;
                }

                Toast.makeText(
                    this,
                    "Barkod okuyucu açılamadı: " +
                    message,
                    Toast.LENGTH_LONG
                ).show();
            });
    }

    @Override
    public void onRequestPermissionsResult(
        int requestCode,
        String[] permissions,
        int[] grantResults
    ) {
        super.onRequestPermissionsResult(
            requestCode, permissions, grantResults
        );

        if (requestCode == CAMERA_PERMISSION_REQUEST) {
            if (pendingPermissionRequest != null) {

                if (grantResults.length > 0 &&
                    grantResults[0] == PackageManager.PERMISSION_GRANTED) {

                    pendingPermissionRequest.grant(
                        pendingPermissionRequest.getResources()
                    );

                } else {
                    pendingPermissionRequest.deny();

                    Toast.makeText(
                        this,
                        "Kamera izni verilmedi.",
                        Toast.LENGTH_LONG
                    ).show();
                }

                pendingPermissionRequest = null;
            }
        }
    }

    private void saveBackup(String data, String name) {
        try {
            if (Build.VERSION.SDK_INT >= 29) {

                ContentValues values = new ContentValues();

                values.put(MediaStore.Downloads.DISPLAY_NAME, name);
                values.put(
                    MediaStore.Downloads.MIME_TYPE,
                    "application/json"
                );
                values.put(
                    MediaStore.Downloads.RELATIVE_PATH,
                    Environment.DIRECTORY_DOWNLOADS
                );

                Uri uri = getContentResolver().insert(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    values
                );

                if (uri == null) {
                    throw new Exception("Dosya oluşturulamadı");
                }

                try (OutputStream out =
                    getContentResolver().openOutputStream(uri)) {

                    if (out == null) {
                        throw new Exception("Dosya açılamadı");
                    }

                    out.write(data.getBytes(StandardCharsets.UTF_8));
                }

            } else {

                File folder =
                    Environment.getExternalStoragePublicDirectory(
                        Environment.DIRECTORY_DOWNLOADS
                    );

                folder.mkdirs();

                File file = new File(folder, name);

                try (FileOutputStream out =
                    new FileOutputStream(file)) {

                    out.write(data.getBytes(StandardCharsets.UTF_8));
                }
            }

            Toast.makeText(
                this,
                "Yedek dosyası İndirilenler klasörüne kaydedildi.",
                Toast.LENGTH_LONG
            ).show();

        } catch (Exception e) {

            Toast.makeText(
                this,
                "Yedek kaydedilemedi: " + e.getMessage(),
                Toast.LENGTH_LONG
            ).show();
        }
    }

    @Override
    public void onBackPressed() {

        if (web == null) {
            super.onBackPressed();
            return;
        }

        web.evaluateJavascript(
            "(function() {" +
            "if (typeof handleAndroidBack === 'function') {" +
            "return handleAndroidBack();" +
            "}" +
            "return false;" +
            "})()",
            result -> {
                if (!"true".equals(result)) {
                    finish();
                }
            }
        );
    }
}
