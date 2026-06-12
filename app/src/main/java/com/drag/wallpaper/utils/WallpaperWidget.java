package com.drag.wallpaper.utils;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;
import com.drag.wallpaper.R;

public class WallpaperWidget extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        for (int appWidgetId : appWidgetIds) {
            RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_layout);
            
            // Intent to trigger next wallpaper (e.g., via a Broadcast to WallpaperChangeWorker)
            Intent intent = new Intent(context, WallpaperChangeWorker.class);
            PendingIntent pendingIntent = PendingIntent.getService(context, 0, intent, 
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            
            views.setOnClickPendingIntent(R.id.btn_next_wallpaper, pendingIntent);
            appWidgetManager.updateAppWidget(appWidgetId, views);
        }
    }
}
