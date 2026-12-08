package id.bukukas.kentang;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;

/**
 * Pembungkus aplikasi web Buku Kas - Kentang (GitHub Pages).
 * Isi aplikasi selalu dimuat dari web, jadi "Cek update" di Pengaturan tetap bekerja tanpa APK baru.
 * Data tersimpan di localStorage WebView milik aplikasi ini (hilang bila aplikasi di-uninstall: pakai Backup).
 */
public class MainActivity extends Activity {
    private static final String APP_URL = "https://burhanclaude2314-art.github.io/buku-kas-kentang/";
    private static final int PILIH_FILE = 1;

    private WebView web;
    private ValueCallback<Uri[]> callbackFile;
    private boolean cobaCache = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        web = new WebView(this);
        setContentView(web);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);          // localStorage = tempat data kas tersimpan
        s.setDatabaseEnabled(true);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setUserAgentString(s.getUserAgentString() + " BukuKasKentangApp");

        // Jembatan untuk menyimpan PNG nota dan file backup ke folder Download
        web.addJavascriptInterface(new Jembatan(), "Android");

        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                String url = req.getUrl().toString();
                if (url.startsWith(APP_URL)) return false;               // halaman aplikasi: tetap di sini
                startActivity(new Intent(Intent.ACTION_VIEW, req.getUrl()));  // link lain: buka di browser
                return true;
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest req, WebResourceError err) {
                // Tidak ada internet: pakai salinan terakhir dari cache supaya aplikasi tetap terbuka
                if (req.isForMainFrame() && !cobaCache) {
                    cobaCache = true;
                    view.getSettings().setCacheMode(WebSettings.LOAD_CACHE_ELSE_NETWORK);
                    view.loadUrl(APP_URL);
                }
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            // <input type="file"> untuk Pengaturan → Pulihkan
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> cb, FileChooserParams params) {
                if (callbackFile != null) callbackFile.onReceiveValue(null);
                callbackFile = cb;
                try {
                    startActivityForResult(params.createIntent(), PILIH_FILE);
                } catch (Exception e) {
                    callbackFile = null;
                    return false;
                }
                return true;
            }
        });

        if (savedInstanceState != null) web.restoreState(savedInstanceState);
        else web.loadUrl(APP_URL);
        sembunyikanBar();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == PILIH_FILE && callbackFile != null) {
            callbackFile.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(resultCode, data));
            callbackFile = null;
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    // Layar penuh: status bar atas dan tombol navigasi bawah disembunyikan (usap tepi layar untuk memunculkan sebentar)
    private void sembunyikanBar() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController c = getWindow().getInsetsController();
            if (c != null) {
                c.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
                c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            | View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) sembunyikanBar();   // bar bisa muncul lagi setelah dialog / keyboard
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack();   // kembali ke menu sebelumnya
        else super.onBackPressed();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    /** Dipanggil dari JavaScript: window.Android.simpanFile(base64, nama, mime). */
    private class Jembatan {
        @JavascriptInterface
        public boolean simpanFile(String base64, String nama, String mime) {
            try {
                byte[] isi = Base64.decode(base64, Base64.DEFAULT);
                String aman = nama.replaceAll("[\\\\/:*?\"<>|]", "_");
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    // Android 10+: folder Download umum, tanpa izin penyimpanan
                    ContentValues v = new ContentValues();
                    v.put(MediaStore.Downloads.DISPLAY_NAME, aman);
                    v.put(MediaStore.Downloads.MIME_TYPE, mime == null || mime.isEmpty() ? "application/octet-stream" : mime);
                    v.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
                    Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                    if (uri == null) return false;
                    try (OutputStream o = getContentResolver().openOutputStream(uri)) {
                        if (o == null) return false;
                        o.write(isi);
                    }
                } else {
                    // Android 7–9: folder Download milik aplikasi (Android/data/id.bukukas.kentang/files/Download)
                    File dir = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
                    if (dir == null) return false;
                    try (FileOutputStream o = new FileOutputStream(new File(dir, aman))) {
                        o.write(isi);
                    }
                }
                return true;
            } catch (Exception e) {
                return false;
            }
        }
    }
}
