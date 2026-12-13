package com.zaman.lecturerecorder;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public class CourseAdapter extends ListAdapter<CourseAdapter.CourseItem, CourseAdapter.CourseViewHolder> {

    public static final class CourseItem {
        final int index;
        final int count;
        final boolean allUploaded;

        public CourseItem(int index, int count, boolean allUploaded) {
            this.index = index;
            this.count = count;
            this.allUploaded = allUploaded;
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof CourseItem)) return false;
            CourseItem c = (CourseItem) o;
            return index == c.index && count == c.count && allUploaded == c.allUploaded;
        }

        @Override
        public int hashCode() {
            return Objects.hash(index, count, allUploaded);
        }
    }

    public interface OnCourseClickListener {
        void onCourseClick(int courseIndex);
    }

    private static final DiffUtil.ItemCallback<CourseItem> DIFF = new DiffUtil.ItemCallback<CourseItem>() {
        @Override
        public boolean areItemsTheSame(@NonNull CourseItem a, @NonNull CourseItem b) {
            return a.index == b.index;
        }

        @Override
        public boolean areContentsTheSame(@NonNull CourseItem a, @NonNull CourseItem b) {
            return a.equals(b);
        }
    };

    private final OnCourseClickListener listener;
    private final Map<Integer, BitmapDrawable> photos = new HashMap<>();
    private boolean showAbout;

    public CourseAdapter(OnCourseClickListener listener) {
        super(DIFF);
        this.listener = listener;
    }

    public void setShowAbout(boolean value) {
        showAbout = value;
        notifyItemRangeChanged(0, getItemCount());
    }

    @NonNull
    @Override
    public CourseViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_course, parent, false);
        return new CourseViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull CourseViewHolder holder, int position) {
        CourseItem item = getItem(position);
        Course c = Course.ALL.get(item.index);
        holder.title.setText(c.name);
        holder.count.setText(String.format(Locale.US, "%d recordings", item.count));
        holder.about.setText(c.about);
        holder.about.setVisibility(showAbout ? View.VISIBLE : View.GONE);
        holder.uploaded.setVisibility(item.allUploaded ? View.VISIBLE : View.GONE);
        holder.photo.setImageDrawable(photoFor(holder.itemView.getResources(), item.index, c.shortName));
    }

    private BitmapDrawable photoFor(Resources res, int index, String initials) {
        BitmapDrawable cached = photos.get(index);
        if (cached != null) return cached;
        int size = (int) (56 * res.getDisplayMetrics().density);
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(Color.argb(235, 255, 255, 255));
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint);
        paint.setColor(Color.rgb(0, 0x6A, 0x6A));
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTypeface(Typeface.DEFAULT_BOLD);
        paint.setTextSize(size * (initials.length() > 2 ? 0.30f : 0.38f));
        float y = size / 2f - (paint.descent() + paint.ascent()) / 2f;
        canvas.drawText(initials, size / 2f, y, paint);
        BitmapDrawable drawable = new BitmapDrawable(res, bitmap);
        photos.put(index, drawable);
        return drawable;
    }

    public class CourseViewHolder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView count;
        final TextView about;
        final ImageView uploaded;
        final ImageView photo;

        CourseViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.course_title);
            count = itemView.findViewById(R.id.course_count);
            about = itemView.findViewById(R.id.course_about);
            uploaded = itemView.findViewById(R.id.course_uploaded);
            photo = itemView.findViewById(R.id.course_lecturer);
            itemView.setOnClickListener(v -> {
                int position = getBindingAdapterPosition();
                if (position != RecyclerView.NO_POSITION) listener.onCourseClick(getItem(position).index);
            });
        }
    }
}
