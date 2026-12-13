package com.example.fairhome.logic

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.fairhome.data.Chore
import com.example.fairhome.data.FairHomeDatabase
import com.example.fairhome.data.Person
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.time.YearMonth

/** Tests run on an Android emulator or device, against an in-memory Room database. */
@RunWith(AndroidJUnit4::class)
class ChorePlannerInstrumentedTest {
    private lateinit var db: FairHomeDatabase

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, FairHomeDatabase::class.java).build()
        for (id in 1..2) {
            db.dao().savePerson(Person().apply {
                this.id = id
                name = if (id == 1) "Lucia" else "Marek"
            })
        }
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun addChore(title: String, points: Int, first: LocalDate, recurrence: String): Long =
        db.dao().insertChore(Chore().apply {
            this.title = title
            this.points = points
            firstDate = first.toEpochDay()
            this.recurrence = recurrence
        })

    private fun occurrences(month: YearMonth) = db.dao().occurrencesBetween(
        month.atDay(1).toEpochDay(), month.atEndOfMonth().toEpochDay()
    )

    @Test
    fun withoutTwoPeopleDoesNotPlan() {
        // The app normally creates two profiles; verify the planner's guard with one.
        val onePersonDb = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            FairHomeDatabase::class.java
        ).build()
        try {
            onePersonDb.dao().savePerson(Person().apply { id = 1; name = "Lucia" })
            onePersonDb.dao().insertChore(Chore().apply {
                title = "Umyvanie podlahy"
                firstDate = LocalDate.of(2027, 1, 1).toEpochDay()
            })
            ChorePlanner.plan(onePersonDb, YearMonth.of(2027, 1))
            assertTrue(onePersonDb.dao().occurrencesBetween(
                LocalDate.of(2027, 1, 1).toEpochDay(),
                LocalDate.of(2027, 1, 31).toEpochDay()
            ).isEmpty())
        } finally {
            onePersonDb.close()
        }
    }

    @Test
    fun dailyChoreCreatesEachDayOfMonth() {
        val month = YearMonth.of(2027, 4)
        addChore("Smeti", 1, month.atDay(1), "DAILY")
        ChorePlanner.plan(db, month)
        val items = occurrences(month)
        assertEquals(30, items.size)
        assertEquals(month.atDay(1).toEpochDay(), items.first().dueDate)
        assertEquals(month.atEndOfMonth().toEpochDay(), items.last().dueDate)
        assertTrue(items.all { it.personId == 1 || it.personId == 2 })
    }

    @Test
    fun weeklyChoreRepeatsEverySevenDays() {
        val month = YearMonth.of(2027, 1)
        addChore("Vysavanie", 3, LocalDate.of(2027, 1, 4), "WEEKLY")
        ChorePlanner.plan(db, month)
        val days = occurrences(month).map { LocalDate.ofEpochDay(it.dueDate).dayOfMonth }
        assertEquals(listOf(4, 11, 18, 25), days)
    }

    @Test
    fun monthlyChoreOn31stFallsOnLastDayOfFebruary() {
        addChore("Umyvanie okien", 5, LocalDate.of(2027, 1, 31), "MONTHLY")
        val february = YearMonth.of(2027, 2)
        ChorePlanner.plan(db, february)
        val items = occurrences(february)
        assertEquals(1, items.size)
        assertEquals(LocalDate.of(2027, 2, 28).toEpochDay(), items[0].dueDate)
    }

    @Test
    fun replanningDoesNotChangeExistingAssignmentsOrDuplicateRows() {
        val month = YearMonth.of(2027, 3)
        addChore("Vysavanie", 3, month.atDay(1), "WEEKLY")
        addChore("Pranie", 2, month.atDay(1), "WEEKLY")
        ChorePlanner.plan(db, month)
        val before = occurrences(month).map { Triple(it.id, it.personId, it.dueDate) }
        ChorePlanner.plan(db, month)
        val after = occurrences(month).map { Triple(it.id, it.personId, it.dueDate) }
        assertEquals(before, after)
    }

    @Test
    fun monthlyAssignmentKeepsPointDifferenceSmallForWeeklyChores() {
        val month = YearMonth.of(2027, 3)
        addChore("Vysavanie", 3, month.atDay(1), "WEEKLY")
        addChore("Kuchyna", 5, month.atDay(1), "WEEKLY")
        addChore("Smeti", 1, month.atDay(1), "WEEKLY")
        ChorePlanner.plan(db, month)
        val items = occurrences(month)
        val lucia = items.filter { it.personId == 1 }.sumOf { it.points }
        val marek = items.filter { it.personId == 2 }.sumOf { it.points }
        assertTrue("Difference $lucia vs $marek should be <= 5 points", kotlin.math.abs(lucia - marek) <= 5)
    }
}
