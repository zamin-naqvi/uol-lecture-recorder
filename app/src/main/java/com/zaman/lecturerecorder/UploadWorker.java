package com.zaman.lecturerecorder;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.BackoffPolicy;
import androidx.work.Constraints;
import androidx.work.Data;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.concurrent.TimeUnit;

public class UploadWorker extends Worker {

    public static final String TAG = "upload";
    public static final String KEY_ID = "recording_id";
    public static final String KEY_PATH = "file_path";
    public static final String KEY_PROGRESS = "progress";
    private static final int MAX_ATTEMPTS = 5;

    public UploadWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        long id = getInputData().getLong(KEY_ID, -1);
        String path = getInputData().getString(KEY_PATH);
        if (id < 0) return Result.failure();
        try {
            if (path != null) {
                File source = new File(path);
                if (!source.exists()) return Result.failure();
                File target = new File(RecordingRepository.cloudDir(getApplicationContext()), source.getName());
                copy(source, target);
            } else {
                for (int i = 1; i <= 10; i++) {
                    Thread.sleep(300);
                    setProgressAsync(new Data.Builder().putInt(KEY_PROGRESS, i * 10).build());
                }
            }
            RecordingRepository.get(getApplicationContext()).markUploaded(id);
            return Result.success(new Data.Builder().putLong(KEY_ID, id).build());
        } catch (IOException e) {
            return getRunAttemptCount() < MAX_ATTEMPTS ? Result.retry() : Result.failure();
        } catch (InterruptedException e) {
            return Result.retry();
        }
    }

    private void copy(File source, File target) throws IOException, InterruptedException {
        long total = Math.max(1, source.length());
        long done = 0;
        byte[] buffer = new byte[16 * 1024];
        try (InputStream in = new FileInputStream(source); OutputStream out = new FileOutputStream(target)) {
            int read;
            while ((read = in.read(buffer)) != -1) {
                if (isStopped()) throw new IOException("stopped");
                out.write(buffer, 0, read);
                done += read;
                setProgressAsync(new Data.Builder().putInt(KEY_PROGRESS, (int) (done * 100 / total)).build());
            }
        }
        Thread.sleep(1500);
    }

    public static String tagFor(long id) {
        return "rec_" + id;
    }

    public static long idFromTags(Iterable<String> tags) {
        for (String t : tags) {
            if (t.startsWith("rec_")) {
                try {
                    return Long.parseLong(t.substring(4));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return -1;
    }

    public static void enqueue(Context context, Recording recording) {
        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.UNMETERED)
                .setRequiresCharging(true)
                .build();
        Data.Builder input = new Data.Builder().putLong(KEY_ID, recording.id);
        if (recording.filePath != null) input.putString(KEY_PATH, recording.filePath);
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(UploadWorker.class)
                .setConstraints(constraints)
                .setInputData(input.build())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .addTag(TAG)
                .addTag(tagFor(recording.id))
                .build();
        WorkManager.getInstance(context)
                .enqueueUniqueWork("upload_" + recording.id, ExistingWorkPolicy.KEEP, request);
    }
}
