package com.amozeshyar.app;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

public class SplashActivity extends Activity {

    private static final String TAG = "Splash";
    private static final int TOTAL_MS = 3000;
    private static final int TICK_MS = 30;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private View trailView;
    private View glowView;
    private TextView starView;
    private View trackView;
    private TextView percentView;
    private TextView statusView;
    private TextView versionView;
    private int progress = 0;
    private boolean finished = false;
    private int trackWidth = 0;

    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            if (finished || isFinishing()) return;
            progress = Math.min(100, progress + 1);
            try {
                updateStarProgress(progress);
                if (percentView != null) percentView.setText(toPersianDigits(progress) + "٪");
                if (statusView != null) {
                    if (progress < 30) statusView.setText("در حال بارگذاری...");
                    else if (progress < 65) statusView.setText("آماده‌سازی...");
                    else if (progress < 90) statusView.setText("تقریباً آماده...");
                    else statusView.setText("ورود به برنامه...");
                }
            } catch (Throwable ignored) {}
            if (progress >= 100) goMain();
            else handler.postDelayed(this, TICK_MS);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            setContentView(R.layout.activity_splash);
            try {
                if (android.os.Build.VERSION.SDK_INT >= 21) {
                    getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
                    getWindow().setStatusBarColor(0xFFE8F4FC);
                    getWindow().setNavigationBarColor(0xFFE8F4FC);
                }
                if (android.os.Build.VERSION.SDK_INT >= 23) {
                    getWindow().getDecorView().setSystemUiVisibility(
                        android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
                }
            } catch (Throwable ignored) {}

            trackView = findViewById(R.id.splashStarTrack);
            trailView = findViewById(R.id.splashStarTrail);
            glowView = findViewById(R.id.splashStarGlow);
            starView = findViewById(R.id.splashStar);
            percentView = findViewById(R.id.splashPercent);
            statusView = findViewById(R.id.splashStatus);
            versionView = findViewById(R.id.splashVersion);

            try {
                if (percentView != null) percentView.setTextColor(0xFFFFFFFF);
                if (versionView != null) versionView.setTextColor(0xFFFFFFFF);
                if (statusView != null) statusView.setTextColor(0xFFFFFFFF);
                if (starView != null) starView.setTextColor(0xFFFFFFFF);
            } catch (Exception ignored) {}

            if (versionView != null) {
                versionView.setText("نسخه " + toPersianDigits(getAppVersionName()));
            }

            if (trackView != null) {
                trackView.post(new Runnable() {
                    @Override public void run() {
                        try {
                            trackWidth = trackView.getWidth();
                            updateStarProgress(0);
                        } catch (Throwable ignored) {}
                        handler.postDelayed(ticker, TICK_MS);
                    }
                });
            } else {
                handler.postDelayed(ticker, TICK_MS);
            }

            handler.postDelayed(new Runnable() {
                @Override public void run() { goMain(); }
            }, TOTAL_MS + 500);
        } catch (Throwable t) {
            Log.e(TAG, "splash failed", t);
            goMain();
        }
    }

    /**
     * پیشرفت از راست به چپ: ستاره از سمت راست حرکت می‌کند و رد نور پشت سرش می‌ماند.
     */
    private void updateStarProgress(int p) {
        if (trackView == null) return;
        int w = trackWidth > 0 ? trackWidth : trackView.getWidth();
        if (w <= 0) return;
        float frac = Math.max(0f, Math.min(1f, p / 100f));
        // در RTL، end = راست. ستاره از راست (0) به چپ (w) می‌رود با margin از end
        int starSize = dp(36);
        int maxTravel = Math.max(0, w - starSize);
        int travel = Math.round(maxTravel * frac);

        // جابه‌جایی ستاره و هاله از راست به چپ
        if (starView != null) {
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) starView.getLayoutParams();
            lp.gravity = android.view.Gravity.CENTER_VERTICAL | android.view.Gravity.END;
            lp.setMarginEnd(travel);
            starView.setLayoutParams(lp);
            // کمی چرخش نرم هنگام حرکت
            starView.setRotation(frac * 360f);
            // درخشش نبض‌مانند
            float scale = 1f + 0.08f * (float) Math.sin(frac * Math.PI * 6);
            starView.setScaleX(scale);
            starView.setScaleY(scale);
        }
        if (glowView != null) {
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) glowView.getLayoutParams();
            lp.gravity = android.view.Gravity.CENTER_VERTICAL | android.view.Gravity.END;
            lp.setMarginEnd(travel);
            glowView.setLayoutParams(lp);
            float g = 0.85f + 0.2f * (float) Math.sin(frac * Math.PI * 4);
            glowView.setAlpha(g);
            glowView.setScaleX(1f + 0.15f * frac);
            glowView.setScaleY(1f + 0.15f * frac);
        }
        // رد نور: از راست تا موقعیت ستاره (عرض = travel + نصف ستاره)
        if (trailView != null) {
            int trailW = Math.max(dp(8), travel + starSize / 2);
            ViewGroup.LayoutParams tlp = trailView.getLayoutParams();
            tlp.width = trailW;
            trailView.setLayoutParams(tlp);
            // گرادیان از چپ (محو) به راست (روشن نزدیک ستاره) — در layout_gravity end
            trailView.setAlpha(0.55f + 0.45f * frac);
        }
    }

    private int dp(int v) {
        float d = getResources().getDisplayMetrics().density;
        return Math.round(v * d);
    }

    private String getAppVersionName() {
        try {
            PackageInfo p = getPackageManager().getPackageInfo(getPackageName(), 0);
            if (p.versionName != null) return p.versionName;
        } catch (Throwable ignored) {}
        return "4.18";
    }

    private void goMain() {
        if (finished) return;
        finished = true;
        try { handler.removeCallbacksAndMessages(null); } catch (Throwable ignored) {}
        try {
            Intent i = new Intent(SplashActivity.this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(i);
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        } catch (Throwable t) {
            Log.e(TAG, "start MainActivity failed", t);
        }
        try { finish(); } catch (Throwable ignored) {}
    }

    @Override
    protected void onDestroy() {
        finished = true;
        try { handler.removeCallbacksAndMessages(null); } catch (Throwable ignored) {}
        super.onDestroy();
    }

    private static String toPersianDigits(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '0' && c <= '9') sb.append((char) ('\u06F0' + (c - '0')));
            else sb.append(c);
        }
        return sb.toString();
    }
    private static String toPersianDigits(int n) { return toPersianDigits(String.valueOf(n)); }
}
