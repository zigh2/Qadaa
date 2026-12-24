@file:OptIn(ExperimentalMaterial3Api::class)

package com.qadaa.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
private fun kindHint(kind: Int): String = when (kind) {
    StatusKind.PERFORMED -> tr("أُدّيت في وقتها", "Performed on time")
    StatusKind.MISSED -> tr("فائتة — تُضاف إلى القضاء", "Missed — added to qada")
    else -> tr("قُضيت", "Made up")
}

/** A coloured pill with the name of a status, or a "Record" button while nothing is recorded. */
@Composable
fun StatusChip(st: StatusDef?, onClick: () -> Unit) {
    val ar = LocalAr.current
    if (st == null) {
        OutlinedButton(onClick = onClick) { Text(tr("سجّل", "Record")) }
        return
    }
    val c = Color(st.color)
    Surface(onClick = onClick, shape = RoundedCornerShape(50), color = c.copy(alpha = 0.18f)) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).background(c, CircleShape))
            Spacer(Modifier.width(8.dp))
            Text(st.label(ar), color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
        }
    }
}

/**
 * The daily log: one status for each of the five prayers of a day (today by default, any earlier day by choice).
 * A missed prayer goes to the qada ledger by itself, and "close the day" turns every unrecorded prayer into a missed one.
 */
