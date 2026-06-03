package com.example.smartnutrition.ui.views;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import java.util.List;

/**
 * Custom view that draws a weekly bar chart (calories) with
 * optional weight trend line and recommended-calorie reference line.
 */
public class StatsChartView extends View {

    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint weightLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final String[] labels = {"一","二","三","四","五","六","日"};
    private int[] calories = new int[7];       // daily calories
    private float[] weights = null;             // daily weights (optional)
    private int recommendedCal = 2000;
    private int maxCal = 2500;

    private int chartTop, chartBottom, chartLeft, chartRight;
    private final int barGap = 8;

    public StatsChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
        barPaint.setStyle(Paint.Style.FILL);
        textPaint.setTextSize(dp(11));
        textPaint.setColor(0xFF757575);
        textPaint.setTextAlign(Paint.Align.CENTER);
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(dp(2));
        weightLinePaint.setStyle(Paint.Style.STROKE);
        weightLinePaint.setStrokeWidth(dp(2.5f));
        weightLinePaint.setColor(0xFFE91E63);
    }

    public void setData(int[] dailyCalories, float[] dailyWeights, int recommendedCal) {
        this.calories = dailyCalories != null ? dailyCalories : new int[7];
        this.weights = dailyWeights;
        this.recommendedCal = recommendedCal;
        this.maxCal = recommendedCal;
        for (int c : this.calories) maxCal = Math.max(maxCal, c);
        maxCal = (int)(maxCal * 1.2f) + 100;
        if (maxCal < 1000) maxCal = 2500;
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        chartLeft = dp(40);
        chartRight = w - dp(16);
        chartTop = dp(16);
        chartBottom = h - dp(36);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (chartBottom <= chartTop) return;

        int chartH = chartBottom - chartTop;
        int barW = (chartRight - chartLeft - barGap * 8) / 7;

        // Draw recommended line
        float recY = chartBottom - (recommendedCal / (float) maxCal) * chartH;
        linePaint.setColor(0xFF4CAF50);
        canvas.drawLine(chartLeft, recY, chartRight, recY, linePaint);
        textPaint.setColor(0xFF4CAF50);
        canvas.drawText("推荐 " + recommendedCal, chartRight - dp(40), recY - dp(4), textPaint);

        // Draw bars
        for (int i = 0; i < 7; i++) {
            float barH = (calories[i] / (float) maxCal) * chartH;
            float x = chartLeft + barGap + i * (barW + barGap);
            float y = chartBottom - barH;

            // Bar color
            if (calories[i] > recommendedCal) barPaint.setColor(0xFFEF5350);
            else if (calories[i] > 0) barPaint.setColor(0xFF66BB6A);
            else barPaint.setColor(0xFFE0E0E0);

            canvas.drawRoundRect(x, y, x + barW, chartBottom, dp(4), dp(4), barPaint);

            // Calorie text on top
            if (calories[i] > 0) {
                textPaint.setColor(0xFF424242);
                canvas.drawText(String.valueOf(calories[i]), x + barW / 2, y - dp(4), textPaint);
            }

            // Day label
            textPaint.setColor(0xFF757575);
            canvas.drawText(labels[i], x + barW / 2, chartBottom + dp(14), textPaint);
        }

        // Weight trend line
        if (weights != null && weights.length == 7) {
            float minW = Float.MAX_VALUE, maxW = Float.MIN_VALUE;
            for (float w : weights) { if (w > 0) { minW = Math.min(minW, w); maxW = Math.max(maxW, w); } }
            if (minW < Float.MAX_VALUE) {
                float wRange = maxW - minW;
                if (wRange < 1) wRange = 5;
                Path path = new Path();
                boolean first = true;
                for (int i = 0; i < 7; i++) {
                    if (weights[i] <= 0) continue;
                    float wx = chartLeft + barGap + i * (barW + barGap) + barW / 2;
                    float wy = chartBottom - dp(10) - ((weights[i] - minW) / wRange) * chartH * 0.4f;
                    if (first) { path.moveTo(wx, wy); first = false; }
                    else path.lineTo(wx, wy);
                }
                canvas.drawPath(path, weightLinePaint);
                // Weight label
                textPaint.setColor(0xFFE91E63);
                for (int i = 0; i < 7; i++) {
                    if (weights[i] <= 0) continue;
                    float wx = chartLeft + barGap + i * (barW + barGap) + barW / 2;
                    float wy = chartBottom - dp(10) - ((weights[i] - minW) / wRange) * chartH * 0.4f;
                    canvas.drawText(weights[i] + "kg", wx, wy - dp(8), textPaint);
                }
                // Legend
                textPaint.setColor(0xFFE91E63);
                canvas.drawText("━ 体重", chartLeft, chartTop + dp(8), textPaint);
            }
        }
    }

    private int dp(float v) {
        return (int)(v * getResources().getDisplayMetrics().density + 0.5f);
    }
}
