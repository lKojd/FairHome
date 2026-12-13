package com.example.fairhome.logic

import com.example.fairhome.data.Chore
import com.example.fairhome.data.FairHomeDatabase
import com.example.fairhome.data.Occurrence
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/**
 * Mesačný plán:
 * - body vyvažujeme v rámci jedného mesiaca;
 * - pri rovnosti uprednostníme druhého človeka oproti minulej rovnakej úlohe;
 * - posledné rozhodnutie používa deterministickú "náhodu" odvodenú od mesiaca;
 * - existujúce výskyty sa nikdy svojvoľne nepriraďujú nanovo.
 */
object ChorePlanner {
    @Synchronized
    fun plan(db: FairHomeDatabase, month: YearMonth = YearMonth.now()) {
        val dao = db.dao()
        if (dao.people().size != 2) return
        val start = month.atDay(1)
        val end = month.atEndOfMonth()

        val candidates = dao.chores().flatMap { chore ->
            dates(chore, start, end).map { date -> chore to date }
        }.sortedWith(
            compareBy<Pair<Chore, LocalDate>> { it.second }
                .thenByDescending { it.first.points }
                .thenBy { it.first.id }
        )

        for ((chore, day) in candidates) {
            if (dao.occurrenceAt(chore.id, day.toEpochDay()) != null) continue

            val a = dao.weeklyPoints(1, start.toEpochDay(), end.toEpochDay())
            val b = dao.weeklyPoints(2, start.toEpochDay(), end.toEpochDay())
            val previous = dao.previousAssignee(chore.id, day.toEpochDay())
            val assigned = when {
                a < b -> 1
                b < a -> 2
                previous == 1 -> 2
                previous == 2 -> 1
                else -> tieBreaker(month, chore.id, day)
            }
            dao.addOccurrence(Occurrence().apply {
                choreId = chore.id
                dueDate = day.toEpochDay()
                personId = assigned
                points = chore.points
                title = chore.title
            })
        }
    }

    private fun tieBreaker(month: YearMonth, choreId: Long, day: LocalDate): Int {
        // Stabilné rozhodnutie: pri znovuotvorení mesiaca sa nemení.
        val seed = month.year.toLong() * 17 + month.monthValue * 31L + choreId * 53L + day.dayOfMonth
        return if ((seed and 1L) == 0L) 1 else 2
    }

    private fun dates(chore: Chore, from: LocalDate, to: LocalDate): List<LocalDate> {
        val first = LocalDate.ofEpochDay(chore.firstDate)
        if (first.isAfter(to)) return emptyList()
        val result = mutableListOf<LocalDate>()
        when (chore.recurrence) {
            "DAILY", "WEEKLY" -> {
                val step = if (chore.recurrence == "DAILY") 1L else 7L
                val elapsed = ChronoUnit.DAYS.between(first, from)
                val count = if (elapsed > 0) (elapsed + step - 1) / step else 0L
                var date = first.plusDays(count * step)
                while (!date.isAfter(to)) {
                    if (!date.isBefore(from)) result.add(date)
                    date = date.plusDays(step)
                }
            }
            "MONTHLY" -> {
                val initialMonth = YearMonth.from(first)
                var index = maxOf(0L, ChronoUnit.MONTHS.between(initialMonth, YearMonth.from(from)))
                while (true) {
                    val month = initialMonth.plusMonths(index)
                    val day = month.atDay(minOf(first.dayOfMonth, month.lengthOfMonth()))
                    if (day.isAfter(to)) break
                    if (!day.isBefore(first) && !day.isBefore(from)) result.add(day)
                    index++
                }
            }
        }
        return result
    }
}
