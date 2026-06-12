package com.drag.wallpaper.activities;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import android.graphics.Bitmap;
import androidx.palette.graphics.Palette;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;

import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.MobileAds;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.drag.wallpaper.R;
import com.drag.wallpaper.data_source.DataService;
import com.drag.wallpaper.utils.Utils;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.drag.wallpaper.utils.ApplyWallpaper;
import com.drag.wallpaper.fragments.CategoryFragment;
import com.drag.wallpaper.fragments.WallsFragment;

public class MainActivity extends BaseActivity {

    private FragmentManager manager;
    private WallsFragment wallsFragment;
    private CategoryFragment categoryFragment;
    private WallsFragment favoriteFragment;
    private WallsFragment liveFragment;
    private int currentFragPos = 0;
    private MenuItem searchItem;
    private AdView adView;

    private final ActivityResultLauncher<Void> cameraLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicturePreview(), bitmap -> {
                if (bitmap != null) {
                    processAIColorPicker(bitmap);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        initAd();
        
        if (savedInstanceState == null) {
            init();
        } else {
            restoreFragments();
        }
    }

    private void initAd() {
        MobileAds.initialize(this, initializationStatus -> { });
        adView = findViewById(R.id.adView);
        AdRequest adRequest = new AdRequest.Builder().build();
        adView.loadAd(adRequest);
    }

    @Override
    protected void onStart() {
        super.onStart();
        switchFrag(currentFragPos, false);
        Log.d("TAG", "onStart: called");
        if (currentFragPos == 0) wallsFragment.focus();
        if (currentFragPos == 2) favoriteFragment.focus();
        if (currentFragPos == 3) liveFragment.focus();
    }

    @Override protected void onPause() { adView.pause(); super.onPause(); }
    @Override protected void onResume() { super.onResume(); adView.resume(); }
    @Override protected void onDestroy() { adView.destroy(); super.onDestroy(); }

    private void searchFilter(String query) {
        switch (currentFragPos) {
            case 0:
                wallsFragment.setFragment(DataService.QueryType.SEARCH, query);
                break;
            case 1:
                categoryFragment.setFragment(query);
                break;
        }
    }

    private void closeSearch() {
        switch (currentFragPos) {
            case 0:
                wallsFragment.setFragment(DataService.QueryType.NONE, "");
                break;
            case 1:
                categoryFragment.setFragment(null);
                break;
            case 2:
                favoriteFragment.setFragment(DataService.QueryType.FAVORITE, "");
                break;
            case 3:
                liveFragment.setFragment(DataService.QueryType.LIVE, "");
                break;
        }
    }

    private void processAIColorPicker(Bitmap bitmap) {
        Palette.from(bitmap).generate(palette -> {
            if (palette != null) {
                int color = palette.getDominantColor(0);
                String hex = String.format("#%06X", (0xFFFFFF & color));
                Toast.makeText(this, "AI picked color: " + hex, Toast.LENGTH_LONG).show();
                // Logic to filter wallpapers by this color
                wallsFragment.setFragment(DataService.QueryType.SEARCH, hex);
            }
        });
    }

    private void showAIGenDialog() {
        android.view.View v = getLayoutInflater().inflate(R.layout.layout_ai_gen, null);
        com.google.android.material.bottomsheet.BottomSheetDialog dialog = new com.google.android.material.bottomsheet.BottomSheetDialog(this);
        dialog.setContentView(v);

        TextInputEditText etPrompt = v.findViewById(R.id.etPrompt);
        ChipGroup chipGroup = v.findViewById(R.id.chipGroup);
        android.widget.Button btnGen = v.findViewById(R.id.btnGenerate);
        android.widget.ImageView ivResult = v.findViewById(R.id.ivResult);
        android.widget.LinearLayout llActions = v.findViewById(R.id.llActions);

        for (int i = 0; i < chipGroup.getChildCount(); i++) {
            Chip chip = (Chip) chipGroup.getChildAt(i);
            chip.setOnClickListener(view -> etPrompt.setText(chip.getText()));
        }

        btnGen.setOnClickListener(view -> {
            String prompt = etPrompt.getText().toString();
            if (prompt.isEmpty()) return;
            Toast.makeText(this, "AI Generating: " + prompt, Toast.LENGTH_SHORT).show();
            btnGen.setEnabled(false);
            btnGen.setText("Processing...");
            
            // Simulating AI response
            new android.os.Handler().postDelayed(() -> {
                btnGen.setVisibility(android.view.View.GONE);
                ivResult.setVisibility(android.view.View.VISIBLE);
                llActions.setVisibility(android.view.View.VISIBLE);
                // Just using a placeholder high-res image for now
                com.bumptech.glide.Glide.with(this)
                    .load("https://picsum.photos/1080/1920")
                    .into(ivResult);
            }, 3000);
        });

        v.findViewById(R.id.btnApplyHome).setOnClickListener(view -> {
            ivResult.setDrawingCacheEnabled(true);
            Bitmap b = ivResult.getDrawingCache();
            ApplyWallpaper.fromBitmap(this, b, 1);
            Toast.makeText(this, "Applied to Home!", Toast.LENGTH_SHORT).show();
        });

        v.findViewById(R.id.btnDownload).setOnClickListener(view -> {
            ivResult.setDrawingCacheEnabled(true);
            Bitmap b = ivResult.getDrawingCache();
            Utils.save(this, b, getString(R.string.app_name), "AI_" + System.currentTimeMillis());
            Toast.makeText(this, "Saved to Gallery!", Toast.LENGTH_SHORT).show();
        });

        dialog.show();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        if (currentFragPos == 2) {
            getMenuInflater().inflate(R.menu.main_menu_fav, menu);
        } else {
            getMenuInflater().inflate(R.menu.main_menu, menu);
        }
        menu.findItem(R.id.action_settings).setOnMenuItemClickListener(menuItem -> {
            startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            return true;
        });
        menu.findItem(R.id.action_policy).setOnMenuItemClickListener(menuItem -> {
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setData(Uri.parse(getString(R.string.privicy_policy)));
            startActivity(i);
            return true;
        });

        // AI Color Picker Menu Item
        MenuItem aiPicker = menu.add("AI Color Picker");
        aiPicker.setIcon(R.drawable.ic_baseline_videocam_24); // Use a camera icon if available
        aiPicker.setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM);
        aiPicker.setOnMenuItemClickListener(item -> {
            cameraLauncher.launch(null);
            return true;
        });

        MenuItem aiGen = menu.add("AI Generator");
        aiGen.setIcon(R.drawable.ic_crown_24);
        aiGen.setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM);
        aiGen.setOnMenuItemClickListener(item -> {
            showAIGenDialog();
            return true;
        });

