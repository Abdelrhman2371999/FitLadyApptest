package com.ironascent.app;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Insets;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/** Hosts the app page (assets/www/index.html) and gives it a few Android features. */
public class MainActivity extends Activity {
    private static final String APP_ROOT = "file:///android_asset/www/";
    private static final int BACKGROUND = Color.rgb(9, 13, 18);
    private static final int REQUEST_NOTIFICATIONS = 7001;
    private static final int REQUEST_FILE = 7002;
    private static final int REQUEST_SAVE_BACKUP = 7003;

    private WebView webView;
    private ValueCallback<Uri[]> uploadCallback;

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Reminders.createChannels(this);
        if (Build.VERSION.SDK_INT >= 33 && savedInstanceState == null
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQUEST_NOTIFICATIONS);
        }

        webView = new WebView(this);
        webView.setBackgroundColor(BACKGROUND);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(false);
        settings.setBuiltInZoomControls(false);
        webView.addJavascriptInterface(new AndroidBridge(), "AndroidBridge");
        webView.setWebViewClient(new WebViewClient() {
            // Only the app's own page may run here, because it can call AndroidBridge
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return handle(request.getUrl());
            }

            @SuppressWarnings("deprecation") // Android 6 calls this one
            @Override public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return handle(Uri.parse(url));
            }

            private boolean handle(Uri uri) {
                if (uri.toString().startsWith(APP_ROOT)) return false;
                if ("https".equals(uri.getScheme())) open(uri);
                return true;
            }
        });
        webView.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (uploadCallback != null) uploadCallback.onReceiveValue(null);
                uploadCallback = callback;
                try {
                    startActivityForResult(params.createIntent(), REQUEST_FILE);
                    return true;
                } catch (ActivityNotFoundException e) {
                    uploadCallback = null;
                    return false;
                }
            }
        });

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(BACKGROUND);
        root.addView(webView);
        keepClearOfSystemBars(root);
        setContentView(root);
        webView.loadUrl(APP_ROOT + "index.html");
    }

    /** Android 15 draws apps behind the status bar, the navigation bar and the keyboard. */
    private static void keepClearOfSystemBars(View root) {
        if (Build.VERSION.SDK_INT < 30) return;
        root.setOnApplyWindowInsetsListener((view, windowInsets) -> {
            Insets insets = windowInsets.getInsets(WindowInsets.Type.systemBars()
                    | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
            view.setPadding(insets.left, insets.top, insets.right, insets.bottom);
            return WindowInsets.CONSUMED;
        });
    }

    private void open(Uri uri) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (ActivityNotFoundException ignored) { }
    }

    private File pendingBackup() { return new File(getCacheDir(), "backup.txt"); }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_FILE && uploadCallback != null) {
            uploadCallback.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(resultCode, data));
            uploadCallback = null;
        } else if (requestCode == REQUEST_SAVE_BACKUP) {
            if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                reportBackup(copyBackupTo(data.getData()) ? "saved" : "failed");
            } else {
                reportBackup("cancelled");
            }
            pendingBackup().delete();
        }
    }

    private boolean copyBackupTo(Uri target) {
        try (InputStream in = new FileInputStream(pendingBackup());
             OutputStream out = getContentResolver().openOutputStream(target)) {
            if (out == null) return false;
            byte[] buffer = new byte[16384];
            for (int n; (n = in.read(buffer)) > 0; ) out.write(buffer, 0, n);
            return true;
        } catch (IOException | SecurityException e) {
            return false;
        }
    }

    private void reportBackup(String result) {
        webView.evaluateJavascript("window.onBackupResult&&onBackupResult('" + result + "')", null);
    }

    /** The page closes its open window or returns to the first tab. If it has nothing to close, leave the app. */
    @Override public void onBackPressed() {
        webView.evaluateJavascript("!!(window.onAndroidBack&&onAndroidBack())", handled -> {
            if (!"true".equals(handled)) finish();
        });
    }

    @Override protected void onDestroy() {
        webView.destroy();
        super.onDestroy();
    }

    /** Called from index.html. These methods run on a background thread. */
    private class AndroidBridge {
        private final Context context = getApplicationContext();

        @JavascriptInterface public void scheduleMealReminder(int id, String time, String title, String text) {
            Reminders.save(context, id, time, title, text, "");
        }

        @JavascriptInterface public void cancelMealReminder(int id) { Reminders.disable(context, id); }

        @JavascriptInterface public void scheduleWorkoutReminder(String time, String message, String days) {
            Reminders.save(context, Reminders.WORKOUT_ID, time, "🏋️ IRON ASCENT", message, days);
        }

        @JavascriptInterface public void cancelWorkoutReminder() { Reminders.disable(context, Reminders.WORKOUT_ID); }

        @JavascriptInterface public boolean isOnline() {
            ConnectivityManager manager = (ConnectivityManager) context.getSystemService(CONNECTIVITY_SERVICE);
            NetworkCapabilities caps = manager.getNetworkCapabilities(manager.getActiveNetwork());
            return caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
        }

        @JavascriptInterface public void openWebSearch(String query) {
            Uri uri = Uri.parse("https://duckduckgo.com/").buildUpon().appendQueryParameter("q", query).build();
            runOnUiThread(() -> open(uri));
        }

        @JavascriptInterface public void shareText(String text) {
            Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text);
            runOnUiThread(() -> startActivity(Intent.createChooser(send, "IRON ASCENT")));
        }

        /** The text is already encrypted by the page. */
        @JavascriptInterface public void saveBackup(String fileName, String text) {
            try (OutputStream out = new FileOutputStream(pendingBackup())) {
                out.write(text.getBytes(StandardCharsets.UTF_8));
            } catch (IOException e) {
                runOnUiThread(() -> reportBackup("failed"));
                return;
            }
            Intent create = new Intent(Intent.ACTION_CREATE_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE)
                    .setType("application/octet-stream")
                    .putExtra(Intent.EXTRA_TITLE, fileName);
            runOnUiThread(() -> {
                try {
                    startActivityForResult(create, REQUEST_SAVE_BACKUP);
                } catch (ActivityNotFoundException e) {
                    reportBackup("failed");
                }
            });
        }

        @JavascriptInterface public void keepScreenOn(boolean on) {
            runOnUiThread(() -> {
                if (on) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            });
        }

        @JavascriptInterface public void updateWidget(String week, String date, String progress) {
            context.getSharedPreferences("widget", MODE_PRIVATE).edit()
                    .putString("week", week).putString("date", date).putString("progress", progress).apply();
            IronWidgetProvider.updateAll(context);
        }

        @JavascriptInterface public int consumeQuickSets() {
            SharedPreferences sp = context.getSharedPreferences("quick_log", MODE_PRIVATE);
            int count = sp.getInt("sets", 0);
            sp.edit().putInt("sets", 0).apply();
            return count;
        }

        @JavascriptInterface public void clearAllNativeData() {
            Reminders.disableAll(context);
            context.getSharedPreferences("quick_log", MODE_PRIVATE).edit().clear().apply();
            context.getSharedPreferences("widget", MODE_PRIVATE).edit().clear().apply();
            IronWidgetProvider.updateAll(context);
        }
    }
}
