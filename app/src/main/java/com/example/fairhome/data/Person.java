package com.example.fairhome.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "people")
public class Person {
    @PrimaryKey public int id;
    @NonNull public String name = "";
    public Person() {}
}
