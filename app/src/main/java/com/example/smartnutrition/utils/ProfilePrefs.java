package com.example.smartnutrition.utils;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.smartnutrition.data.local.Profile;

/**
 * SharedPreferences helper for persisting user profile.
 */
public class ProfilePrefs {

    private static final String PREFS_NAME = "user_profile";
    private static final String KEY_GENDER = "gender";
    private static final String KEY_HEIGHT = "height";
    private static final String KEY_WEIGHT = "weight";
    private static final String KEY_AGE = "age";
    private static final String KEY_GOAL = "goal";
    private static final String KEY_TARGET_WEIGHT = "target_weight";

    private final SharedPreferences prefs;

    public ProfilePrefs(Context context, long userId) {
        prefs = context.getSharedPreferences(PREFS_NAME + "_" + userId, Context.MODE_PRIVATE);
    }

    public void save(Profile profile) {
        prefs.edit()
                .putString(KEY_GENDER, profile.getGender())
                .putInt(KEY_HEIGHT, profile.getHeight())
                .putInt(KEY_WEIGHT, profile.getWeight())
                .putInt(KEY_AGE, profile.getAge())
                .putString(KEY_GOAL, profile.getGoal())
                .putInt(KEY_TARGET_WEIGHT, profile.getTargetWeight())
                .apply();
    }

    public Profile load() {
        Profile profile = new Profile();
        profile.setGender(prefs.getString(KEY_GENDER, "男"));
        profile.setHeight(prefs.getInt(KEY_HEIGHT, 170));
        profile.setWeight(prefs.getInt(KEY_WEIGHT, 65));
        profile.setAge(prefs.getInt(KEY_AGE, 25));
        profile.setGoal(prefs.getString(KEY_GOAL, "保持"));
        profile.setTargetWeight(prefs.getInt(KEY_TARGET_WEIGHT, 65));
        return profile;
    }

    public boolean hasProfile() {
        return prefs.contains(KEY_HEIGHT);
    }
}
