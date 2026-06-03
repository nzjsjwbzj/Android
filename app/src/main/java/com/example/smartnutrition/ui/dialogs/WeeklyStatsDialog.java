package com.example.smartnutrition.ui.dialogs;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;

import androidx.appcompat.app.AlertDialog;

import com.example.smartnutrition.LoginActivity;
import com.example.smartnutrition.R;
import com.example.smartnutrition.data.local.Profile;
import com.example.smartnutrition.data.local.Record;
import com.example.smartnutrition.data.local.WeightRecord;
import com.example.smartnutrition.ui.views.StatsChartView;
import com.example.smartnutrition.ui.views.WeightTrendView;
import com.example.smartnutrition.utils.MealReminderHelper;

import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class WeeklyStatsDialog extends Dialog {

    private final android.app.Activity hostActivity;
    private final List<Record> weekRecords;
    private List<WeightRecord> weekWeights;
    private final Profile profile;
    private final Callbacks callbacks;

    private StatsChartView chart;
    private WeightTrendView weightChart;
    private TextView tvSummary, tvWeekLabel;
    private int weekOffset = 0; // 0=this week, -1=last, +1=next
    private EditText etWeight, etExercise;
    private Button btnToggleReminder;
    private LinearLayout llFrequent;

    public interface Callbacks {
        void onWeightSaved(float weight);
        void onExerciseSaved(int calories);
        void onFrequentFood(String foodName, int calories);
        void onAddFrequentFood();
        List<String> getFrequentFoods();
        List<WeightRecord> getFreshWeights();
    }

    public WeeklyStatsDialog(@NonNull Context context,
                             android.app.Activity hostActivity,
                             List<Record> weekRecords,
                             List<WeightRecord> weekWeights,
                             Profile profile,
                             Callbacks callbacks) {
        super(context);
        this.hostActivity = hostActivity;
        this.weekRecords = weekRecords;
        this.weekWeights = weekWeights;
        this.profile = profile;
        this.callbacks = callbacks;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_weekly_stats);

        Window window = getWindow();
        if (window != null) {
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            window.setBackgroundDrawableResource(R.drawable.bg_dialog_rounded);
            window.getAttributes().width = getContext().getResources()
                    .getDisplayMetrics().widthPixels - dp(24);
        }
        setCancelable(true);
        setCanceledOnTouchOutside(false);

        chart = findViewById(R.id.chart_view);
        weightChart = findViewById(R.id.weight_chart);
        tvSummary = findViewById(R.id.tv_weekly_summary);
        tvWeekLabel = findViewById(R.id.tv_week_label);

        findViewById(R.id.btn_prev_week).setOnClickListener(v -> {
            weekOffset--;
            refreshAll();
        });
        findViewById(R.id.btn_next_week).setOnClickListener(v -> {
            if (weekOffset < 0) { weekOffset++; refreshAll(); }
        });

        refreshAll();
        etWeight = findViewById(R.id.et_today_weight);
        etExercise = findViewById(R.id.et_exercise);
        btnToggleReminder = findViewById(R.id.btn_toggle_reminder);
        llFrequent = findViewById(R.id.ll_frequent_foods);

        refreshFrequentFoods();
        setupButtons();
        refreshAll();
    }

    private long[] getWeekRange() {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.WEEK_OF_YEAR, weekOffset);
        cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0);
        long mon = cal.getTimeInMillis();
        cal.add(Calendar.DAY_OF_MONTH, 7);
        long sun = cal.getTimeInMillis() - 1;
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("M/d", Locale.getDefault());
        String label = sdf.format(new java.util.Date(mon)) + " - " + sdf.format(new java.util.Date(sun));
        if (weekOffset == 0) label = "📊 本周 (" + label + ")";
        else if (weekOffset == -1) label = "📊 上周 (" + label + ")";
        else label = "📊 " + label;
        tvWeekLabel.setText(label);
        return new long[]{mon, sun};
    }

    private void refreshAll() {
        long[] r = getWeekRange();
        final long mon = r[0], sun = r[1];
        final long uid = hostActivity.getSharedPreferences("auth", android.content.Context.MODE_PRIVATE)
                .getLong("currentUserId", -1);
        final int rec = profile.getRecommendedCalories();
        final List<Record> recs = weekRecords;

        new Thread(() -> {
            List<WeightRecord> ww = com.example.smartnutrition.data.local.RecordDatabase
                    .getInstance(getContext()).weightDao().getWeekWeightsSync(uid, mon, sun);
            if (ww == null) ww = new java.util.ArrayList<>();
            final List<WeightRecord> fww = ww;

            int[] cals = new int[7];
            float[] wgts = new float[7];
            Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis(mon);

            int total = 0, days = 0, overDays = 0;
            for (int i = 0; i < 7; i++) {
                long start = cal.getTimeInMillis();
                long end = start + 24L * 60 * 60 * 1000 - 1;
                int dCal = 0;
                for (Record rd : recs) {
                    if (rd.getTimestamp() >= start && rd.getTimestamp() <= end) dCal += rd.getCalories();
                }
                cals[i] = dCal;
                for (WeightRecord w : fww) {
                    if (w.getTimestamp() >= start && w.getTimestamp() <= end) wgts[i] = w.getWeight();
                }
                if (dCal > 0) { total += dCal; days++; }
                if (dCal > rec) overDays++;
                cal.add(Calendar.DAY_OF_MONTH, 1);
            }

            final int[] fcals = cals;
            final float[] fwgts = wgts;
            final int ftotal = total, fdays = days, fover = overDays;

            tvWeekLabel.post(() -> {
                chart.setData(fcals, null, rec);
                weightChart.setWeights(fwgts);
                int avg = fdays > 0 ? ftotal / fdays : 0;
                float lw = 0, fw = 0;
                if (fww.size() >= 2) {
                    fw = fww.get(0).getWeight();
                    lw = fww.get(fww.size() - 1).getWeight();
                }
                StringBuilder sb = new StringBuilder();
                sb.append(String.format(Locale.getDefault(),
                        "记录 %d 天 ｜ 日均 %d 千卡 ｜ 超标 %d 天", fdays, avg, fover));
                if (lw > 0 && fw > 0) {
                    sb.append(String.format(Locale.getDefault(),
                            " ｜ 体重 %.1fkg (%+.1f)", lw, lw - fw));
                }
                tvSummary.setText(sb.toString());
                weekWeights = fww;
            });
        }).start();
    }

    private void refreshFrequentFoods() {
        llFrequent.removeAllViews();
        List<String> foods = callbacks.getFrequentFoods();
        for (String food : foods) {
            String[] parts = food.split("\\|");
            String name = parts[0];
            String cal = parts.length > 1 ? parts[1] : "200";
            Button btn = new Button(getContext());
            btn.setText(name + " " + cal + "千卡");
            btn.setTextSize(11);
            btn.setTextColor(0xFFFFFFFF);
            btn.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF66BB6A));
            btn.setPadding(dp(10), dp(4), dp(10), dp(4));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, dp(6), 0);
            btn.setLayoutParams(lp);
            btn.setOnClickListener(v -> {
                callbacks.onFrequentFood(name, Integer.parseInt(cal));
                dismiss();
            });
            llFrequent.addView(btn);
        }
    }

    private void setupButtons() {
        findViewById(R.id.btn_save_weight).setOnClickListener(v -> {
            try {
                float w = Float.parseFloat(etWeight.getText().toString().trim());
                callbacks.onWeightSaved(w);
                Toast.makeText(getContext(), "体重已记录", Toast.LENGTH_SHORT).show();
                etWeight.setText("");
                etWeight.postDelayed(() -> refreshAll(), 300);
            } catch (NumberFormatException e) {
                Toast.makeText(getContext(), "请输入有效体重", Toast.LENGTH_SHORT).show();
            }
        });

        findViewById(R.id.btn_save_exercise).setOnClickListener(v -> {
            try {
                int cal = Integer.parseInt(etExercise.getText().toString().trim());
                callbacks.onExerciseSaved(cal);
                Toast.makeText(getContext(), "运动已记录", Toast.LENGTH_SHORT).show();
                dismiss();
            } catch (NumberFormatException e) {
                Toast.makeText(getContext(), "请输入有效数字", Toast.LENGTH_SHORT).show();
            }
        });

        // Reminder toggle
        boolean enabled = MealReminderHelper.isEnabled(getContext());
        updateReminderBtn(enabled);
        btnToggleReminder.setOnClickListener(v -> {
            boolean newState = !MealReminderHelper.isEnabled(getContext());
            MealReminderHelper.setEnabled(getContext(), newState);
            updateReminderBtn(newState);
            Toast.makeText(getContext(),
                    newState ? "三餐提醒已开启" : "三餐提醒已关闭", Toast.LENGTH_SHORT).show();
        });

        findViewById(R.id.btn_add_frequent).setOnClickListener(v -> {
            callbacks.onAddFrequentFood();
            dismiss();
        });

        // Share
        findViewById(R.id.btn_share).setOnClickListener(v -> {
            String text = tvSummary.getText().toString() + "\n—— 智能营养师";
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("text/plain");
            share.putExtra(Intent.EXTRA_TEXT, text);
            getContext().startActivity(Intent.createChooser(share, "分享日报"));
        });

        findViewById(R.id.btn_logout).setOnClickListener(v -> {
            new AlertDialog.Builder(getContext())
                    .setTitle("退出登录")
                    .setMessage("确定要退出登录吗？\n饮食数据不会被删除。")
                    .setPositiveButton("退出", (d, w) -> {
                        dismiss();
                        LoginActivity.logout(hostActivity);
                    })
                    .setNegativeButton("取消", null)
                    .show();
        });

        findViewById(R.id.btn_close_stats).setOnClickListener(v -> dismiss());
    }

    private void updateReminderBtn(boolean enabled) {
        btnToggleReminder.setText(enabled ? "🔔 关闭提醒" : "🔔 开启提醒");
    }

    private int dp(float v) {
        return (int)(v * getContext().getResources().getDisplayMetrics().density + 0.5f);
    }
}
