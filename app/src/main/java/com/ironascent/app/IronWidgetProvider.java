package com.ironascent.app;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.RemoteViews;

public class IronWidgetProvider extends AppWidgetProvider {
    @Override public void onUpdate(Context context, AppWidgetManager manager, int[] ids) { updateAll(context); }
    public static void updateAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        android.content.ComponentName cn = new android.content.ComponentName(context, IronWidgetProvider.class);
        int[] ids = manager.getAppWidgetIds(cn);
        SharedPreferences sp = context.getSharedPreferences("widget", Context.MODE_PRIVATE);
        for (int id : ids) {
            RemoteViews v = new RemoteViews(context.getPackageName(), R.layout.iron_widget);
            v.setTextViewText(R.id.widget_title, sp.getString("title", "تمرين اليوم — IRON ASCENT"));
            v.setTextViewText(R.id.widget_progress, sp.getString("progress", "افتح التطبيق لبدء التمرين"));
            Intent open = new Intent(context, MainActivity.class);
            PendingIntent pi = PendingIntent.getActivity(context, id, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            v.setOnClickPendingIntent(R.id.widget_root, pi);
            manager.updateAppWidget(id, v);
        }
    }
}
