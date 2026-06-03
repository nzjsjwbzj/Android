package com.example.smartnutrition.utils;

import android.util.Log;

import com.example.smartnutrition.data.local.Profile;
import com.example.smartnutrition.data.local.Record;
import com.example.smartnutrition.data.local.WeightRecord;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Syncs local Room data to Firebase Firestore for cloud backup.
 * Room remains the primary (offline-capable) store.
 */
public class CloudSyncHelper {

    private static final String TAG = "CloudSync";
    private static FirebaseFirestore db;

    private static FirebaseFirestore getDb() {
        if (db == null) {
            try {
                db = FirebaseFirestore.getInstance();
            } catch (Exception e) {
                Log.w(TAG, "Firebase not initialized: " + e.getMessage());
            }
        }
        return db;
    }

    // ==================== Upload ====================

    /** Upload a record to cloud (called after local save). */
    public static void uploadRecord(Record record) {
        FirebaseFirestore fs = getDb();
        if (fs == null) return;

        Map<String, Object> data = new HashMap<>();
        data.put("userId", record.getUserId());
        data.put("foodName", record.getFoodName());
        data.put("calories", record.getCalories());
        data.put("unit", record.getUnit());
        data.put("weight", record.getWeight());
        data.put("analysis", record.getAnalysis());
        data.put("advice", record.getAdvice());
        data.put("mealType", record.getMealType());
        data.put("timestamp", record.getTimestamp());

        // Use deterministic doc ID to prevent duplicates on re-sync
        String docId = record.getUserId() + "_" + record.getTimestamp();
        fs.collection("records").document(docId).set(data)
                .addOnSuccessListener(v ->
                        Log.d(TAG, "Record synced: " + docId))
                .addOnFailureListener(e ->
                        Log.w(TAG, "Sync failed: " + e.getMessage()));
    }

    /** Upload a weight record. */
    public static void uploadWeight(WeightRecord wr) {
        FirebaseFirestore fs = getDb();
        if (fs == null) return;

        Map<String, Object> data = new HashMap<>();
        data.put("userId", wr.getUserId());
        data.put("weight", wr.getWeight());
        data.put("timestamp", wr.getTimestamp());

        fs.collection("weights").add(data)
                .addOnSuccessListener(doc ->
                        Log.d(TAG, "Weight synced: " + doc.getId()))
                .addOnFailureListener(e ->
                        Log.w(TAG, "Sync failed: " + e.getMessage()));
    }

    /** Upload user profile. */
    public static void uploadProfile(long userId, Profile profile) {
        FirebaseFirestore fs = getDb();
        if (fs == null) return;

        Map<String, Object> data = new HashMap<>();
        data.put("gender", profile.getGender());
        data.put("height", profile.getHeight());
        data.put("weight", profile.getWeight());
        data.put("age", profile.getAge());
        data.put("goal", profile.getGoal());
        data.put("targetWeight", profile.getTargetWeight());

        fs.collection("profiles").document(String.valueOf(userId))
                .set(data)
                .addOnSuccessListener(v ->
                        Log.d(TAG, "Profile synced"))
                .addOnFailureListener(e ->
                        Log.w(TAG, "Profile sync failed: " + e.getMessage()));
    }

    // ==================== Download ====================

    public interface PullCallback {
        void onRecords(List<Record> records);
        void onWeights(List<WeightRecord> weights);
        void onProfile(Profile profile);
        void onComplete();
        void onError(String msg);
    }

    /** Pull all data for a user from cloud. */
    public static void pullAll(long userId, PullCallback callback) {
        FirebaseFirestore fs = getDb();
        if (fs == null) {
            callback.onError("Firebase 未初始化，请先配置 google-services.json");
            return;
        }

        fs.collection("records")
                .whereEqualTo("userId", userId)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(snap -> {
                    List<Record> records = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : snap) {
                        Record r = new Record();
                        r.setUserId(doc.getLong("userId"));
                        r.setFoodName(doc.getString("foodName"));
                        r.setCalories(doc.getLong("calories").intValue());
                        r.setUnit(doc.getString("unit"));
                        r.setWeight(doc.getLong("weight").intValue());
                        r.setAnalysis(doc.getString("analysis"));
                        r.setAdvice(doc.getString("advice"));
                        r.setMealType(doc.getString("mealType"));
                        r.setTimestamp(doc.getLong("timestamp"));
                        records.add(r);
                    }
                    callback.onRecords(records);
                })
                .addOnFailureListener(e -> callback.onError(e.getMessage()));

        fs.collection("weights")
                .whereEqualTo("userId", userId)
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(snap -> {
                    List<WeightRecord> weights = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : snap) {
                        WeightRecord w = new WeightRecord(
                                doc.getLong("userId"),
                                doc.getDouble("weight").floatValue(),
                                doc.getLong("timestamp"));
                        weights.add(w);
                    }
                    callback.onWeights(weights);
                })
                .addOnFailureListener(e -> callback.onError(e.getMessage()));

        fs.collection("profiles").document(String.valueOf(userId))
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        Profile p = new Profile();
                        p.setGender(doc.getString("gender"));
                        p.setHeight(doc.getLong("height").intValue());
                        p.setWeight(doc.getLong("weight").intValue());
                        p.setAge(doc.getLong("age").intValue());
                        p.setGoal(doc.getString("goal"));
                        p.setTargetWeight(doc.getLong("targetWeight").intValue());
                        callback.onProfile(p);
                    }
                    callback.onComplete();
                })
                .addOnFailureListener(e -> callback.onError(e.getMessage()));
    }
}
