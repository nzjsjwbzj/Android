package com.example.smartnutrition.ui.viewmodel;

import android.app.Application;
import android.net.Uri;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.example.smartnutrition.data.local.Profile;
import com.example.smartnutrition.data.local.Record;
import com.example.smartnutrition.data.local.RecordDatabase;
import com.example.smartnutrition.data.local.WeightRecord;
import com.example.smartnutrition.data.remote.MealPlanResponse;
import com.example.smartnutrition.data.remote.NutritionInfo;
import com.example.smartnutrition.data.repository.RecordRepository;
import com.example.smartnutrition.utils.CloudSyncHelper;
import com.example.smartnutrition.utils.ImageUtils;
import com.example.smartnutrition.utils.ProfilePrefs;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainViewModel extends AndroidViewModel {

    private final RecordRepository repository;
    private final ProfilePrefs profilePrefs;

    private final ExecutorService bg = Executors.newSingleThreadExecutor();
    private final SharedPreferences foodPrefs;
    private final long userId;

    // Room LiveData
    private final LiveData<List<Record>> allRecords;
    private final LiveData<List<WeightRecord>> weekWeights;

    // Selected date (start-of-day timestamp in millis)
    private final MutableLiveData<Long> selectedDate = new MutableLiveData<>();

    /** Timestamp used for NEW records — defaults to now, but follows calendar selection. */
    private long recordingTimestamp = System.currentTimeMillis();

    // Weekly stats trigger
    private final MutableLiveData<Boolean> showWeeklyStats = new MutableLiveData<>();

    // UI state — food recognition
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<NutritionInfo> recognitionResult = new MutableLiveData<>();

    // UI state — meal plan
    private final MutableLiveData<Boolean> isMealPlanLoading = new MutableLiveData<>(false);
    private final MutableLiveData<String> mealPlanError = new MutableLiveData<>();
    private final MutableLiveData<MealPlanResponse> mealPlanResult = new MutableLiveData<>();

    private Profile profile;

    public MainViewModel(Application application) {
        super(application);
        repository = new RecordRepository(application);

        // Load current user ID
        SharedPreferences auth = application.getSharedPreferences("auth", Context.MODE_PRIVATE);
        userId = auth.getLong("currentUserId", -1);

        profilePrefs = new ProfilePrefs(application, userId);
        profile = profilePrefs.load();

        allRecords = repository.getAllByUser(userId);
        selectedDate.setValue(getStartOfToday());
        foodPrefs = application.getSharedPreferences("frequent_foods_" + userId, Context.MODE_PRIVATE);

        // Week weight records for this user
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0);
        long mon = cal.getTimeInMillis();
        cal.add(Calendar.DAY_OF_MONTH, 7);
        long sun = cal.getTimeInMillis() - 1;
        weekWeights = RecordDatabase.getInstance(application).weightDao()
                .getWeekWeights(userId, mon, sun);
    }

    // ==================== Getters ====================

    public LiveData<List<Record>> getAllRecords() { return allRecords; }
    public LiveData<List<WeightRecord>> getWeekWeights() { return weekWeights; }
    public LiveData<Long> getSelectedDate() { return selectedDate; }
    public void setRecordingDate(long startOfDay) {
        selectedDate.setValue(startOfDay);
        // Midday of the selected date — so records show under that day
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(startOfDay);
        cal.set(Calendar.HOUR_OF_DAY, 12);
        recordingTimestamp = cal.getTimeInMillis();
    }
    public long getRecordingTimestamp() { return recordingTimestamp; }
    public LiveData<Boolean> getShowWeeklyStats() { return showWeeklyStats; }
    public void clearShowWeeklyStats() { showWeeklyStats.setValue(null); }
    public LiveData<Boolean> getIsLoading() { return isLoading; }
    public LiveData<String> getErrorMessage() { return errorMessage; }
    public LiveData<NutritionInfo> getRecognitionResult() { return recognitionResult; }
    public LiveData<Boolean> getIsMealPlanLoading() { return isMealPlanLoading; }
    public LiveData<String> getMealPlanError() { return mealPlanError; }
    public LiveData<MealPlanResponse> getMealPlanResult() { return mealPlanResult; }

    public Profile getProfile() { return profile; }
    public boolean hasProfile() { return profilePrefs.hasProfile(); }

    // ==================== Calendar Navigation ====================

    public void goToPrevDay() {
        Long current = selectedDate.getValue();
        if (current == null) current = getStartOfToday();
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(current);
        cal.add(Calendar.DAY_OF_MONTH, -1);
        selectedDate.setValue(cal.getTimeInMillis());
    }

    public void goToNextDay() {
        Long current = selectedDate.getValue();
        if (current == null) current = getStartOfToday();
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(current);
        cal.add(Calendar.DAY_OF_MONTH, 1);
        // Don't go beyond today
        long today = getStartOfToday();
        selectedDate.setValue(Math.min(cal.getTimeInMillis(), today));
    }

    public void goToDate(long startOfDay) {
        selectedDate.setValue(startOfDay);
    }

    private long getStartOfToday() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    /** Get end-of-day for a given start-of-day timestamp. */
    public static long getEndOfDay(long startOfDay) {
        return startOfDay + 24 * 60 * 60 * 1000 - 1;
    }

    // ==================== Profile ====================

    public void saveProfile(Profile p) {
        this.profile = p;
        profilePrefs.save(p);
        try { CloudSyncHelper.uploadProfile(userId, p); } catch (Exception ignored) {}
    }

    // ==================== Food Recognition ====================

    public void processImage(Uri imageUri) {
        isLoading.setValue(true);
        new Thread(() -> {
            byte[] imageBytes = ImageUtils.uriToBytes(getApplication(), imageUri);
            if (imageBytes == null || imageBytes.length == 0) {
                isLoading.postValue(false);
                errorMessage.postValue("图片处理失败，请重试");
                return;
            }
            repository.recognizeFood(imageBytes, new RecordRepository.RecognitionCallback() {
                @Override
                public void onSuccess(NutritionInfo nutritionInfo) {
                    isLoading.postValue(false);
                    recognitionResult.postValue(nutritionInfo);
                }
                @Override
                public void onError(String errorMessage) {
                    isLoading.postValue(false);
                    MainViewModel.this.errorMessage.postValue(errorMessage);
                }
            });
        }).start();
    }

    // ==================== Meal Plan ====================

    public void requestMealPlan() {
        if (!profile.isComplete()) {
            mealPlanError.postValue("请先完善个人档案（身高/体重/年龄）");
            return;
        }
        isMealPlanLoading.setValue(true);
        repository.requestMealPlan(profile, new RecordRepository.MealPlanCallback() {
            @Override
            public void onSuccess(MealPlanResponse mealPlan) {
                isMealPlanLoading.postValue(false);
                mealPlanResult.postValue(mealPlan);
            }
            @Override
            public void onError(String errorMessage) {
                isMealPlanLoading.postValue(false);
                mealPlanError.postValue(errorMessage);
            }
        });
    }

    public void clearMealPlanResult() { mealPlanResult.setValue(null); }
    public void clearMealPlanError() { mealPlanError.setValue(null); }

    // ==================== Database ====================

    public void saveRecord(Record record) {
        record.setUserId(userId);
        // Override timestamp to match selected calendar date
        if (record.getTimestamp() > System.currentTimeMillis() + 1000
                || record.getTimestamp() < System.currentTimeMillis() - 24 * 60 * 60 * 1000) {
            // Already has a non-today timestamp, keep it
        } else {
            record.setTimestamp(recordingTimestamp);
        }
        repository.insertRecord(record);
        try { CloudSyncHelper.uploadRecord(record); } catch (Exception ignored) {}
    }

    /** Save locally only — no cloud upload (used during cloud→local pull). */
    public void saveRecordLocal(Record record) {
        record.setUserId(userId);
        repository.insertRecordLocal(record);
    }
    public void deleteRecord(Record record) { repository.deleteRecord(record); }
    public void clearRecognitionResult() { recognitionResult.setValue(null); }
    public void clearError() { errorMessage.setValue(null); }

    // ==================== Weight ====================

    public void saveWeight(float weight) {
        bg.execute(() -> {
            try {
                WeightRecord w = new WeightRecord(userId, weight, recordingTimestamp);
                RecordDatabase.getInstance(getApplication()).weightDao().insert(w);
                try { CloudSyncHelper.uploadWeight(w); } catch (Exception ignored) {}
            } catch (Exception e) {
                Log.e("MainViewModel", "saveWeight error", e);
            }
        });
    }

    // ==================== Exercise ====================

    public void saveExercise(int calories) {
        Record r = new Record();
        r.setUserId(userId);
        r.setFoodName("🏃 运动消耗");
        r.setCalories(-calories);
        r.setUnit("千卡");
        r.setWeight(0);
        r.setMealType("运动");
        r.setTimestamp(recordingTimestamp);
        repository.insertRecord(r);
    }

    // ==================== Frequent Foods ====================

    public List<String> getFrequentFoods() {
        String raw = foodPrefs.getString("list", "");
        if (raw.isEmpty()) return new ArrayList<>();
        return new ArrayList<>(Arrays.asList(raw.split(";;")));
    }

    public void addFrequentFood(String name, int calories) {
        List<String> list = getFrequentFoods();
        list.add(name + "|" + calories);
        foodPrefs.edit().putString("list", String.join(";;", list)).apply();
    }

    public void quickAddFood(String name, int calories) {
        Record r = new Record();
        r.setUserId(userId);
        r.setFoodName(name);
        r.setCalories(calories);
        r.setUnit("千卡");
        r.setMealType("加餐");
        r.setTimestamp(recordingTimestamp);
        repository.insertRecord(r);
    }

    // ==================== Weekly Stats ====================

    public void openWeeklyStats() { showWeeklyStats.postValue(true); }
}
