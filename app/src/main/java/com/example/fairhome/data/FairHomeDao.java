package com.example.fairhome.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;
import java.util.List;

@Dao
public interface FairHomeDao {
    @Query("SELECT * FROM people ORDER BY id")
    List<Person> people();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void savePerson(Person person);

    @Query("SELECT * FROM chores WHERE active = 1 ORDER BY id")
    List<Chore> chores();

    @Insert long insertChore(Chore chore);
    @Update void updateChore(Chore chore);
    @Query("UPDATE chores SET active = 0 WHERE id = :id")
    void disableChore(long id);

    @Query("DELETE FROM occurrences WHERE choreId = :id AND completedAt IS NULL AND dueDate >= :fromDate")
    void deleteFutureUnfinished(long id, long fromDate);

    @Query("SELECT * FROM occurrences WHERE choreId = :id AND dueDate = :date LIMIT 1")
    Occurrence occurrenceAt(long id, long date);

    @Insert void addOccurrence(Occurrence occurrence);
    @Query("DELETE FROM occurrences WHERE dueDate >= :startDate AND completedAt IS NULL")
    void deleteUpcomingUnfinished(long startDate);

    @Query("SELECT * FROM occurrences WHERE dueDate BETWEEN :startDate AND :endDate ORDER BY dueDate, id")
    List<Occurrence> occurrencesBetween(long startDate, long endDate);

    @Query("SELECT personId FROM occurrences WHERE choreId = :choreId AND dueDate < :beforeDate ORDER BY dueDate DESC, id DESC LIMIT 1")
    Integer previousAssignee(long choreId, long beforeDate);

    @Query("SELECT * FROM occurrences WHERE (dueDate BETWEEN :today AND :endDate) OR (dueDate < :today AND completedAt IS NULL) ORDER BY dueDate, id")
    List<Occurrence> homeOccurrences(long today, long endDate);

    @Query("SELECT * FROM occurrences WHERE completedAt IS NOT NULL ORDER BY completedAt DESC LIMIT 150")
    List<Occurrence> history();

    @Query("SELECT COALESCE(SUM(points),0) FROM occurrences WHERE personId = :personId AND dueDate BETWEEN :start AND :end")
    int weeklyPoints(int personId, long start, long end);

    @Query("SELECT personId FROM occurrences ORDER BY id DESC LIMIT 1")
    Integer lastAssignee();

    @Query("UPDATE occurrences SET completedAt = :whenMillis WHERE id = :id")
    void complete(long id, Long whenMillis);

    @Query("SELECT * FROM occurrences WHERE dueDate = :today AND completedAt IS NULL ORDER BY id")
    List<Occurrence> unfinishedToday(long today);
}
