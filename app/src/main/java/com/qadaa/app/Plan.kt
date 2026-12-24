package com.qadaa.app

import java.time.LocalDate

/** One day of a plan: how many prayers of each type to make up. */
data class PlanDay(val day: Long, val counts: List<Int>) {
    val total: Int get() = counts.sum()
}

data class PlanResult(
    /** Prayers still owed. */
    val total: Int,
    /** Days available from today to the target date, rest days excluded. */
    val days: Int,
    val perDayAvg: Double,
    /** Prayers of each type needed on every active day (rounded up). */
    val perDayByPrayer: List<Int>,
    val perDayTotal: Int,
    /** False when the daily limit makes the target date impossible. */
    val feasible: Boolean,
    /** The earliest possible finish at the daily limit, when the target is out of reach. */
    val earliestFinish: Long?,
    /** Today's quota by type (all zero on a rest day). */
    val todayByPrayer: List<Int>,
) {
    val todayTotal: Int get() = todayByPrayer.sum()
}

/** Plans for making up everything owed by a date chosen by the user. Weekdays are ISO numbers: 1 = Monday .. 7 = Sunday. */
object Plan {

    private fun ceilDiv(a: Long, b: Long): Long = (a + b - 1) / b

    fun isRest(day: Long, rest: Set<Int>): Boolean = LocalDate.ofEpochDay(day).dayOfWeek.value in rest

    /** Days from [from] to [to], both included, that are not rest days. */
    fun activeDays(from: Long, to: Long, rest: Set<Int>): List<Long> {
        if (to < from || rest.size >= 7) return emptyList()
        val out = ArrayList<Long>()
        var d = from
        while (d <= to) {
            if (!isRest(d, rest)) out.add(d)
            d++
        }
        return out
    }

    private fun earliest(total: Int, today: Long, rest: Set<Int>, maxPerDay: Int): Long? {
        if (maxPerDay <= 0 || rest.size >= 7 || total <= 0) return null
        var need = ceilDiv(total.toLong(), maxPerDay.toLong())
        var d = today
        while (true) {
            if (!isRest(d, rest)) {
                need--
                if (need == 0L) return d
            }
            d++
        }
    }

    /**
     * What it takes to make up [remaining] (a count per prayer index) by [target].
     * [maxPerDay] is an optional daily limit (0 = none).
     */
    fun compute(remaining: List<Int>, today: Long, target: Long, rest: Set<Int>, maxPerDay: Int): PlanResult {
        val zeros = remaining.map { 0 }
        val total = remaining.sum()
        val days = activeDays(today, target, rest).size
        if (total == 0) return PlanResult(0, days, 0.0, zeros, 0, true, null, zeros)
        if (days == 0) return PlanResult(total, 0, 0.0, zeros, 0, false, earliest(total, today, rest, maxPerDay), zeros)
        val per = remaining.map { ceilDiv(it.toLong(), days.toLong()).toInt() }
        val needed = ceilDiv(total.toLong(), days.toLong()).toInt()
        val feasible = maxPerDay <= 0 || needed <= maxPerDay
        return PlanResult(
            total = total,
            days = days,
            perDayAvg = total.toDouble() / days,
            perDayByPrayer = per,
            perDayTotal = per.sum(),
            feasible = feasible,
            earliestFinish = if (feasible) null else earliest(total, today, rest, maxPerDay),
            todayByPrayer = if (isRest(today, rest)) zeros else per,
        )
    }

    /**
     * The day-by-day quotas. They add up exactly to [remaining] for every type; when a count does not divide evenly the
     * earlier days get the extra prayer.
     */
    fun schedule(remaining: List<Int>, today: Long, target: Long, rest: Set<Int>): List<PlanDay> {
        val active = activeDays(today, target, rest)
        val n = active.size.toLong()
        if (n == 0L) return emptyList()
        return active.mapIndexed { k, d ->
            PlanDay(
                d,
                remaining.map { r ->
                    (ceilDiv((k + 1) * r.toLong(), n) - ceilDiv(k * r.toLong(), n)).toInt()
                }
            )
        }
    }

    /** What would be left at the end of each active day if the schedule is followed (the ideal line of the chart). */
    fun idealRemaining(schedule: List<PlanDay>, total: Int): List<Pair<Long, Int>> {
        var left = total
        return schedule.map { s ->
            left -= s.total
            Pair(s.day, left.coerceAtLeast(0))
        }
    }

    /** What was left at the end of each of the last [span] days (today last), rebuilt from the dates they were made up. */
    fun burnDown(pendingNow: Int, doneByDay: Map<Long, Int>, today: Long, span: Int): List<Int> =
        (0 until span).map { i ->
            val d = today - (span - 1 - i)
            pendingNow + doneByDay.filterKeys { it > d }.values.sum()
        }

    /** The day everything would be done if the pace of [recentPerDay] is kept, or null while nothing is being made up. */
    fun paceFinish(remaining: Int, recentPerDay: Double, today: Long): Long? = when {
        remaining <= 0 -> today
        recentPerDay <= 0.0 -> null
        else -> today + Math.ceil(remaining / recentPerDay).toLong()
    }
}