@Composable
fun TodayScreen(vm: Vm) {
    val ar = Settings.arabic
    val all by vm.all.collectAsStateWithLifecycle()
    val log by vm.log.collectAsStateWithLifecycle()
    val statuses by vm.statuses.collectAsStateWithLifecycle()
    var day by rememberSaveable { mutableStateOf(today()) }
    var picking by remember { mutableStateOf<Int?>(null) }
    var showDate by remember { mutableStateOf(false) }
    var confirmClose by remember { mutableStateOf(false) }

    // The day log is checked from the day it is first opened, so earlier days are never flagged as unclosed.
    LaunchedEffect(Unit) {
        if (Settings.logStart == 0L) {
            Settings.logStart = today()
            Settings.save()
        }
    }

    val byId = remember(statuses) { statuses.associateBy { it.id } }
    val defaults = remember(statuses) { statuses.groupBy { it.kind }.mapValues { it.value.first().id } }
    val qadaIdx = remember(all) { all.filter { !Undated.isUndated(it.day) }.associateBy { Pair(it.day, it.prayer) } }
    val logIdx = remember(log) { log.associateBy { Pair(it.day, it.prayer) } }

    fun stateAt(d: Long, p: Int): Int {
        val q = qadaIdx[Pair(d, p)]
        return if (q == null) QState.NONE else if (q.done) QState.DONE else QState.PENDING
    }

    fun statusAt(d: Long, p: Int): StatusDef? {
        val l = logIdx[Pair(d, p)]
        val id = Cells.resolveStatusId(stateAt(d, p), l?.statusId, l?.let { byId[it.statusId]?.kind }, defaults)
        return if (id == null) null else byId[id]
    }

    val recorded = remember(all, log) { recordedByDay(all, log) }
    val unclosed = remember(recorded, day) {
        if (Settings.logStart > 0L) Cells.unclosedDays(Settings.logStart, today(), recorded) else emptyList()
    }
    val now = (0..4).map { statusAt(day, it) }
    val open = (0..4).filter { now[it] == null }
    val performed = now.count { it != null && it.kind == StatusKind.PERFORMED }
    val missed = now.count { it != null && it.kind == StatusKind.MISSED }
    val madeUp = now.count { it != null && it.kind == StatusKind.MADE_UP }

    // the last seven days up to the chosen one
    var weekPerformed = 0
    var weekRecorded = 0
    for (d in (day - 6)..day) for (p in 0..4) {
        val s = statusAt(d, p) ?: continue
        weekRecorded++
        if (s.kind == StatusKind.PERFORMED) weekPerformed++
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { day -= 1 }) { Text(tr("السابق", "Prev")) }
            FilledTonalButton(onClick = { showDate = true }) {
                Text((if (day == today()) tr("اليوم", "Today") + " · " else "") + fmt(day))
            }
            OutlinedButton(onClick = { day += 1 }, enabled = day < today()) { Text(tr("التالي", "Next")) }
        }

        if (unclosed.isNotEmpty()) {
            Panel(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        tr("أيام سابقة لم تُغلق: ", "Earlier days not closed: ") + unclosed.size,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        tr("فيها صلوات بلا تسجيل. راجِعها أو أغلقها.", "They have prayers with no record. Review or close them."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = { day = unclosed.first() }) { Text(tr("الانتقال لأقدم يوم", "Go to the oldest day")) }
                }
            }
        }

        if (statuses.isEmpty()) {
            Text(
                tr("لا توجد حالات. أضفها من الإعدادات ← حالات الصلاة.", "No statuses. Add them in Settings → Prayer statuses."),
                color = MaterialTheme.colorScheme.error
            )
        }

        for (p in 0..4) {
            Panel(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.padding(start = 16.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        PrayerType.values()[p].label(ar), Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold
                    )
                    StatusChip(now[p]) { picking = p }
                }
            }
        }

        FilledTonalButton(onClick = { confirmClose = true }, enabled = open.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
            Text(tr("إغلاق اليوم (غير المسجّل يصبح فائتاً)", "Close the day (unrecorded becomes missed)"))
        }

        Panel(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    tr("أُدّيت ", "Performed ") + performed + "  ·  " + tr("فائتة ", "Missed ") + missed + "  ·  " +
                        tr("قُضيت ", "Made up ") + madeUp + "  ·  " + tr("غير مسجّلة ", "Unrecorded ") + open.size,
                    style = MaterialTheme.typography.bodyMedium
                )
                if (weekRecorded > 0) {
                    Text(
                        tr("آخر 7 أيام: أُدّيت في وقتها ", "Last 7 days: performed on time ") + weekPerformed +
                            tr(" من ", " of ") + weekRecorded + tr(" مسجّلة", " recorded"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showDate) DateDialog(day, { day = minOf(it, today()) }) { showDate = false }

    picking?.let { p ->
        AlertDialog(
            onDismissRequest = { picking = null },
            title = { Text(PrayerType.values()[p].label(ar) + " · " + fmt(day)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    statuses.forEach { s ->
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                vm.chooseStatus(day, p, s)
                                picking = null
                            }.padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(14.dp).background(Color(s.color), CircleShape))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(s.label(ar), fontWeight = FontWeight.SemiBold)
                                Text(
                                    kindHint(s.kind), style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.clearStatus(day, p)
                    picking = null
                }) { Text(tr("مسح التسجيل", "Clear")) }
            },
            dismissButton = { TextButton(onClick = { picking = null }) { Text(tr("إلغاء", "Cancel")) } }
        )
    }

    if (confirmClose) {
        val missedDef = defaults[StatusKind.MISSED]?.let { byId[it] }
        AlertDialog(
            onDismissRequest = { confirmClose = false },
            title = { Text(tr("إغلاق اليوم", "Close the day")) },
            text = {
                Text(
                    tr(
                        "ستُسجَّل هذه الصلوات «فائتة» وتُضاف إلى القضاء بتاريخ ${fmt(day)}: ",
                        "These prayers will be recorded as missed and added to qada for ${fmt(day)}: "
                    ) + open.joinToString("، ") { PrayerType.values()[it].label(ar) }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (missedDef != null) open.forEach { vm.chooseStatus(day, it, missedDef) }
                    confirmClose = false
                }) { Text(tr("تأكيد", "Confirm")) }
            },
            dismissButton = { TextButton(onClick = { confirmClose = false }) { Text(tr("إلغاء", "Cancel")) } }
        )
    }
}
