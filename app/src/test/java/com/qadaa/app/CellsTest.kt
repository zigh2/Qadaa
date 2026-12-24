package com.qadaa.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CellsTest {

    private val defaults = mapOf(StatusKind.PERFORMED to 1L, StatusKind.MISSED to 4L, StatusKind.MADE_UP to 5L)

    @Test
    fun aPerformedStatusShowsOnlyWhenNothingIsOwed() {
        assertEquals(3L, Cells.resolveStatusId(QState.NONE, 3L, StatusKind.PERFORMED, defaults))
        assertNull(Cells.resolveStatusId(QState.NONE, null, null, defaults))
    }

    @Test
    fun aPendingPrayerShowsAMissedStatus() {
        // the user's own missed status is kept
        assertEquals(7L, Cells.resolveStatusId(QState.PENDING, 7L, StatusKind.MISSED, defaults))
        // no record, or a record that disagrees with the ledger, falls back to the default missed status
        assertEquals(4L, Cells.resolveStatusId(QState.PENDING, null, null, defaults))
        assertEquals(4L, Cells.resolveStatusId(QState.PENDING, 3L, StatusKind.PERFORMED, defaults))
    }

    @Test
    fun aMadeUpPrayerShowsAMadeUpStatus() {
        assertEquals(8L, Cells.resolveStatusId(QState.DONE, 8L, StatusKind.MADE_UP, defaults))
        // the day was logged as missed and later made up through the ledger
        assertEquals(5L, Cells.resolveStatusId(QState.DONE, 4L, StatusKind.MISSED, defaults))
    }

    @Test
    fun choosingAStatusKeepsTheLedgerInStep() {
        assertEquals(QadaOp.NONE, Cells.opFor(StatusKind.PERFORMED, QState.NONE))
        assertEquals(QadaOp.DELETE, Cells.opFor(StatusKind.PERFORMED, QState.PENDING))
        assertEquals(QadaOp.DELETE, Cells.opFor(StatusKind.PERFORMED, QState.DONE))
        assertEquals(QadaOp.INSERT_PENDING, Cells.opFor(StatusKind.MISSED, QState.NONE))
        assertEquals(QadaOp.NONE, Cells.opFor(StatusKind.MISSED, QState.PENDING))
        assertEquals(QadaOp.MARK_PENDING, Cells.opFor(StatusKind.MISSED, QState.DONE))
        assertEquals(QadaOp.INSERT_DONE, Cells.opFor(StatusKind.MADE_UP, QState.NONE))
        assertEquals(QadaOp.MARK_DONE, Cells.opFor(StatusKind.MADE_UP, QState.PENDING))
        assertEquals(QadaOp.NONE, Cells.opFor(StatusKind.MADE_UP, QState.DONE))
    }

    @Test
    fun unclosedDaysAreThoseWithAnUnrecordedPrayer() {
        val recorded = mapOf(
            10L to setOf(0, 1, 2, 3, 4),   // complete
            11L to setOf(0, 1, 2, 3),      // isha missing
            12L to setOf(0, 1, 2, 3, 4, 5), // complete (a witr record does not count as one of the five)
        )
        // day 13 has no record at all
        assertEquals(listOf(11L, 13L), Cells.unclosedDays(10, 14, recorded))
        assertEquals(emptyList<Long>(), Cells.unclosedDays(10, 10, recorded))
        // extra types alone do not complete a day
        assertEquals(listOf(20L), Cells.unclosedDays(20, 21, mapOf(20L to setOf(5, 6, 7))))
    }
}
