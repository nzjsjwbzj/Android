package com.example.smartnutrition.data.remote;

import com.example.smartnutrition.data.local.Profile;
import com.google.gson.annotations.SerializedName;

/**
 * Request body for the meal-plan recommendation workflow.
 */
public class MealPlanRequest {

    @SerializedName("inputs")
    private Inputs inputs;

    @SerializedName("response_mode")
    private String responseMode;

    @SerializedName("user")
    private String user;

    public MealPlanRequest(Profile profile) {
        this.inputs = new Inputs(profile);
        this.responseMode = "blocking";
        this.user = "android_user";
    }

    public static class Inputs {
        @SerializedName("gender")
        private String gender;

        @SerializedName("height")
        private int height;

        @SerializedName("weight")
        private int weight;

        @SerializedName("age")
        private int age;

        @SerializedName("goal")
        private String goal;

        @SerializedName("target_weight")
        private int targetWeight;

        public Inputs(Profile p) {
            this.gender = p.getGender();
            this.height = p.getHeight();
            this.weight = p.getWeight();
            this.age = p.getAge();
            this.goal = p.getGoal();
            this.targetWeight = p.getTargetWeight();
        }
    }
}
