package com.qadaa.app

/**
 * Undated balance: prayers that are owed but whose day is unknown.
 *
 * Each one is stored as an ordinary pending row of the ledger, but its "day" is a number far before any real date.
 * That way every count, estimate, streak, backup and widget keeps working unchanged, and the screens that show real
 * days simply leave these rows out (see [isUndated]).
 */
object Undated {
    /** First placeholder day. Real dates are always far above it (the year 1900 is about -25,000). */
    const val BASE = -2_000_000L

    /** Any day below this is a placeholder. */
    const val LIMIT = -1_000_000L

    /** Most undated prayers that can be held for one prayer type. */
    const val MAX_PER_PRAYER = 100_000

    fun isUndated(day: Long): Boolean = day < LIMIT

    /** The placeholder day of the [index]-th undated prayer of a type (0 is the first to be made up). */
    fun dayFor(index: Int): Long = BASE + index
}

/** Rak'ahs of the five daily prayers. The extra types (witr, fasting, rawatib) have no fixed number. */
object Rakaat {
    private val PER_PRAYER = intArrayOf(2, 4, 4, 3, 4)

    fun of(prayer: Int): Int? = if (prayer in PER_PRAYER.indices) PER_PRAYER[prayer] else null

    /** Total rak'ahs for [counts] (a count per prayer index); the extra types are ignored. */
    fun total(counts: List<Int>): Int = counts.withIndex().sumOf { (i, n) -> (of(i) ?: 0) * n }
}
