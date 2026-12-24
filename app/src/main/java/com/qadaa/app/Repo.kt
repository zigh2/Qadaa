package com.qadaa.app

import android.content.Context
import androidx.glance.appwidget.updateAll

object Repo {
    suspend fun refreshWidget(c: Context) {
        try {
            QadaWidget().updateAll(c)
        } catch (e: Throwable) {
        }
    }

    /** Fills the next pending day of [prayer] (oldest or newest first) with [day] as the qada date. */
    suspend fun addDone(c: Context, prayer: Int, day: Long): Boolean {
        Settings.init(c)
        val d = Db.get(c).dao()
        val q = (if (Settings.newestFirst) d.lastPending(prayer) else d.firstPending(prayer)) ?: return false
        d.update(q.copy(done = true, doneDay = day, doneAt = System.currentTimeMillis()))
        return true
    }

    suspend fun undoDone(c: Context, prayer: Int, day: Long): Boolean {
        val d = Db.get(c).dao()
        val q = d.lastDone(prayer, day) ?: return false
        d.update(q.copy(done = false, doneDay = null, doneAt = null))
        return true
    }

    /**
     * Sets the undated pending prayers of [prayer] to exactly [count]: adds placeholder rows or removes the newest
     * pending ones. Undated prayers that were already made up are never touched. Returns the number now pending.
     */
    suspend fun setUndated(c: Context, prayer: Int, count: Int): Int {
        val d = Db.get(c).dao()
        val target = count.coerceIn(0, Undated.MAX_PER_PRAYER)
        val have = d.undatedPending(prayer, Undated.LIMIT)
        if (target > have) {
            var next = (d.maxUndatedDay(prayer, Undated.LIMIT) ?: (Undated.BASE - 1)) + 1
            val list = ArrayList<Qada>()
            repeat(target - have) { list.add(Qada(next++, prayer)) }
            d.insertIgnore(list)
        } else if (target < have) {
            d.deleteUndatedPending(prayer, Undated.LIMIT, have - target)
        }
        refreshWidget(c)
        return target
    }

    /**
     * Chooses [status] for a prayer of [day] and brings the ledger in step with it: a missed status adds a pending
     * prayer, a performed one removes it, a made-up one marks it as made up on [madeUpOn].
     */
    suspend fun setDayStatus(c: Context, day: Long, prayer: Int, status: StatusDef, madeUpOn: Long) {
        val d = Db.get(c).dao()
        val q = d.qadaAt(day, prayer)
        val state = when {
            q == null -> QState.NONE
            q.done -> QState.DONE
            else -> QState.PENDING
        }
        val now = System.currentTimeMillis()
        when (Cells.opFor(status.kind, state)) {
            QadaOp.NONE -> {}
            QadaOp.INSERT_PENDING -> d.insertIgnore(listOf(Qada(day, prayer)))
            QadaOp.INSERT_DONE -> d.upsert(listOf(Qada(day, prayer, true, madeUpOn, now)))
            QadaOp.MARK_PENDING -> q?.let { d.update(it.copy(done = false, doneDay = null, doneAt = null)) }
            QadaOp.MARK_DONE -> q?.let { d.update(it.copy(done = true, doneDay = madeUpOn, doneAt = now)) }
            QadaOp.DELETE -> d.delete(day, prayer)
        }
        d.upsertLog(DayLog(day, prayer, status.id, now, d.logAt(day, prayer)?.note))
        refreshWidget(c)
    }

    /** Forgets what was chosen for a prayer. A pending prayer is removed too; a made-up one stays in the ledger. */
    suspend fun clearDayStatus(c: Context, day: Long, prayer: Int) {
        val d = Db.get(c).dao()
        val q = d.qadaAt(day, prayer)
        if (q != null && !q.done) d.delete(day, prayer)
        d.deleteLog(day, prayer)
        refreshWidget(c)
    }

    /** Removes [id]; the days that used it are moved to [moveTo] (which must have the same kind). */
    suspend fun deleteStatus(c: Context, id: Long, moveTo: Long?) {
        val d = Db.get(c).dao()
        if (moveTo != null) d.moveLogs(id, moveTo)
        d.deleteStatus(id)
    }

    /** missed=true adds pending rows (never overwrites made-up ones); false removes pending rows only. */
    suspend fun applyRange(c: Context, from: Long, to: Long, prayers: List<Int>, missed: Boolean) {
        val d = Db.get(c).dao()
        if (missed) {
            val list = ArrayList<Qada>()
            for (day in from..to) for (p in prayers) list.add(Qada(day, p))
            d.insertIgnore(list)
        } else {
            d.deletePending(from, to, prayers)
        }
    }
}
