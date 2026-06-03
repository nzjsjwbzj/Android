package com.example.smartnutrition.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;

import java.util.List;

@Dao
public interface RecordDao {

    @Insert
    long insert(Record record);

    @Delete
    void delete(Record record);

    @Query("SELECT * FROM records WHERE userId = :userId ORDER BY timestamp DESC")
    LiveData<List<Record>> getAllByUser(long userId);

    @Query("SELECT * FROM records WHERE id = :id")
    Record getRecordById(long id);

    @Query("SELECT COUNT(*) FROM records WHERE userId = :userId AND foodName = :foodName AND timestamp = :timestamp")
    int countDuplicate(long userId, String foodName, long timestamp);
}
