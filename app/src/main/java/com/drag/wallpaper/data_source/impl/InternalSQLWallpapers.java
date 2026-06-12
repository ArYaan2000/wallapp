package com.drag.wallpaper.data_source.impl;

import static com.drag.wallpaper.data_source.DataService.PER_PAGE_ITEM;

import android.annotation.SuppressLint;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.Nullable;

import com.drag.wallpaper.models.WallsPOJO;

import java.util.ArrayList;

public class InternalSQLWallpapers extends SQLiteOpenHelper {
    public static final String DB_NAME = "itsWallpapers";
    public static final String WALLPAPERS = "wallpapers";

    public enum QueryType {
        NONE,
        CATEGORY,
        SEARCH,
        LIVE
    }

    public InternalSQLWallpapers(@Nullable Context context) {
        super(context, DB_NAME, null, 3);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + WALLPAPERS +
                "(id INTEGER PRIMARY KEY AUTOINCREMENT, url VARCHAR, previewUrl VARCHAR, name VARCHAR, " +
                "categories VARCHAR, premium INTEGER, color VARCHAR, colorCode VARCHAR, is_live INTEGER DEFAULT 0, is_playlist INTEGER DEFAULT 0);");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int i, int i1) {
        if (i < 2) {
            db.execSQL("ALTER TABLE " + WALLPAPERS + " ADD COLUMN is_live INTEGER DEFAULT 0");
        }
        if (i < 3) {
            db.execSQL("ALTER TABLE " + WALLPAPERS + " ADD COLUMN is_playlist INTEGER DEFAULT 0");
        }
    }

    public void clearAll() {
        SQLiteDatabase db = this.getWritableDatabase();
        db.delete(WALLPAPERS, null, null);
    }

    public boolean isExist(String url) {
        SQLiteDatabase db = this.getWritableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM " + WALLPAPERS + " WHERE url='" + url + "'", null);
        boolean isExist = cursor.getCount() > 0;
        cursor.close();
        return isExist;
    }

    public void insertWallpaper(WallsPOJO pojo, boolean isLive) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues contentValues = new ContentValues();
        contentValues.put("previewUrl", pojo.getPreviewUrl());
        contentValues.put("name", pojo.getName());
        contentValues.put("categories", pojo.getCategories());
        contentValues.put("premium", pojo.isPremium() ? 1 : 0);
        contentValues.put("is_live", isLive ? 1 : 0);
        
        String url = pojo.getUrl();
        if (url == null) return;

        if (checkAvailableWallpaper(url)) {
            db.update(WALLPAPERS, contentValues, "url=?", new String[]{url});
        } else {
            contentValues.put("url", url);
            db.insert(WALLPAPERS, null, contentValues);
        }
    }

    private boolean checkAvailableWallpaper(String url) {
        SQLiteDatabase db = this.getWritableDatabase();
        @SuppressLint("Recycle") Cursor c = db.rawQuery("SELECT url FROM " + WALLPAPERS + " WHERE url=?", new String[]{url});
        boolean exists = c.moveToFirst();
        c.close();
        return exists;
    }

    int getWallsInCategoryCount(String name) {
        SQLiteDatabase db = this.getWritableDatabase();
        Cursor cursor;
        cursor = db.rawQuery("SELECT count(*) FROM " + WALLPAPERS + " WHERE categories LIKE '%" + name + "%'", null);
        int res;
        if (cursor.moveToNext()) {
            res = cursor.getInt(0);
        } else {
            res = 0;
        }
        cursor.close();
        return res;
    }

    public ArrayList<WallsPOJO> getWallpapers(int page, QueryType type, String string) {
        return getListByPages(page, getWhereStatement(type, string));
    }

    private String getWhereStatement(QueryType type, String string) {
        if (string == null) string = "";
        switch (type) {
            case CATEGORY:
                return " WHERE is_live=0 AND categories LIKE '%" + string + "%'";
            case SEARCH:
                return " WHERE (name LIKE '%" + string + "%' OR categories LIKE '%" + string + "%')";
            case LIVE:
                return " WHERE is_live=1";
            default:
                return " WHERE is_live=0";
        }
    }

    private ArrayList<WallsPOJO> getListByPages(int page, String extras) {
        int offset = (page - 1) * PER_PAGE_ITEM;
        ArrayList<WallsPOJO> list = new ArrayList<>();
        SQLiteDatabase db = this.getWritableDatabase();
        @SuppressLint("Recycle") Cursor cursor = db.rawQuery(
                "SELECT * FROM " + WALLPAPERS + extras + " LIMIT " + offset + ", " + PER_PAGE_ITEM, null);
        while (cursor.moveToNext()) {
            list.add(new WallsPOJO(
                    cursor.getString(1), // url
                    cursor.getString(3), // name
                    cursor.getString(2), // previewUrl
                    cursor.getString(4), // categories
                    cursor.getInt(5) != 0, // premium
                    cursor.getInt(8) != 0 // is_live
            ));
        }
        cursor.close();
        return list;
    }

    public ArrayList<WallsPOJO> getAllWallpapers() {
        ArrayList<WallsPOJO> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.query(WALLPAPERS, null, null, null, null, null, null);
        if (cursor.moveToFirst()) {
            do {
                WallsPOJO pojo = new WallsPOJO(
                        cursor.getString(cursor.getColumnIndexOrThrow("url")),
                        cursor.getString(cursor.getColumnIndexOrThrow("name")),
                        cursor.getString(cursor.getColumnIndexOrThrow("previewUrl")),
                        cursor.getString(cursor.getColumnIndexOrThrow("categories")),
                        cursor.getInt(cursor.getColumnIndexOrThrow("premium")) == 1,
                        cursor.getInt(cursor.getColumnIndexOrThrow("is_live")) == 1
                );
                list.add(pojo);
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }

    public void updateCategory(String url, String category) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("categories", category);
        db.update(WALLPAPERS, values, "url = ?", new String[]{url});
    }

    public void togglePlaylist(String url, boolean status) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("is_playlist", status ? 1 : 0);
        db.update(WALLPAPERS, values, "url = ?", new String[]{url});
    }

    public boolean isPlaylist(String url) {
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT is_playlist FROM " + WALLPAPERS + " WHERE url = ?", new String[]{url});
        boolean result = false;
        if (cursor.moveToFirst()) {
            result = cursor.getInt(0) == 1;
        }
        cursor.close();
        return result;
    }

    public ArrayList<WallsPOJO> getWallpapersByColor(String hexColor) {
        ArrayList<WallsPOJO> list = new ArrayList<>();
        SQLiteDatabase db = this.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM " + WALLPAPERS + " WHERE colorCode LIKE '%" + hexColor + "%' LIMIT 20", null);
        while (cursor.moveToNext()) {
            list.add(new WallsPOJO(
                    cursor.getString(1), cursor.getString(3), cursor.getString(2),
                    cursor.getString(4), cursor.getInt(5) != 0, cursor.getInt(8) != 0
            ));
        }
        cursor.close();
        return list;
    }
}
