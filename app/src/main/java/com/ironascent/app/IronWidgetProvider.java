package com.ironascent.app;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONException;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** Shows today's workout. The app saves the whole week, so the widget is right on the next day too. */
public class IronWidgetProvider extends AppWidgetProvider {
    @Override public void onUpdate(Context context, AppWidgetManager manager, int[] ids) { updateAll(context); }

    static void updateAll(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, IronWidgetProvider.class));
        if (ids.length == 0) return;

        SharedPreferences sp = context.getSharedPreferences("widget", Context.MODE_PRIVATE);
        String title = "IRON ASCENT", progress = "افتح التطبيق لبدء التمرين";
        try {
            int day = Calendar.getInstance().get(Calendar.DAY_OF_WEEK) % 7; // Saturday = 0
            title = new JSONArray(sp.getString("week", "[]")).getString(day);
            String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
            if (today.equals(sp.getString("date", ""))) progress = sp.getString("progress", progress);
        } catch (JSONException ignored) { }

        for (int id : ids) {
            RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.iron_widget);
            views.setTextViewText(R.id.widget_title, title);
            views.setTextViewText(R.id.widget_progress, progress);
            views.setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(context, id,
                    new Intent(context, MainActivity.class),
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
            manager.updateAppWidget(id, views);
        }
    }
}
