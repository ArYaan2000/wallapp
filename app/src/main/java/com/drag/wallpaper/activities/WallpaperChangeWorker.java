package com.drag.wallpaper.activities;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

public class WallpaperChangeWorker extends Worker {

    public WallpaperChangeWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        // Yahan auto-change wallpaper ka logic likhna baad mein
        // Abhi sirf success return kar raha hai taaki build ho jaye
        return Result.success();
    }
}