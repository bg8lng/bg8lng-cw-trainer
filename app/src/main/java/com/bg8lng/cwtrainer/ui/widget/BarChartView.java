package com.bg8lng.cwtrainer.ui.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.bg8lng.cwtrainer.R;

/** Compact 7-day bar chart used on the statistics screen. */
public class BarChartView extends View {

    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint baselinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    private String[] labels = new String[0];
    private float[] values = new float[0];
    private int highlightIndex = -1;
    private int primaryColor;
    private int secondaryColor;
    private int mutedColor;
    private int outlineColor;

    public BarChartView(Context context) {
        this(context, null);
    }

    public BarChartView(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public BarChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        primaryColor = ContextCompat.getColor(context, R.color.md_primary);
        secondaryColor = ContextCompat.getColor(context, R.color.md_secondary);
        mutedColor = ContextCompat.getColor(context, R.color.md_on_surface_variant);
        outlineColor = ContextCompat.getColor(context, R.color.md_outline_soft);
        barPaint.setStyle(Paint.Style.FILL);
        baselinePaint.setColor(outlineColor);
        baselinePaint.setStrokeWidth(dp(1f));
        labelPaint.setColor(mutedColor);
        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setTextSize(sp(11f));
        valuePaint.setColor(mutedColor);
        valuePaint.setTextAlign(Paint.Align.CENTER);
        valuePaint.setTextSize(sp(10f));
        valuePaint.setTypeface(Typeface.DEFAULT_BOLD);
    }

    public void setData(String[] labels, float[] values, int highlightIndex) {
        this.labels = labels != null ? labels : new String[0];
        this.values = values != null ? values : new float[0];
        this.highlightIndex = highlightIndex;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int n = Math.min(labels.length, values.length);
        if (n == 0) return;

        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;
        float padLeft = dp(2f);
        float padRight = dp(2f);
        float padBottom = sp(20f);
        float padTop = sp(16f);
        float chartTop = padTop;
        float baseY = h - padBottom;
        float chartH = Math.max(1f, baseY - chartTop);
        float slot = (w - padLeft - padRight) / n;
        float max = 0f;
        for (int i = 0; i < n; i++) max = Math.max(max, values[i]);
        if (max <= 0f) max = 1f;
        max = (float) Math.ceil(max);
        if (max < 1f) max = 1f;

        canvas.drawLine(padLeft, baseY, w - padRight, baseY, baselinePaint);
        float barW = Math.min(slot * 0.52f, dp(26f));
        float radius = Math.min(dp(7f), barW / 2f);

        for (int i = 0; i < n; i++) {
            float centerX = padLeft + slot * (i + 0.5f);
            float value = Math.max(0f, values[i]);
            float barH = value <= 0f ? 0f : Math.max(dp(3f), (value / max) * chartH);
            float left = centerX - barW / 2f;
            float top = baseY - barH;
            if (barH > 0f) {
                barPaint.setColor(i == highlightIndex ? secondaryColor : primaryColor);
                barPaint.setAlpha(i == highlightIndex ? 255 : 210);
                rect.set(left, top, left + barW, baseY);
                canvas.drawRoundRect(rect, radius, radius, barPaint);
                if (value > 0f) {
                    int rounded = Math.max(1, Math.round(value));
                    valuePaint.setColor(i == highlightIndex ? secondaryColor : mutedColor);
                    valuePaint.setTypeface(i == highlightIndex ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
                    canvas.drawText(String.valueOf(rounded), centerX, Math.max(sp(10f), top - dp(4f)), valuePaint);
                }
            }
            labelPaint.setColor(i == highlightIndex ? secondaryColor : mutedColor);
            labelPaint.setTypeface(i == highlightIndex ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            canvas.drawText(labels[i], centerX, h - dp(4f), labelPaint);
        }
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    private float sp(float value) {
        return value * getResources().getDisplayMetrics().scaledDensity;
    }
}