        if (currentFragPos == 2) return super.onCreateOptionsMenu(menu);

        searchItem = menu.findItem(R.id.action_search);
        searchItem.setOnActionExpandListener(new MenuItem.OnActionExpandListener() {
            @Override public boolean onMenuItemActionExpand(@NonNull MenuItem item) { return true; }
            @Override public boolean onMenuItemActionCollapse(@NonNull MenuItem item) {
                closeSearch();
                return true;
            }
        });
        SearchView searchView = (SearchView) searchItem.getActionView();
        if (searchView != null) {
            searchView.setIconifiedByDefault(false);
            switch (currentFragPos) {
                case 0: searchView.setQueryHint("Search Wallpaper..."); break;
                case 1: searchView.setQueryHint("Search Collection..."); break;
            }
            searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
                @Override public boolean onQueryTextSubmit(String s) {
                    Utils.hideKeyboard(MainActivity.this);
                    searchView.clearFocus();
                    return true;
                }
                @Override public boolean onQueryTextChange(String s) {
                    searchFilter(s);
                    return true;
                }
            });
        }
        return super.onCreateOptionsMenu(menu);
    }

    private void init() {
        manager = getSupportFragmentManager();
        wallsFragment = new WallsFragment();
        categoryFragment = new CategoryFragment();
        favoriteFragment = new WallsFragment();
        liveFragment = new WallsFragment();

        manager.beginTransaction()
                .add(R.id.wallsFragment, wallsFragment, "walls")
                .add(R.id.categoryFragment, categoryFragment, "cat")
                .add(R.id.favoriteFragment, favoriteFragment, "fav")
                .add(R.id.liveFragment, liveFragment, "live")
                .hide(categoryFragment)
                .hide(favoriteFragment)
                .hide(liveFragment)
                .commit();

        manager.executePendingTransactions();

        wallsFragment.setFragment(DataService.QueryType.NONE, null);
        favoriteFragment.setFragment(DataService.QueryType.FAVORITE, null);
        liveFragment.setFragment(DataService.QueryType.LIVE, null);
        categoryFragment.setFragment(null);

        setupBottomNav();
    }

    private void restoreFragments() {
        manager = getSupportFragmentManager();
        wallsFragment = (WallsFragment) manager.findFragmentByTag("walls");
        categoryFragment = (CategoryFragment) manager.findFragmentByTag("cat");
        favoriteFragment = (WallsFragment) manager.findFragmentByTag("fav");
        liveFragment = (WallsFragment) manager.findFragmentByTag("live");
        setupBottomNav();
    }

    private void setupBottomNav() {
        BottomNavigationView bNav = findViewById(R.id.bottomNav);
        bNav.setOnItemSelectedListener(item -> {
            switchFrag(getPositionById(item.getItemId()), true);
            return true;
        });
        bNav.setSelectedItemId(R.id.action_walls);
        switchFrag(0, false);

        findViewById(R.id.fabAI).setOnClickListener(v -> showAIGenDialog());
    }

    private int getPositionById(@IdRes int id) {
        if (id == R.id.action_walls) return 0;
        if (id == R.id.action_category) return 1;
        if (id == R.id.action_favorite) return 2;
        if (id == R.id.action_live) return 3;
        return 0;
    }

    private void switchFrag(int position, boolean animate) {
        FragmentTransaction transaction = manager.beginTransaction();
        invalidateOptionsMenu();
        if (searchItem != null && searchItem.isActionViewExpanded()) {
            closeSearch();
            searchItem.collapseActionView();
        }
        currentFragPos = position;
        switch (position) {
            case 0:
                transaction.show(wallsFragment).hide(categoryFragment).hide(favoriteFragment).hide(liveFragment);
                wallsFragment.focus();
                break;
            case 1:
                transaction.hide(wallsFragment).show(categoryFragment).hide(favoriteFragment).hide(liveFragment);
                categoryFragment.focus();
                break;
            case 2:
                transaction.hide(wallsFragment).hide(categoryFragment).show(favoriteFragment).hide(liveFragment);
                favoriteFragment.focus();
                break;
            case 3:
                transaction.hide(wallsFragment).hide(categoryFragment).hide(favoriteFragment).show(liveFragment);
                liveFragment.focus();
                break;
        }
        if (animate) transaction.setTransition(FragmentTransaction.TRANSIT_FRAGMENT_OPEN);
        transaction.commit();
    }
}