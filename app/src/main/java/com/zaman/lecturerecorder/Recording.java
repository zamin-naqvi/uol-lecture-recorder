package com.zaman.lecturerecorder;

import java.util.Objects;

public final class Recording {
    public final long id;
    public final String title;
    public final int courseIndex;
    public final int lectureNumber;
    public final long dateMillis;
    public final int durationSec;
    public final String filePath;
    public final boolean uploaded;

    public Recording(long id, String title, int courseIndex, int lectureNumber, long dateMillis,
                     int durationSec, String filePath, boolean uploaded) {
        this.id = id;
        this.title = title;
        this.courseIndex = courseIndex;
        this.lectureNumber = lectureNumber;
        this.dateMillis = dateMillis;
        this.durationSec = durationSec;
        this.filePath = filePath;
        this.uploaded = uploaded;
    }

    public Course course() {
        return Course.ALL.get(courseIndex);
    }

    public Recording withTitle(String newTitle) {
        return new Recording(id, newTitle, courseIndex, lectureNumber, dateMillis, durationSec, filePath, uploaded);
    }

    public Recording withUploaded(boolean value) {
        return new Recording(id, title, courseIndex, lectureNumber, dateMillis, durationSec, filePath, value);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Recording)) return false;
        Recording r = (Recording) o;
        return id == r.id && courseIndex == r.courseIndex && lectureNumber == r.lectureNumber
                && dateMillis == r.dateMillis && durationSec == r.durationSec && uploaded == r.uploaded
                && Objects.equals(title, r.title) && Objects.equals(filePath, r.filePath);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, title, courseIndex, lectureNumber, dateMillis, durationSec, filePath, uploaded);
    }
}
