package com.pdfatolyesi.app;

import android.Manifest;
import android.app.Activity;
import android.content.ClipData;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Parcelable;
import android.print.PrintAttributes;
import android.print.PrintManager;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;

/** PDF Atölyesi: web uygulamasını gösteren ince Android kabuğu.
 *  Dosya seçme, kamera, indirme/paylaşma, yazdırma ve "Birlikte aç" desteği sağlar. */
public class MainActivity extends Activity {
    static final String HOME = "https://ebrukuskilic.github.io/pdf-atolyesi/";
    static final String HOST = "ebrukuskilic.github.io";
    static final int REQ_FILE = 1, REQ_PERM_CAPTURE = 2, REQ_CAPTURE = 3, REQ_PERM_VIDEO = 4;

    WebView web;
    ValueCallback<Uri[]> fileCb;
    Uri camUri;
    PermissionRequest pendingPerm;

    final Object lock = new Object();
    final ArrayList<byte[]> inData = new ArrayList<byte[]>();
    final ArrayList<String> inName = new ArrayList<String>();
    final ArrayList<String> inType = new ArrayList<String>();

    ByteArrayOutputStream outBuf;
    String outName, outMime;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        web = new WebView(this);
        setContentView(web);
        WebSettings st = web.getSettings();
        st.setJavaScriptEnabled(true);
        st.setDomStorageEnabled(true);
        st.setDatabaseEnabled(true);
        st.setMediaPlaybackRequiresUserGesture(false);
        st.setAllowFileAccess(false);
        st.setSupportMultipleWindows(false);
        st.setUserAgentString(st.getUserAgentString() + " PdfAtolyesiApp/1.0");
        web.addJavascriptInterface(new Bridge(), "PdfNative");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                String p = u.getPath();
                if (HOST.equals(u.getHost()) && p != null && p.startsWith("/pdf-atolyesi")) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception e) { }
                return true;
            }
            @Override
            public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError err) {
                if (r.isForMainFrame()) {
                    String html = "<html><head><meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1'></head>"
                        + "<body style='font-family:sans-serif;padding:32px;background:#f3f1ec;color:#1c1b22'><h2>PDF Atölyesi</h2>"
                        + "<p>Uygulama ilk açılışta internetten yüklenir. Bağlantınızı kontrol edip tekrar deneyin. Bir kez açıldıktan sonra internetsiz de çalışır.</p>"
                        + "<p><a href='" + HOME + "' style='display:inline-block;padding:12px 18px;background:#3730a3;color:#fff;border-radius:8px;text-decoration:none'>Tekrar dene</a></p></body></html>";
                    v.loadDataWithBaseURL(null, html, "text/html", "utf-8", null);
                }
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (fileCb != null) fileCb.onReceiveValue(null);
                fileCb = cb;
                try {
                    if (p.isCaptureEnabled()) {
                        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                            requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_PERM_CAPTURE);
                        } else startCapture();
                        return true;
                    }
                    boolean img = false, pdf = false;
                    String[] types = p.getAcceptTypes();
                    if (types != null) for (int i = 0; i < types.length; i++) {
                        String t = types[i];
                        if (t == null) continue;
                        if (t.contains("image")) img = true;
                        if (t.contains("pdf")) pdf = true;
                    }
                    Intent it = new Intent(Intent.ACTION_GET_CONTENT);
                    it.addCategory(Intent.CATEGORY_OPENABLE);
                    if (img && !pdf) it.setType("image/*");
                    else if (pdf && !img) it.setType("application/pdf");
                    else { it.setType("*/*"); it.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/pdf", "image/*"}); }
                    if (p.getMode() == FileChooserParams.MODE_OPEN_MULTIPLE) it.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
                    startActivityForResult(Intent.createChooser(it, "Dosya seç"), REQ_FILE);
                } catch (Exception e) {
                    fileCb.onReceiveValue(null);
                    fileCb = null;
                }
                return true;
            }
            @Override
            public void onPermissionRequest(final PermissionRequest r) {
                runOnUiThread(new Runnable() {
                    public void run() {
                        boolean video = false;
                        String[] res = r.getResources();
                        for (int i = 0; i < res.length; i++) if (PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(res[i])) video = true;
                        if (!video) { r.deny(); return; }
                        if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                            r.grant(new String[]{PermissionRequest.RESOURCE_VIDEO_CAPTURE});
                        } else {
                            pendingPerm = r;
                            requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_PERM_VIDEO);
                        }
                    }
                });
            }
        });
        readIntent(getIntent());
        if (saved == null) web.loadUrl(HOME); else web.restoreState(saved);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) { super.onSaveInstanceState(out); web.saveState(out); }

    @Override
    protected void onNewIntent(Intent it) { super.onNewIntent(it); setIntent(it); readIntent(it); }

    @Override
    protected void onPause() { super.onPause(); web.onPause(); }

    @Override
    protected void onResume() { super.onResume(); web.onResume(); }

    @Override
    public void onBackPressed() { if (web.canGoBack()) web.goBack(); else super.onBackPressed(); }

    void startCapture() {
        try {
            ContentValues cv = new ContentValues();
            cv.put(MediaStore.Images.Media.DISPLAY_NAME, "tarama-" + System.currentTimeMillis() + ".jpg");
            cv.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
            cv.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/PDF Atolyesi");
            camUri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv);
            Intent c = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            c.putExtra(MediaStore.EXTRA_OUTPUT, camUri);
            c.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivityForResult(c, REQ_CAPTURE);
        } catch (Exception e) {
            if (fileCb != null) { fileCb.onReceiveValue(null); fileCb = null; }
        }
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        boolean ok = res != null && res.length > 0 && res[0] == PackageManager.PERMISSION_GRANTED;
        if (code == REQ_PERM_CAPTURE) {
            if (ok) startCapture();
            else if (fileCb != null) { fileCb.onReceiveValue(null); fileCb = null; }
        } else if (code == REQ_PERM_VIDEO && pendingPerm != null) {
            if (ok) pendingPerm.grant(new String[]{PermissionRequest.RESOURCE_VIDEO_CAPTURE}); else pendingPerm.deny();
            pendingPerm = null;
        }
    }

    @Override
    protected void onActivityResult(int req, int result, Intent data) {
        if (req == REQ_FILE) {
            Uri[] out = null;
            if (result == RESULT_OK && data != null) {
                ClipData cd = data.getClipData();
                if (cd != null && cd.getItemCount() > 0) {
                    out = new Uri[cd.getItemCount()];
                    for (int i = 0; i < out.length; i++) out[i] = cd.getItemAt(i).getUri();
                } else if (data.getData() != null) out = new Uri[]{data.getData()};
            }
            if (fileCb != null) { fileCb.onReceiveValue(out); fileCb = null; }
        } else if (req == REQ_CAPTURE) {
            Uri[] out = null;
            if (result == RESULT_OK && camUri != null) out = new Uri[]{camUri};
            else if (camUri != null) { try { getContentResolver().delete(camUri, null, null); } catch (Exception e) { } }
            camUri = null;
            if (fileCb != null) { fileCb.onReceiveValue(out); fileCb = null; }
        }
    }

    /** "Birlikte aç" ve "Paylaş" ile gelen dosyaları arka planda okur, sonra sayfaya haber verir. */
    void readIntent(final Intent it) {
        if (it == null) return;
        final String action = it.getAction();
        final ArrayList<Uri> uris = new ArrayList<Uri>();
        try {
            if (Intent.ACTION_VIEW.equals(action) && it.getData() != null) uris.add(it.getData());
            else if (Intent.ACTION_SEND.equals(action)) { Parcelable p = it.getParcelableExtra(Intent.EXTRA_STREAM); if (p instanceof Uri) uris.add((Uri) p); }
            else if (Intent.ACTION_SEND_MULTIPLE.equals(action)) {
                ArrayList<Parcelable> l = it.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
                if (l != null) for (int i = 0; i < l.size(); i++) if (l.get(i) instanceof Uri) uris.add((Uri) l.get(i));
            }
        } catch (Exception e) { }
        if (uris.isEmpty()) return;
        final String hint = it.getType();
        new Thread(new Runnable() {
            public void run() {
                ContentResolver cr = getContentResolver();
                for (int i = 0; i < uris.size(); i++) {
                    Uri u = uris.get(i);
                    try {
                        InputStream in = cr.openInputStream(u);
                        ByteArrayOutputStream bo = new ByteArrayOutputStream();
                        byte[] buf = new byte[65536];
                        int n;
                        while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
                        in.close();
                        String name = null;
                        try {
                            Cursor c = cr.query(u, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null);
                            if (c != null) { if (c.moveToFirst()) name = c.getString(0); c.close(); }
                        } catch (Exception e) { }
                        String type = cr.getType(u);
                        if (type == null || type.indexOf('*') >= 0) type = (hint != null && hint.indexOf('*') < 0) ? hint : "";
                        if (name == null || name.length() == 0) { name = u.getLastPathSegment(); if (name == null) name = "belge"; }
                        if (type.contains("pdf") && !name.toLowerCase().endsWith(".pdf")) name = name + ".pdf";
                        synchronized (lock) { inData.add(bo.toByteArray()); inName.add(name); inType.add(type); }
                    } catch (Throwable e) { }
                }
                runOnUiThread(new Runnable() {
                    public void run() { web.evaluateJavascript("window.takeNative&&window.takeNative()", null); }
                });
            }
        }).start();
    }

    class Bridge {
        @JavascriptInterface public int pending() { synchronized (lock) { return inData.size(); } }
        @JavascriptInterface public String pendingName(int i) { synchronized (lock) { return i < inName.size() ? inName.get(i) : ""; } }
        @JavascriptInterface public String pendingType(int i) { synchronized (lock) { return i < inType.size() ? inType.get(i) : ""; } }
        @JavascriptInterface public String pendingRead(int i, int off, int len) {
            synchronized (lock) {
                if (i >= inData.size()) return "";
                byte[] b = inData.get(i);
                if (off >= b.length) return "";
                int n = Math.min(len, b.length - off);
                return Base64.encodeToString(b, off, n, Base64.NO_WRAP);
            }
        }
        @JavascriptInterface public void pendingClear() { synchronized (lock) { inData.clear(); inName.clear(); inType.clear(); } }

        @JavascriptInterface public void begin(String name, String mime) { outBuf = new ByteArrayOutputStream(); outName = name; outMime = mime; }
        @JavascriptInterface public void chunk(String b64) { if (outBuf != null) { byte[] d = Base64.decode(b64, Base64.DEFAULT); outBuf.write(d, 0, d.length); } }
        /** Dosyayı İndirilenler/PDF Atolyesi klasörüne yazar; mode "share" ise paylaşım menüsünü açar. Hata yoksa boş döner. */
        @JavascriptInterface public String end(String mode) {
            if (outBuf == null) return "Dosya hazır değil";
            try {
                ContentValues cv = new ContentValues();
                cv.put(MediaStore.Downloads.DISPLAY_NAME, outName);
                cv.put(MediaStore.Downloads.MIME_TYPE, outMime);
                cv.put(MediaStore.Downloads.RELATIVE_PATH, "Download/PDF Atolyesi");
                final Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                if (uri == null) return "Dosya oluşturulamadı";
                OutputStream os = getContentResolver().openOutputStream(uri);
                outBuf.writeTo(os);
                os.close();
                final String mime = outMime, name = outName;
                outBuf = null;
                if ("share".equals(mode)) {
                    runOnUiThread(new Runnable() {
                        public void run() {
                            try {
                                Intent s = new Intent(Intent.ACTION_SEND);
                                s.setType(mime);
                                s.putExtra(Intent.EXTRA_STREAM, uri);
                                s.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                                startActivity(Intent.createChooser(s, name));
                            } catch (Exception e) { }
                        }
                    });
                }
                return "";
            } catch (Throwable e) {
                outBuf = null;
                return "Dosya kaydedilemedi";
            }
        }
        @JavascriptInterface public void print() {
            runOnUiThread(new Runnable() {
                public void run() {
                    try {
                        PrintManager pm = (PrintManager) getSystemService(Context.PRINT_SERVICE);
                        pm.print("PDF Atölyesi", web.createPrintDocumentAdapter("PDF Atölyesi"), new PrintAttributes.Builder().build());
                    } catch (Exception e) { }
                }
            });
        }
    }
}
