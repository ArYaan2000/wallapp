package com.drag.wallpaper.utils;

import android.app.WallpaperManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.media.MediaPlayer;
import android.net.Uri;
import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;

public class VideoWallpaperService extends WallpaperService {

    public static void setVideoWallpaper(Context context, Uri videoUri) {
        context.getSharedPreferences("video_wallpaper", MODE_PRIVATE)
                .edit().putString("uri", videoUri.toString()).apply();
        
        try {
            Intent intent = new Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER);
            intent.putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                    new ComponentName(context.getPackageName(), VideoWallpaperService.class.getName()));
            context.startActivity(intent);
        } catch (Exception e) {
            e.printStackTrace();
            android.widget.Toast.makeText(context, "Error setting live wallpaper", android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public Engine onCreateEngine() {
        return new VideoEngine();
    }

    class VideoEngine extends Engine {
        private MediaPlayer mediaPlayer;

        @Override
        public void onSurfaceCreated(SurfaceHolder holder) {
            super.onSurfaceCreated(holder);
            String uriString = getSharedPreferences("video_wallpaper", MODE_PRIVATE).getString("uri", null);
            if (uriString == null) return;

            mediaPlayer = new MediaPlayer();
            try {
                mediaPlayer.setSurface(holder.getSurface());
                if (uriString.startsWith("android.resource")) {
                    mediaPlayer.setDataSource(getApplicationContext(), Uri.parse(uriString));
                } else {
                    mediaPlayer.setDataSource(uriString);
                }
                mediaPlayer.setLooping(true);
                mediaPlayer.setVolume(0, 0);
                mediaPlayer.setOnPreparedListener(MediaPlayer::start);
                mediaPlayer.prepareAsync();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        @Override
        public void onSurfaceDestroyed(SurfaceHolder holder) {
            super.onSurfaceDestroyed(holder);
            if (mediaPlayer != null) {
                mediaPlayer.release();
                mediaPlayer = null;
            }
        }

        @Override
        public void onVisibilityChanged(boolean visible) {
            if (mediaPlayer != null) {
                if (visible) mediaPlayer.start();
                else mediaPlayer.pause();
            }
        }
    }
}
