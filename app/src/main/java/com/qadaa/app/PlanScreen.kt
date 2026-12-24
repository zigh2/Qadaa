@file:OptIn(ExperimentalMaterial3Api::class)

package com.qadaa.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import java.util.Locale

/** What is still owed, as a count per prayer index (types that are switched off count as zero). */
private fun remainingOf(all: List<Qada>, active: Set<Int>): List<Int> =
    PrayerType.values().map { t ->
        if (t.ordinal in active) all.count { it.prayer == t.ordinal && !it.done } else 0
    }

private fun doneByDayOf(all: List<Qada>, active: Set<Int>): Map<Long, Int> =
    all.filter { it.done && it.doneDay != null && it.prayer in active }.groupingBy { it.doneDay!! }.eachCount()

/** The card on the home screen: today's quota and progress, or a button that opens the planner. */
@Composable
fun PlanCard(all: List<Qada>, onOpen: () -> Unit) {
    val active = Settings.activeTypes().map { it.ordinal }.toSet()
    if (Settings.planTarget == 0L) {
        Panel(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp)) {
                Text(tr("خطة الانتهاء", "Completion plan"), fontWeight = FontWeight.SemiBold)
                Text(
                    tr("حدّد تاريخاً وتُوزَّع الصلوات المتبقية على الأيام.", "Pick a date and what is left is spread over the days."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FilledTonalButton(onClick = onOpen, modifier = Modifier.padding(top = 8.dp)) { Text(tr("ارسم خطة", "Make a plan")) }
            }
        }
        return
    }
    val td = today()
    val rest = Settings.planRest
    val remaining = remember(all, active) { remainingOf(all, active) }
    val doneTodayBy = remember(all, active) {
        all.filter { it.done && it.doneDay == td && it.prayer in active }.groupingBy { it.prayer }.eachCount()
    }
    val doneToday = doneTodayBy.values.sum()
    // the quota of the day is worked out from what was left when the day began
    val startOfDay = remember(remaining, doneTodayBy) {
        remaining.mapIndexed { i, n -> n + (doneTodayBy[i] ?: 0) }
    }
    val res = remember(startOfDay, Settings.planTarget, rest, Settings.planMax) {
        Plan.compute(startOfDay, td, Settings.planTarget, rest, Settings.planMax)
    }
    Panel(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    tr("خطتك حتى ", "Your plan until ") + fmt(Settings.planTarget), Modifier.weight(1f),
                    fontWeight = FontWeight.SemiBold
                )
                TextButton(onClick = onOpen) { Text(tr("التفاصيل", "Details")) }
            }
            if (remaining.sum() == 0) {
                Text(tr("لا شيء متبقٍ. ما شاء الله.", "Nothing is left."), style = MaterialTheme.typography.bodyMedium)
            } else if (!res.feasible) {
                Text(
                    tr("الخطة غير ممكنة بهذا التاريخ والحد اليومي. افتح التفاصيل.", "The plan is not possible with this date and limit. Open the details."),
                    color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall
                )
            } else {
                val quota = res.todayTotal
                Text(
                    tr("اليوم: ", "Today: ") + doneToday + tr(" من ", " of ") + quota + "   ·   " +
                        tr("المتبقي ", "left ") + remaining.sum() + tr(" في ", " in ") + res.days + tr(" يوم", " days"),
                    style = MaterialTheme.typography.bodyMedium
                )
                LinearProgressIndicator(
                    progress = { if (quota == 0) 1f else (doneToday.toFloat() / quota).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                )
            }
        }
    }
}

