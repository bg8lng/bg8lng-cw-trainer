package com.bg8lng.cwtrainer.ui.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.bg8lng.cwtrainer.R;

/**
 * A light-weight "CW signal" illustration. While audio is playing the bars
 * animate like an audio waveform; otherwise they rest in a calm static shape.
 */
public class MorseWaveView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean active;
    private long lastFrameMs;
    private float phase;
    private int primaryColor;

    public MorseWaveView(Context context) {
        this(context, null);
        init(context);
    }

    public MorseWaveView(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
        init(context);
    }

    public MorseWaveView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        primaryColor = ContextCompat.getColor(context, R.color.md_primary);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(dp(3.2f));
    }

    public void setActive(boolean active) {
        if (this.active == active) return;
        this.active = active;
        lastFrameMs = SystemClock.uptimeMillis();
        phase = 0f;
        invalidate();
    }

    public boolean isActive() {
        return active;
    }

    @Override
    protected void onDetachedFromWindow() {
        active = false;
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        if (active) {
            long now = SystemClock.uptimeMillis();
            long dt = Math.min(80, now - lastFrameMs);
            lastFrameMs = now;
            phase += dt * 0.012f;
            postInvalidateOnAnimation();
        }

        float padX = dp(4f);
        float gap = dp(5.0f);
        float stroke = Math.max(dp(2.4f), paint.getStrokeWidth());
        paint.setStrokeWidth(stroke);
        float usable = Math.max(1f, w - padX * 2);
        int bars = Math.max(3, (int) ((usable + gap) / (stroke + gap)));
        float step = usable / bars;
        float centerY = h / 2f;
        float maxHalf = h * 0.42f;

        for (int i = 0; i < bars; i++) {
            float t = bars == 1 ? 0.5f : i / (float) (bars - 1);
            float x = padX + step * (i + 0.5f);
            float envelope = (float) Math.sin(Math.PI * t);
            envelope = (float) Math.pow(Math.max(0f, envelope), 0.7);
            float amplitude;
            if (active) {
                float a = (float) Math.abs(Math.sin(t * Math.PI * 4.4 + phase));
                float b = 0.45f + 0.55f * (float) Math.abs(Math.sin(t * Math.PI * 7.0 - phase * 0.7f));
                amplitude = envelope * (0.25f + 0.75f * a * b) * 0.95f;
            } else {
                float a = (float) Math.abs(Math.sin(t * Math.PI * 3.0));
                amplitude = envelope * (0.28f + 0.48f * a);
            }
            float half = Math.max(stroke / 2f, maxHalf * amplitude);
            int alpha = (int) (90 + 165 * envelope);
            paint.setColor(Color.argb(alpha, Color.red(primaryColor), Color.green(primaryColor), Color.blue(primaryColor)));
            canvas.drawLine(x, centerY - half, x, centerY + half, paint);
        }
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }
}
