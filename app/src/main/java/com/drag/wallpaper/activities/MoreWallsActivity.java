package com.drag.wallpaper.activities;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.FragmentManager;

import android.content.Intent;
import android.os.Bundle;

import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.MobileAds;
import com.drag.wallpaper.R;
import com.drag.wallpaper.data_source.DataService;
import com.drag.wallpaper.fragments.WallsFragment;

public class MoreWallsActivity extends BaseActivity {

    private WallsFragment wallsFragment;
    private AdView adView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_more_walls);

        Toolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(view -> finish());

        initAd();

        Intent intent = getIntent();
        FragmentManager manager = getSupportFragmentManager();
        wallsFragment = (WallsFragment) manager.findFragmentById(R.id.moreFragment);
        
        if (wallsFragment == null) {
            wallsFragment = new WallsFragment();
            manager.beginTransaction()
                    .add(R.id.moreFragment, wallsFragment)
                    .commit();
            manager.executePendingTransactions();
        }

        if (intent.hasExtra("category")) {
            String category = intent.getStringExtra("category");
            toolbar.setTitle(category);
            assert wallsFragment != null;
            wallsFragment.setFragment(DataService.QueryType.CATEGORY, category);
        } else {
            finish();
        }

    }

    private void initAd() {
        MobileAds.initialize(this, initializationStatus -> {
        });

        adView = findViewById(R.id.adView);
        AdRequest adRequest = new AdRequest.Builder().build();
        adView.loadAd(adRequest);
    }

    @Override
    protected void onStart() {
        wallsFragment.focus();
        super.onStart();
    }

    @Override
    protected void onPause() {
        adView.pause();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        adView.resume();
    }

    @Override
    protected void onDestroy() {
        adView.destroy();
        super.onDestroy();
    }
}