/** The planner: pick the date, rest days and a daily limit, and see what each day needs and whether the pace is enough. */
@Composable
fun PlanScreen(vm: Vm, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val ar = Settings.arabic
    val scope = rememberCoroutineScope()
    val all by vm.all.collectAsStateWithLifecycle()
    val active = Settings.activeTypes().map { it.ordinal }.toSet()
    val td = today()
    var showDate by remember { mutableStateOf(false) }

    val remaining = remember(all, active) { remainingOf(all, active) }
    val doneByDay = remember(all, active) { doneByDayOf(all, active) }
    val target = Settings.planTarget
    val rest = Settings.planRest
    val max = Settings.planMax
    val total = remaining.sum()
    val res = if (target > 0L) Plan.compute(remaining, td, target, rest, max) else null
    val schedule = remember(remaining, target, rest) {
        if (target > 0L) Plan.schedule(remaining, td, target, rest) else emptyList()
    }
    val recent = (0 until 14).sumOf { doneByDay[td - it] ?: 0 } / 14.0
    val finish = Plan.paceFinish(total, recent, td)

    val csvOut = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { u ->
        if (u != null) scope.launch {
            val types = PrayerType.values().filter { it.ordinal in active }
            val sb = StringBuilder("\uFEFF")
            sb.append("date,").append(types.joinToString(",") { it.label(ar) }).append(",total\n")
            schedule.forEach { d ->
                sb.append(fmt(d.day)).append(',').append(types.joinToString(",") { d.counts[it.ordinal].toString() })
                    .append(',').append(d.total).append('\n')
            }
            Backup.writeText(ctx, u, sb.toString())
            toast(ctx, if (ar) "تم الحفظ" else "Saved")
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr("خطة الانتهاء", "Completion plan")) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null) }
                }
            )
        }
    ) { pad ->
        Column(
            Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Panel(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("المتبقي", "Still owed"), style = MaterialTheme.typography.labelLarge)
                    Text(
                        total.toString() + tr(" صلاة", " prayers") + "   ·   " + Rakaat.total(remaining) + tr(" ركعة", " rak'ahs"),
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold
                    )
                }
            }

            Panel(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("تاريخ الانتهاء", "Finish by"), style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        FilledTonalButton(onClick = { showDate = true }) {
                            Text(if (target == 0L) tr("اختر التاريخ", "Pick a date") else fmt(target))
                        }
                        if (target != 0L) TextButton(onClick = { Settings.planTarget = 0L; Settings.save() }) {
                            Text(tr("إلغاء الخطة", "Remove the plan"))
                        }
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(91 to tr("3 أشهر", "3 months"), 182 to tr("6 أشهر", "6 months"), 365 to tr("سنة", "1 year"), 730 to tr("سنتان", "2 years"))
                            .forEach { (days, label) ->
                                AssistChip(onClick = { Settings.planTarget = td + days; Settings.save() }, label = { Text(label) })
                            }
                    }
                    Text(tr("أيام الراحة (لا قضاء فيها)", "Rest days (no qada)"), style = MaterialTheme.typography.labelLarge)
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val names = mapOf(
                            6 to tr("السبت", "Sat"), 7 to tr("الأحد", "Sun"), 1 to tr("الاثنين", "Mon"), 2 to tr("الثلاثاء", "Tue"),
                            3 to tr("الأربعاء", "Wed"), 4 to tr("الخميس", "Thu"), 5 to tr("الجمعة", "Fri")
                        )
                        listOf(6, 7, 1, 2, 3, 4, 5).forEach { wd ->
                            FilterChip(
                                selected = wd in rest,
                                onClick = {
                                    Settings.planRest = if (wd in rest) rest - wd else rest + wd
                                    Settings.save()
                                },
                                label = { Text(names[wd] ?: "") }
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(tr("حد أقصى يومي (0 = بلا حد)", "Daily limit (0 = none)"), Modifier.weight(1f))
                        Stepper(max, 0, 60) { Settings.planMax = it; Settings.save() }
                    }
                }
            }

            if (res != null && total > 0) {
                if (!res.feasible) {
                    Panel(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp)) {
                            Text(
                                if (res.days == 0) tr("التاريخ المختار لا يتيح أي يوم.", "The chosen date leaves no day.")
                                else tr("بهذا الحد اليومي لا يكفي الوقت.", "The time is not enough with this daily limit."),
                                color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold
                            )
                            res.earliestFinish?.let {
                                Text(tr("أقرب انتهاء ممكن: ", "Earliest possible finish: ") + fmt(it))
                            }
                        }
                    }
                } else {
                    Panel(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(tr("المطلوب يومياً", "Needed each day"), style = MaterialTheme.typography.labelLarge)
                            Text(
                                String.format(Locale.US, "%.1f", res.perDayAvg) + tr(" صلاة في المتوسط · ", " prayers on average · ") +
                                    res.days + tr(" يوماً متاحاً", " days available"),
                                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold
                            )
                            Text(
                                PrayerType.values().filter { it.ordinal in active && res.perDayByPrayer[it.ordinal] > 0 }
                                    .joinToString("  ·  ") { it.label(ar) + " " + res.perDayByPrayer[it.ordinal] },
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                tr("اليوم: ", "Today: ") + res.todayTotal,
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Panel(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(tr("وتيرتك", "Your pace"), style = MaterialTheme.typography.labelLarge)
                        Text(
                            tr("آخر 14 يوماً: ", "Last 14 days: ") + String.format(Locale.US, "%.1f", recent) + tr(" صلاة يومياً", " prayers a day"),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (finish == null) {
                            Text(tr("لا قضاء مسجّل مؤخراً لتقدير الانتهاء.", "Nothing made up lately to estimate the finish."), style = MaterialTheme.typography.bodySmall)
                        } else {
                            val onTrack = target > 0L && finish <= target
                            Text(
                                tr("الانتهاء بهذه الوتيرة: ", "Finish at this pace: ") + fmt(finish),
                                fontWeight = FontWeight.SemiBold,
                                color = if (target == 0L || onTrack) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                            if (target > 0L) {
                                Text(
                                    if (onTrack) tr("أنت على المسار.", "You are on track.")
                                    else tr("متأخر عن الخطة بنحو ", "Behind the plan by about ") + (finish - target) + tr(" يوماً", " days"),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }

                if (res.feasible) {
                    Panel(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp)) {
                            Text(tr("المتبقي عبر الزمن", "Remaining over time"), style = MaterialTheme.typography.labelLarge)
                            val span = 30
                            val actual = Plan.burnDown(total, doneByDay, td, span)
                            val ideal = Plan.idealRemaining(schedule, total)
                            PlanChart(actual, ideal, td, span)
                            Text(
                                tr("الخط الممتلئ: ما تحقق، والخط الثاني: المسار المطلوب.", "Solid line: what happened. Second line: the planned path."),
                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (schedule.isNotEmpty()) {
                    Panel(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(tr("جدول الأيام القادمة", "Coming days"), style = MaterialTheme.typography.labelLarge)
                            val types = PrayerType.values().filter { it.ordinal in active }
                            schedule.take(10).forEach { d ->
                                Text(
                                    fmt(d.day) + "   " + types.filter { d.counts[it.ordinal] > 0 }
                                        .joinToString(" · ") { it.label(ar) + " " + d.counts[it.ordinal] } + "   = " + d.total,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            if (schedule.size > 10) {
                                Text("…", style = MaterialTheme.typography.bodySmall)
                            }
                            OutlinedButton(
                                onClick = { csvOut.launch("qadaa-plan-" + java.time.LocalDate.now() + ".csv") },
                                modifier = Modifier.padding(top = 8.dp).fillMaxWidth()
                            ) { Text(tr("تصدير الجدول كاملاً (CSV)", "Export the full schedule (CSV)")) }
                        }
                    }
                }
            } else if (total == 0) {
                Text(tr("لا شيء متبقٍ للقضاء.", "Nothing is left to make up."), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }

    if (showDate) {
        DateDialog(if (target > 0L) target else td + 182, { Settings.planTarget = maxOf(it, td); Settings.save() }) { showDate = false }
    }
}

/** Remaining prayers: the last [span] days as a solid line and the planned path from today to the finish as a second line. */
@Composable
private fun PlanChart(actual: List<Int>, ideal: List<Pair<Long, Int>>, today: Long, span: Int) {
    val lineA = MaterialTheme.colorScheme.primary
    val lineI = MaterialTheme.colorScheme.secondary
    Canvas(Modifier.fillMaxWidth().height(160.dp).padding(vertical = 8.dp)) {
        val w = size.width
        val h = size.height
        val firstDay = today - (span - 1)
        val lastDay = maxOf(today + 1, ideal.lastOrNull()?.first ?: today)
        val xr = (lastDay - firstDay).toFloat()
        val maxV = maxOf(actual.maxOrNull() ?: 0, 1).toFloat()
        fun x(d: Long): Float = (d - firstDay) / xr * w
        fun y(v: Int): Float = h - v / maxV * h

        val pa = Path()
        actual.forEachIndexed { i, v ->
            val px = x(firstDay + i)
            val py = y(v)
            if (i == 0) pa.moveTo(px, py) else pa.lineTo(px, py)
        }
        drawPath(pa, lineA, style = Stroke(width = 5f))

        val pi = Path()
        pi.moveTo(x(today), y(actual.lastOrNull() ?: 0))
        ideal.forEach { (d, v) -> pi.lineTo(x(d), y(v)) }
        drawPath(pi, lineI, style = Stroke(width = 5f))
    }
}
