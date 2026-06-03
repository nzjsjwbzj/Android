package com.example.smartnutrition.data.remote;

import com.google.gson.annotations.SerializedName;

/**
 * Parsed meal plan from the LLM output JSON.
 * The Dify workflow end node's "result" should contain this structure as a JSON string.
 */
public class MealPlanResponse {

    @SerializedName("daily_calories")
    private int dailyCalories;

    @SerializedName("protein_g")
    private int proteinG;

    @SerializedName("fat_g")
    private int fatG;

    @SerializedName("carbs_g")
    private int carbsG;

    @SerializedName("breakfast")
    private String breakfast;

    @SerializedName("lunch")
    private String lunch;

    @SerializedName("dinner")
    private String dinner;

    @SerializedName("snack")
    private String snack;

    @SerializedName("advice")
    private String advice;

    // ==================== Getters ====================

    public int getDailyCalories() { return dailyCalories; }
    public int getProteinG() { return proteinG; }
    public int getFatG() { return fatG; }
    public int getCarbsG() { return carbsG; }
    public String getBreakfast() { return breakfast; }
    public String getLunch() { return lunch; }
    public String getDinner() { return dinner; }
    public String getSnack() { return snack; }
    public String getAdvice() { return advice; }

    public String toDisplayString() {
        StringBuilder sb = new StringBuilder();
        sb.append("🎯 每日目标热量: ").append(dailyCalories).append(" 千卡\n");
        sb.append("蛋白质: ").append(proteinG).append("g  |  ");
        sb.append("脂肪: ").append(fatG).append("g  |  ");
        sb.append("碳水: ").append(carbsG).append("g\n\n");

        if (breakfast != null && !breakfast.isEmpty()) {
            sb.append("🌅 早餐:\n").append(breakfast).append("\n\n");
        }
        if (lunch != null && !lunch.isEmpty()) {
            sb.append("☀️ 午餐:\n").append(lunch).append("\n\n");
        }
        if (dinner != null && !dinner.isEmpty()) {
            sb.append("🌙 晚餐:\n").append(dinner).append("\n\n");
        }
        if (snack != null && !snack.isEmpty()) {
            sb.append("🍪 加餐:\n").append(snack).append("\n\n");
        }
        if (advice != null && !advice.isEmpty()) {
            sb.append("💡 建议:\n").append(advice);
        }

        return sb.toString();
    }
}
