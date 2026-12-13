package com.zaman.lecturerecorder;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import com.google.android.material.color.MaterialColors;

public class WaveformView extends View {

    private static final int BARS = 40;

    private final float[] levels = new float[BARS];
    private final Paint active = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint idle = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private int head;
    private boolean live;

    public WaveformView(Context context, AttributeSet attrs) {
        super(context, attrs);
        active.setColor(MaterialColors.getColor(this, androidx.appcompat.R.attr.colorPrimary));
        idle.setColor(MaterialColors.getColor(this, com.google.android.material.R.attr.colorOutlineVariant));
        setContentDescription("Audio level");
    }

    public void push(float level) {
        levels[head] = Math.max(0f, Math.min(1f, level));
        head = (head + 1) % BARS;
        live = true;
        invalidate();
    }

    public void setLive(boolean value) {
        live = value;
        invalidate();
    }

    public void clear() {
        for (int i = 0; i < BARS; i++) levels[i] = 0f;
        head = 0;
        live = false;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        float slot = w / BARS;
        float bar = slot * 0.55f;
        float min = bar;
        for (int i = 0; i < BARS; i++) {
            float level = levels[(head + i) % BARS];
            float barHeight = Math.max(min, level * h);
            float left = i * slot + (slot - bar) / 2f;
            rect.set(left, (h - barHeight) / 2f, left + bar, (h + barHeight) / 2f);
            canvas.drawRoundRect(rect, bar / 2f, bar / 2f, live && level > 0.02f ? active : idle);
        }
    }
}
