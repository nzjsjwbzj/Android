package com.example.smartnutrition.ui.views;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

/**
 * Dedicated weight trend line chart — shows weight change over days.
 */
public class WeightTrendView extends View {

    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final String[] labels = {"一","二","三","四","五","六","日"};
    private float[] weights = new float[7];

    private int chartLeft, chartRight, chartTop, chartBottom;
    private float minW = 50, maxW = 70;

    public WeightTrendView(Context context, AttributeSet attrs) {
        super(context, attrs);
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(dp(3));
        linePaint.setColor(0xFFE91E63);  // pink

        dotPaint.setStyle(Paint.Style.FILL);
        dotPaint.setColor(0xFFE91E63);

        textPaint.setTextSize(dp(11));
        textPaint.setColor(0xFF757575);
        textPaint.setTextAlign(Paint.Align.CENTER);

        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(1);
        gridPaint.setColor(0xFFE0E0E0);
    }

    public void setWeights(float[] weights) {
        this.weights = weights != null ? weights : new float[7];
        minW = Float.MAX_VALUE;
        maxW = Float.MIN_VALUE;
        for (float w : this.weights) {
            if (w > 0) {
                minW = Math.min(minW, w);
                maxW = Math.max(maxW, w);
            }
        }
        if (minW == Float.MAX_VALUE) { minW = 50; maxW = 70; }
        float range = maxW - minW;
        if (range < 2) range = 2;
        minW -= range * 0.3f;
        maxW += range * 0.3f;
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        chartLeft = dp(44);
        chartRight = w - dp(16);
        chartTop = dp(16);
        chartBottom = h - dp(32);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (chartBottom <= chartTop) return;

        // Check if any weight data exists
        boolean hasData = false;
        for (float w : weights) { if (w > 0) { hasData = true; break; } }
        if (!hasData) {
            textPaint.setColor(0xFFBDBDBD);
            textPaint.setTextSize(dp(14));
            textPaint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText("暂无体重数据，请先记录", (chartLeft + chartRight) / 2f,
                    (chartTop + chartBottom) / 2f, textPaint);
            return;
        }

        float chartH = chartBottom - chartTop;
        float wRange = maxW - minW;
        float barW = (chartRight - chartLeft) / 7f;

        // Grid lines
        for (int i = 0; i <= 4; i++) {
            float y = chartTop + (chartH * i / 4f);
            canvas.drawLine(chartLeft, y, chartRight, y, gridPaint);
            float val = maxW - (wRange * i / 4f);
            textPaint.setColor(0xFF9E9E9E);
            textPaint.setTextAlign(Paint.Align.RIGHT);
            canvas.drawText(String.format("%.1f", val), chartLeft - dp(4), y + dp(4), textPaint);
        }

        // Weight line
        Path path = new Path();
        boolean first = true;
        float px = 0, py = 0;

        for (int i = 0; i < 7; i++) {
            float cx = chartLeft + barW * i + barW / 2;
            float cy = chartBottom - ((weights[i] - minW) / wRange) * chartH;

            if (weights[i] > 0) {
                if (first) { path.moveTo(cx, cy); first = false; px = cx; py = cy; }
                else {
                    // Smooth curve
                    float midX = (px + cx) / 2;
                    path.cubicTo(midX, py, midX, cy, cx, cy);
                    px = cx; py = cy;
                }
                // Data point dot
                canvas.drawCircle(cx, cy, dp(5), dotPaint);

                // Weight value
                textPaint.setColor(0xFFE91E63);
                textPaint.setTextAlign(Paint.Align.CENTER);
                canvas.drawText(String.format("%.1f", weights[i]), cx, cy - dp(12), textPaint);
            }

            // Day label
            textPaint.setColor(0xFF757575);
            canvas.drawText(labels[i], cx, chartBottom + dp(14), textPaint);
        }

        // Draw the line on top
        canvas.drawPath(path, linePaint);

        // Title
        textPaint.setColor(0xFFE91E63);
        textPaint.setTextAlign(Paint.Align.LEFT);
        canvas.drawText("━ 体重趋势 (kg)", chartLeft, chartTop - dp(2), textPaint);
    }

    private int dp(float v) {
        return (int)(v * getResources().getDisplayMetrics().density + 0.5f);
    }
}
