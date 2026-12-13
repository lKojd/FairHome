package com.example.fairhome.data;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

@Database(entities = {Person.class, Chore.class, Occurrence.class}, version = 1, exportSchema = false)
public abstract class FairHomeDatabase extends RoomDatabase {
    public abstract FairHomeDao dao();
    private static volatile FairHomeDatabase INSTANCE;

    public static FairHomeDatabase get(Context context) {
        if (INSTANCE == null) {
            synchronized (FairHomeDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(context.getApplicationContext(),
                            FairHomeDatabase.class, "fairhome.db").build();
                }
            }
        }
        return INSTANCE;
    }
}
