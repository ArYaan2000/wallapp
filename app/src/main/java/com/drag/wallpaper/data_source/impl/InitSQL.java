package com.drag.wallpaper.data_source.impl;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.sqlite.SQLiteDatabase;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.preference.PreferenceManager;

import com.drag.wallpaper.BuildConfig;
import com.drag.wallpaper.data_source.PreserveOldFav;
import com.drag.wallpaper.data_source.SQLCategories;
import com.drag.wallpaper.models.CategoryPOJO;
import com.drag.wallpaper.models.WallsPOJO;
import com.drag.wallpaper.utils.SQLFav;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public abstract class InitSQL {

    // ⚡ YAHAN APNA GITHUB RAW URL DAAL
    private static final String WALLPAPER_JSON_URL =
            "https://raw.githubusercontent.com/akifekbal/wallpapers/refs/heads/main/walls.json";
    private static final String LIVE_WALLPAPER_JSON_URL =
            "https://raw.githubusercontent.com/akifekbal/wallpapers/refs/heads/main/live_walls.json";

    // ---------- Existing public methods (unchanged) ----------
    public static void applyWallpapers(Context context, InternalSQLWallpapers sqlWallpapers, SQLFav sqlFav) {
        // Ab ye sirf local asset se load karega (fallback ke liye, agar version change ho)
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        int version = prefs.getInt("version", 0);
        if (version != BuildConfig.VERSION_CODE) {
            sqlWallpapers.clearAll();
            setupWallpapers(context, sqlWallpapers);   // private, local asset
            PreserveOldFav.apply(context, sqlFav);
            filterFavorites(sqlFav, sqlWallpapers);
            prefs.edit().putInt("version", BuildConfig.VERSION_CODE).apply();
        }
    }

    public static void applyCategories(Context context, InternalSQLWallpapers sqlWallpapers,
                                       SQLCategories sqlCategories) {
        // Version check hata diya hai taaki har baar counts update ho sakein
        sqlCategories.clearAll();
        setupCategories(context, sqlCategories, sqlWallpapers);
    }

    // ---------- New Async Method – CALL THIS FROM SPLASH ----------
    public static void downloadAndSetupWallpapersAsync(Context context,
                                                       InternalSQLWallpapers sqlWallpapers,
                                                       OnSetupCompleteListener listener) {
        new Thread(() -> {
            // 1. Download Normal Wallpapers
            String json = downloadJsonFromUrl(WALLPAPER_JSON_URL);
            boolean success = false;
            
            if (json != null) {
                SQLiteDatabase db = sqlWallpapers.getWritableDatabase();
                db.beginTransaction();
                try {
                    JSONArray array = new JSONArray(json);
                    for (int i = 0; i < array.length(); i++) {
                        JSONObject obj = array.getJSONObject(i);
                        String url = obj.getString("url");
                        String name = obj.getString("name");
                        String previewUrl = obj.getString("thumb");
                        String categories = obj.optString("categories", "");
                        if (categories.isEmpty() || categories.equalsIgnoreCase("All")) {
                            categories = guessCategory(name);
                        }
                        boolean premium = obj.optBoolean("premium", false);
                        WallsPOJO pojo = new WallsPOJO(url, name, previewUrl, categories, premium, false);
                        sqlWallpapers.insertWallpaper(pojo, false);
                    }
                    db.setTransactionSuccessful();
                    success = true;
                } catch (JSONException e) {
                    Log.e("InitSQL", "Error parsing GitHub JSON", e);
                } finally {
                    db.endTransaction();
                }
            }

            // 2. Download Live Wallpapers
            String liveJson = downloadJsonFromUrl(LIVE_WALLPAPER_JSON_URL);
            if (liveJson != null) {
                SQLiteDatabase db = sqlWallpapers.getWritableDatabase();
                db.beginTransaction();
                try {
                    JSONArray array = new JSONArray(liveJson);
                    for (int i = 0; i < array.length(); i++) {
                        JSONObject obj = array.getJSONObject(i);
                        String url = obj.getString("url");
                        String name = obj.getString("name");
                        String previewUrl = obj.getString("thumb");
                        String categories = obj.optString("categories", "Live");
                        boolean premium = obj.optBoolean("premium", false);
                        WallsPOJO pojo = new WallsPOJO(url, name, previewUrl, categories, premium, true);
                        sqlWallpapers.insertWallpaper(pojo, true);
                    }
                    db.setTransactionSuccessful();
                } catch (JSONException e) {
                    Log.e("InitSQL", "Error parsing Live JSON", e);
                } finally {
                    db.endTransaction();
                }
            }

            if (!success) {
                setupNormalWallpapersFromAssets(context, sqlWallpapers);
            }
            
            // ALWAYS try to load local live wallpapers (like anime.mp4)
            setupLiveWallpapersFromAssets(context, sqlWallpapers);
            
            Log.d("InitSQL", "Local Live Wallpapers setup completed");

            SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
            prefs.edit().putInt("version", BuildConfig.VERSION_CODE).apply();

            new Handler(Looper.getMainLooper()).post(() -> {
                if (listener != null) listener.onSetupComplete();
            });
        }).start();
    }

    // ---------- Private helpers ----------
    private static void setupNormalWallpapersFromAssets(Context context, InternalSQLWallpapers sqlWallpapers) {
        try {
            String json = readJSONFromAsset(context, "wallpapers");
            if (json == null) return;
            SQLiteDatabase db = sqlWallpapers.getWritableDatabase();
            db.beginTransaction();
            try {
                JSONArray array = new JSONArray(json);
                for (int i = 0; i < array.length(); i++) {
                    JSONObject obj = array.getJSONObject(i);
                    String url = obj.getString("url");
                    String name = obj.getString("name");
                    String previewUrl = obj.getString("thumb");
                    String categories = obj.optString("categories", "");
                    if (categories.isEmpty() || categories.equalsIgnoreCase("All")) {
                        categories = guessCategory(name);
                    }
                    boolean premium = obj.optBoolean("premium", false);
                    WallsPOJO pojo = new WallsPOJO(url, name, previewUrl, categories, premium, false);
                    sqlWallpapers.insertWallpaper(pojo, false);
                }
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        } catch (JSONException e) {
            Log.e("InitSQL", "Error parsing local wallpapers", e);
        }
    }

    private static void setupLiveWallpapersFromAssets(Context context, InternalSQLWallpapers sqlWallpapers) {
        try {
            String json = readJSONFromAsset(context, "live_wallpapers");
            if (json == null) {
                Log.e("InitSQL", "live_wallpapers.json not found in assets");
                return;
            }
            SQLiteDatabase db = sqlWallpapers.getWritableDatabase();
            db.beginTransaction();
            try {
                JSONArray array = new JSONArray(json);
                Log.d("InitSQL", "Parsing local live JSON, items: " + array.length());
                for (int i = 0; i < array.length(); i++) {
                    JSONObject obj = array.getJSONObject(i);
                    String url = obj.getString("url");
                    String name = obj.getString("name");
                    String previewUrl = obj.getString("thumb");
                    String categories = obj.optString("categories", "Live");
                    boolean premium = obj.optBoolean("premium", false);
                    
                    Log.d("InitSQL", "Inserting local live: " + name);
                    WallsPOJO pojo = new WallsPOJO(url, name, previewUrl, categories, premium, true);
                    sqlWallpapers.insertWallpaper(pojo, true);
                }
                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        } catch (JSONException e) {
            Log.e("InitSQL", "Error parsing local live wallpapers", e);
        }
    }

    private static void setupWallpapers(Context context, InternalSQLWallpapers sqlWallpapers) {
        setupNormalWallpapersFromAssets(context, sqlWallpapers);
        setupLiveWallpapersFromAssets(context, sqlWallpapers);
    }

    private static void setupCategories(Context context, SQLCategories sqlCategories,
                                        InternalSQLWallpapers sqlWallpapers) {
        try {
            JSONArray array = new JSONArray(readJSONFromAsset(context, "categories"));
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);
                CategoryPOJO pojo = new CategoryPOJO(
                        obj.getString("name"),
                        obj.getString("preview1"),
                        obj.getString("preview2"),
                        obj.getString("preview3"),
                        sqlWallpapers.getWallsInCategoryCount(obj.getString("name")));
                sqlCategories.insertCategory(pojo);
            }
        } catch (JSONException e) {
            Log.e("InitSQL", "Error parsing categories", e);
        }
    }

    private static void filterFavorites(SQLFav fav, InternalSQLWallpapers sqlWallpapers) {
        for (WallsPOJO pojo : fav.getAllWallpapers()) {
            if (!sqlWallpapers.isExist(pojo.getUrl())) {
                fav.toggleFavorite(pojo, false);
            }
        }
    }

    private static String guessCategory(String name) {
        String n = name.toLowerCase();
        if (n.contains("fractal") || n.contains("vector") || n.contains("abstract") || n.contains("gradient")) return "Abstract";
        if (n.contains("garden") || n.contains("nature") || n.contains("flower") || n.contains("terrain")) return "Nature";
        if (n.contains("sky") || n.contains("space") || n.contains("cosmic") || n.contains("nebula") || n.contains("lunar")) return "Space";
        if (n.contains("cyber") || n.contains("neon") || n.contains("electric") || n.contains("digital")) return "Neon";
        if (n.contains("temple") || n.contains("architecture") || n.contains("building")) return "Architecture";
        if (n.contains("car") || n.contains("bike") || n.contains("vehicle")) return "Vehicles";
        if (n.contains("alone") || n.contains("boy") || n.contains("dark")) return "Alone";
        return "Abstract"; // Default
    }

    // ---------- Network downloader ----------
    private static String downloadJsonFromUrl(String urlString) {
        HttpURLConnection conn = null;
        BufferedReader reader = null;
        try {
            URL url = new URL(urlString);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(15000);
            conn.connect();

            if (conn.getResponseCode() != HttpURLConnection.HTTP_OK) return null;

            InputStream is = conn.getInputStream();
            reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append("\n");
            }
            return sb.toString();
        } catch (IOException e) {
            Log.e("InitSQL", "Failed to download JSON", e);
            return null;
        } finally {
            if (conn != null) conn.disconnect();
            if (reader != null) {
                try { reader.close(); } catch (IOException ignored) {}
            }
        }
    }

    // ---------- Local asset reader ----------
    @SuppressWarnings("ResultOfMethodCallIgnored")
    private static String readJSONFromAsset(Context context, String fileName) {
        try (InputStream is = context.getAssets().open(fileName + ".json")) {
            int size = is.available();
            byte[] buffer = new byte[size];
            is.read(buffer);
            return new String(buffer, StandardCharsets.UTF_8);
        } catch (IOException e) {
            Log.e("InitSQL", "Asset read error: " + fileName, e);
            return null;
        }
    }

    // ---------- Listener interface ----------
    public interface OnSetupCompleteListener {
        void onSetupComplete();
    }
}