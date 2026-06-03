package com.example.smartnutrition.data.local;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(entities = {Record.class, WeightRecord.class, User.class}, version = 4, exportSchema = false)
public abstract class RecordDatabase extends RoomDatabase {

    private static volatile RecordDatabase INSTANCE;

    public abstract RecordDao recordDao();
    public abstract WeightDao weightDao();
    public abstract UserDao userDao();

    public static RecordDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (RecordDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                            context.getApplicationContext(),
                            RecordDatabase.class,
                            "smart_nutrition.db"
                    ).build();
                }
            }
        }
        return INSTANCE;
    }
}
