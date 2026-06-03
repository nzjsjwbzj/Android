package com.example.smartnutrition.ui.dialogs;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.example.smartnutrition.R;
import com.example.smartnutrition.data.local.Record;
import com.example.smartnutrition.data.remote.NutritionInfo;

/**
 * Custom dialog shown after successful food recognition.
 * Displays food name, calories, analysis, advice and allows the user
 * to adjust calories/weight and select meal type before saving.
 */
public class RecognitionResultDialog extends Dialog {

    private final NutritionInfo nutritionInfo;
    private final OnSaveListener saveListener;

    private TextView tvFoodName, tvAnalysis, tvAdvice;
    private EditText etCalories, etWeight;
    private RadioGroup rgMealType;
    private Button btnSave, btnCancel;

    public interface OnSaveListener {
        void onSave(Record record);
    }

    public RecognitionResultDialog(@NonNull Context context,
                                   NutritionInfo nutritionInfo,
                                   OnSaveListener saveListener) {
        super(context);
        this.nutritionInfo = nutritionInfo;
        this.saveListener = saveListener;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_recognition_result);

        // --- Make dialog full-width with side margins ---
        Window window = getWindow();
        if (window != null) {
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            window.setBackgroundDrawableResource(R.drawable.bg_dialog_rounded);
            // Add side margins via window attributes
            window.getAttributes().width = getContext().getResources()
                    .getDisplayMetrics().widthPixels - dpToPx(32);
        }

        setCancelable(false);
        setCanceledOnTouchOutside(false);

        initViews();
        populateData();
        setupListeners();
    }

    private void initViews() {
        tvFoodName = findViewById(R.id.tv_food_name);
        tvAnalysis = findViewById(R.id.tv_analysis);
        tvAdvice = findViewById(R.id.tv_advice);
        etCalories = findViewById(R.id.et_calories);
        etWeight = findViewById(R.id.et_weight);
        rgMealType = findViewById(R.id.rg_meal_type);
        btnSave = findViewById(R.id.btn_save);
        btnCancel = findViewById(R.id.btn_cancel);
    }

    private void populateData() {
        tvFoodName.setText(nutritionInfo.getFoodName());
        etCalories.setText(String.valueOf(nutritionInfo.getCalories()));

        if (nutritionInfo.getAnalysis() != null && !nutritionInfo.getAnalysis().isEmpty()) {
            tvAnalysis.setText("📊 分析: " + nutritionInfo.getAnalysis());
            tvAnalysis.setVisibility(View.VISIBLE);
        } else {
            tvAnalysis.setVisibility(View.GONE);
        }

        if (nutritionInfo.getAdvice() != null && !nutritionInfo.getAdvice().isEmpty()) {
            tvAdvice.setText("💡 建议: " + nutritionInfo.getAdvice());
            tvAdvice.setVisibility(View.VISIBLE);
        } else {
            tvAdvice.setVisibility(View.GONE);
        }
    }

    private void setupListeners() {
        btnCancel.setOnClickListener(v -> dismiss());
        btnSave.setOnClickListener(v -> {
            Record record = buildRecord();
            if (record != null && saveListener != null) {
                saveListener.onSave(record);
                dismiss();
            }
        });
    }

    private Record buildRecord() {
        String foodName = nutritionInfo.getFoodName();

        int calories;
        try {
            calories = Integer.parseInt(etCalories.getText().toString().trim());
        } catch (NumberFormatException e) {
            calories = nutritionInfo.getCalories();
        }

        int weight = 0;
        try {
            String weightStr = etWeight.getText().toString().trim();
            if (!weightStr.isEmpty()) {
                weight = Integer.parseInt(weightStr);
            }
        } catch (NumberFormatException ignored) {}

        String mealType = "午餐";
        int selectedId = rgMealType.getCheckedRadioButtonId();
        if (selectedId == R.id.rb_breakfast) {
            mealType = "早餐";
        } else if (selectedId == R.id.rb_lunch) {
            mealType = "午餐";
        } else if (selectedId == R.id.rb_dinner) {
            mealType = "晚餐";
        } else if (selectedId == R.id.rb_snack) {
            mealType = "加餐";
        }

        String unit = nutritionInfo.getUnit() != null ? nutritionInfo.getUnit() : "千卡";

        Record record = new Record();
        record.setFoodName(foodName);
        record.setCalories(calories);
        record.setUnit(unit);
        record.setWeight(weight);
        record.setAnalysis(nutritionInfo.getAnalysis());
        record.setAdvice(nutritionInfo.getAdvice());
        record.setMealType(mealType);
        record.setTimestamp(System.currentTimeMillis());

        return record;
    }

    private int dpToPx(int dp) {
        float density = getContext().getResources().getDisplayMetrics().density;
        return (int) (dp * density + 0.5f);
    }
}
