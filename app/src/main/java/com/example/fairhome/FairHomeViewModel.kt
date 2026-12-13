package com.example.fairhome

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.example.fairhome.data.Chore
import com.example.fairhome.data.FairHomeDatabase
import com.example.fairhome.data.Occurrence
import com.example.fairhome.data.Person
import com.example.fairhome.logic.ChorePlanner
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters
import java.util.concurrent.Executors

class FairHomeViewModel(app: Application) : AndroidViewModel(app) {
    private val db = FairHomeDatabase.get(app)
    private val worker = Executors.newSingleThreadExecutor()
    private val main = android.os.Handler(android.os.Looper.getMainLooper())
    private val prefs = app.getSharedPreferences("fairhome_plan", 0)

    var people by mutableStateOf<List<Person>>(emptyList()); private set
    var chores by mutableStateOf<List<Chore>>(emptyList()); private set
    var weekOccurrences by mutableStateOf<List<Occurrence>>(emptyList()); private set
    var monthOccurrences by mutableStateOf<List<Occurrence>>(emptyList()); private set
    var history by mutableStateOf<List<Occurrence>>(emptyList()); private set
    var selectedWeek by mutableStateOf(LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))); private set
    var selectedMonth by mutableStateOf(YearMonth.now()); private set
    var loading by mutableStateOf(true); private set
    var error by mutableStateOf<String?>(null); private set

    init { refresh() }

    private fun run(action: () -> Unit = {}) {
        worker.execute {
            try {
                action()
                load()
            } catch (ex: Exception) {
                main.post { error = ex.message ?: "Nepodarilo sa načítať údaje."; loading = false }
            }
        }
    }

    private fun load() {
        val dao = db.dao()
        val today = LocalDate.now()
        // Jednorazový prechod zo starého priebežného plánovania na mesačné.
        // Dokončené úlohy a minulé termíny zostanú zachované.
        if (!prefs.getBoolean("monthly_plan_v2", false)) {
            dao.deleteUpcomingUnfinished(today.toEpochDay())
            prefs.edit().putBoolean("monthly_plan_v2", true).apply()
        }
        ChorePlanner.plan(db, YearMonth.from(today))
        val week = selectedWeek
        val month = selectedMonth
        val endOfWeek = week.plusDays(6)
        val currentMonth = YearMonth.from(today)
        // Budúce mesiace sa generujú na požiadanie; minulé mesiace sa spätne nemenia.
        for (m in listOf(YearMonth.from(week), YearMonth.from(endOfWeek), month).distinct()) {
            if (!m.isBefore(currentMonth)) ChorePlanner.plan(db, m)
        }
        val weekly = dao.occurrencesBetween(week.toEpochDay(), endOfWeek.toEpochDay())
        val monthly = dao.occurrencesBetween(month.atDay(1).toEpochDay(), month.atEndOfMonth().toEpochDay())
        val p = dao.people()
        val c = dao.chores()
        val h = dao.history()
        main.post {
            people = p; chores = c; weekOccurrences = weekly; monthOccurrences = monthly
            history = h; loading = false
        }
    }

    fun refresh() = run()

    fun moveWeek(weeks: Long) {
        selectedWeek = selectedWeek.plusWeeks(weeks)
        refresh()
    }

    fun currentWeek() {
        selectedWeek = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        refresh()
    }

    fun moveMonth(months: Long) {
        selectedMonth = selectedMonth.plusMonths(months)
        refresh()
    }

    fun currentMonth() {
        selectedMonth = YearMonth.now()
        refresh()
    }

    fun saveNames(first: String, second: String) = run {
        val a = first.trim(); val b = second.trim()
        require(a.isNotBlank() && b.isNotBlank()) { "Vyplň obe mená." }
        db.dao().savePerson(Person().apply { id = 1; name = a })
        db.dao().savePerson(Person().apply { id = 2; name = b })
    }

    fun saveChore(edit: Chore?, name: String, points: Int, repeat: String, first: LocalDate) = run {
        require(name.trim().isNotBlank()) { "Zadaj názov úlohy." }
        require(points in 1..5) { "Náročnosť musí byť 1 až 5." }
        require(repeat in listOf("DAILY", "WEEKLY", "MONTHLY")) { "Neplatné opakovanie." }
        val dao = db.dao()
        val item = Chore().apply {
            id = edit?.id ?: 0L
            title = name.trim()
            this.points = points
            recurrence = repeat
            firstDate = first.toEpochDay()
            active = true
        }
        if (edit == null) dao.insertChore(item) else {
            dao.updateChore(item)
            dao.deleteFutureUnfinished(item.id, LocalDate.now().toEpochDay())
        }
    }

    fun removeChore(chore: Chore) = run {
        db.dao().disableChore(chore.id)
        db.dao().deleteFutureUnfinished(chore.id, LocalDate.now().toEpochDay())
    }

    fun toggleComplete(item: Occurrence) = run {
        db.dao().complete(item.id, if (item.completedAt == null) System.currentTimeMillis() else null)
    }

    fun dismissError() { error = null }

    override fun onCleared() {
        worker.shutdown()
        super.onCleared()
    }
}
