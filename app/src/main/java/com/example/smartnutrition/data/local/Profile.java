package com.example.smartnutrition.data.local;

/**
 * User profile for personalized nutrition recommendations.
 * Stored in SharedPreferences (single user, simple data).
 */
public class Profile {

    private String gender = "男";
    private int height = 170;      // cm
    private int weight = 65;       // kg
    private int age = 25;
    private String goal = "保持";   // 减肥 / 增肌 / 保持
    private int targetWeight = 65; // kg

    public Profile() {}

    // ==================== Getters & Setters ====================

    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }

    public int getHeight() { return height; }
    public void setHeight(int height) { this.height = height; }

    public int getWeight() { return weight; }
    public void setWeight(int weight) { this.weight = weight; }

    public int getAge() { return age; }
    public void setAge(int age) { this.age = age; }

    public String getGoal() { return goal; }
    public void setGoal(String goal) { this.goal = goal; }

    public int getTargetWeight() { return targetWeight; }
    public void setTargetWeight(int targetWeight) { this.targetWeight = targetWeight; }

    // ==================== Derived calculations ====================

    /**
     * Calculate BMR (Basal Metabolic Rate) using the Mifflin-St Jeor equation.
     */
    public double getBMR() {
        if ("女".equals(gender)) {
            return 10 * weight + 6.25 * height - 5 * age - 161;
        } else {
            return 10 * weight + 6.25 * height - 5 * age + 5;
        }
    }

    /**
     * Calculate TDEE (Total Daily Energy Expenditure) with a default
     * activity factor of 1.55 (moderate activity).
     */
    public double getTDEE() {
        return getBMR() * 1.55;
    }

    /**
     * Recommended daily calories based on goal.
     */
    public int getRecommendedCalories() {
        double tdee = getTDEE();
        switch (goal) {
            case "减肥": return (int) (tdee * 0.8);   // 20% deficit
            case "增肌": return (int) (tdee * 1.15);  // 15% surplus
            default:     return (int) tdee;           // maintain
        }
    }

    /**
     * Check if the profile has been set up (height > 0 is a good indicator).
     */
    public boolean isComplete() {
        return height > 0 && weight > 0 && age > 0;
    }
}
