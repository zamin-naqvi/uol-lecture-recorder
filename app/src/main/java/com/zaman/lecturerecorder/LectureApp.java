package com.zaman.lecturerecorder;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

public class LectureApp extends Application {

    public static final String CHANNEL_RECORDING = "recording";
    public static final String CHANNEL_REMINDERS = "reminders";

    @Override
    public void onCreate() {
        super.onCreate();
        SharedPreferences prefs = settings(this);
        AppCompatDelegate.setDefaultNightMode(prefs.getInt("night_mode", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM));
        createChannels();
        RecordingRepository.get(this).load();
        if (prefs.getBoolean("cleanup", true)) CleanupWorker.schedule(this);
    }

    public static SharedPreferences settings(Context context) {
        return context.getSharedPreferences("settings", Context.MODE_PRIVATE);
    }

    private void createChannels() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        NotificationChannel recording = new NotificationChannel(CHANNEL_RECORDING,
                getString(R.string.channel_recording), NotificationManager.IMPORTANCE_LOW);
        recording.setDescription("Shown while a lecture is being recorded");
        NotificationChannel reminders = new NotificationChannel(CHANNEL_REMINDERS,
                getString(R.string.channel_reminders), NotificationManager.IMPORTANCE_HIGH);
        reminders.setDescription("Reminds you before the first lecture");
        nm.createNotificationChannel(recording);
        nm.createNotificationChannel(reminders);
    }
}
