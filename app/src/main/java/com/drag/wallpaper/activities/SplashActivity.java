package com.drag.wallpaper.activities;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

import com.drag.wallpaper.R;
import com.drag.wallpaper.data_source.impl.InitSQL;
import com.drag.wallpaper.data_source.impl.InternalSQLWallpapers;
import com.drag.wallpaper.data_source.SQLCategories;

@SuppressLint("CustomSplashScreen")
public class SplashActivity extends BaseActivity {

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable timeoutRunnable;
    private int redirectGuard = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        // सीधे लोकल assets से डेटा लोड करो (नेटवर्क की ज़रूरत नहीं)
        loadWallpapersFromAssets();

        timeoutRunnable = this::startMainActivity;
        handler.postDelayed(timeoutRunnable, getResources().getInteger(R.integer.splash_screen_timeout));
    }

    private void loadWallpapersFromAssets() {
        InternalSQLWallpapers sqlWalls = new InternalSQLWallpapers(this);
        // Ab hum manually clearAll() nahi karenge, kyunki InitSQL.downloadAndSetupWallpapersAsync
        // khud hi update ya insert manage kar leta hai. Isse app fast khulega aur black screen nahi aayegi.

        InitSQL.downloadAndSetupWallpapersAsync(this, sqlWalls, () -> {
            // वॉलपेपर इन्सर्ट/अपडेट हो गए, अब categories सेट करो
            SQLCategories sqlCat = new SQLCategories(this);
            InitSQL.applyCategories(this, sqlWalls, sqlCat);

            // Jab data load ho jaye tab main activity pe jao (agar timeout nahi hua hai)
            startMainActivity();
        });
    }

    private void startMainActivity() {
        if (redirectGuard == 1) return;
        redirectGuard++;
        handler.removeCallbacks(timeoutRunnable);
        Intent intent = new Intent(SplashActivity.this, MainActivity.class);
        startActivity(intent);
        finish();
    }

    public void notifyAdShown() {
        handler.removeCallbacks(timeoutRunnable);
    }

    public void notifyAdComplete() {
        startMainActivity();
    }
}