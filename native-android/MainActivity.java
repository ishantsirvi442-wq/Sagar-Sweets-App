package com.sagarsweets.stock;

import android.content.ContentValues;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.graphics.Color;
import android.view.View;
import android.view.WindowManager;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import android.os.Environment;
import android.provider.MediaStore;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.widget.Toast;
import android.app.AlertDialog;
import com.getcapacitor.BridgeActivity;
import java.io.OutputStream;

public class MainActivity extends BridgeActivity {
    public class FileShareBridge {
        @JavascriptInterface
        public void showExitDialog() {
            runOnUiThread(() -> new AlertDialog.Builder(MainActivity.this)
                .setTitle("Sagar Sweets")
                .setMessage("क्या आप ऐप से बाहर निकलना चाहते हैं?")
                .setPositiveButton("Yes", (dialog, which) -> finish())
                .setNegativeButton("No", (dialog, which) -> dialog.dismiss())
                .setCancelable(true)
                .show());
        }

        @JavascriptInterface
        public void savePdf(String base64, String fileName, boolean shareAfterSave) {
            saveAndShare(base64, fileName, "application/pdf", shareAfterSave);
        }

        @JavascriptInterface
        public void saveExcel(String base64, String fileName, boolean shareAfterSave) {
            saveAndShare(base64, fileName,
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                shareAfterSave);
        }

        @JavascriptInterface
        public void saveFile(String base64, String fileName, String mimeType, boolean shareAfterSave) {
            saveAndShare(base64, fileName, mimeType, shareAfterSave);
        }

        private void saveAndShare(String base64, String fileName, String mimeType, boolean shareAfterSave) {
            try {
                byte[] bytes = android.util.Base64.decode(base64, android.util.Base64.DEFAULT);
                ContentValues values = new ContentValues();
                values.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
                values.put(MediaStore.Downloads.MIME_TYPE, mimeType);
                values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
                Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (uri == null) throw new Exception("File create nahi hui");
                try (OutputStream stream = getContentResolver().openOutputStream(uri)) {
                    if (stream == null) throw new Exception("File save nahi hui");
                    stream.write(bytes);
                    stream.flush();
                }
                if (shareAfterSave) {
                    Intent share = new Intent(Intent.ACTION_SEND);
                    share.setType(mimeType);
                    share.putExtra(Intent.EXTRA_STREAM, uri);
                    share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    runOnUiThread(() -> {
                        try {
                            startActivity(Intent.createChooser(share, "Sagar Sweets — Share File"));
                        } catch (Exception e) {
                            Toast.makeText(MainActivity.this, "Share menu nahi khul saka: " + e.getMessage(),
                                Toast.LENGTH_LONG).show();
                        }
                    });
                } else {
                    runOnUiThread(() -> Toast.makeText(MainActivity.this,
                        "File Downloads folder mein save ho gayi", Toast.LENGTH_LONG).show());
                }
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(MainActivity.this,
                    "File save/share nahi hui: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        WebView webView = getBridge() != null ? getBridge().getWebView() : null;
        if (webView != null) {
            webView.evaluateJavascript("if(window.handleAndroidBack){window.handleAndroidBack();}else if(window.AndroidPdf&&window.AndroidPdf.showExitDialog){window.AndroidPdf.showExitDialog();}", null);
        } else {
            super.onBackPressed();
        }
    }

    // Reserve a real status-bar area rather than drawing the app behind it.
    private void applySystemBars() {
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN
            | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), true);
        getWindow().setStatusBarColor(Color.rgb(79, 20, 34));
        getWindow().setNavigationBarColor(Color.rgb(79, 20, 34));
        WindowInsetsControllerCompat controller =
            WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        controller.show(androidx.core.view.WindowInsetsCompat.Type.statusBars());
        controller.setAppearanceLightStatusBars(false);
        controller.setAppearanceLightNavigationBars(false);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        applySystemBars();
        WebView webView = getBridge().getWebView();
        if (webView != null) {
            webView.addJavascriptInterface(new FileShareBridge(), "AndroidPdf");
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        applySystemBars();
    }
}
