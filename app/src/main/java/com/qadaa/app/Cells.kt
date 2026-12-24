package com.qadaa.app

/** What a status means. Every status the user creates has one of these kinds, and the kind decides what it does. */
object StatusKind {
    /** The prayer was performed on time (alone, in congregation, ...). Nothing is owed. */
    const val PERFORMED = 0

    /** The prayer was missed: a pending prayer is added to the ledger for that day. */
    const val MISSED = 1

    /** The prayer was missed and has been made up. */
    const val MADE_UP = 2
}

/** State of a (day, prayer) in the qada ledger. */
object QState {
    const val NONE = -1
    const val PENDING = 0
    const val DONE = 1
}

/** What has to happen to the ledger row of a (day, prayer) when a status is chosen for it. */
enum class QadaOp { NONE, INSERT_PENDING, INSERT_DONE, MARK_PENDING, MARK_DONE, DELETE }

object Cells {

    /**
     * The status shown for a (day, prayer): the one the user chose if it still agrees with the ledger, otherwise the
     * first status of the matching kind ([defaults] maps a kind to that status). Null when nothing is recorded.
     */
    fun resolveStatusId(q: Int, logStatusId: Long?, logKind: Int?, defaults: Map<Int, Long>): Long? = when (q) {
        QState.DONE -> if (logKind == StatusKind.MADE_UP && logStatusId != null) logStatusId else defaults[StatusKind.MADE_UP]
        QState.PENDING -> if (logKind == StatusKind.MISSED && logStatusId != null) logStatusId else defaults[StatusKind.MISSED]
        else -> if (logKind == StatusKind.PERFORMED) logStatusId else null
    }

    /** The change to the ledger that makes it agree with a chosen status of [kind]. */
    fun opFor(kind: Int, q: Int): QadaOp = when (kind) {
        StatusKind.PERFORMED -> if (q == QState.NONE) QadaOp.NONE else QadaOp.DELETE
        StatusKind.MISSED -> when (q) {
            QState.NONE -> QadaOp.INSERT_PENDING
            QState.PENDING -> QadaOp.NONE
            else -> QadaOp.MARK_PENDING
        }
        else -> when (q) {
            QState.NONE -> QadaOp.INSERT_DONE
            QState.PENDING -> QadaOp.MARK_DONE
            else -> QadaOp.NONE
        }
    }

    /**
     * Days in [start] until [endExclusive] on which at least one of the five daily prayers has no record at all.
     * [recorded] maps a day to the prayers (0..4) that have a status or a ledger row.
     */
    fun unclosedDays(start: Long, endExclusive: Long, recorded: Map<Long, Set<Int>>): List<Long> {
        val out = ArrayList<Long>()
        var d = start
        while (d < endExclusive) {
            if ((recorded[d]?.count { it in 0..4 } ?: 0) < 5) out.add(d)
            d++
        }
        return out
    }
}
