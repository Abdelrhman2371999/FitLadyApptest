package com.ironascent.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Android drops alarms after a restart, an update or a clock change, so set them again. */
public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(action) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)
                || Intent.ACTION_TIME_CHANGED.equals(action) || Intent.ACTION_TIMEZONE_CHANGED.equals(action)) {
            Reminders.scheduleAll(context);
        }
    }
}
