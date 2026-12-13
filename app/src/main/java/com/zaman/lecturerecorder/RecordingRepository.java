package com.zaman.lecturerecorder;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.MediaMetadataRetriever;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class RecordingRepository {

    private static volatile RecordingRepository instance;

    private final Context app;
    private final SharedPreferences prefs;
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final MutableLiveData<List<Recording>> recordings = new MutableLiveData<>();
    private final List<Recording> data = new ArrayList<>();

    private RecordingRepository(Context context) {
        app = context.getApplicationContext();
        prefs = app.getSharedPreferences("recordings", Context.MODE_PRIVATE);
    }

    public static RecordingRepository get(Context context) {
        if (instance == null) {
            synchronized (RecordingRepository.class) {
                if (instance == null) instance = new RecordingRepository(context);
            }
        }
        return instance;
    }

    public LiveData<List<Recording>> getRecordings() {
        return recordings;
    }

    public static File recordingsDir(Context context) {
        File dir = new File(context.getFilesDir(), "recordings");
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    public static File cloudDir(Context context) {
        File dir = new File(context.getFilesDir(), "cloud");
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    public void load() {
        io.execute(() -> {
            List<Recording> list = new ArrayList<>(scanFiles());
            list.addAll(buildSamples());
            List<Recording> visible = new ArrayList<>();
            for (Recording r : list) {
                if (prefs.getBoolean("deleted_" + r.id, false)) continue;
                String title = prefs.getString("title_" + r.id, null);
                boolean uploaded = r.uploaded || prefs.getBoolean("uploaded_" + r.id, false);
                Recording shown = title != null ? r.withTitle(title) : r;
                visible.add(uploaded ? shown.withUploaded(true) : shown);
            }
            synchronized (data) {
                data.clear();
                data.addAll(visible);
            }
            publish();
        });
    }

    private List<Recording> scanFiles() {
        List<Recording> list = new ArrayList<>();
        File[] files = recordingsDir(app).listFiles();
        if (files == null) return list;
        Arrays.sort(files, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
        File cloud = cloudDir(app);
        for (File f : files) {
            String[] parts = f.getName().replace(".m4a", "").split("_");
            if (parts.length < 3) continue;
            long id = Long.parseLong(parts[1]);
            int course = Integer.parseInt(parts[2]);
            list.add(new Recording(id, defaultTitle(course, id), course, Course.ALL.get(course).lectures + 1,
                    id, readDuration(f), f.getAbsolutePath(), new File(cloud, f.getName()).exists()));
        }
        return list;
    }

    private int readDuration(File f) {
        MediaMetadataRetriever mmr = new MediaMetadataRetriever();
        try {
            mmr.setDataSource(f.getAbsolutePath());
            String ms = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
            return ms == null ? 0 : (int) (Long.parseLong(ms) / 1000);
        } catch (RuntimeException e) {
            return 0;
        } finally {
            try {
                mmr.release();
            } catch (Exception ignored) {
            }
        }
    }

    public static String defaultTitle(int course, long time) {
        return Course.ALL.get(course).nextTopic();
    }

    private List<Recording> buildSamples() {
        List<Recording> list = new ArrayList<>();
        int[] left = new int[Course.ALL.size()];
        int total = 0;
        for (int i = 0; i < left.length; i++) {
            left[i] = Course.ALL.get(i).lectures;
            total += left[i];
        }
        Random random = new Random(42);
        Calendar day = Calendar.getInstance();
        day.set(Calendar.HOUR_OF_DAY, 8);
        day.set(Calendar.MINUTE, 30);
        day.set(Calendar.SECOND, 0);
        day.set(Calendar.MILLISECOND, 0);
        int slot = 2;
        for (int n = 0; n < total; n++) {
            int pick = random.nextInt(total - n);
            int course = 0;
            for (int i = 0; i < left.length; i++) {
                if (pick < left[i]) {
                    course = i;
                    break;
                }
                pick -= left[i];
            }
            int lecture = left[course];
            left[course]--;
            Course c = Course.ALL.get(course);
            String topic = c.topics[(lecture - 1) % c.topics.length];
            if (slot == 2) {
                day.add(Calendar.DAY_OF_YEAR, -1);
                while (day.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY
                        || day.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) {
                    day.add(Calendar.DAY_OF_YEAR, -1);
                }
                slot = 0;
            }
            long when = day.getTimeInMillis() + (1 - slot) * 2L * 60 * 60 * 1000;
            slot++;
            int minutes = 60 + random.nextInt(31);
            list.add(new Recording(n + 1, topic, course, lecture, when, minutes * 60, null, n >= 2));
        }
        return list;
    }

    private void publish() {
        List<Recording> snapshot;
        synchronized (data) {
            snapshot = new ArrayList<>(data);
        }
        recordings.postValue(snapshot);
    }

    public Recording find(long id) {
        synchronized (data) {
            for (Recording r : data) if (r.id == id) return r;
        }
        return null;
    }

    public Recording latest() {
        synchronized (data) {
            return data.isEmpty() ? null : data.get(0);
        }
    }

    public void add(Recording r) {
        synchronized (data) {
            data.add(0, r);
        }
        publish();
    }

    public void rename(long id, String title) {
        synchronized (data) {
            for (int i = 0; i < data.size(); i++) {
                if (data.get(i).id == id) {
                    data.set(i, data.get(i).withTitle(title));
                    break;
                }
            }
        }
        prefs.edit().putString("title_" + id, title).apply();
        publish();
    }

    public int delete(long id) {
        int index = -1;
        synchronized (data) {
            for (int i = 0; i < data.size(); i++) {
                if (data.get(i).id == id) {
                    index = i;
                    data.remove(i);
                    break;
                }
            }
        }
        prefs.edit().putBoolean("deleted_" + id, true).apply();
        publish();
        return index;
    }

    public void restore(int index, Recording r) {
        synchronized (data) {
            data.add(Math.max(0, Math.min(index, data.size())), r);
        }
        prefs.edit().remove("deleted_" + r.id).apply();
        publish();
    }

    public void purge(Recording r) {
        if (r.filePath == null) return;
        io.execute(() -> {
            new File(r.filePath).delete();
            new File(cloudDir(app), new File(r.filePath).getName()).delete();
        });
    }

    public void markUploaded(long id) {
        boolean changed = false;
        synchronized (data) {
            for (int i = 0; i < data.size(); i++) {
                Recording r = data.get(i);
                if (r.id == id && !r.uploaded) {
                    data.set(i, r.withUploaded(true));
                    changed = true;
                    break;
                }
            }
        }
        if (changed) {
            prefs.edit().putBoolean("uploaded_" + id, true).apply();
            publish();
        }
    }
}
