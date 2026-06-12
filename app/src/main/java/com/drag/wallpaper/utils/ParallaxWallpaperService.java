package com.drag.wallpaper.utils;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.hardware.Sensor;
import android.graphics.Color;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class ParallaxWallpaperService extends WallpaperService {

    @Override
    public Engine onCreateEngine() {
        return new ParallaxEngine();
    }

    private class ParallaxEngine extends Engine implements SensorEventListener {
        private Bitmap wallpaperBitmap;
        private SensorManager sensorManager;
        private Sensor rotationSensor;
        private float offsetX, offsetY;
        private final float maxOffset = 50f;

        @Override
        public void onCreate(SurfaceHolder surfaceHolder) {
            super.onCreate(surfaceHolder);
            sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
            rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            loadWallpaper();
        }

        private void loadWallpaper() {
            String uri = getSharedPreferences("parallax_wallpaper", MODE_PRIVATE).getString("uri", null);
            if (uri == null) return;

            new Thread(() -> {
                try {
                    InputStream in;
                    if (uri.startsWith("http")) {
                        in = new URL(uri).openStream();
                    } else {
                        in = getContentResolver().openInputStream(android.net.Uri.parse(uri));
                    }
                    wallpaperBitmap = BitmapFactory.decodeStream(in);
                    draw();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }).start();
        }

        @Override
        public void onVisibilityChanged(boolean visible) {
            if (visible) {
                sensorManager.registerListener(this, rotationSensor, SensorManager.SENSOR_DELAY_GAME);
            } else {
                sensorManager.unregisterListener(this);
            }
        }

        @Override
        public void onSensorChanged(SensorEvent event) {
            if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
                offsetX = event.values[0] * 10f;
                offsetY = event.values[1] * 10f;
                draw();
            }
        }

        @Override
        public void onAccuracyChanged(Sensor sensor, int accuracy) {}

        private void draw() {
            SurfaceHolder holder = getSurfaceHolder();
            Canvas canvas = null;
            try {
                canvas = holder.lockCanvas();
                if (canvas != null && wallpaperBitmap != null) {
                    canvas.drawColor(Color.BLACK);
                    int viewWidth = canvas.getWidth();
                    int viewHeight = canvas.getHeight();
                    
                    Rect src = new Rect(0, 0, wallpaperBitmap.getWidth(), wallpaperBitmap.getHeight());
                    Rect dst = new Rect((int)(-maxOffset + offsetX), (int)(-maxOffset + offsetY), 
                                        (int)(viewWidth + maxOffset + offsetX), (int)(viewHeight + maxOffset + offsetY));
                    
                    canvas.drawBitmap(wallpaperBitmap, null, dst, null);
                    
                    // Dynamic Time Filter (2026 Smart Filter)
                    int hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
                    if (hour >= 18 || hour <= 6) {
                        // Night: Apply warm/dark tint
                        canvas.drawColor(Color.argb(50, 0, 0, 50)); 
                    } else if (hour >= 12 && hour <= 16) {
                        // Afternoon: Apply sunlight tint
                        canvas.drawColor(Color.argb(30, 255, 165, 0));
                    }
                }
            } finally {
                if (canvas != null) holder.unlockCanvasAndPost(canvas);
            }
        }

        @Override
        public void onDestroy() {
            super.onDestroy();
            sensorManager.unregisterListener(this);
            if (wallpaperBitmap != null) wallpaperBitmap.recycle();
        }
    }
}
