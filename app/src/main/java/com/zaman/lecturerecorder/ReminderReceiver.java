package com.zaman.lecturerecorder;

import android.Manifest;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import java.util.Calendar;

public class ReminderReceiver extends BroadcastReceiver {

    public static final String ACTION_REMIND = "com.zaman.lecturerecorder.REMIND";
    public static final String ACTION_TEST = "com.zaman.lecturerecorder.TEST_REMIND";
    private static final int NOTIFICATION_ID = 2001;

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        boolean enabled = LectureApp.settings(context).getBoolean("reminder", false);
        if (Intent.ACTION_BOOT_COMPLETED.equals(action)) {
            if (enabled) schedule(context);
            return;
        }
        showReminder(context);
        if (ACTION_REMIND.equals(action) && enabled) schedule(context);
    }

    private void showReminder(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        Intent open = new Intent(context, MainActivity.class)
                .putExtra(MainActivity.EXTRA_TAB, R.id.nav_record)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(context, 3, open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, LectureApp.CHANNEL_REMINDERS)
                .setSmallIcon(R.drawable.ic_stat_bell)
                .setColor(ContextCompat.getColor(context, R.color.brand_teal))
                .setContentTitle("First lecture starts at 8:30 AM")
                .setContentText("Mobile App Development · Tap to open Record")
                .setStyle(new NotificationCompat.BigTextStyle()
                        .bigText("Mobile App Development starts at 8:30 AM. Open UOL Lecture Recorder and tap Record when the lecture starts."))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setAutoCancel(true)
                .setContentIntent(pi);
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, builder.build());
    }

    public static long nextMonday8am(long now) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(now);
        c.set(Calendar.HOUR_OF_DAY, 8);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        while (c.get(Calendar.DAY_OF_WEEK) != Calendar.MONDAY || c.getTimeInMillis() <= now) {
            c.add(Calendar.DAY_OF_YEAR, 1);
        }
        return c.getTimeInMillis();
    }

    private static PendingIntent alarmIntent(Context context) {
        Intent i = new Intent(context, ReminderReceiver.class).setAction(ACTION_REMIND);
        return PendingIntent.getBroadcast(context, 7, i,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    public static boolean canScheduleExact(Context context) {
        AlarmManager am = context.getSystemService(AlarmManager.class);
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms();
    }

    public static long schedule(Context context) {
        AlarmManager am = context.getSystemService(AlarmManager.class);
        long at = nextMonday8am(System.currentTimeMillis());
        PendingIntent pi = alarmIntent(context);
        if (canScheduleExact(context)) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        } else {
            am.setWindow(AlarmManager.RTC_WAKEUP, at - 5 * 60 * 1000, 5 * 60 * 1000, pi);
        }
        return at;
    }

    public static void cancel(Context context) {
        context.getSystemService(AlarmManager.class).cancel(alarmIntent(context));
    }
}
