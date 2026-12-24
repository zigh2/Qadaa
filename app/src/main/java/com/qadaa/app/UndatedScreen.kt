@file:OptIn(ExperimentalMaterial3Api::class)

package com.qadaa.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * The balance without dates: how many prayers of each type are owed when the days they were missed are not known.
 * Typing a number sets how many are still pending; the ones already made up are never touched.
 */
@Composable
fun UndatedScreen(vm: Vm, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val ar = Settings.arabic
    val all by vm.all.collectAsStateWithLifecycle()
    val types = Settings.activeTypes()
    val count = PrayerType.values().size

    val pendingU = remember(all) {
        List(count) { p -> all.count { it.prayer == p && !it.done && Undated.isUndated(it.day) } }
    }
    val doneU = remember(all) {
        List(count) { p -> all.count { it.prayer == p && it.done && Undated.isUndated(it.day) } }
    }
    val dated = remember(all) {
        List(count) { p -> all.count { it.prayer == p && !it.done && !Undated.isUndated(it.day) } }
    }
    val fields = remember { mutableStateMapOf<Int, String>() }
    LaunchedEffect(pendingU) {
        types.forEach { fields[it.ordinal] = pendingU[it.ordinal].toString() }
    }
    val typed = List(count) { p -> fields[p]?.toIntOrNull() ?: pendingU[p] }
    val savedMsg = tr("تم الحفظ", "Saved")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr("الرصيد بلا تاريخ", "Balance without dates")) },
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
            Text(
                tr(
                    "اكتب عدد الصلوات المتبقية من كل نوع حين لا تعرف تواريخها. تُعدّ أقدم من أي تاريخ، فتُقضى أولاً في وضع «الأقدم أولاً»، وتبقى داخل الإحصائيات والنسخ الاحتياطي. يمكنك تعديل الرقم لاحقاً.",
                    "Type how many prayers of each type are still owed when you do not know their dates. They count as older than any date, so they are made up first with \"Oldest first\", and they stay in the statistics and the backup. You can change a number later."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            types.forEach { t ->
                val o = t.ordinal
                Panel(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = fields[o] ?: "",
                                onValueChange = { v -> fields[o] = v.filter { ch -> ch.isDigit() }.take(6) },
                                label = { Text(t.label(ar)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            Rakaat.of(o)?.let { r ->
                                Text(
                                    "× $r " + tr("ركعات", "rak'ahs"),
                                    Modifier.padding(start = 12.dp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text(
                            tr("مؤرَّخ متبقٍ: ", "Dated pending: ") + dated[o] + "  ·  " +
                                tr("قُضي من بلا تاريخ: ", "Made up from undated: ") + doneU[o],
                            Modifier.padding(top = 6.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Panel(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text(
                        tr("المجموع بلا تاريخ: ", "Undated total: ") + types.sumOf { typed[it.ordinal] } +
                            tr(" صلاة · ", " prayers · ") + Rakaat.total(typed) + tr(" ركعة", " rak'ahs"),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Button(
                onClick = {
                    types.forEach { t ->
                        val n = fields[t.ordinal]?.toIntOrNull()
                        if (n != null && n != pendingU[t.ordinal]) vm.setUndated(t.ordinal, n)
                    }
                    toast(ctx, savedMsg)
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(tr("حفظ", "Save")) }
        }
    }
}
