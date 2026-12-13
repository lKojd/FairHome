package com.example.fairhome.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(tableName = "occurrences", indices = {
        @Index(value = {"choreId", "dueDate"}, unique = true)
})
public class Occurrence {
    @PrimaryKey(autoGenerate = true) public long id;
    public long choreId;
    public long dueDate; // LocalDate.toEpochDay()
    public int personId;
    public int points;
    @NonNull public String title = ""; // snapshot; history survives editing
    public Long completedAt; // nullable epoch millis
    public Occurrence() {}
}
