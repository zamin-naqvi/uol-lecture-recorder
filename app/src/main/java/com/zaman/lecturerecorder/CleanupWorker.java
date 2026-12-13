package com.zaman.lecturerecorder;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.io.File;
import java.util.concurrent.TimeUnit;

public class CleanupWorker extends Worker {

    public static final String UNIQUE_NAME = "cleanup_uploaded";
    private static final long MAX_AGE_MS = TimeUnit.DAYS.toMillis(30);

    public CleanupWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        File[] files = RecordingRepository.recordingsDir(context).listFiles();
        if (files == null) return Result.success();
        File cloud = RecordingRepository.cloudDir(context);
        long now = System.currentTimeMillis();
        for (File f : files) {
            boolean uploaded = new File(cloud, f.getName()).exists();
            if (uploaded && now - f.lastModified() > MAX_AGE_MS) f.delete();
        }
        return Result.success();
    }

    public static void schedule(Context context) {
        PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(CleanupWorker.class, 1, TimeUnit.DAYS)
                .setConstraints(new Constraints.Builder().setRequiresBatteryNotLow(true).build())
                .build();
        WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(UNIQUE_NAME, ExistingPeriodicWorkPolicy.KEEP, request);
    }

    public static void cancel(Context context) {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_NAME);
    }
}
