package com.ironascent.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

public class SetLogReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        int count = context.getSharedPreferences("quick_log", Context.MODE_PRIVATE).getInt("sets", 0) + 1;
        context.getSharedPreferences("quick_log", Context.MODE_PRIVATE).edit().putInt("sets", count).apply();
        Toast.makeText(context, "تم تسجيل مجموعة سريعة: " + count, Toast.LENGTH_SHORT).show();
    }
}
