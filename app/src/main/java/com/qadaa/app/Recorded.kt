package com.qadaa.app

/** For each day, the prayers that have a ledger row or a chosen status (undated rows are left out). */
fun recordedByDay(rows: List<Qada>, log: List<DayLog>): Map<Long, Set<Int>> {
    val m = HashMap<Long, MutableSet<Int>>()
    for (q in rows) if (!Undated.isUndated(q.day)) m.getOrPut(q.day) { HashSet() }.add(q.prayer)
    for (l in log) m.getOrPut(l.day) { HashSet() }.add(l.prayer)
    return m
}
