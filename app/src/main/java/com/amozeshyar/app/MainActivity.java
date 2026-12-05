package com.amozeshyar.app;

import android.annotation.SuppressLint;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import android.app.PendingIntent;
import android.os.Bundle;
import android.app.KeyguardManager;
import android.content.BroadcastReceiver;
import android.content.IntentFilter;
import android.content.Context;
import android.os.Environment;
import android.provider.MediaStore;
import android.provider.Settings;
import android.util.Base64;
import android.util.Log;
import android.view.KeyEvent;
import android.webkit.ConsoleMessage;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import android.hardware.fingerprint.FingerprintManager;
import android.os.CancellationSignal;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.graphics.Color;
import android.view.Gravity;
import android.util.TypedValue;

import java.util.concurrent.Executor;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "Dastyar";
    private WebView webView;
    private ValueCallback<Uri[]> filePathCallback;
    private Uri cameraImageUri;
    private static final int FILE_CHOOSER_REQUEST = 1001;
    private static final int BACKUP_TREE_REQUEST = 9921;
    private static final String PREFS_BACKUP_FOLDER = "amozeshyar_backup_folder";

    private static final int CAMERA_REQUEST = 1002;
    private static final int NATIVE_PHOTO_REQUEST = 1003;
    private boolean pendingPhotoFromCamera = false;
    private String pendingPhotoJsCallback = "window.__onNativePhoto";
    

    /** قفل اثر انگشت: بعد از فعال‌سازی هر بار باز شدن اپ الزامی است */
    private boolean sessionUnlocked = true; // ابتدا محتوا دیده شود؛ قفل در onResume اعمال می‌شود
    /** فقط بعد از قفل صفحه یا خروج کامل از اپ دوباره اثر انگشت لازم است */
    private boolean pendingBiometricLock = false;
    private BroadcastReceiver screenOffReceiver;
    private boolean biometricPromptShowing = false;
    private View lockOverlay;
    private CancellationSignal fpCancelSignal;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        applySystemBarsTheme(false);

        // چک امنیتی: Root و Debug و Emulator
        if (isDeviceRooted()) {
            Log.w(TAG, "Device appears to be rooted");
        }
        if (isDebuggingEnabled()) {
            Log.w(TAG, "App is in debug mode");
        }
        if (isEmulator()) {
            Log.w(TAG, "Running on emulator");
        }

        webView = findViewById(R.id.webview);
        try { ensureNotificationPermission(); } catch (Exception ignored) {}
        registerScreenOffReceiver();
        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setTextZoom(100);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                if (url.startsWith("tel:") || url.startsWith("mailto:")
                        || url.startsWith("sms:") || url.startsWith("smsto:")
                        || url.startsWith("https://instagram")
                        || url.startsWith("http://instagram")) {
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                    } catch (Exception e) {
                        try {
                            // بعضی گوشی‌ها فقط smsto را می‌پذیرند
                            if (url.startsWith("sms:")) {
                                String alt = "smsto:" + url.substring(4);
                                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(alt)));
                            }
                        } catch (Exception ignored) {}
                    }
                    return true;
                }
                return false;
            }

            @Override
            public void onPageFinished(final WebView view, String url) {
                int[] delays = {0, 200, 500, 1000, 2000, 3500, 5000};
                for (int d : delays) {
                    view.postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            view.evaluateJavascript(OVERRIDE_SCRIPT, null);
                        }
                    }, d);
                }
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onConsoleMessage(ConsoleMessage cm) {
                Log.d(TAG, "JS: " + cm.message());
                return true;
            }

            @Override
            public boolean onShowFileChooser(WebView webView,
                                             ValueCallback<Uri[]> callback,
                                             FileChooserParams fileChooserParams) {
                if (filePathCallback != null) {
                    filePathCallback.onReceiveValue(null);
                }
                filePathCallback = callback;
                try {
                    boolean wantImage = false;
                    try {
                        String[] acc = fileChooserParams.getAcceptTypes();
                        if (acc != null) {
                            for (String a : acc) {
                                if (a != null && a.contains("image")) wantImage = true;
                            }
                        }
                        if (fileChooserParams.isCaptureEnabled()) wantImage = true;
                    } catch (Exception ignored) {}

                    Intent gallery = new Intent(Intent.ACTION_GET_CONTENT);
                    gallery.addCategory(Intent.CATEGORY_OPENABLE);
                    gallery.setType(wantImage ? "image/*" : "*/*");

                    Intent chooser = Intent.createChooser(gallery, wantImage ? "انتخاب عکس" : "انتخاب فایل");

                    if (wantImage) {
                        try {
                            ensureCameraPermission();
                            File photo = new File(getCacheDir(), "cam_" + System.currentTimeMillis() + ".jpg");
                            cameraImageUri = androidx.core.content.FileProvider.getUriForFile(
                                MainActivity.this,
                                getPackageName() + ".fileprovider",
                                photo);
                            Intent cam = new Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE);
                            cam.putExtra(android.provider.MediaStore.EXTRA_OUTPUT, cameraImageUri);
                            cam.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
                            chooser.putExtra(Intent.EXTRA_INITIAL_INTENTS, new Intent[]{cam});
                        } catch (Exception e) {
                            Log.w(TAG, "camera intent: " + e.getMessage());
                        }
                    }
                    startActivityForResult(chooser, FILE_CHOOSER_REQUEST);
                    return true;
                } catch (Exception e) {
                    filePathCallback = null;
                    Toast.makeText(MainActivity.this,
                        "باز کردن انتخابگر ناموفق بود",
                        Toast.LENGTH_SHORT).show();
                    return false;
                }
            }
        });

        AndroidBridge bridge = new AndroidBridge();
        webView.addJavascriptInterface(bridge, "Android");
        webView.addJavascriptInterface(bridge, "android");
        webView.addJavascriptInterface(bridge, "ToApp");
        webView.addJavascriptInterface(bridge, "toapp");
        webView.addJavascriptInterface(bridge, "AndroidInterface");
        webView.addJavascriptInterface(bridge, "JSInterface");
        webView.addJavascriptInterface(bridge, "WebAppInterface");
        webView.addJavascriptInterface(bridge, "NativeApp");
        webView.addJavascriptInterface(bridge, "AppBridge");

        // اول WebView را بارگذاری کن؛ اثر انگشت بعداً در onResume (با تأخیر)
        webView.setVisibility(View.VISIBLE);
        try {
            webView.loadUrl("file:///android_asset/dastyar_moallem_v30_school-9.html");
        } catch (Throwable t) {
            Log.e(TAG, "loadUrl failed", t);
            Toast.makeText(this, "خطا در بارگذاری صفحه", Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // اگر صفحه گوشی قفل بوده یا اپ کامل بسته شده → اثر انگشت
        // مینیمایز ساده → اثر انگشت نمی‌خواهد
        try {
            KeyguardManager km = (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
            if (km != null && km.isKeyguardLocked()) {
                pendingBiometricLock = true;
            }
        } catch (Throwable ignored) {}

        if (pendingBiometricLock) {
            sessionUnlocked = false;
            pendingBiometricLock = false;
            try {
                if (webView != null) {
                    webView.evaluateJavascript(
                        "(function(){try{if(window.__onDeviceLocked)window.__onDeviceLocked(); if(typeof showLockScreen==='function' && typeof hasPassword==='function' && hasPassword()) showLockScreen();}catch(e){}})();",
                        null);
                }
            } catch (Throwable ignored) {}
        } else {
            // بدون قفل صفحه: نشست باز بماند
            try {
                if (webView != null) {
                    webView.evaluateJavascript(
                        "(function(){try{if(window.__onDeviceUnlockedSession)window.__onDeviceUnlockedSession();}catch(e){}})();",
                        null);
                }
            } catch (Throwable ignored) {}
        }

        if (webView != null) {
            webView.postDelayed(new Runnable() {
                @Override public void run() {
                    try { maybeLockWithBiometric(); } catch (Throwable t) {
                        Log.w(TAG, "maybeLock failed: " + t.getMessage());
                    }
                }
            }, 400);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        // مینیمایز یا حتی خروج اپ: تا وقتی صفحه گوشی قفل نشده، رمز/اثرانگشت نخواه
        // pending فقط با SCREEN_OFF / Keyguard ست می‌شود
        if (fpCancelSignal != null) {
            try { fpCancelSignal.cancel(); } catch (Exception ignored) {}
            fpCancelSignal = null;
        }
        biometricPromptShowing = false;
    }

    @Override
    protected void onStop() {
        super.onStop();
        // اگر اپ دیگر visible نیست و صفحه قفل است
        try {
            KeyguardManager km = (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
            if (km != null && km.isKeyguardLocked()) {
                sessionUnlocked = false;
                pendingBiometricLock = true;
            }
        } catch (Throwable ignored) {}
    }

    private void registerScreenOffReceiver() {
        if (screenOffReceiver != null) return;
        screenOffReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (intent == null) return;
                String a = intent.getAction();
                if (Intent.ACTION_SCREEN_OFF.equals(a)) {
                    // قفل شدن صفحه گوشی → دفعه بعد اثر انگشت/رمز
                    sessionUnlocked = false;
                    pendingBiometricLock = true;
                    try {
                        if (webView != null) {
                            webView.post(new Runnable() {
                                @Override public void run() {
                                    try {
                                        webView.evaluateJavascript(
                                            "(function(){try{if(window.__onDeviceLocked)window.__onDeviceLocked();}catch(e){}})();",
                                            null);
                                    } catch (Throwable ignored) {}
                                }
                            });
                        }
                    } catch (Throwable ignored) {}
                }
            }
        };
        try {
            IntentFilter f = new IntentFilter();
            f.addAction(Intent.ACTION_SCREEN_OFF);
            registerReceiver(screenOffReceiver, f);
        } catch (Throwable t) {
            Log.w(TAG, "registerScreenOff: " + t.getMessage());
        }
    }

    private void unregisterScreenOffReceiver() {
        if (screenOffReceiver == null) return;
        try { unregisterReceiver(screenOffReceiver); } catch (Throwable ignored) {}
        screenOffReceiver = null;
    }

    @Override
    protected void onDestroy() {
        unregisterScreenOffReceiver();
        super.onDestroy();
    }

    
    /** نوار وضعیت و ناوبری همرنگ تم (مثل شاد) */
    private void applySystemBarsTheme(boolean dark) {
        try {
            if (Build.VERSION.SDK_INT >= 21) {
                getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
                // تم روشن اپ: خاکستری خیلی روشن؛ تم تیره: پس‌زمینه دارک
                int status = dark ? 0xFF12141C : 0xFFF3F4F6;
                int nav = dark ? 0xFF161922 : 0xFFFFFFFF;
                getWindow().setStatusBarColor(status);
                getWindow().setNavigationBarColor(nav);
            }
            if (Build.VERSION.SDK_INT >= 23) {
                View decor = getWindow().getDecorView();
                int flags = decor.getSystemUiVisibility();
                if (dark) {
                    flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                } else {
                    flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                }
                // API 26+: آیکون‌های تیره روی نوار ناوبری روشن
                if (Build.VERSION.SDK_INT >= 26) {
                    final int LIGHT_NAV = 0x00000010; // SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
                    if (dark) flags &= ~LIGHT_NAV;
                    else flags |= LIGHT_NAV;
                }
                decor.setSystemUiVisibility(flags);
            }
        } catch (Throwable t) {
            Log.w(TAG, "applySystemBarsTheme: " + t.getMessage());
        }
    }

    private static final String PREFS_BIO = "dastyar_secure_act_v2";

    private boolean isBiometricEnabledPref() {
        try {
            return getSharedPreferences(PREFS_BIO, MODE_PRIVATE)
                .getBoolean("biometric_enabled", false);
        } catch (Exception e) { return false; }
    }

    private void setBiometricEnabledPref(boolean on) {
        getSharedPreferences(PREFS_BIO, MODE_PRIVATE)
            .edit().putBoolean("biometric_enabled", on).apply();
    }

    private boolean hasAppPasswordPref() {
        try {
            return getSharedPreferences(PREFS_BIO, MODE_PRIVATE)
                .getBoolean("has_app_password", false);
        } catch (Exception e) { return false; }
    }

    private void setHasLockMethodPref(boolean on) {
        getSharedPreferences("dastyar_secure_act_v2", MODE_PRIVATE)
            .edit().putBoolean("has_lock_method", on).apply();
    }
    private boolean hasLockMethodPref() {
        android.content.SharedPreferences p = getSharedPreferences("dastyar_secure_act_v2", MODE_PRIVATE);
        return p.getBoolean("has_lock_method", false) || p.getBoolean("has_app_password", false);
    }
    private void setHasAppPasswordPref(boolean on) {
        getSharedPreferences(PREFS_BIO, MODE_PRIVATE)
            .edit().putBoolean("has_app_password", on).apply();
    }

    /** قفل اثر انگشت فقط وقتی: فعال‌سازی شده + در تنظیمات روشن شده + هنوز این نشست باز نشده */
    private void maybeLockWithBiometric() {
        // فقط اگر کاربر در تنظیمات اثر انگشت را روشن کرده باشد
        if (!isBiometricEnabledPref()) {
            sessionUnlocked = true;
            hideLockOverlay();
            if (webView != null) webView.setVisibility(View.VISIBLE);
            return;
        }
        if (sessionUnlocked) {
            hideLockOverlay();
            if (webView != null) webView.setVisibility(View.VISIBLE);
            return;
        }
        if (!canUseBiometric()) {
            // حسگر نیست — قفل native را رد کن؛ WebView را نشان بده
            sessionUnlocked = true;
            hideLockOverlay();
            if (webView != null) webView.setVisibility(View.VISIBLE);
            return;
        }
        // مهم: WebView را مخفی نکن — فقط لایه قفل روی آن بیاید
        // (مخفی کردن WebView در صورت خطای اورلی = صفحه سفید)
        if (webView != null) webView.setVisibility(View.VISIBLE);
        try {
            ensureLockOverlay();
            showLockOverlay("برای ورود، اثر انگشت بزنید");
            promptBiometric("ورود به آموزشیار");
        } catch (Throwable t) {
            Log.e(TAG, "lock overlay failed", t);
            sessionUnlocked = true;
            hideLockOverlay();
            if (webView != null) webView.setVisibility(View.VISIBLE);
        }
    }

    // ===================== اثر انگشت / بیومتریک =====================

    private boolean isActivatedNativeInternal() {
        try {
            android.content.SharedPreferences prefs = getSharedPreferences(
                "dastyar_secure_act_v2", MODE_PRIVATE);
            String payload = prefs.getString("payload", null);
            String sig = prefs.getString("sig", null);
            if (payload == null || sig == null) return false;
            // چک سریع انقضا
            org.json.JSONObject obj = new org.json.JSONObject(payload);
            long expiresAt = obj.optLong("expiresAt", 0);
            if (expiresAt > 0 && System.currentTimeMillis() > expiresAt) return false;
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean canUseBiometric() {
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                android.hardware.biometrics.BiometricManager bm =
                    getSystemService(android.hardware.biometrics.BiometricManager.class);
                if (bm == null) return false;
                int r = bm.canAuthenticate(
                    android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_WEAK);
                return r == android.hardware.biometrics.BiometricManager.BIOMETRIC_SUCCESS;
            }
            if (Build.VERSION.SDK_INT >= 28) {
                android.hardware.biometrics.BiometricManager bm =
                    getSystemService(android.hardware.biometrics.BiometricManager.class);
                if (bm == null) return false;
                @SuppressWarnings("deprecation")
                int r = bm.canAuthenticate();
                return r == android.hardware.biometrics.BiometricManager.BIOMETRIC_SUCCESS;
            }
            if (Build.VERSION.SDK_INT >= 23) {
                FingerprintManager fm = getSystemService(FingerprintManager.class);
                return fm != null && fm.isHardwareDetected() && fm.hasEnrolledFingerprints();
            }
        } catch (Throwable t) {
            Log.w(TAG, "canUseBiometric: " + t.getMessage());
        }
        return false;
    }

    private void ensureLockOverlay() {
        if (lockOverlay != null) return;
        FrameLayout root = findViewById(android.R.id.content);
        FrameLayout overlay = new FrameLayout(this);
        overlay.setLayoutParams(new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT));
        overlay.setClickable(true);
        overlay.setBackgroundColor(Color.parseColor("#081220"));

        ImageView bg = new ImageView(this);
        bg.setLayoutParams(new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT));
        try {
            bg.setImageResource(R.drawable.fp_lock_bg);
            bg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        } catch (Exception e) {
            bg.setBackgroundColor(Color.parseColor("#0a1628"));
        }
        overlay.addView(bg);

        // dim lighter so graphic shows
        View dim = new View(this);
        dim.setLayoutParams(new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT));
        dim.setBackgroundColor(Color.parseColor("#66081420"));
        overlay.addView(dim);

        // Panel positioned in UPPER half so background is visible
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER_HORIZONTAL);
        panel.setPadding(48, 36, 48, 36);
        try {
            android.graphics.drawable.GradientDrawable gd =
                new android.graphics.drawable.GradientDrawable();
            gd.setColor(Color.parseColor("#F2FFFFFF"));
            gd.setCornerRadius(40f);
            panel.setBackground(gd);
        } catch (Exception e) {
            panel.setBackgroundColor(Color.parseColor("#F0FFFFFF"));
        }
        FrameLayout.LayoutParams panelLp = new FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.CENTER_HORIZONTAL | Gravity.BOTTOM);
        panelLp.leftMargin = 28;
        panelLp.rightMargin = 28;
        panelLp.bottomMargin = 48; // پایین صفحه — گرافیک اثرانگشت دیده شود
        overlay.addView(panel, panelLp);

        TextView icon = new TextView(this);
        icon.setText("👆");
        icon.setTextSize(TypedValue.COMPLEX_UNIT_SP, 40);
        icon.setGravity(Gravity.CENTER);
        icon.setPadding(0, 0, 0, 8);
        panel.addView(icon);

        TextView tv = new TextView(this);
        tv.setTag("lock_msg");
        tv.setTextColor(Color.parseColor("#134E4A"));
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        tv.setGravity(Gravity.CENTER);
        tv.setText("برای ورود، اثر انگشت بزنید");
        tv.setPadding(12, 0, 12, 24);
        panel.addView(tv);

        TextView retry = new TextView(this);
        retry.setTag("btn_retry_fp");
        retry.setText("تلاش مجدد اثر انگشت");
        retry.setTextColor(Color.WHITE);
        retry.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        retry.setGravity(Gravity.CENTER);
        retry.setPadding(40, 28, 40, 28);
        try {
            android.graphics.drawable.GradientDrawable btnBg =
                new android.graphics.drawable.GradientDrawable();
            btnBg.setColor(Color.parseColor("#0F766E"));
            btnBg.setCornerRadius(28f);
            retry.setBackground(btnBg);
        } catch (Exception e) {
            retry.setBackgroundColor(Color.parseColor("#0F766E"));
        }
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT);
        btnLp.bottomMargin = 12;
        retry.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                promptBiometric("ورود به آموزشیار (مدیریت)");
            }
        });
        panel.addView(retry, btnLp);

        TextView usePw = new TextView(this);
        usePw.setTag("btn_use_password");
        usePw.setText("ورود با رمز");
        usePw.setTextColor(Color.parseColor("#0F766E"));
        usePw.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        usePw.setGravity(Gravity.CENTER);
        usePw.setPadding(36, 24, 36, 24);
        try {
            android.graphics.drawable.GradientDrawable btnBg2 =
                new android.graphics.drawable.GradientDrawable();
            btnBg2.setColor(Color.parseColor("#CCF0FDFA"));
            btnBg2.setCornerRadius(28f);
            btnBg2.setStroke(2, Color.parseColor("#0F766E"));
            usePw.setBackground(btnBg2);
        } catch (Exception e) {
            usePw.setBackgroundColor(Color.parseColor("#CCF0FDFA"));
        }
        usePw.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                sessionUnlocked = true;
                biometricPromptShowing = false;
                hideLockOverlay();
                if (webView != null) {
                    webView.setVisibility(View.VISIBLE);
                    webView.evaluateJavascript(
                        "(function(){try{if(typeof showLockScreen==='function')showLockScreen();if(typeof isUnlocked!=='undefined')isUnlocked=false;}catch(e){}})();",
                        null);
                }
            }
        });
        usePw.setVisibility(hasAppPasswordPref() ? View.VISIBLE : View.GONE);
        panel.addView(usePw, new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT));

        root.addView(overlay);
        lockOverlay = overlay;
    }

    private void showLockOverlay(String msg) {
        ensureLockOverlay();
        if (lockOverlay != null) {
            lockOverlay.setVisibility(View.VISIBLE);
            View tv = lockOverlay.findViewWithTag("lock_msg");
            if (tv instanceof TextView) {
                ((TextView) tv).setText(msg);
            }
            View pwBtn = lockOverlay.findViewWithTag("btn_use_password");
            if (pwBtn != null) {
                pwBtn.setVisibility(hasAppPasswordPref() ? View.VISIBLE : View.GONE);
            }
        }
    }

    private void hideLockOverlay() {
        if (lockOverlay != null) lockOverlay.setVisibility(View.GONE);
    }

    private void onBiometricSuccess() {
        sessionUnlocked = true;
        biometricPromptShowing = false;
        hideLockOverlay();
        if (webView != null) {
            webView.setVisibility(View.VISIBLE);
            // اگر قفل رمز HTML باز بود، با اثر انگشت باز شود
            webView.evaluateJavascript(
                "(function(){try{isUnlocked=true;if(typeof hideLockScreen==='function')hideLockScreen();else{var s=document.getElementById('lockScreen');if(s)s.classList.remove('show');}}catch(e){}})();",
                null);
        }
    }

    private void promptBiometric(final String title) {
        if (biometricPromptShowing) return;
        if (!canUseBiometric()) {
            showLockOverlay("اثر انگشت در دسترس نیست.\nدر تنظیمات گوشی حداقل یک اثر انگشت ثبت کنید.");
            Toast.makeText(this, "اثر انگشت در دسترس نیست", Toast.LENGTH_LONG).show();
            return;
        }
        biometricPromptShowing = true;

        if (Build.VERSION.SDK_INT >= 28) {
            try {
                Executor executor = ContextCompat.getMainExecutor(this);
                android.hardware.biometrics.BiometricPrompt prompt =
                    new android.hardware.biometrics.BiometricPrompt.Builder(this)
                        .setTitle(title)
                        .setSubtitle("احراز هویت با اثر انگشت")
                        .setDescription("برای ورود به آموزشیار (مدیریت)")
                        .setNegativeButton("انصراف", executor, new android.content.DialogInterface.OnClickListener() {
                            @Override public void onClick(android.content.DialogInterface dialog, int which) {
                                biometricPromptShowing = false;
                                showLockOverlay("ورود لغو شد. برای تلاش مجدد دکمه زیر را بزنید.");
                            }
                        })
                        .build();

                prompt.authenticate(new android.os.CancellationSignal(), executor,
                    new android.hardware.biometrics.BiometricPrompt.AuthenticationCallback() {
                        @Override
                        public void onAuthenticationSucceeded(
                                android.hardware.biometrics.BiometricPrompt.AuthenticationResult result) {
                            runOnUiThread(new Runnable() {
                                @Override public void run() { onBiometricSuccess(); }
                            });
                        }
                        @Override
                        public void onAuthenticationFailed() {
                            runOnUiThread(new Runnable() {
                                @Override public void run() {
                                    Toast.makeText(MainActivity.this, "اثر انگشت تأیید نشد", Toast.LENGTH_SHORT).show();
                                }
                            });
                        }
                        @Override
                        public void onAuthenticationError(int errorCode, CharSequence errString) {
                            runOnUiThread(new Runnable() {
                                @Override public void run() {
                                    biometricPromptShowing = false;
                                    showLockOverlay("خطا: " + String.valueOf(errString));
                                }
                            });
                        }
                    });
            } catch (Exception e) {
                Log.e(TAG, "BiometricPrompt failed", e);
                biometricPromptShowing = false;
                showLockOverlay("خطا در اثر انگشت");
            }
        } else if (Build.VERSION.SDK_INT >= 23) {
            try {
                final FingerprintManager fm = getSystemService(FingerprintManager.class);
                if (fpCancelSignal != null) {
                    try { fpCancelSignal.cancel(); } catch (Exception ignored) {}
                }
                fpCancelSignal = new CancellationSignal();
                showLockOverlay("انگشت خود را روی حسگر قرار دهید…");
                fm.authenticate(null, fpCancelSignal, 0,
                    new FingerprintManager.AuthenticationCallback() {
                        @Override
                        public void onAuthenticationSucceeded(FingerprintManager.AuthenticationResult result) {
                            runOnUiThread(new Runnable() {
                                @Override public void run() { onBiometricSuccess(); }
                            });
                        }
                        @Override
                        public void onAuthenticationFailed() {
                            runOnUiThread(new Runnable() {
                                @Override public void run() {
                                    Toast.makeText(MainActivity.this, "اثر انگشت تأیید نشد", Toast.LENGTH_SHORT).show();
                                }
                            });
                        }
                        @Override
                        public void onAuthenticationError(int errorCode, CharSequence errString) {
                            runOnUiThread(new Runnable() {
                                @Override public void run() {
                                    biometricPromptShowing = false;
                                    showLockOverlay("خطا: " + String.valueOf(errString));
                                }
                            });
                        }
                    }, null);
            } catch (Exception e) {
                Log.e(TAG, "FingerprintManager failed", e);
                biometricPromptShowing = false;
                showLockOverlay("خطا در اثر انگشت");
            }
        }
    }

    // ============================================
    // چک امنیتی: Root، Debug، Emulator
    // ============================================
    
    // ===================== دوره آزمایشی یک‌هفته‌ای (ضد حذف‌نصب و دستکاری ساعت) =====================
    private static final String PREFS_TRIAL = "dastyar_trial_v1";
    private static final long TRIAL_DURATION_MS = 7L * 24L * 60L * 60L * 1000L;
    private static final String TRIAL_MARKER_PREFIX = ".dastyar_trial_";

    private String trialMarkerName() {
        try {
            String id = getDeviceIdInternal();
            int h = 0x811c9dc5;
            String s = "DMTRIAL|" + id;
            for (int i = 0; i < s.length(); i++) {
                h ^= s.charAt(i);
                h *= 0x01000193;
            }
            return TRIAL_MARKER_PREFIX + Integer.toHexString(h) + ".dat";
        } catch (Exception e) {
            return TRIAL_MARKER_PREFIX + "default.dat";
        }
    }

    private String getDeviceIdInternal() {
        try {
            String androidId = Settings.Secure.getString(
                getContentResolver(), Settings.Secure.ANDROID_ID);
            return (androidId != null ? androidId : "unknown");
        } catch (Exception e) {
            return "unknown";
        }
    }

    private void writeTrialMarkerNative(String payload) {
        // SharedPreferences
        try {
            getSharedPreferences(PREFS_TRIAL, MODE_PRIVATE).edit()
                .putString("marker_payload", payload)
                .putBoolean("trial_used", true)
                .apply();
        } catch (Exception ignored) {}
        // فایل پایدار در MediaStore (معمولاً بعد از حذف اپ هم می‌ماند)
        if (Build.VERSION.SDK_INT >= 29) {
            try {
                String name = trialMarkerName();
                // حذف قبلی هم‌نام
                try {
                    getContentResolver().delete(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                        MediaStore.Downloads.DISPLAY_NAME + "=?",
                        new String[]{name});
                } catch (Exception ignored) {}
                ContentValues values = new ContentValues();
                values.put(MediaStore.Downloads.DISPLAY_NAME, name);
                values.put(MediaStore.Downloads.MIME_TYPE, "application/octet-stream");
                values.put(MediaStore.Downloads.IS_PENDING, 1);
                Uri uri = getContentResolver().insert(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (uri != null) {
                    OutputStream out = getContentResolver().openOutputStream(uri);
                    if (out != null) {
                        out.write(payload.getBytes("UTF-8"));
                        out.close();
                    }
                    values.clear();
                    values.put(MediaStore.Downloads.IS_PENDING, 0);
                    getContentResolver().update(uri, values, null, null);
                }
            } catch (Exception e) {
                Log.w(TAG, "writeTrialMarker MediaStore: " + e.getMessage());
            }
        } else {
            try {
                File dir = new File(Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_DOCUMENTS), "DastyarMoallem");
                if (!dir.exists()) dir.mkdirs();
                File f = new File(dir, trialMarkerName());
                java.io.FileOutputStream fos = new java.io.FileOutputStream(f);
                fos.write(payload.getBytes("UTF-8"));
                fos.close();
            } catch (Exception e) {
                Log.w(TAG, "writeTrialMarker file: " + e.getMessage());
            }
        }
    }

    private String readTrialMarkerNative() {
        try {
            String fromPrefs = getSharedPreferences(PREFS_TRIAL, MODE_PRIVATE)
                .getString("marker_payload", null);
            if (fromPrefs != null && !fromPrefs.isEmpty()) return fromPrefs;
        } catch (Exception ignored) {}
        if (Build.VERSION.SDK_INT >= 29) {
            try {
                String name = trialMarkerName();
                android.database.Cursor c = getContentResolver().query(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    new String[]{MediaStore.Downloads._ID},
                    MediaStore.Downloads.DISPLAY_NAME + "=?",
                    new String[]{name}, null);
                if (c != null) {
                    try {
                        if (c.moveToFirst()) {
                            long id = c.getLong(0);
                            Uri uri = Uri.withAppendedPath(
                                MediaStore.Downloads.EXTERNAL_CONTENT_URI, String.valueOf(id));
                            InputStream in = getContentResolver().openInputStream(uri);
                            if (in != null) {
                                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                                byte[] buf = new byte[512];
                                int n;
                                while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
                                in.close();
                                return bos.toString("UTF-8");
                            }
                        }
                    } finally { c.close(); }
                }
            } catch (Exception e) {
                Log.w(TAG, "readTrialMarker MediaStore: " + e.getMessage());
            }
        } else {
            try {
                File f = new File(new File(Environment.getExternalStoragePublicDirectory(
                    Environment.DIRECTORY_DOCUMENTS), "DastyarMoallem"), trialMarkerName());
                if (f.exists()) {
                    byte[] b = new byte[(int) f.length()];
                    java.io.FileInputStream fis = new java.io.FileInputStream(f);
                    fis.read(b);
                    fis.close();
                    return new String(b, "UTF-8");
                }
            } catch (Exception ignored) {}
        }
        return null;
    }

    /** شروع یا بازیابی وضعیت trial؛ خروجی برای JS */
    private synchronized String trialStatusJson() {
        android.content.SharedPreferences prefs =
            getSharedPreferences(PREFS_TRIAL, MODE_PRIVATE);
        long nowWall = System.currentTimeMillis();
        long nowElapsed = android.os.SystemClock.elapsedRealtime();

        long lastWall = prefs.getLong("last_wall", 0);
        long lastElapsed = prefs.getLong("last_elapsed", 0);

        // ضد دستکاری ساعت: عقب‌گرد واضح
        boolean clockRollback = false;
        if (lastWall > 0 && nowWall < lastWall - 120000L) {
            clockRollback = true;
        }
        // اگر wall عقب رفت ولی elapsed جلو رفت → دستکاری
        if (lastWall > 0 && lastElapsed > 0
                && nowWall + 60000L < lastWall
                && nowElapsed > lastElapsed + 60000L) {
            clockRollback = true;
        }

        // به‌روزرسانی last known (فقط اگر عقب نرفته)
        android.content.SharedPreferences.Editor ed = prefs.edit();
        if (!clockRollback && nowWall >= lastWall) {
            ed.putLong("last_wall", nowWall);
        }
        if (nowElapsed >= lastElapsed) {
            ed.putLong("last_elapsed", nowElapsed);
        }
        ed.apply();

        String marker = readTrialMarkerNative();
        long startWall = prefs.getLong("trial_start_wall", 0);
        long startElapsed = prefs.getLong("trial_start_elapsed", 0);
        boolean used = prefs.getBoolean("trial_used", false);
        boolean forceFromMarker = false;

        if (marker != null && marker.startsWith("v1|")) {
            used = true;
            try {
                String[] p = marker.split("\\|");
                if (p.length >= 3) {
                    long ms = Long.parseLong(p[2]);
                    if (startWall == 0 || ms < startWall) startWall = ms;
                    if (nowWall - startWall >= TRIAL_DURATION_MS) forceFromMarker = true;
                }
            } catch (Exception ignored) {}
        }

        if (clockRollback && used) {
            // با دستکاری ساعت، trial تمام‌شده محسوب می‌شود
            try {
                prefs.edit().putBoolean("trial_force_end", true).apply();
            } catch (Exception ignored) {}
        }
        boolean forceEnd = prefs.getBoolean("trial_force_end", false) || forceFromMarker;
        if (forceFromMarker && !prefs.getBoolean("trial_force_end", false)) {
            prefs.edit().putBoolean("trial_force_end", true).putBoolean("trial_used", true).apply();
        }

        boolean allowed;
        long remaining = 0;
        if (forceEnd) {
            allowed = false;
            remaining = 0;
        } else if (!used && startWall == 0) {
            // هنوز شروع نشده — می‌تواند شروع کند
            allowed = true;
            remaining = TRIAL_DURATION_MS;
        } else {
            long wallElapsed = startWall > 0 ? (nowWall - startWall) : TRIAL_DURATION_MS;
            long realElapsed = (startElapsed > 0 && nowElapsed >= startElapsed)
                ? (nowElapsed - startElapsed) : 0;
            // زمان مصرف‌شده = حداکثر بین wall و uptime (سخت‌گیرانه‌تر)
            long consumed = Math.max(wallElapsed, realElapsed);
            if (consumed < 0) consumed = TRIAL_DURATION_MS;
            remaining = TRIAL_DURATION_MS - consumed;
            if (remaining < 0) remaining = 0;
            allowed = remaining > 0;
        }

        try {
            org.json.JSONObject o = new org.json.JSONObject();
            o.put("allowed", allowed);
            o.put("remainingMs", remaining);
            o.put("used", used || startWall > 0);
            o.put("forceEnd", forceEnd);
            o.put("clockRollback", clockRollback);
            return o.toString();
        } catch (Exception e) {
            return "{\"allowed\":false,\"remainingMs\":0,\"used\":true}";
        }
    }

    private synchronized boolean markTrialStartedNative() {
        android.content.SharedPreferences prefs =
            getSharedPreferences(PREFS_TRIAL, MODE_PRIVATE);
        if (prefs.getBoolean("trial_force_end", false)) return false;
        long startWall = prefs.getLong("trial_start_wall", 0);
        long nowWall = System.currentTimeMillis();
        long nowElapsed = android.os.SystemClock.elapsedRealtime();
        if (startWall == 0) {
            // اگر marker قبلی هست، شروع را از marker بردار
            String marker = readTrialMarkerNative();
            if (marker != null && marker.startsWith("v1|")) {
                try {
                    String[] p = marker.split("\\|");
                    startWall = Long.parseLong(p[2]);
                    prefs.edit()
                        .putLong("trial_start_wall", startWall)
                        .putLong("trial_start_elapsed", nowElapsed)
                        .putBoolean("trial_used", true)
                        .apply();
                    // اگر از قبل تمام شده
                    if (nowWall - startWall >= TRIAL_DURATION_MS) {
                        prefs.edit().putBoolean("trial_force_end", true).apply();
                        return false;
                    }
                    return true;
                } catch (Exception ignored) {}
            }
            startWall = nowWall;
            prefs.edit()
                .putLong("trial_start_wall", startWall)
                .putLong("trial_start_elapsed", nowElapsed)
                .putBoolean("trial_used", true)
                .putLong("last_wall", nowWall)
                .putLong("last_elapsed", nowElapsed)
                .apply();
            String payload = "v1|" + getDeviceIdInternal() + "|" + startWall;
            writeTrialMarkerNative(payload);
        }
        return true;
    }

    private boolean isDeviceRooted() {
        String[] paths = {
            "/system/app/Superuser.apk",
            "/sbin/su",
            "/system/bin/su",
            "/system/xbin/su",
            "/data/local/xbin/su",
            "/data/local/bin/su",
            "/system/sd/xbin/su",
            "/system/bin/failsafe/su",
            "/data/local/su",
            "/su/bin/su"
        };
        for (String path : paths) {
            try {
                if (new File(path).exists()) return true;
            } catch (Exception ignored) {}
        }
        return false;
    }

    private boolean isDebuggingEnabled() {
        try {
            return (getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isEmulator() {
        try {
            return Build.FINGERPRINT.startsWith("generic")
                || Build.FINGERPRINT.startsWith("unknown")
                || Build.FINGERPRINT.contains("test-keys")
                || Build.MODEL.contains("google_sdk")
                || Build.MODEL.contains("Emulator")
                || Build.MODEL.contains("Android SDK built for x86")
                || Build.MANUFACTURER.contains("Genymotion")
                || (Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic"))
                || "google_sdk".equals(Build.PRODUCT);
        } catch (Exception e) {
            return false;
        }
    }

    /** هیچ درخواست دسترسی حافظه / همه فایل‌ها انجام نمی‌شود */
    private void requestStoragePermissions() {
        // عمداً خالی
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            handleNativeBack();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    public void onBackPressed() {
        handleNativeBack();
    }

    private void handleNativeBack() {
        try {
            if (webView == null) {
                finish();
                return;
            }
            webView.evaluateJavascript(
                "(function(){try{" +
                "  if(typeof window.__handleBack==='function'){window.__handleBack();return 'ok';}" +
                "  if(typeof handleAppBack==='function'){handleAppBack({preventDefault:function(){},stopPropagation:function(){}});return 'ok';}" +
                "  var ev=new Event('backbutton');document.dispatchEvent(ev);window.dispatchEvent(ev);return 'ok';" +
                "}catch(e){return 'err:'+e;}})();",
                null
            );
        } catch (Exception e) {
            Log.e(TAG, "handleNativeBack", e);
            try { finish(); } catch (Exception ignored) {}
        }
    }

    @android.webkit.JavascriptInterface
    public void exitApp() {
        try {
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    try { finishAffinity(); } catch (Exception e) {
                        try { finish(); } catch (Exception e2) {}
                    }
                }
            });
        } catch (Exception e) {
            try { finish(); } catch (Exception ignored) {}
        }
    }


    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == BACKUP_TREE_REQUEST) {
            if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                final Uri treeUri = data.getData();
                try {
                    final int takeFlags = data.getFlags()
                        & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                    getContentResolver().takePersistableUriPermission(treeUri, takeFlags);
                } catch (Exception e) {
                    Log.e(TAG, "takePersistableUriPermission", e);
                }
                try {
                    getSharedPreferences(PREFS_BACKUP_FOLDER, MODE_PRIVATE).edit()
                        .putString("tree_uri", treeUri.toString()).apply();
                } catch (Exception e) {}
                String label;
                try {
                    label = treeUri.toString();
                } catch (Exception e) {
                    label = "folder";
                }
                final String labelFinal = label;
                if (webView != null) {
                    webView.post(new Runnable() {
                        @Override public void run() {
                            String js = "try{if(window.__onBackupFolderPicked)window.__onBackupFolderPicked("
                                + org.json.JSONObject.quote(treeUri.toString()) + ","
                                + org.json.JSONObject.quote(labelFinal) + ");}catch(e){}";
                            webView.evaluateJavascript(js, null);
                        }
                    });
                }
            } else {
                if (webView != null) {
                    webView.post(new Runnable() {
                        @Override public void run() {
                            webView.evaluateJavascript("try{if(window.__onBackupFolderPicked)window.__onBackupFolderPicked(null,null);}catch(e){}", null);
                        }
                    });
                }
            }
            return;
        }
        if (requestCode == FILE_CHOOSER_REQUEST) {
            if (filePathCallback != null) {
                Uri[] results = null;
                if (resultCode == RESULT_OK) {
                    if (data != null && data.getDataString() != null) {
                        results = new Uri[]{Uri.parse(data.getDataString())};
                    } else if (data != null && data.getClipData() != null) {
                        int count = data.getClipData().getItemCount();
                        results = new Uri[count];
                        for (int i = 0; i < count; i++) {
                            results[i] = data.getClipData().getItemAt(i).getUri();
                        }
                    } else if (cameraImageUri != null) {
                        // عکس دوربین (اغلب data == null)
                        results = new Uri[]{cameraImageUri};
                    } else if (data != null && data.getData() != null) {
                        results = new Uri[]{data.getData()};
                    }
                }
                filePathCallback.onReceiveValue(results);
                filePathCallback = null;
            }
            cameraImageUri = null;
            return;
        }
        if (requestCode == NATIVE_PHOTO_REQUEST) {
            Uri resultUri = null;
            if (resultCode == RESULT_OK) {
                if (data != null && data.getData() != null) {
                    resultUri = data.getData();
                } else if (cameraImageUri != null) {
                    resultUri = cameraImageUri;
                }
            }
            final Uri fUri = resultUri;
            new Thread(new Runnable() {
                @Override public void run() {
                    String dataUrl = null;
                    try { dataUrl = uriToDataUrl(fUri); } catch (Exception e) {
                        Log.e(TAG, "photo convert", e);
                    }
                    deliverPhotoToJs(dataUrl);
                }
            }).start();
            cameraImageUri = null;
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    
    /** انتخاب عکس native → base64 به JS */
    private void startNativePhotoPick(boolean fromCamera) {
        try {
            pendingPhotoFromCamera = fromCamera;
            if (fromCamera) {
                ensureCameraPermission();
                File photo = new File(getCacheDir(), "np_" + System.currentTimeMillis() + ".jpg");
                cameraImageUri = androidx.core.content.FileProvider.getUriForFile(
                    this, getPackageName() + ".fileprovider", photo);
                Intent cam = new Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE);
                cam.putExtra(android.provider.MediaStore.EXTRA_OUTPUT, cameraImageUri);
                cam.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
                startActivityForResult(cam, NATIVE_PHOTO_REQUEST);
            } else {
                if (Build.VERSION.SDK_INT >= 33) {
                    if (checkSelfPermission(android.Manifest.permission.READ_MEDIA_IMAGES)
                            != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                        requestPermissions(new String[]{android.Manifest.permission.READ_MEDIA_IMAGES}, 2203);
                    }
                }
                Intent gal = new Intent(Intent.ACTION_PICK,
                    android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
                gal.setType("image/*");
                startActivityForResult(Intent.createChooser(gal, "انتخاب عکس"), NATIVE_PHOTO_REQUEST);
            }
        } catch (Exception e) {
            Log.e(TAG, "startNativePhotoPick", e);
            deliverPhotoToJs(null);
        }
    }

    private void deliverPhotoToJs(String dataUrl) {
        final String js;
        if (dataUrl == null) {
            js = "try{if(window.__onNativePhoto)window.__onNativePhoto(null);}catch(e){}";
        } else {
            // escape for JS string
            String safe = dataUrl.replace("\\", "\\\\").replace("'", "\\'").replace("\n", "");
            js = "try{if(window.__onNativePhoto)window.__onNativePhoto('" + safe + "');}catch(e){}";
        }
        if (webView != null) {
            webView.post(new Runnable() {
                @Override public void run() {
                    try { webView.evaluateJavascript(js, null); } catch (Exception ignored) {}
                }
            });
        }
    }

    private String uriToDataUrl(Uri uri) {
        if (uri == null) return null;
        InputStream in = null;
        try {
            in = getContentResolver().openInputStream(uri);
            if (in == null) return null;
            // decode & downscale to avoid huge base64
            android.graphics.BitmapFactory.Options bounds = new android.graphics.BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            android.graphics.BitmapFactory.decodeStream(in, null, bounds);
            try { in.close(); } catch (Exception ignored) {}
            in = getContentResolver().openInputStream(uri);
            int maxSide = 1280;
            int sample = 1;
            int w = bounds.outWidth, h = bounds.outHeight;
            while (w / sample > maxSide || h / sample > maxSide) sample *= 2;
            android.graphics.BitmapFactory.Options opts = new android.graphics.BitmapFactory.Options();
            opts.inSampleSize = sample;
            android.graphics.Bitmap bmp = android.graphics.BitmapFactory.decodeStream(in, null, opts);
            if (bmp == null) return null;
            // limit longest side 1024
            int bw = bmp.getWidth(), bh = bmp.getHeight();
            int longSide = Math.max(bw, bh);
            if (longSide > 1024) {
                float sc = 1024f / longSide;
                android.graphics.Bitmap scaled = android.graphics.Bitmap.createScaledBitmap(
                    bmp, Math.round(bw * sc), Math.round(bh * sc), true);
                if (scaled != bmp) bmp.recycle();
                bmp = scaled;
            }
            java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
            bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 88, bos);
            bmp.recycle();
            String b64 = android.util.Base64.encodeToString(bos.toByteArray(), android.util.Base64.NO_WRAP);
            return "data:image/jpeg;base64," + b64;
        } catch (Exception e) {
            Log.e(TAG, "uriToDataUrl", e);
            return null;
        } finally {
            if (in != null) try { in.close(); } catch (Exception ignored) {}
        }
    }

    private void ensureCameraPermission() {
        if (Build.VERSION.SDK_INT >= 23) {
            if (checkSelfPermission(android.Manifest.permission.CAMERA)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{android.Manifest.permission.CAMERA}, 2201);
            }
        }
    }

    private void ensureNotificationPermission() {
        try {
            ExamReminderReceiver.ensureChannel(this);
            if (Build.VERSION.SDK_INT >= 33) {
                if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                        != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 2202);
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "notif perm: " + e.getMessage());
        }
    }

    /** زمان‌بندی یادآوری آزمون — از JS صدا زده می‌شود */
    private void scheduleExamReminderNative(int id, long triggerAt, String title, String body) {
        try {
            ensureNotificationPermission();
            try { ExamReminderReceiver.ensureChannel(this); } catch (Exception ignored) {}
            android.app.AlarmManager am = (android.app.AlarmManager) getSystemService(ALARM_SERVICE);
            if (am == null) return;
            Intent i = new Intent(this, ExamReminderReceiver.class);
            i.putExtra("title", title);
            i.putExtra("body", body);
            i.putExtra("nid", id);
            i.putExtra("sticky", false);
            PendingIntent pi = PendingIntent.getBroadcast(
                this, id, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            long when = triggerAt;
            if (when <= System.currentTimeMillis()) {
                // فوری نمایش بده
                sendBroadcast(i);
                return;
            }
            try {
                if (Build.VERSION.SDK_INT >= 31) {
                    if (am.canScheduleExactAlarms()) {
                        am.setExactAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, when, pi);
                    } else {
                        am.setAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, when, pi);
                    }
                } else if (Build.VERSION.SDK_INT >= 23) {
                    am.setExactAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, when, pi);
                } else {
                    am.set(android.app.AlarmManager.RTC_WAKEUP, when, pi);
                }
            } catch (Exception ex) {
                am.setAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, when, pi);
            }
        } catch (Exception e) {
            Log.w(TAG, "scheduleExam: " + e.getMessage());
        }
    }

    private void cancelExamReminderNative(int id) {
        try {
            android.app.AlarmManager am = (android.app.AlarmManager) getSystemService(ALARM_SERVICE);
            Intent i = new Intent(this, ExamReminderReceiver.class);
            PendingIntent pi = PendingIntent.getBroadcast(
                this, id, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            if (am != null) am.cancel(pi);
        } catch (Exception ignored) {}
    }

    private static final String OVERRIDE_SCRIPT =
        "(function(){" +
        "  function installOnce() {" +
        "    try {" +
        "      window.tryNativeWriteBackup = function(jsonText, filename){" +
        "        try {" +
        "          if (window.Android && typeof window.Android.requestBackup === 'function') {" +
        "            window.Android.requestBackup(String(filename || 'backup.json'));" +
        "            return true;" +
        "          }" +
        "        } catch(e) { }" +
        "        return false;" +
        "      };" +
        "      window.downloadBlob = function(blob, filename){" +
        "        try {" +
        "          var fname = String(filename || 'file.bin');" +
        "          var low = fname.toLowerCase();" +
        "          if ((low.indexOf('.xlsx') >= 0 || low.indexOf('.xls') >= 0)" +
        "              && window.Android && typeof window.Android.saveBase64File === 'function') {" +
        "            var reader = new FileReader();" +
        "            reader.onload = function(){" +
        "              try {" +
        "                var result = String(reader.result || '');" +
        "                var comma = result.indexOf(',');" +
        "                var base64 = comma >= 0 ? result.substring(comma + 1) : result;" +
        "                window.Android.saveBase64File(base64, fname);" +
        "              } catch(e2) { }" +
        "            };" +
        "            reader.readAsDataURL(blob);" +
        "            return true;" +
        "          }" +
        "          return false;" +
        "        } catch(e) { return false; }" +
        "      };" +
        "      window.__backupOverrideInstalled = true;" +
        "      return true;" +
        "    } catch(e) { return false; }" +
        "  }" +
        "  if (!window.__backupWatcherInstalled) {" +
        "    window.__backupWatcherInstalled = true;" +
        "    installOnce();" +
        "    var counter = 0;" +
        "    var iv = setInterval(function() {" +
        "      installOnce();" +
        "      counter++;" +
        "      if (counter >= 60) clearInterval(iv);" +
        "    }, 500);" +
        "  } else {" +
        "    installOnce();" +
        "  }" +
        "  return 'ok';" +
        "})();";

    // ============================================
    // متدهای کمکی کلاس اصلی
    // ============================================
    private void notifyError(final String msg) {
        final String m = (msg == null) ? "نامشخص" : msg;
        runOnUiThread(new Runnable() {
            @Override public void run() {
                Toast.makeText(MainActivity.this,
                    "خطا: " + m,
                    Toast.LENGTH_LONG).show();
            }
        });
    }

    private void notifySaved(final String fullPath) {
        final String p = (fullPath == null) ? "(نامشخص)" : fullPath;
        runOnUiThread(new Runnable() {
            @Override public void run() {
                Toast.makeText(MainActivity.this,
                    "ذخیره شد:\n" + p,
                    Toast.LENGTH_LONG).show();
            }
        });
    }

    private File getSecondaryBackupDir() {
        return new File(Environment.getExternalStorageDirectory(),
            "inf/dastyarmoalem");
    }

    private void scanFile(File f) {
        try {
            MediaScannerConnection.scanFile(
                MainActivity.this,
                new String[]{ f.getAbsolutePath() },
                null, null
            );
        } catch (Exception e) {
            Log.e(TAG, "scanFile failed", e);
        }
    }

    private void writeJsonToFile(String json, String filename) {
        try {
            if (!filename.toLowerCase().endsWith(".json")) {
                filename = filename + ".json";
            }
            String savedPath = "";

            if (Build.VERSION.SDK_INT >= 29) {
                try {
                    ContentValues values = new ContentValues();
                    values.put(MediaStore.Downloads.DISPLAY_NAME, filename);
                    values.put(MediaStore.Downloads.MIME_TYPE, "application/json");
                    values.put(MediaStore.Downloads.RELATIVE_PATH,
                               Environment.DIRECTORY_DOWNLOADS + "/dastyarmoalem");
                    values.put(MediaStore.Downloads.IS_PENDING, 1);

                    Uri uri = getContentResolver().insert(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);

                    if (uri != null) {
                        OutputStream os = getContentResolver().openOutputStream(uri);
                        if (os != null) {
                            os.write(json.getBytes(StandardCharsets.UTF_8));
                            os.flush();
                            os.close();
                        }
                        values.clear();
                        values.put(MediaStore.Downloads.IS_PENDING, 0);
                        getContentResolver().update(uri, values, null, null);
                        savedPath = "Downloads/dastyarmoalem/" + filename;
                    }
                } catch (Exception e) {
                    Log.e(TAG, "MediaStore failed: " + e.getMessage());
                }
            }

            if (savedPath.isEmpty()) {
                File downloadDir = Environment.getExternalStoragePublicDirectory(
                        Environment.DIRECTORY_DOWNLOADS);
                File primaryDir = new File(downloadDir, "dastyarmoalem");
                if (!primaryDir.exists()) primaryDir.mkdirs();
                File primaryFile = new File(primaryDir, filename);
                FileOutputStream fos1 = new FileOutputStream(primaryFile);
                OutputStreamWriter w1 = new OutputStreamWriter(fos1, StandardCharsets.UTF_8);
                w1.write(json);
                w1.flush();
                w1.close();
                fos1.close();
                scanFile(primaryFile);
                savedPath = primaryFile.getAbsolutePath();
            }

            try {
                File secondaryDir = getSecondaryBackupDir();
                if (!secondaryDir.exists()) secondaryDir.mkdirs();
                File secondaryFile = new File(secondaryDir, filename);
                FileOutputStream fos2 = new FileOutputStream(secondaryFile);
                OutputStreamWriter w2 = new OutputStreamWriter(fos2, StandardCharsets.UTF_8);
                w2.write(json);
                w2.flush();
                w2.close();
                fos2.close();
                scanFile(secondaryFile);
            } catch (Exception e2) {
                Log.e(TAG, "secondary save failed: " + e2.getMessage());
            }

            final String path = savedPath;
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    Toast.makeText(MainActivity.this,
                        "پشتیبان ذخیره شد ✓\n" + path,
                        Toast.LENGTH_LONG).show();
                }
            });

        } catch (Exception e) {
            Log.e(TAG, "writeJsonToFile failed", e);
            notifyError(e.getMessage());
        }
    }

    private void writeBinaryFile(byte[] data, String filename) {
        try {
            String savedPath = "";

            if (Build.VERSION.SDK_INT >= 29) {
                try {
                    ContentValues values = new ContentValues();
                    values.put(MediaStore.Downloads.DISPLAY_NAME, filename);
                    values.put(MediaStore.Downloads.MIME_TYPE,
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
                    values.put(MediaStore.Downloads.RELATIVE_PATH,
                               Environment.DIRECTORY_DOWNLOADS + "/dastyarmoalem");
                    values.put(MediaStore.Downloads.IS_PENDING, 1);

                    Uri uri = getContentResolver().insert(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);

                    if (uri != null) {
                        OutputStream os = getContentResolver().openOutputStream(uri);
                        if (os != null) {
                            os.write(data);
                            os.flush();
                            os.close();
                        }
                        values.clear();
                        values.put(MediaStore.Downloads.IS_PENDING, 0);
                        getContentResolver().update(uri, values, null, null);
                        savedPath = "Downloads/dastyarmoalem/" + filename;
                    }
                } catch (Exception e) {
                    Log.e(TAG, "MediaStore binary failed: " + e.getMessage());
                }
            }

            if (savedPath.isEmpty()) {
                File downloadDir = Environment.getExternalStoragePublicDirectory(
                        Environment.DIRECTORY_DOWNLOADS);
                File primaryDir = new File(downloadDir, "dastyarmoalem");
                if (!primaryDir.exists()) primaryDir.mkdirs();
                File primaryFile = new File(primaryDir, filename);
                FileOutputStream fos = new FileOutputStream(primaryFile);
                fos.write(data);
                fos.flush();
                fos.close();
                scanFile(primaryFile);
                savedPath = primaryFile.getAbsolutePath();
            }

            try {
                File secondaryDir = getSecondaryBackupDir();
                if (!secondaryDir.exists()) secondaryDir.mkdirs();
                File secondaryFile = new File(secondaryDir, filename);
                FileOutputStream fos2 = new FileOutputStream(secondaryFile);
                fos2.write(data);
                fos2.flush();
                fos2.close();
                scanFile(secondaryFile);
            } catch (Exception e2) {
                Log.e(TAG, "secondary binary failed: " + e2.getMessage());
            }

            final String path = savedPath;
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    Toast.makeText(MainActivity.this,
                        "Excel ذخیره شد ✓\n" + path,
                        Toast.LENGTH_LONG).show();
                }
            });

        } catch (Exception e) {
            Log.e(TAG, "writeBinaryFile failed", e);
            notifyError(e.getMessage());
        }
    }

    private String decodeJsonString(String s) {
        if (s == null) return "";
        s = s.trim();
        if (s.length() >= 2 && s.startsWith("\"") && s.endsWith("\"")) {
            s = s.substring(1, s.length() - 1);
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char next = s.charAt(i + 1);
                switch (next) {
                    case 'n': sb.append('\n'); i++; break;
                    case 'r': sb.append('\r'); i++; break;
                    case 't': sb.append('\t'); i++; break;
                    case '"': sb.append('"'); i++; break;
                    case '\\': sb.append('\\'); i++; break;
                    case '/': sb.append('/'); i++; break;
                    case 'b': sb.append('\b'); i++; break;
                    case 'f': sb.append('\f'); i++; break;
                    case 'u':
                        if (i + 5 < s.length()) {
                            String hex = s.substring(i + 2, i + 6);
                            try {
                                sb.append((char) Integer.parseInt(hex, 16));
                                i += 5;
                            } catch (NumberFormatException e) {
                                sb.append(c);
                            }
                        } else {
                            sb.append(c);
                        }
                        break;
                    default:
                        sb.append(next);
                        i++;
                }
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private File resolvePath(String path) {
        try {
            File base = getExternalFilesDir("backups");
            if (base == null) base = getFilesDir();
            if (!base.exists()) base.mkdirs();
            if (path == null || path.trim().isEmpty()) {
                return new File(base, "dstyrmolem_latest.json");
            }
            String name = path.replace("\\", "/");
            int slash = name.lastIndexOf('/');
            if (slash >= 0) name = name.substring(slash + 1);
            if (name.isEmpty()) name = "dstyrmolem_latest.json";
            return new File(base, name);
        } catch (Exception e) {
            return null;
        }
    }

    // ============================================
    // پل جاوااسکریپت ↔ جاوا
    // ============================================
    public class AndroidBridge {

        @JavascriptInterface
        public void requestBackup(final String filename) {
            Log.d(TAG, "requestBackup: " + filename);
            webView.post(new Runnable() {
                @Override
                public void run() {
                    String js =
                        "(function(){" +
                        "  try {" +
                        "    var v = localStorage.getItem('amozeshyar_teacher_data_v1');" +
                        "    if (v === null || v === undefined || v === '') return null;" +
                        "    return v;" +
                        "  } catch(e) { return null; }" +
                        "})()";
                    webView.evaluateJavascript(js, new ValueCallback<String>() {
                        @Override
                        public void onReceiveValue(String value) {
                            try {
                                if (value == null || value.equals("null")) {
                                    notifyError("داده‌ای یافت نشد");
                                    return;
                                }
                                String json = decodeJsonString(value);
                                writeJsonToFile(json, filename);
                            } catch (Exception e) {
                                Log.e(TAG, "backup error", e);
                                notifyError(e.getMessage());
                            }
                        }
                    });
                }
            });
        }

        
        @JavascriptInterface
        public void shareText(final String text) {
            try {
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        try {
                            Intent send = new Intent(Intent.ACTION_SEND);
                            send.setType("text/plain");
                            send.putExtra(Intent.EXTRA_TEXT, text != null ? text : "");
                            send.putExtra(Intent.EXTRA_SUBJECT, "ارسال غائبین");
                            startActivity(Intent.createChooser(send, "ارسال غائبین"));
                        } catch (Exception e) {
                            Log.e(TAG, "shareText", e);
                            toast("اشتراک‌گذاری ممکن نشد");
                        }
                    }
                });
            } catch (Exception e) {
                Log.e(TAG, "shareText", e);
            }
        }

        @JavascriptInterface
        public void saveBase64File(final String base64, final String filename) {
            Log.d(TAG, "saveBase64File: " + filename);
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        byte[] data = Base64.decode(base64, Base64.DEFAULT);
                        writeBinaryFile(data, filename);
                    } catch (Exception e) {
                        Log.e(TAG, "saveBase64File failed", e);
                        notifyError(e.getMessage());
                    }
                }
            }).start();
        }

        /** اشتراک‌گذاری تصویر PNG در پیام‌رسان‌ها (واتساپ، تلگرام، بله و …) */
        @JavascriptInterface
        public void shareBase64Image(final String base64, final String filename) {
            Log.d(TAG, "shareBase64Image: " + filename);
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        byte[] data = Base64.decode(base64, Base64.DEFAULT);
                        String name = filename;
                        if (name == null || name.trim().isEmpty()) name = "report-" + System.currentTimeMillis() + ".png";
                        if (!name.toLowerCase().endsWith(".png")) name = name + ".png";
                        // فقط نام فایل، بدون مسیر
                        name = name.replace("/", "_").replace("\\", "_");
                        File out = new File(getCacheDir(), name);
                        FileOutputStream fos = new FileOutputStream(out);
                        fos.write(data);
                        fos.flush();
                        fos.close();
                        final File shareFile = out;
                        final String shareName = name;
                        runOnUiThread(new Runnable() {
                            @Override public void run() {
                                try {
                                    Uri uri = androidx.core.content.FileProvider.getUriForFile(
                                        MainActivity.this,
                                        getPackageName() + ".fileprovider",
                                        shareFile
                                    );
                                    Intent send = new Intent(Intent.ACTION_SEND);
                                    send.setType("image/png");
                                    send.putExtra(Intent.EXTRA_STREAM, uri);
                                    send.putExtra(Intent.EXTRA_SUBJECT, "گزارش آموزشیار");
                                    send.putExtra(Intent.EXTRA_TEXT, "گزارش تصویری آموزشیار");
                                    send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                                    try {
                                        send.setClipData(android.content.ClipData.newUri(getContentResolver(), "image", uri));
                                    } catch (Exception ignored) {}
                                    startActivity(Intent.createChooser(send, "ارسال تصویر گزارش"));
                                } catch (Exception e) {
                                    Log.e(TAG, "shareBase64Image UI", e);
                                    Toast.makeText(MainActivity.this, "خطا در اشتراک تصویر", Toast.LENGTH_SHORT).show();
                                }
                            }
                        });
                    } catch (Exception e) {
                        Log.e(TAG, "shareBase64Image failed", e);
                        notifyError(e.getMessage());
                    }
                }
            }).start();
        }

        @JavascriptInterface
        public boolean writeFile(String path, String content) {
            try {
                File f = resolvePath(path);
                if (f == null) return false;
                File parent = f.getParentFile();
                if (parent != null && !parent.exists()) parent.mkdirs();
                FileOutputStream fos = new FileOutputStream(f);
                OutputStreamWriter w = new OutputStreamWriter(fos, StandardCharsets.UTF_8);
                w.write(content);
                w.flush();
                w.close();
                fos.close();
                scanFile(f);
                notifySaved(f.getAbsolutePath());
                return true;
            } catch (Exception e) {
                Log.e(TAG, "writeFile failed", e);
                notifyError(e.getMessage());
                return false;
            }
        }

        @JavascriptInterface
        public boolean saveFile(String path, String content) {
            return writeFile(path, content);
        }

        @JavascriptInterface
        public boolean saveTextFile(String path, String content) {
            return writeFile(path, content);
        }

        @JavascriptInterface
        public boolean writeText(String path, String content) {
            return writeFile(path, content);
        }

        @JavascriptInterface
        public boolean saveBackup(String path, String content) {
            return writeFile(path, content);
        }

        @JavascriptInterface
        public boolean mkdir(String path) {
            try {
                File f = resolvePath(path);
                if (f == null) return false;
                if (!f.exists()) return f.mkdirs();
                return true;
            } catch (Exception e) { return false; }
        }

        @JavascriptInterface
        public boolean mkDirs(String path) { return mkdir(path); }

        @JavascriptInterface
        public boolean createDir(String path) { return mkdir(path); }

        @JavascriptInterface
        public void exitApp() {
            runOnUiThread(new Runnable() {
                @Override public void run() { finishAffinity(); }
            });
        }

        @JavascriptInterface
        public void exit() { exitApp(); }

        @JavascriptInterface
        public void closeApp() { exitApp(); }

        @JavascriptInterface
        public void finish() { exitApp(); }

        @JavascriptInterface
        public void moveTaskToBack() {
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    MainActivity.this.moveTaskToBack(true);
                }
            });
        }

        @JavascriptInterface
        public void toast(final String msg) {
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    Toast.makeText(MainActivity.this, msg, Toast.LENGTH_SHORT).show();
                }
            });
        }

        // ============================================
        // 🔐 امضای امنیتی برای فعال‌سازی (لایه چندگانه)
        // کلید فقط در native است و با obfuscation چندلایه محافظت می‌شود
        // الگوریتم برای سازگاری با کدساز قبلی حفظ شده
        // ============================================
        @JavascriptInterface
        public String signActivation(String data) {
            try {
                // لایه obfuscation: بازسازی کلید با XOR + split + junk
                byte[] p1 = {(byte)0x4D, (byte)0x68, (byte)0x66, (byte)0x61, (byte)0x5F, (byte)0x32, (byte)0x30, (byte)0x32, (byte)0x34};
                byte[] p2 = {(byte)0x5F, (byte)0x44, (byte)0x61, (byte)0x73, (byte)0x74, (byte)0x79, (byte)0x61, (byte)0x72};
                byte[] p3 = {(byte)0x4D, (byte)0x6F, (byte)0x61, (byte)0x6C, (byte)0x6C, (byte)0x65, (byte)0x6D, (byte)0x5F};
                byte[] p4 = {(byte)0x53, (byte)0x65, (byte)0x63, (byte)0x72, (byte)0x65, (byte)0x74};

                // XOR dummy برای سخت‌تر شدن static analysis
                byte xorKey = (byte)0x5A;
                for (int i = 0; i < p1.length; i++) p1[i] = (byte)(p1[i] ^ xorKey ^ xorKey); // identity, اما آنالیزگر را گیج می‌کند
                for (int i = 0; i < p2.length; i++) p2[i] = (byte)(p2[i] ^ 0x00);
                // junk calculation
                int junk = (p1[0] + p2[1] + p3[2] + p4[3]) * 0;
                if (junk != 0) return "XXXXXX"; // never true

                String secret = new String(p1, "UTF-8") + new String(p2, "UTF-8")
                        + new String(p3, "UTF-8") + new String(p4, "UTF-8");
                String full = data + "|" + secret;

                // هش هماهنگ با JavaScript کدساز
                // عملگرهای بیتی JS روی int32 علامت‌دار هستند و ضرب‌ها در float64 انجام می‌شوند
                long h1 = 0x811c9dc5L;
                long h2 = 0x1000193L;
                for (int i = 0; i < full.length(); i++) {
                    int c = full.charAt(i);
                    // ((h1 ^ c) * 16777619) >>> 0  — با ToInt32 مثل JS
                    int xored = ((int) h1) ^ c;
                    h1 = ((long) ((double) xored * 16777619.0)) & 0xFFFFFFFFL;
                    // ((h2 + c * 131) * 2654435761) >>> 0
                    double mid = (double) h2 + (double) c * 131.0;
                    h2 = ((long) (mid * 2654435761.0)) & 0xFFFFFFFFL;
                }

                String s1 = Long.toString(h1, 36).toUpperCase();
                String s2 = Long.toString(h2, 36).toUpperCase();
                String combined = s1 + s2;
                while (combined.length() < 6) combined = combined + "X";
                return combined.substring(0, 6);
            } catch (Exception e) {
                Log.e(TAG, "signActivation failed", e);
                return "XXXXXX";
            }
        }

        // ============================================
        // 🆔 شناسه دستگاه قوی‌تر (لایه binding)
        // ANDROID_ID + مدل + سازنده + دستگاه + brand
        // ============================================
        @JavascriptInterface
        public String getDeviceId() {
            try {
                String androidId = Settings.Secure.getString(
                    getContentResolver(), Settings.Secure.ANDROID_ID);
                if (androidId == null) androidId = "";

                String model = Build.MODEL == null ? "" : Build.MODEL;
                String manufacturer = Build.MANUFACTURER == null ? "" : Build.MANUFACTURER;
                String device = Build.DEVICE == null ? "" : Build.DEVICE;

                // فرمت قبلی حفظ شده تا DeviceId کاربران فعلی تغییر نکند
                String raw = androidId + "|" + model + "|" + manufacturer + "|" + device;

                MessageDigest md = MessageDigest.getInstance("SHA-256");
                byte[] hash = md.digest(raw.getBytes("UTF-8"));
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < hash.length && sb.length() < 8; i++) {
                    sb.append(String.format("%02X", hash[i]));
                }
                return sb.substring(0, 8);
            } catch (Exception e) {
                Log.e(TAG, "getDeviceId failed", e);
                return "UNKNOWN1";
            }
        }

        // ============================================
        // 💾 ذخیره امن فعال‌سازی در SharedPreferences خصوصی
        // + امضای داخلی برای جلوگیری از دستکاری
        // ============================================
        @JavascriptInterface
        public void storeActivationNative(String jsonData) {
            try {
                if (jsonData == null || jsonData.length() < 10) return;
                android.content.SharedPreferences prefs = getSharedPreferences(
                    "dastyar_secure_act_v2", MODE_PRIVATE);
                // امضای داده با همان مکانیزم
                String sig = signActivation("STORE|" + jsonData);
                prefs.edit()
                    .putString("payload", jsonData)
                    .putString("sig", sig)
                    .putLong("saved_at", System.currentTimeMillis())
                    .apply();
            } catch (Exception e) {
                Log.e(TAG, "storeActivationNative failed", e);
            }
        }

        @JavascriptInterface
        public boolean isActivatedNative() {
            try {
                android.content.SharedPreferences prefs = getSharedPreferences(
                    "dastyar_secure_act_v2", MODE_PRIVATE);
                String payload = prefs.getString("payload", null);
                String sig = prefs.getString("sig", null);
                if (payload == null || sig == null) return false;

                // تأیید امضا
                String expected = signActivation("STORE|" + payload);
                if (!expected.equals(sig)) {
                    Log.w(TAG, "Activation signature mismatch - possible tamper");
                    return false;
                }

                // پارس و چک انقضا + deviceId
                org.json.JSONObject obj = new org.json.JSONObject(payload);
                long expiresAt = obj.optLong("expiresAt", 0);
                long now = System.currentTimeMillis();

                // ضد دستکاری ساعت: اگر ساعت عقب کشیده شده باشد
                long lastKnown = prefs.getLong("last_known_time", 0);
                if (lastKnown > 0 && now < lastKnown - 120000L) {
                    Log.w(TAG, "Clock rollback detected - invalidating activation");
                    prefs.edit().remove("payload").remove("sig").apply();
                    return false;
                }
                if (now > lastKnown) {
                    prefs.edit().putLong("last_known_time", now).apply();
                }

                if (expiresAt > 0 && now > expiresAt) return false;

                String storedDevice = obj.optString("deviceId", "");
                String currentDevice = getDeviceId();
                if (!storedDevice.isEmpty() && !storedDevice.equals(currentDevice)) {
                    Log.w(TAG, "DeviceId mismatch");
                    return false;
                }
                return true;
            } catch (Exception e) {
                Log.e(TAG, "isActivatedNative failed", e);
                return false;
            }
        }

        // ============================================
        // 🔍 چک امنیتی (از JS قابل فراخوانی)
        // ============================================
        
        @JavascriptInterface
        public boolean applySecurityFromBackup(String json) {
            try {
                if (json == null || json.isEmpty()) return false;
                org.json.JSONObject o = new org.json.JSONObject(json);
                android.content.SharedPreferences prefs =
                    getSharedPreferences(PREFS_TRIAL, MODE_PRIVATE);
                boolean trialUsed = o.optBoolean("trialUsed", false);
                boolean trialForceEnd = o.optBoolean("trialForceEnd", false);
                long startedAt = o.optLong("trialStartedAt", 0);
                long now = System.currentTimeMillis();
                if (trialUsed || trialForceEnd || startedAt > 0) {
                    android.content.SharedPreferences.Editor ed = prefs.edit();
                    ed.putBoolean("trial_used", true);
                    if (startedAt > 0) {
                        long prev = prefs.getLong("trial_start_wall", 0);
                        long useStart = (prev == 0 || startedAt < prev) ? startedAt : prev;
                        ed.putLong("trial_start_wall", useStart);
                        if (now - useStart >= TRIAL_DURATION_MS) trialForceEnd = true;
                    }
                    if (trialForceEnd) {
                        ed.putBoolean("trial_force_end", true);
                    }
                    ed.apply();
                    // نشانگر پایدار
                    long sw = prefs.getLong("trial_start_wall", startedAt > 0 ? startedAt : now);
                    String payload = "v1|" + getDeviceIdInternal() + "|" + sw + "|used";
                    writeTrialMarkerNative(payload);
                    if (trialForceEnd || (sw > 0 && now - sw >= TRIAL_DURATION_MS)) {
                        prefs.edit().putBoolean("trial_force_end", true).apply();
                    }
                }
                return true;
            } catch (Exception e) {
                return false;
            }
        }

        @JavascriptInterface
        public String getTrialStatus() {
            try { return trialStatusJson(); }
            catch (Exception e) { return "{\"allowed\":false,\"remainingMs\":0,\"used\":true}"; }
        }

        @JavascriptInterface
        public boolean markTrialStarted() {
            try { return markTrialStartedNative(); }
            catch (Exception e) { return false; }
        }

        @JavascriptInterface
        public boolean isTrialAllowedNative() {
            try {
                org.json.JSONObject o = new org.json.JSONObject(trialStatusJson());
                return o.optBoolean("allowed", false);
            } catch (Exception e) { return false; }
        }

        @JavascriptInterface
        public void nativePickPhoto(boolean fromCamera) {
            final boolean cam = fromCamera;
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    startNativePhotoPick(cam);
                }
            });
        }


        /** استخراج متن تصویر با DeepSeek از سمت native (بدون محدودیت CORS وب‌ویو) */
        @JavascriptInterface
        public void deepSeekExtract(final String apiKey, final String base64Jpeg) {
            final String key = apiKey == null ? "" : apiKey.trim();
            final String b64 = base64Jpeg == null ? "" : base64Jpeg.trim();
            if (key.isEmpty()) {
                deliverDeepSeekResult(null, "کلید DeepSeek خالی است");
                return;
            }
            if (b64.isEmpty()) {
                deliverDeepSeekResult(null, "تصویر خالی است");
                return;
            }
            new Thread(new Runnable() {
                @Override public void run() {
                    String err = null;
                    String text = null;
                    try {
                        text = httpDeepSeekOcr(key, b64);
                        if (text == null || text.trim().isEmpty()) err = "پاسخ خالی از DeepSeek";
                    } catch (Exception e) {
                        err = e.getMessage() != null ? e.getMessage() : "خطای شبکه";
                        Log.e(TAG, "deepSeekExtract", e);
                    }
                    deliverDeepSeekResult(text, err);
                }
            }).start();
        }

        @JavascriptInterface
        public void requestStartupPermissions() {
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    requestAllStartupPermissions();
                }
            });
        }

        @JavascriptInterface
        public void requestNotificationPermission() {
            runOnUiThread(new Runnable() {
                @Override public void run() { ensureNotificationPermission(); }
            });
        }

        @JavascriptInterface
        public void scheduleExamReminder(int id, long triggerAtMs, String title, String body) {
            final int fid = id;
            final long ft = triggerAtMs;
            final String ftitle = title == null ? "یادآوری آزمون" : title;
            final String fbody = body == null ? "" : body;
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    scheduleExamReminderNative(fid, ft, ftitle, fbody);
                }
            });
        }

        @JavascriptInterface
        public void cancelExamReminder(int id) {
            final int fid = id;
            runOnUiThread(new Runnable() {
                @Override public void run() { cancelExamReminderNative(fid); }
            });
        }

        @JavascriptInterface
        public void showExamStatusNotification(final String title, final String body) {
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    try {
                        ExamReminderReceiver.showStatus(
                            MainActivity.this,
                            title != null ? title : "آزمون نزدیک",
                            body != null ? body : "");
                    } catch (Exception e) {
                        Log.w(TAG, "showExamStatus: " + e.getMessage());
                    }
                }
            });
        }


        @JavascriptInterface
        public boolean hasBiometric() {
            return canUseBiometric();
        }

        /** فراخوانی از WebView برای باز کردن دیالوگ اثر انگشت */
        @JavascriptInterface
        public void requestBiometric(String title, String subtitle, String negative) {
            final String t = (title != null && title.length() > 0) ? title : "ورود به آموزشیار (مدیریت)";
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    try {
                        if (!canUseBiometric()) {
                            Toast.makeText(MainActivity.this,
                                "اثر انگشت روی این دستگاه در دسترس نیست", Toast.LENGTH_LONG).show();
                            return;
                        }
                        if (!isBiometricEnabledPref()) {
                            Toast.makeText(MainActivity.this,
                                "اثر انگشت در تنظیمات فعال نیست", Toast.LENGTH_LONG).show();
                            return;
                        }
                        sessionUnlocked = false;
                        if (webView != null) webView.setVisibility(View.VISIBLE); // never blank the WebView
                        ensureLockOverlay();
                        showLockOverlay("انگشت خود را روی حسگر قرار دهید…");
                        promptBiometric(t);
                    } catch (Exception e) {
                        Log.e(TAG, "requestBiometric", e);
                        Toast.makeText(MainActivity.this, "خطا در اثر انگشت", Toast.LENGTH_SHORT).show();
                    }
                }
            });
        }

        @JavascriptInterface
        public void promptBiometricJs(String title) {
            requestBiometric(title, "", "انصراف");
        }


        @JavascriptInterface
        public boolean isBiometricAvailable() {
            return canUseBiometric();
        }

        @JavascriptInterface
        public void notifySessionUnlocked() {
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    sessionUnlocked = true;
                    biometricPromptShowing = false;
                    hideLockOverlay();
                    if (webView != null) webView.setVisibility(View.VISIBLE);
                }
            });
        }

        @JavascriptInterface
        public boolean isBiometricEnabled() {
            return isBiometricEnabledPref();
        }

        @JavascriptInterface
        public void setBiometricEnabled(boolean enabled) {
            if (enabled && !canUseBiometric()) {
                setBiometricEnabledPref(false);
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        Toast.makeText(MainActivity.this,
                            "اثر انگشت روی این دستگاه در دسترس نیست یا ثبت نشده", Toast.LENGTH_LONG).show();
                    }
                });
                return;
            }
            setBiometricEnabledPref(enabled);
            if (enabled) {
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        Toast.makeText(MainActivity.this,
                            "لطفاً اثر انگشت را تأیید کنید", Toast.LENGTH_SHORT).show();
                        sessionUnlocked = false;
                        if (webView != null) webView.setVisibility(View.VISIBLE); // never blank the WebView
                        ensureLockOverlay();
                        showLockOverlay("برای فعال‌سازی، اثر انگشت بزنید");
                        promptBiometric("فعال‌سازی اثر انگشت");
                    }
                });
            } else {
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        sessionUnlocked = true;
                        hideLockOverlay();
                        if (webView != null) webView.setVisibility(View.VISIBLE);
                        Toast.makeText(MainActivity.this, "اثر انگشت خاموش شد", Toast.LENGTH_SHORT).show();
                    }
                });
            }
        }

        @JavascriptInterface
        public void setHasAppPassword(boolean has) {
            setHasAppPasswordPref(has);
        }

        @JavascriptInterface
        public void requireBiometricNow() {
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    if (!isBiometricEnabledPref()) return;
                    sessionUnlocked = false;
                    maybeLockWithBiometric();
                }
            });
        }

        @JavascriptInterface
        public void setStatusBarTheme(final boolean dark) {
            runOnUiThread(new Runnable() {
                @Override public void run() {
                    applySystemBarsTheme(dark);
                }
            });
        }

        @JavascriptInterface
        public boolean isSessionUnlocked() {
            return sessionUnlocked;
        }

        @JavascriptInterface
        public boolean isDeviceSecure() {
            return !isDeviceRooted() && !isDebuggingEnabled() && !isEmulator() && verifyAppIntegrity();
        }

        @JavascriptInterface
        public boolean checkRoot() {
            return isDeviceRooted();
        }

        @JavascriptInterface
        public boolean checkDebug() {
            return isDebuggingEnabled();
        }

        @JavascriptInterface
        public boolean checkEmulator() {
            return isEmulator();
        }

        @JavascriptInterface
        public boolean checkIntegrity() {
            return verifyAppIntegrity();
        }

        
        @JavascriptInterface
        public void pickBackupFolder() {
            try {
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
                intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                    | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
                    | Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);
                startActivityForResult(intent, BACKUP_TREE_REQUEST);
            } catch (Exception e) {
                Log.e(TAG, "pickBackupFolder", e);
                notifyError("انتخاب پوشه ممکن نشد");
            }
        }

        @JavascriptInterface
        public String getBackupFolderUri() {
            try {
                return getSharedPreferences(PREFS_BACKUP_FOLDER, MODE_PRIVATE).getString("tree_uri", "");
            } catch (Exception e) { return ""; }
        }

        @JavascriptInterface
        public String getBackupFolderLabel() {
            try {
                String u = getBackupFolderUri();
                if (u == null || u.isEmpty()) return "";
                // نمایش کوتاه
                if (u.length() > 48) return "…" + u.substring(u.length() - 40);
                return u;
            } catch (Exception e) { return ""; }
        }

        @JavascriptInterface
        public boolean clearBackupFolder() {
            try {
                getSharedPreferences(PREFS_BACKUP_FOLDER, MODE_PRIVATE).edit().remove("tree_uri").apply();
                return true;
            } catch (Exception e) { return false; }
        }

        @JavascriptInterface
        public boolean writeBackupToFolder(String filename, String content) {
            try {
                if (filename == null || content == null) return false;
                filename = filename.replace("/", "_").replace("\\", "_");
                String uriStr = getBackupFolderUri();
                if (uriStr == null || uriStr.isEmpty()) return false;
                Uri treeUri = Uri.parse(uriStr);
                String docId = android.provider.DocumentsContract.getTreeDocumentId(treeUri);
                Uri parentUri = android.provider.DocumentsContract.buildDocumentUriUsingTree(treeUri, docId);
                // delete existing same name
                try {
                    Uri existing = findChildDocument(treeUri, docId, filename);
                    if (existing != null) {
                        android.provider.DocumentsContract.deleteDocument(getContentResolver(), existing);
                    }
                } catch (Exception ignored) {}
                Uri fileUri = android.provider.DocumentsContract.createDocument(
                    getContentResolver(), parentUri, "application/json", filename);
                if (fileUri == null) {
                    fileUri = android.provider.DocumentsContract.createDocument(
                        getContentResolver(), parentUri, "application/octet-stream", filename);
                }
                if (fileUri == null) return false;
                OutputStream os = getContentResolver().openOutputStream(fileUri);
                if (os == null) return false;
                OutputStreamWriter w = new OutputStreamWriter(os, StandardCharsets.UTF_8);
                w.write(content);
                w.flush();
                w.close();
                os.close();
                return true;
            } catch (Exception e) {
                Log.e(TAG, "writeBackupToFolder", e);
                return false;
            }
        }

        @JavascriptInterface
        public boolean writeBytesToFolder(String filename, String base64) {
            try {
                if (filename == null || base64 == null) return false;
                filename = filename.replace("/", "_").replace("\\", "_");
                String uriStr = getBackupFolderUri();
                if (uriStr == null || uriStr.isEmpty()) return false;
                Uri treeUri = Uri.parse(uriStr);
                String docId = android.provider.DocumentsContract.getTreeDocumentId(treeUri);
                Uri parentUri = android.provider.DocumentsContract.buildDocumentUriUsingTree(treeUri, docId);
                try {
                    Uri existing = findChildDocument(treeUri, docId, filename);
                    if (existing != null) {
                        android.provider.DocumentsContract.deleteDocument(getContentResolver(), existing);
                    }
                } catch (Exception ignored) {}
                String mime = filename.endsWith(".xlsx")
                    ? "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                    : "application/octet-stream";
                Uri fileUri = android.provider.DocumentsContract.createDocument(
                    getContentResolver(), parentUri, mime, filename);
                if (fileUri == null) return false;
                byte[] data = android.util.Base64.decode(base64, android.util.Base64.DEFAULT);
                OutputStream os = getContentResolver().openOutputStream(fileUri);
                if (os == null) return false;
                os.write(data);
                os.flush();
                os.close();
                return true;
            } catch (Exception e) {
                Log.e(TAG, "writeBytesToFolder", e);
                return false;
            }
        }

        /** پیدا کردن فایل هم‌نام داخل پوشه SAF */
        private Uri findChildDocument(Uri treeUri, String parentDocId, String displayName) {
            android.database.Cursor c = null;
            try {
                Uri children = android.provider.DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId);
                c = getContentResolver().query(children,
                    new String[]{
                        android.provider.DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                        android.provider.DocumentsContract.Document.COLUMN_DISPLAY_NAME
                    }, null, null, null);
                if (c == null) return null;
                while (c.moveToNext()) {
                    String name = c.getString(1);
                    if (displayName.equals(name)) {
                        String id = c.getString(0);
                        return android.provider.DocumentsContract.buildDocumentUriUsingTree(treeUri, id);
                    }
                }
            } catch (Exception e) {
                Log.e(TAG, "findChildDocument", e);
            } finally {
                if (c != null) try { c.close(); } catch (Exception ignored) {}
            }
            return null;
        }

        @JavascriptInterface
        public String getBackupPath() {
            try {
                File base = getExternalFilesDir("backups");
                if (base == null) base = getFilesDir();
                if (!base.exists()) base.mkdirs();
                return base.getAbsolutePath();
            } catch (Exception e) { return ""; }
        }
    }

    // ============================================
    // بررسی یکپارچگی اپ (امضای APK)
    // ============================================
    private boolean verifyAppIntegrity() {
        try {
            android.content.pm.PackageManager pm = getPackageManager();
            android.content.pm.PackageInfo pi;
            if (Build.VERSION.SDK_INT >= 28) {
                pi = pm.getPackageInfo(getPackageName(),
                    android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES);
                android.content.pm.Signature[] sigs = pi.signingInfo.getApkContentsSigners();
                if (sigs == null || sigs.length == 0) return false;
                // در حالت عادی فقط وجود امضا چک می‌شود.
                // برای سخت‌گیری بیشتر می‌توان hash امضا را hardcode کرد.
            } else {
                pi = pm.getPackageInfo(getPackageName(),
                    android.content.pm.PackageManager.GET_SIGNATURES);
                if (pi.signatures == null || pi.signatures.length == 0) return false;
            }
            return true;
        } catch (Exception e) {
            Log.e(TAG, "verifyAppIntegrity failed", e);
            return false;
        }
    }

    private void deliverDeepSeekResult(final String text, final String err) {
        if (webView == null) return;
        webView.post(new Runnable() {
            @Override public void run() {
                try {
                    String payload;
                    if (text != null && (err == null || err.length() == 0)) {
                        String safe = text
                            .replace("\\", "\\\\")
                            .replace("'", "\\'")
                            .replace("\r", "")
                            .replace("\n", "\\n");
                        payload = "{ok:true,text:'" + safe + "'}";
                    } else {
                        String e = err == null ? "error" : err;
                        e = e.replace("\\", "\\\\").replace("'", "\\'").replace("\n", " ");
                        payload = "{ok:false,error:'" + e + "'}";
                    }
                    webView.evaluateJavascript(
                        "(function(){try{if(window.__onDeepSeekOcr)window.__onDeepSeekOcr(" + payload + ");}catch(e){}})();",
                        null);
                } catch (Exception ignored) {}
            }
        });
    }

    private String httpDeepSeekOcr(String apiKey, String base64Jpeg) throws Exception {
        String b64 = base64Jpeg;
        int comma = b64.indexOf(',');
        if (b64.startsWith("data:") && comma > 0) b64 = b64.substring(comma + 1);
        String dataUrl = "data:image/jpeg;base64," + b64;
        String sys = "Extract all Persian text from the image. Return ONLY raw text lines, no markdown.";
        String userText = "Extract text:";
        String json = "{"
            + "\"model\":\"deepseek-flash\","
            + "\"temperature\":0,"
            + "\"max_tokens\":4000,"
            + "\"messages\":["
            + "{\"role\":\"system\",\"content\":\"" + jsonEscape(sys) + "\"},"
            + "{\"role\":\"user\",\"content\":["
            + "{\"type\":\"text\",\"text\":\"" + jsonEscape(userText) + "\"},"
            + "{\"type\":\"image_url\",\"image_url\":{\"url\":\"" + jsonEscape(dataUrl) + "\",\"detail\":\"high\"}}"
            + "]}"
            + "]"
            + "}";
        String[] urls = new String[] {
            "https://api.deepseek.com/v1/chat/completions",
            "https://api.deepseek.com/chat/completions"
        };
        Exception last = null;
        for (int u = 0; u < urls.length; u++) {
            try {
                String resp = httpPostJson(urls[u], apiKey, json);
                String content = extractChoicesContent(resp);
                if (content != null && content.trim().length() > 0) return content.trim();
            } catch (Exception e) {
                last = e;
                Log.w(TAG, "DeepSeek " + urls[u] + ": " + e.getMessage());
            }
        }
        try {
            String json2 = json.replace("\"deepseek-flash\"", "\"deepseek-v4-flash-vision-exp\"");
            String resp = httpPostJson(urls[0], apiKey, json2);
            String content = extractChoicesContent(resp);
            if (content != null && content.trim().length() > 0) return content.trim();
        } catch (Exception e) {
            last = e;
        }
        if (last != null) throw last;
        return null;
    }

    private static String jsonEscape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "");
    }

    private String httpPostJson(String urlStr, String bearer, String jsonBody) throws Exception {
        java.net.URL url = new java.net.URL(urlStr);
        java.net.HttpURLConnection conn = (java.net.HttpURLConnection) url.openConnection();
        conn.setConnectTimeout(30000);
        conn.setReadTimeout(60000);
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        conn.setRequestProperty("Authorization", "Bearer " + bearer);
        byte[] bytes = jsonBody.getBytes("UTF-8");
        conn.setFixedLengthStreamingMode(bytes.length);
        java.io.OutputStream os = conn.getOutputStream();
        os.write(bytes);
        os.flush();
        os.close();
        int code = conn.getResponseCode();
        java.io.InputStream in = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
        java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
        if (in != null) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) != -1) bos.write(buf, 0, n);
            in.close();
        }
        String body = bos.toString("UTF-8");
        conn.disconnect();
        if (code < 200 || code >= 300) {
            String snippet = body.length() > 180 ? body.substring(0, 180) : body;
            throw new Exception("HTTP " + code + (snippet.length() > 0 ? (": " + snippet) : ""));
        }
        return body;
    }

    private String extractChoicesContent(String json) {
        if (json == null) return null;
        String best = null;
        int i = 0;
        while (true) {
            int idx = json.indexOf("\"content\"", i);
            if (idx < 0) break;
            int colon = json.indexOf(':', idx);
            if (colon < 0) break;
            int q1 = json.indexOf('"', colon + 1);
            if (q1 < 0) break;
            StringBuilder sb = new StringBuilder();
            boolean esc = false;
            for (int p = q1 + 1; p < json.length(); p++) {
                char c = json.charAt(p);
                if (esc) {
                    if (c == 'n') sb.append('\n');
                    else if (c == 't') sb.append('\t');
                    else sb.append(c);
                    esc = false;
                } else if (c == '\\') {
                    esc = true;
                } else if (c == '"') {
                    break;
                } else {
                    sb.append(c);
                }
            }
            String val = sb.toString().trim();
            if (val.length() > 2 && !val.startsWith("data:image")
                    && !val.equals("user") && !val.equals("system")
                    && !val.equals("assistant") && !val.equals("text")
                    && !val.equals("image_url") && !val.startsWith("http")) {
                best = val;
            }
            i = q1 + 1;
        }
        return best;
    }



    private void requestAllStartupPermissions() {
        try {
            java.util.ArrayList<String> list = new java.util.ArrayList<>();
            if (android.os.Build.VERSION.SDK_INT >= 33) {
                if (checkSelfPermission(android.Manifest.permission.READ_MEDIA_IMAGES)
                        != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    list.add(android.Manifest.permission.READ_MEDIA_IMAGES);
                }
                if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                        != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    list.add(android.Manifest.permission.POST_NOTIFICATIONS);
                }
            } else {
                if (checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE)
                        != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    list.add(android.Manifest.permission.READ_EXTERNAL_STORAGE);
                }
            }
            if (checkSelfPermission(android.Manifest.permission.CAMERA)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                list.add(android.Manifest.permission.CAMERA);
            }
            if (!list.isEmpty()) {
                requestPermissions(list.toArray(new String[0]), 2301);
            }
        } catch (Exception e) {
            Log.e(TAG, "requestAllStartupPermissions", e);
        }
    }

}