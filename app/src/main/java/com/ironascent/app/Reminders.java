package com.ironascent.app;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;

import java.util.Calendar;

/** Daily meal and workout reminders. Each alarm fires once, then schedules the next one. */
final class Reminders {
    static final int WORKOUT_ID = 9000;
    static final String MEAL_CHANNEL = "meal_reminders";
    static final String WORKOUT_CHANNEL = "workout_reminders";
    static final String PREFS = "meal_reminders";

    private Reminders() { }

    static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** days: comma-separated app day numbers (0 = Saturday), or an empty string for every day. */
    static void save(Context context, int id, String time, String title, String text, String days) {
        if (parseTime(time) == null) return;
        prefs(context).edit()
                .putString("time_" + id, time)
                .putString("title_" + id, title)
                .putString("text_" + id, text)
                .putString("days_" + id, days)
                .putBoolean("enabled_" + id, true)
                .apply();
        scheduleNext(context, id);
    }

    static void disable(Context context, int id) {
        prefs(context).edit().putBoolean("enabled_" + id, false).apply();
        alarms(context).cancel(alarmIntent(context, id));
    }

    static void scheduleAll(Context context) {
        for (String key : prefs(context).getAll().keySet()) {
            if (!key.startsWith("enabled_")) continue;
            try {
                scheduleNext(context, Integer.parseInt(key.substring(8)));
            } catch (NumberFormatException ignored) { }
        }
    }

    static void disableAll(Context context) {
        for (String key : prefs(context).getAll().keySet()) {
            if (!key.startsWith("enabled_")) continue;
            try {
                alarms(context).cancel(alarmIntent(context, Integer.parseInt(key.substring(8))));
            } catch (NumberFormatException ignored) { }
        }
        prefs(context).edit().clear().apply();
    }

    static void scheduleNext(Context context, int id) {
        SharedPreferences sp = prefs(context);
        if (!sp.getBoolean("enabled_" + id, false)) return;
        int[] time = parseTime(sp.getString("time_" + id, ""));
        if (time == null) return;

        Calendar next = Calendar.getInstance();
        next.set(Calendar.HOUR_OF_DAY, time[0]);
        next.set(Calendar.MINUTE, time[1]);
        next.set(Calendar.SECOND, 0);
        next.set(Calendar.MILLISECOND, 0);
        if (next.getTimeInMillis() <= System.currentTimeMillis()) next.add(Calendar.DAY_OF_YEAR, 1);

        String days = sp.getString("days_" + id, "");
        for (int i = 0; i < 7 && !isSelected(days, next); i++) next.add(Calendar.DAY_OF_YEAR, 1);

        // Also works while the phone is idle, and does not need the exact-alarm permission
        alarms(context).setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.getTimeInMillis(), alarmIntent(context, id));
    }

    private static boolean isSelected(String days, Calendar date) {
        // Calendar: Sunday = 1 ... Saturday = 7. App: Saturday = 0 ... Friday = 6.
        return days.isEmpty() || ("," + days + ",").contains("," + (date.get(Calendar.DAY_OF_WEEK) % 7) + ",");
    }

    private static int[] parseTime(String time) {
        try {
            String[] parts = time.split(":");
            int hour = Integer.parseInt(parts[0]), minute = Integer.parseInt(parts[1]);
            return hour >= 0 && hour < 24 && minute >= 0 && minute < 60 ? new int[]{hour, minute} : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static AlarmManager alarms(Context context) {
        return (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
    }

    private static PendingIntent alarmIntent(Context context, int id) {
        Intent intent = new Intent(context, MealReminderReceiver.class).putExtra("id", id);
        return PendingIntent.getBroadcast(context, id, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void createChannels(Context context) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        manager.createNotificationChannel(new NotificationChannel(MEAL_CHANNEL,
                context.getString(R.string.channel_meals), NotificationManager.IMPORTANCE_DEFAULT));
        manager.createNotificationChannel(new NotificationChannel(WORKOUT_CHANNEL,
                context.getString(R.string.channel_workouts), NotificationManager.IMPORTANCE_DEFAULT));
    }
}
