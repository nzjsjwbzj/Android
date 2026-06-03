package com.example.smartnutrition.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface WeightDao {
    @Insert
    long insert(WeightRecord record);

    @Query("SELECT * FROM weights WHERE userId = :userId AND timestamp BETWEEN :start AND :end ORDER BY timestamp ASC")
    LiveData<List<WeightRecord>> getWeekWeights(long userId, long start, long end);

    @Query("SELECT * FROM weights WHERE userId = :userId ORDER BY timestamp DESC LIMIT 1")
    WeightRecord getLatest(long userId);

    @Query("SELECT * FROM weights WHERE userId = :userId AND timestamp BETWEEN :start AND :end ORDER BY timestamp ASC")
    List<WeightRecord> getWeekWeightsSync(long userId, long start, long end);
}
