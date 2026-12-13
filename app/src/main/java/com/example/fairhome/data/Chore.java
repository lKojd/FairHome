package com.example.fairhome.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "chores")
public class Chore {
    @PrimaryKey(autoGenerate = true) public long id;
    @NonNull public String title = "";
    public int points = 1;
    public long firstDate = 0L; // LocalDate.toEpochDay()
    @NonNull public String recurrence = "WEEKLY"; // DAILY, WEEKLY, MONTHLY
    public boolean active = true;
    public Chore() {}
}
