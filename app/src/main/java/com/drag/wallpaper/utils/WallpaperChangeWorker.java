package com.drag.wallpaper.utils;

import android.app.WallpaperManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import com.drag.wallpaper.data_source.impl.InternalSQLWallpapers;
import com.drag.wallpaper.models.WallsPOJO;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Random;

public class WallpaperChangeWorker extends Worker {

    public WallpaperChangeWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        InternalSQLWallpapers db = new InternalSQLWallpapers(context);
        ArrayList<WallsPOJO> list = db.getAllWallpapers();
        db.close();

        if (list.isEmpty()) return Result.failure();

        WallsPOJO randomPojo = list.get(new Random().nextInt(list.size()));
        Bitmap bitmap = downloadBitmap(randomPojo.getUrl());

        if (bitmap != null) {
            boolean success = ApplyWallpaper.fromBitmap(context, bitmap, 3); // 3 means Both screens
            return success ? Result.success() : Result.retry();
        }

        return Result.retry();
    }

    private Bitmap downloadBitmap(String urlString) {
        try {
            URL url = new URL(urlString);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setDoInput(true);
            connection.connect();
            InputStream input = connection.getInputStream();
            return BitmapFactory.decodeStream(input);
        } catch (Exception e) {
            return null;
        }
    }
}
