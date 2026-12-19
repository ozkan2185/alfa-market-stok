
package com.alfamarket.stok;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebView;
import android.webkit.WebChromeClient;
import android.webkit.PermissionRequest;
import android.webkit.WebSettings;
import android.webkit.JavascriptInterface;
import android.widget.Toast;
import android.os.Environment;
import android.os.Build;
import android.Manifest;
import android.content.pm.PackageManager;
import android.content.ContentValues;
import android.provider.MediaStore;
import java.io.OutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    private WebView web;
    private String pendingData;
    private String pendingName;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);

        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);

        web.addJavascriptInterface(new Object() {
            @JavascriptInterface
            public void saveFile(String data, String name) {
                runOnUiThread(() -> saveBackup(data, name));
            }
        }, "Android");

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(PermissionRequest request) {
                runOnUiThread(() -> request.grant(request.getResources()));
            }
        });

        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
    }

    private void saveBackup(String data, String name) {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.Downloads.DISPLAY_NAME, name);
                values.put(MediaStore.Downloads.MIME_TYPE, "application/json");
                values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);

                android.net.Uri uri = getContentResolver().insert(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);

                if (uri == null) throw new Exception("Dosya oluşturulamadı");

                OutputStream out = getContentResolver().openOutputStream(uri);
                out.write(data.getBytes(StandardCharsets.UTF_8));
                out.close();
            } else {
                if (checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    != PackageManager.PERMISSION_GRANTED) {
                    pendingData = data;
                    pendingName = name;
                    requestPermissions(
                        new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, 101);
                    return;
                }

                File folder = Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_DOWNLOADS);
                folder.mkdirs();

                File file = new File(folder, name);
                FileOutputStream out = new FileOutputStream(file);
                out.write(data.getBytes(StandardCharsets.UTF_8));
                out.close();
            }

            Toast.makeText(this, "Yedek dosyası İndirilenler klasörüne kaydedildi.", Toast.LENGTH_LONG).show();

        } catch (Exception e) {
            Toast.makeText(this, "Yedek kaydedilemedi: " + e.getMessage(),
                Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
        String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == 101 && grantResults.length > 0
            && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            saveBackup(pendingData, pendingName);
            pendingData = null;
            pendingName = null;
        }
    }

    @Override
    public void onBackPressed() {
        if (web != null && web.canGoBack()) {
            web.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
