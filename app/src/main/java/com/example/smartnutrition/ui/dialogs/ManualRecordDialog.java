package com.example.smartnutrition.ui.dialogs;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.example.smartnutrition.R;
import com.example.smartnutrition.data.local.Record;

/**
 * Custom dialog for manually entering a food record.
 */
public class ManualRecordDialog extends Dialog {

    private final OnSaveListener saveListener;

    private EditText etFoodName, etCalories, etWeight, etAnalysis, etAdvice;
    private RadioGroup rgMealType;
    private Button btnSave, btnCancel;

    public interface OnSaveListener {
        void onSave(Record record);
    }

    public ManualRecordDialog(@NonNull Context context, OnSaveListener saveListener) {
        super(context);
        this.saveListener = saveListener;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_manual_record);

        // --- Make dialog full-width with side margins ---
        Window window = getWindow();
        if (window != null) {
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            window.setBackgroundDrawableResource(R.drawable.bg_dialog_rounded);
            window.getAttributes().width = getContext().getResources()
                    .getDisplayMetrics().widthPixels - dpToPx(32);
        }

        setCancelable(true);
        setCanceledOnTouchOutside(false);

        initViews();
        setupListeners();
    }

    private void initViews() {
        etFoodName = findViewById(R.id.et_food_name);
        etCalories = findViewById(R.id.et_calories);
        etWeight = findViewById(R.id.et_weight);
        etAnalysis = findViewById(R.id.et_analysis);
        etAdvice = findViewById(R.id.et_advice);
        rgMealType = findViewById(R.id.rg_meal_type);
        btnSave = findViewById(R.id.btn_save);
        btnCancel = findViewById(R.id.btn_cancel);
    }

    private void setupListeners() {
        btnCancel.setOnClickListener(v -> dismiss());
        btnSave.setOnClickListener(v -> {
            Record record = buildRecord();
            if (record != null) {
                saveListener.onSave(record);
                dismiss();
            }
        });
    }

    private Record buildRecord() {
        String foodName = etFoodName.getText().toString().trim();
        if (foodName.isEmpty()) {
            Toast.makeText(getContext(), "请输入食物名称", Toast.LENGTH_SHORT).show();
            return null;
        }

        String caloriesStr = etCalories.getText().toString().trim();
        if (caloriesStr.isEmpty()) {
            Toast.makeText(getContext(), "请输入卡路里", Toast.LENGTH_SHORT).show();
            return null;
        }

        int calories;
        try {
            calories = Integer.parseInt(caloriesStr);
        } catch (NumberFormatException e) {
            Toast.makeText(getContext(), "卡路里格式不正确", Toast.LENGTH_SHORT).show();
            return null;
        }

        int weight = 0;
        try {
            String weightStr = etWeight.getText().toString().trim();
            if (!weightStr.isEmpty()) {
                weight = Integer.parseInt(weightStr);
            }
        } catch (NumberFormatException ignored) {}

        String analysis = etAnalysis.getText().toString().trim();
        String advice = etAdvice.getText().toString().trim();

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

        Record record = new Record();
        record.setFoodName(foodName);
        record.setCalories(calories);
        record.setUnit("千卡");
        record.setWeight(weight);
        record.setAnalysis(analysis.isEmpty() ? null : analysis);
        record.setAdvice(advice.isEmpty() ? null : advice);
        record.setMealType(mealType);
        record.setTimestamp(System.currentTimeMillis());

        return record;
    }

    private int dpToPx(int dp) {
        float density = getContext().getResources().getDisplayMetrics().density;
        return (int) (dp * density + 0.5f);
    }
}
