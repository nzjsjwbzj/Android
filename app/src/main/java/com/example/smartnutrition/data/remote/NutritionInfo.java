package com.example.smartnutrition.data.remote;

import com.google.gson.annotations.SerializedName;

/**
 * Nutrition information parsed from the Dify workflow result.
 * Maps to: food_name, calories, unit, analysis, advice
 */
public class NutritionInfo {

    @SerializedName("food_name")
    private String foodName;

    @SerializedName("calories")
    private int calories;

    @SerializedName("unit")
    private String unit;

    @SerializedName("analysis")
    private String analysis;

    @SerializedName("advice")
    private String advice;

    public NutritionInfo() {}

    public NutritionInfo(String foodName, int calories, String unit,
                         String analysis, String advice) {
        this.foodName = foodName;
        this.calories = calories;
        this.unit = unit;
        this.analysis = analysis;
        this.advice = advice;
    }

    public String getFoodName() { return foodName; }
    public void setFoodName(String foodName) { this.foodName = foodName; }

    public int getCalories() { return calories; }
    public void setCalories(int calories) { this.calories = calories; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }

    public String getAnalysis() { return analysis; }
    public void setAnalysis(String analysis) { this.analysis = analysis; }

    public String getAdvice() { return advice; }
    public void setAdvice(String advice) { this.advice = advice; }
}
