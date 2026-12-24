package com.qadaa.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PlanTest {

    // 2026-01-05 is a Monday
    private val monday = LocalDate.of(2026, 1, 5).toEpochDay()
    private val mine = listOf(180, 255, 275, 295, 513) // fajr, dhuhr, asr, maghrib, isha

    @Test
    fun theOwnedPrayersAndTheirRakaat() {
        assertEquals(1518, mine.sum())
        assertEquals(5417, Rakaat.total(mine))
        assertEquals(360, 180 * Rakaat.of(0)!!)
        assertEquals(885, 295 * Rakaat.of(3)!!)
        assertNull(Rakaat.of(5)) // witr has no fixed number
        assertEquals(0, Rakaat.total(listOf(0, 0, 0, 0, 0, 7, 3, 2)))
    }

    @Test
    fun undatedDaysAreFarFromRealDates() {
        assertTrue(Undated.isUndated(Undated.dayFor(0)))
        assertTrue(Undated.isUndated(Undated.dayFor(Undated.MAX_PER_PRAYER)))
        assertFalse(Undated.isUndated(LocalDate.of(1900, 1, 1).toEpochDay()))
        assertFalse(Undated.isUndated(LocalDate.of(2026, 1, 5).toEpochDay()))
        assertTrue(Undated.dayFor(1) == Undated.dayFor(0) + 1)
    }

    @Test
    fun activeDaysSkipRestDays() {
        // Monday .. Sunday: resting Friday (5) leaves 6 days
        val days = Plan.activeDays(monday, monday + 6, setOf(5))
        assertEquals(6, days.size)
        assertFalse(monday + 4 in days)
        assertEquals(0, Plan.activeDays(monday + 3, monday, emptySet()).size)
        assertEquals(0, Plan.activeDays(monday, monday + 30, (1..7).toSet()).size)
    }

    @Test
    fun theScheduleAddsUpExactlyForEveryPrayer() {
        val target = monday + 99 // 100 days
        val s = Plan.schedule(mine, monday, target, emptySet())
        assertEquals(100, s.size)
        for (i in mine.indices) assertEquals(mine[i], s.sumOf { it.counts[i] })
        assertEquals(1518, s.sumOf { it.total })
        // never more than one prayer apart between days for a type
        for (i in mine.indices) {
            val c = s.map { it.counts[i] }
            assertTrue(c.max() - c.min() <= 1)
        }
    }

    @Test
    fun earlierDaysGetTheExtraPrayer() {
        val s = Plan.schedule(listOf(10), monday, monday + 2, emptySet())
        assertEquals(listOf(4, 3, 3), s.map { it.counts[0] })
    }

    @Test
    fun perDayQuotasAreRoundedUp() {
        val r = Plan.compute(mine, monday, monday + 99, emptySet(), 0)
        assertEquals(100, r.days)
        assertEquals(listOf(2, 3, 3, 3, 6), r.perDayByPrayer)
        assertEquals(17, r.perDayTotal)
        assertEquals(15.18, r.perDayAvg, 0.001)
        assertTrue(r.feasible)
        assertEquals(17, r.todayTotal)
    }

    @Test
    fun aRestDayHasNoQuotaAndShortensTheTime() {
        val withRest = Plan.compute(mine, monday, monday + 6, setOf(1), 0) // Monday is a rest day
        assertEquals(6, withRest.days)
        assertEquals(0, withRest.todayTotal)
        val without = Plan.compute(mine, monday, monday + 6, emptySet(), 0)
        assertEquals(7, without.days)
        assertTrue(withRest.perDayTotal >= without.perDayTotal)
    }

    @Test
    fun aDailyLimitCanMakeTheTargetImpossible() {
        // 1518 prayers in 100 days needs 16 a day (rounded up); a limit of 10 is not enough
        val r = Plan.compute(mine, monday, monday + 99, emptySet(), 10)
        assertFalse(r.feasible)
        // 1518 / 10 = 152 days at the limit, so the earliest finish is day 152 (index 151)
        assertEquals(monday + 151, r.earliestFinish)
        val ok = Plan.compute(mine, monday, monday + 99, emptySet(), 16)
        assertTrue(ok.feasible)
        assertNull(ok.earliestFinish)
    }

    @Test
    fun aTargetInThePastCannotBeMet() {
        val r = Plan.compute(mine, monday, monday - 1, emptySet(), 0)
        assertFalse(r.feasible)
        assertEquals(0, r.days)
        assertEquals(1518, r.total)
    }

    @Test
    fun nothingOwedIsAlwaysDone() {
        val r = Plan.compute(listOf(0, 0, 0, 0, 0), monday, monday + 10, emptySet(), 0)
        assertTrue(r.feasible)
        assertEquals(0, r.total)
        assertEquals(0, r.todayTotal)
    }

    @Test
    fun idealLineReachesZeroOnTheTargetDay() {
        val s = Plan.schedule(mine, monday, monday + 49, emptySet())
        val ideal = Plan.idealRemaining(s, 1518)
        assertEquals(50, ideal.size)
        assertEquals(0, ideal.last().second)
        assertEquals(monday + 49, ideal.last().first)
        assertTrue(ideal.zipWithNext().all { (a, b) -> b.second <= a.second })
    }

    @Test
    fun burnDownIsRebuiltFromTheDatesPrayersWereMadeUp() {
        // 10 left now; 3 were made up today and 2 yesterday
        val series = Plan.burnDown(10, mapOf(monday to 3, monday - 1 to 2), monday, 3)
        // end of monday-2: 10 + 3 + 2 = 15, end of monday-1: 10 + 3 = 13, end of monday: 10
        assertEquals(listOf(15, 13, 10), series)
    }

    @Test
    fun paceFinish() {
        assertEquals(monday + 20, Plan.paceFinish(100, 5.0, monday))
        assertEquals(monday + 21, Plan.paceFinish(101, 5.0, monday))
        assertNull(Plan.paceFinish(100, 0.0, monday))
        assertEquals(monday, Plan.paceFinish(0, 0.0, monday))
        assertNotNull(Plan.paceFinish(1, 0.1, monday))
    }
}
