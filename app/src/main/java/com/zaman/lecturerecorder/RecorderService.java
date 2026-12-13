package com.zaman.lecturerecorder;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.MediaRecorder;
import android.os.Binder;
import android.os.Build;
import android.os.IBinder;
import android.os.SystemClock;

import androidx.core.app.NotificationCompat;
import androidx.core.app.ServiceCompat;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.MutableLiveData;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class RecorderService extends Service {

    public static final String ACTION_START = "com.zaman.lecturerecorder.START";
    public static final String ACTION_STOP = "com.zaman.lecturerecorder.STOP";
    public static final String ACTION_TOGGLE = "com.zaman.lecturerecorder.TOGGLE";
    public static final String EXTRA_COURSE = "course";

    public static final int STATE_IDLE = 0;
    public static final int STATE_RECORDING = 1;
    public static final int STATE_PAUSED = 2;
    public static final int STATE_BUSY = 3;

    public static final MutableLiveData<Integer> STATE = new MutableLiveData<>(STATE_IDLE);

    private static final int NOTIFICATION_ID = 1001;

    private final IBinder binder = new LocalBinder();
    private ExecutorService audioThread;
    private volatile MediaRecorder recorder;
    private File output;
    private int courseIndex;
    private volatile boolean recording;
    private volatile boolean paused;
    private long startedAt;
    private long pausedAt;
    private long pausedTotal;
    private long recordingId;

    public class LocalBinder extends Binder {
        public RecorderService getService() {
            return RecorderService.this;
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        audioThread = Executors.newSingleThreadExecutor();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent != null ? intent.getAction() : null;
        if (ACTION_STOP.equals(action)) {
            stopRecording();
            return START_NOT_STICKY;
        }
        if (ACTION_TOGGLE.equals(action)) {
            if (paused) resume();
            else pause();
            return START_NOT_STICKY;
        }
        if (!recording && intent != null) {
            courseIndex = intent.getIntExtra(EXTRA_COURSE, 0);
            startedAt = SystemClock.elapsedRealtime();
            pausedTotal = 0;
            paused = false;
            try {
                ServiceCompat.startForeground(this, NOTIFICATION_ID, buildNotification(),
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                                ? ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE : 0);
            } catch (RuntimeException e) {
                STATE.setValue(STATE_BUSY);
                stopSelf();
                return START_NOT_STICKY;
            }
            recording = true;
            STATE.setValue(STATE_RECORDING);
            recordingId = System.currentTimeMillis();
            output = new File(RecordingRepository.recordingsDir(this),
                    "rec_" + recordingId + "_" + courseIndex + ".m4a");
            audioThread.execute(this::openRecorder);
        }
        return START_NOT_STICKY;
    }

    private void openRecorder() {
        MediaRecorder r = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                ? new MediaRecorder(this) : new MediaRecorder();
        try {
            r.setAudioSource(MediaRecorder.AudioSource.MIC);
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            r.setAudioEncodingBitRate(96000);
            r.setAudioSamplingRate(44100);
            r.setOutputFile(output.getAbsolutePath());
            r.prepare();
            r.start();
            recorder = r;
        } catch (Exception e) {
            r.release();
            output.delete();
            recording = false;
            STATE.postValue(STATE_BUSY);
            ContextCompat.getMainExecutor(this).execute(() -> {
                ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE);
                stopSelf();
            });
        }
    }

    public void pause() {
        if (!recording || paused) return;
        paused = true;
        pausedAt = SystemClock.elapsedRealtime();
        audioThread.execute(() -> {
            MediaRecorder r = recorder;
            if (r != null) {
                try {
                    r.pause();
                } catch (IllegalStateException ignored) {
                }
            }
        });
        STATE.setValue(STATE_PAUSED);
        updateNotification();
    }

    public void resume() {
        if (!recording || !paused) return;
        paused = false;
        pausedTotal += SystemClock.elapsedRealtime() - pausedAt;
        audioThread.execute(() -> {
            MediaRecorder r = recorder;
            if (r != null) {
                try {
                    r.resume();
                } catch (IllegalStateException ignored) {
                }
            }
        });
        STATE.setValue(STATE_RECORDING);
        updateNotification();
    }

    public void stopRecording() {
        if (!recording) {
            stopSelf();
            return;
        }
        final int seconds = (int) (getElapsedMs() / 1000);
        recording = false;
        final File file = output;
        final int course = courseIndex;
        final long id = recordingId;
        audioThread.execute(() -> {
            MediaRecorder r = recorder;
            recorder = null;
            boolean ok = false;
            if (r != null) {
                try {
                    r.stop();
                    ok = true;
                } catch (RuntimeException e) {
                    file.delete();
                }
                r.release();
            }
            if (ok) {
                Course c = Course.ALL.get(course);
                Recording saved = new Recording(id, c.nextTopic(), course, c.lectures + 1, id, seconds,
                        file.getAbsolutePath(), false);
                RecordingRepository.get(this).add(saved);
                UploadWorker.enqueue(this, saved);
            }
        });
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE);
        STATE.setValue(STATE_IDLE);
        stopSelf();
    }

    public boolean isRecording() {
        return recording;
    }

    public boolean isPaused() {
        return paused;
    }

    public long getElapsedMs() {
        if (!recording) return 0;
        long end = paused ? pausedAt : SystemClock.elapsedRealtime();
        return end - startedAt - pausedTotal;
    }

    public int getAmplitude() {
        MediaRecorder r = recorder;
        if (r == null || paused) return 0;
        try {
            return r.getMaxAmplitude();
        } catch (IllegalStateException e) {
            return 0;
        }
    }

    private Notification buildNotification() {
        Course c = Course.ALL.get(courseIndex);
        Intent open = new Intent(this, MainActivity.class)
                .putExtra(MainActivity.EXTRA_TAB, R.id.nav_record)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent openPi = PendingIntent.getActivity(this, 0, open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent stopPi = PendingIntent.getService(this, 1,
                new Intent(this, RecorderService.class).setAction(ACTION_STOP),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        PendingIntent togglePi = PendingIntent.getService(this, 2,
                new Intent(this, RecorderService.class).setAction(ACTION_TOGGLE),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        long elapsed = getElapsedMs();
        return new NotificationCompat.Builder(this, LectureApp.CHANNEL_RECORDING)
                .setSmallIcon(R.drawable.ic_stat_mic)
                .setColor(ContextCompat.getColor(this, R.color.brand_teal))
                .setContentTitle(getString(paused ? R.string.notif_paused_title : R.string.notif_recording_title))
                .setContentText(c.name + " · Lecture " + (c.lectures + 1))
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(!paused)
                .setUsesChronometer(!paused)
                .setWhen(System.currentTimeMillis() - elapsed)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
                .setContentIntent(openPi)
                .addAction(paused ? R.drawable.ic_play : R.drawable.ic_pause,
                        getString(paused ? R.string.action_resume : R.string.action_pause), togglePi)
                .addAction(R.drawable.ic_stop, getString(R.string.action_stop), stopPi)
                .build();
    }

    private void updateNotification() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.notify(NOTIFICATION_ID, buildNotification());
    }

    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }

    @Override
    public boolean onUnbind(Intent intent) {
        return false;
    }

    @Override
    public void onDestroy() {
        if (recording) stopRecording();
        audioThread.shutdown();
        super.onDestroy();
    }
}
