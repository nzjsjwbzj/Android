package com.example.smartnutrition.data.local;

import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "weights")
public class WeightRecord {
    @PrimaryKey(autoGenerate = true)
    private long id;
    private long userId;
    private float weight;
    private long timestamp;

    public WeightRecord() {}

    @Ignore
    public WeightRecord(long userId, float weight, long timestamp) {
        this.userId = userId;
        this.weight = weight;
        this.timestamp = timestamp;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }
    public float getWeight() { return weight; }
    public void setWeight(float weight) { this.weight = weight; }
    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
}
