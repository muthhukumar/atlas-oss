package com.muthukumar.atlas.model

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/** A day runs from 04:00 to 04:00 local time (insights doc), so late sessions count for "today". */
object Days {
    const val ROLLOVER_HOUR = 4L

    fun day(at: Long, zone: ZoneId = ZoneId.systemDefault()): LocalDate =
        Instant.ofEpochMilli(at).atZone(zone).minusHours(ROLLOVER_HOUR).toLocalDate()

    fun key(at: Long, zone: ZoneId = ZoneId.systemDefault()): String = day(at, zone).toString()

    fun start(day: LocalDate, zone: ZoneId = ZoneId.systemDefault()): Long =
        day.atStartOfDay(zone).plusHours(ROLLOVER_HOUR).toInstant().toEpochMilli()

    fun startOfToday(now: Long, zone: ZoneId = ZoneId.systemDefault()): Long = start(day(now, zone), zone)

    fun weekStart(day: LocalDate): LocalDate = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
}

/** A run of days, for the streak row (insights doc: grace day, "new run", never "lost"). */
data class Streak(
    val current: Int,
    val longest: Int,
    /** Days of the current run that were bridged by a grace day. */
    val graceDays: Set<LocalDate>,
    /** True when today hasn't counted yet but the run is still alive. */
    val todayPending: Boolean,
    /** A run ended recently, so the display says "New run · day N". */
    val newRun: Boolean,
)

object Streaks {
    /**
     * [counted] are days that count (a review was done, or nothing was due). One missed day in
     * any rolling 7 is bridged; a second miss within 7 days ends the run. Today never breaks a
     * run: it's still in progress.
     */
    fun compute(counted: Set<LocalDate>, today: LocalDate): Streak {
        if (counted.isEmpty()) return Streak(0, 0, emptySet(), true, false)
        val first = counted.min()
        var run = 0
        var longest = 0
        val grace = mutableSetOf<LocalDate>()
        val misses = ArrayDeque<LocalDate>()
        var ended = false // some earlier run ended, so this one is a "new run"
        var d = first
        while (!d.isAfter(today)) {
            val isToday = d == today
            when {
                d in counted -> { if (run == 0) misses.clear(); run++ }
                isToday -> Unit
                else -> {
                    while (misses.isNotEmpty() && ChronoUnit.DAYS.between(misses.first(), d) >= 7) misses.removeFirst()
                    if (run > 0 && misses.isEmpty()) {
                        misses.addLast(d); grace += d; run++
                    } else {
                        if (run > 0) ended = true
                        run = 0; grace.clear(); misses.clear()
                        misses.addLast(d)
                    }
                }
            }
            longest = maxOf(longest, run)
            d = d.plusDays(1)
        }
        return Streak(run, longest, grace, today !in counted, newRun = ended)
    }

    val milestones = listOf(7, 30, 100, 200, 365)

    fun isMilestone(n: Int): Boolean = n in milestones || (n > 365 && n % 100 == 0)
}
