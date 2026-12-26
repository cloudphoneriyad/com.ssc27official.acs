package com.ssc27official.acs;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.ImageView;
import android.widget.TextView;

public class SplashActivity extends Activity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable launchMain = () -> {
        startActivity(new Intent(SplashActivity.this, MainActivity.class));
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Window window = getWindow();
        window.setStatusBarColor(0xFF111319);
        window.setNavigationBarColor(0xFF111319);
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.getDecorView().setSystemUiVisibility(0);
        setContentView(R.layout.activity_splash);

        View brand = findViewById(R.id.splash_brand_row);
        ImageView logo = findViewById(R.id.splash_logo);
        TextView wordmark = findViewById(R.id.splash_brand);
        brand.setAlpha(0f);
        brand.setTranslationY(14f);
        logo.setScaleX(0.94f);
        logo.setScaleY(0.94f);
        wordmark.setAlpha(0f);

        brand.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(520)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();
        logo.animate().scaleX(1f).scaleY(1f).setDuration(600).start();
        wordmark.animate().alpha(1f).setStartDelay(120).setDuration(500).start();
        handler.postDelayed(launchMain, 1050);
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(launchMain);
        super.onDestroy();
    }
}
