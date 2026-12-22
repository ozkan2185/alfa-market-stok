
package com.alfamarket.stok;

import android.app.Activity;
import android.os.Bundle;
import android.Manifest;
import android.content.pm.PackageManager;
import android.content.Intent;
import android.graphics.Color;
import android.view.View;
import android.widget.FrameLayout;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebChromeClient;
import android.webkit.PermissionRequest;
import android.webkit.WebSettings;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.os.Environment;
import android.os.Build;
import android.content.ContentValues;
import android.provider.MediaStore;
import android.net.Uri;
import android.widget.Toast;

import androidx.core.view.WindowCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.graphics.Insets;

import java.io.OutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {

    private WebView web;
    private PermissionRequest pendingPermissionRequest;
    private ValueCallback<Uri[]> filePathCallback;

    private static final int CAMERA_PERMISSION_REQUEST = 1001;
    private static final int BARCODE_SCAN_REQUEST = 2002;
    private static final int FILE_CHOOSER_REQUEST = 3001;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);

        WindowCompat.setDecorFitsSystemWindows(
            getWindow(), false
        );

        getWindow().setStatusBarColor(Color.WHITE);
        getWindow().setNavigationBarColor(Color.WHITE);

        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR |
            View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        );

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.WHITE);

        web = new WebView(this);
        web.setBackgroundColor(Color.WHITE);

        root.addView(
            web,
            new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        );

        ViewCompat.setOnApplyWindowInsetsListener(
            root, (view, insets) -> {

                Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
                );

                view.setPadding(
                    bars.left,
                    bars.top,
                    bars.right,
                    bars.bottom
                );

                return insets;
            }
        );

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
            public void onPermissionRequest(
                PermissionRequest request
            ) {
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

            @Override
            public boolean onShowFileChooser(
                WebView view,
                ValueCallback<Uri[]> callback,
                FileChooserParams params
            ) {
                if (filePathCallback != null) {
                    filePathCallback.onReceiveValue(null);
                    filePathCallback = null;
                }

                filePathCallback = callback;

                Intent intent;

                try {
                    intent = params.createIntent();
                    intent.addCategory(Intent.CATEGORY_OPENABLE);
                    intent.setType("application/json");

                    startActivityForResult(
                        intent,
                        FILE_CHOOSER_REQUEST
                    );

                } catch (Exception e) {
                    filePathCallback = null;
                    callback.onReceiveValue(null);

                    Toast.makeText(
                        MainActivity.this,
                        "Dosya seçici açılamadı.",
                        Toast.LENGTH_LONG
                    ).show();

                    return false;
                }

                return true;
            }
        });

        setContentView(root);

        ViewCompat.requestApplyInsets(root);

        web.loadUrl("file:///android_asset/index.html");
    }

    private void openBarcodeScanner() {
        Intent intent = new Intent(
            MainActivity.this,
            ScannerActivity.class
        );

        startActivityForResult(
            intent,
            BARCODE_SCAN_REQUEST
        );
    }

    @Override
    protected void onActivityResult(
        int requestCode,
        int resultCode,
        Intent data
    ) {
        super.onActivityResult(
            requestCode,
            resultCode,
            data
        );

        if (requestCode == FILE_CHOOSER_REQUEST) {

            if (filePathCallback != null) {

                Uri[] results = null;

                if (resultCode == RESULT_OK && data != null) {
                    Uri uri = data.getData();

                    if (uri != null) {
                        results = new Uri[]{uri};
                    }
                }

                filePathCallback.onReceiveValue(results);
                filePathCallback = null;
            }

            return;
        }

        if (requestCode == BARCODE_SCAN_REQUEST) {

            if (resultCode == RESULT_OK && data != null) {

                String value = data.getStringExtra("barcode");

                if (value != null && web != null) {

                    String safeValue =
                        org.json.JSONObject.quote(value);

                    web.evaluateJavascript(
                        "if(window.onNativeBarcodeResult){" +
                        "window.onNativeBarcodeResult(" +
                        safeValue + ");}",
                        null
                    );
                }

            } else {

                if (web != null) {
                    web.evaluateJavascript(
                        "if(window.onNativeBarcodeCancelled){" +
                        "window.onNativeBarcodeCancelled();}",
                        null
                    );
                }
            }
        }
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

        if (requestCode == CAMERA_PERMISSION_REQUEST) {

            if (pendingPermissionRequest != null) {

                if (grantResults.length > 0 &&
                    grantResults[0] ==
                    PackageManager.PERMISSION_GRANTED) {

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

                values.put(
                    MediaStore.Downloads.DISPLAY_NAME,
                    name
                );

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

                    out.write(
                        data.getBytes(StandardCharsets.UTF_8)
                    );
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

                    out.write(
                        data.getBytes(StandardCharsets.UTF_8)
                    );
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
