package com.drag.wallpaper.activities;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.Toolbar;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceManager;
import com.drag.wallpaper.R;
import com.drag.wallpaper.data_source.impl.InternalSQLWallpapers;
import com.drag.wallpaper.models.WallsPOJO;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.label.ImageLabel;
import com.google.mlkit.vision.label.ImageLabeler;
import com.google.mlkit.vision.label.ImageLabeling;
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

public class SettingsActivity extends BaseActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.settings_activity);

        // Toolbar back button
        Toolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            toolbar.setNavigationOnClickListener(v -> finish());
        }

        setupAboutHeader();

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.settings_container, new SettingsFragment())
                .commit();
    }

    private void setupAboutHeader() {
        findViewById(R.id.btnInstagram).setOnClickListener(v ->
                openUrl("https://instagram.com/asli_iqbal"));

        findViewById(R.id.btnYoutube).setOnClickListener(v ->
                openUrl("https://youtube.com/@your_channel"));

        findViewById(R.id.btnFacebook).setOnClickListener(v ->
                openUrl("https://facebook.com/your_page"));
    }

    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            Toast.makeText(this, "Could not open link", Toast.LENGTH_SHORT).show();
        }
    }

    public static class SettingsFragment extends PreferenceFragmentCompat {

        private final ActivityResultLauncher<Intent> folderPickerLauncher =
                registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                        result -> {
                            if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                                Uri treeUri = result.getData().getData();
                                if (treeUri != null) {
                                    requireActivity().getContentResolver()
                                            .takePersistableUriPermission(treeUri,
                                                    Intent.FLAG_GRANT_READ_URI_PERMISSION |
                                                            Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                                    PreferenceManager.getDefaultSharedPreferences(requireContext())
                                            .edit().putString("download_uri", treeUri.toString()).apply();
                                    updateDownloadLocationSummary(treeUri.toString());
                                }
                            }
                        });

        @Override
        public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
            setPreferencesFromResource(R.xml.settings_preferences, rootKey);

            // Theme preference
            ListPreference themePref = findPreference("theme_preference");
            if (themePref != null) {
                themePref.setOnPreferenceChangeListener((preference, newValue) -> {
                    requireActivity().recreate();
                    return true;
                });
            }

            // Download location
            Preference downloadPref = findPreference("download_location");
            if (downloadPref != null) {
                downloadPref.setOnPreferenceClickListener(pref -> {
                    Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
                    folderPickerLauncher.launch(intent);
                    return true;
                });
                SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(requireContext());
                String savedUri = prefs.getString("download_uri", null);
                if (savedUri != null) {
                    updateDownloadLocationSummary(savedUri);
                } else {
                    downloadPref.setSummary("Not set (using default)");
                }
            }

            // Auto wallpaper change interval
            ListPreference intervalPref = findPreference("auto_change_interval");
            if (intervalPref != null) {
                intervalPref.setOnPreferenceChangeListener((preference, newValue) -> {
                    scheduleWallpaperChange(requireContext());
                    return true;
                });
            }

            // ✅ AI Categorization Button (Safe Thread)
            Preference aiPref = findPreference("ai_categorization");
            if (aiPref != null) {
                aiPref.setOnPreferenceClickListener(pref -> {
                    Toast.makeText(getContext(), "AI categorization started...", Toast.LENGTH_SHORT).show();
                    new Thread(() -> {
                        // Early exit if fragment is already detached
                        if (!isAdded()) return;
                        InternalSQLWallpapers db = null;
                        try {
                            db = new InternalSQLWallpapers(requireContext());
                            ArrayList<WallsPOJO> allWalls = db.getAllWallpapers();
                            for (WallsPOJO pojo : allWalls) {
                                // Check again in loop
                                if (!isAdded()) break;

                                Bitmap bitmap = downloadBitmap(pojo.getUrl());
                                if (bitmap == null) continue;

                                String category = detectCategorySync(bitmap);
                                bitmap.recycle();

                                if (!isAdded()) break; // safety before DB update
                                db.updateCategory(pojo.getUrl(), category);
                            }
                        } catch (Exception e) {
                            // log error
                        } finally {
                            if (db != null) db.close();
                        }

                        // UI update only if fragment still attached
                        if (isAdded()) {
                            requireActivity().runOnUiThread(() ->
                                    Toast.makeText(getContext(), "AI categorization complete!", Toast.LENGTH_SHORT).show()
                            );
                        }
                    }).start();
                    return true;
                });
            }

            // About App
            Preference aboutPref = findPreference("about_app");
            if (aboutPref != null) {
                aboutPref.setOnPreferenceClickListener(pref -> {
                    startActivity(new Intent(requireContext(), AboutActivity.class));
                    return true;
                });
            }
        }

        // ---------- Helper Methods ----------

        private Bitmap downloadBitmap(String url) {
            try {
                HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
                connection.setDoInput(true);
                connection.setConnectTimeout(10000);
                connection.connect();
                InputStream input = connection.getInputStream();
                return BitmapFactory.decodeStream(input);
            } catch (Exception e) {
                return null;
            }
        }

        private String detectCategorySync(Bitmap bitmap) {
            InputImage image = InputImage.fromBitmap(bitmap, 0);
            ImageLabeler labeler = ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS);
            try {
                List<ImageLabel> labels = Tasks.await(labeler.process(image));
                return mapLabelsToCategory(labels);
            } catch (Exception e) {
                return "Abstract"; // fallback
            }
        }

        private String mapLabelsToCategory(List<ImageLabel> labels) {
            for (ImageLabel label : labels) {
                String text = label.getText().toLowerCase();
                if (text.contains("tree") || text.contains("plant") || text.contains("flower")) return "Nature";
                if (text.contains("car") || text.contains("vehicle") || text.contains("motorcycle")) return "Vehicles";
                if (text.contains("building") || text.contains("architecture")) return "Architecture";
                if (text.contains("food") || text.contains("dish")) return "Food";
                if (text.contains("animal") || text.contains("cat") || text.contains("dog")) return "Animal";
                if (text.contains("sky") || text.contains("space") || text.contains("moon")) return "Space";
                // additional rules...
            }
            return "Abstract";
        }

        private void updateDownloadLocationSummary(String uri) {
            Preference downloadPref = findPreference("download_location");
            if (downloadPref != null) {
                downloadPref.setSummary("Selected: " + uri);
            }
        }

        private void scheduleWallpaperChange(Context context) {
            SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
            long interval = Long.parseLong(prefs.getString("auto_change_interval", "0"));
            WorkManager workManager = WorkManager.getInstance(context);
            workManager.cancelAllWorkByTag("wallpaper_change");
            if (interval > 0) {
                PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(
                        WallpaperChangeWorker.class, interval, TimeUnit.MILLISECONDS)
                        .addTag("wallpaper_change")
                        .build();
                workManager.enqueueUniquePeriodicWork("wallpaper_change",
                        ExistingPeriodicWorkPolicy.UPDATE, request);
            }
        }
    }
}