package com.example.smartnutrition.ui.dialogs;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.example.smartnutrition.R;
import com.example.smartnutrition.data.local.Profile;
import com.example.smartnutrition.data.remote.MealPlanResponse;

/**
 * Dialog displaying the AI-generated meal plan.
 */
public class MealPlanDialog extends Dialog {

    private final MealPlanResponse mealPlan;
    private final Profile profile;

    private TextView tvLocalBmr, tvMealPlanContent;
    private Button btnClose;

    public MealPlanDialog(@NonNull Context context,
                          MealPlanResponse mealPlan,
                          Profile profile) {
        super(context);
        this.mealPlan = mealPlan;
        this.profile = profile;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_meal_plan);

        Window window = getWindow();
        if (window != null) {
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            window.setBackgroundDrawableResource(R.drawable.bg_dialog_rounded);
            window.getAttributes().width = getContext().getResources()
                    .getDisplayMetrics().widthPixels - dpToPx(24);
        }

        setCancelable(true);
        setCanceledOnTouchOutside(false);

        tvLocalBmr = findViewById(R.id.tv_local_bmr);
        tvMealPlanContent = findViewById(R.id.tv_meal_plan_content);
        btnClose = findViewById(R.id.btn_close);

        // Show local BMR/TDEE calculation
        double bmr = profile.getBMR();
        double tdee = profile.getTDEE();
        int rec = profile.getRecommendedCalories();
        tvLocalBmr.setText(String.format(
                "📊 基础代谢(BMR): %.0f 千卡 | TDEE: %.0f 千卡\n🎯 推荐摄入: %d 千卡/天",
                bmr, tdee, rec));

        // Show AI meal plan
        tvMealPlanContent.setText(mealPlan.toDisplayString());

        btnClose.setOnClickListener(v -> dismiss());
    }

    private int dpToPx(int dp) {
        float density = getContext().getResources().getDisplayMetrics().density;
        return (int) (dp * density + 0.5f);
    }
}
