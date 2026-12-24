@file:OptIn(ExperimentalMaterial3Api::class)

package com.qadaa.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

private val PALETTE: List<Int> = listOf(
    0xFF26A69A, 0xFF2E7D32, 0xFF1B5E20, 0xFFC62828, 0xFF1565C0, 0xFFF59E0B, 0xFF8B5CF6, 0xFFEA580C, 0xFF6B7280
).map { it.toInt() }

@Composable
private fun kindName(kind: Int): String = when (kind) {
    StatusKind.PERFORMED -> tr("أُدّيت في وقتها", "Performed on time")
    StatusKind.MISSED -> tr("فائتة (تدخل القضاء)", "Missed (goes to qada)")
    else -> tr("مقضيّة", "Made up")
}

/**
 * The statuses of the daily log. Names, colours and order can be changed and new statuses added; every change applies to
 * all the days that use the status, because the days only keep a reference to it.
 */
@Composable
fun StatusScreen(vm: Vm, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val ar = Settings.arabic
    val statuses by vm.statuses.collectAsStateWithLifecycle()
    val log by vm.log.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<StatusDef?>(null) }
    var adding by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<StatusDef?>(null) }
    val lastOfKind = tr("لا يمكن حذف آخر حالة من هذا النوع", "The last status of a kind cannot be deleted")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr("حالات الصلاة", "Prayer statuses")) },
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
                    "كل صلاة في «اليوم» تأخذ إحدى هذه الحالات. نوع الحالة يحدّد أثرها: «أُدّيت» لا يُنتظر قضاؤها، و«فائتة» تُضاف إلى القضاء، و«مقضيّة» تُعلَّم مقضيّة. وتعديل الاسم أو اللون ينعكس على كل الأيام.",
                    "Every prayer in Today takes one of these statuses. The kind decides what it does: performed owes nothing, missed is added to qada, made up marks it as made up. A new name or colour applies to every day that uses it."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            statuses.forEachIndexed { i, s ->
                val used = log.count { it.statusId == s.id }
                Panel(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(16.dp).background(Color(s.color), CircleShape))
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(s.label(ar), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    kindName(s.kind) + "  ·  " + tr("مستعملة في ", "used on ") + used + tr(" صلاة", " prayers"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { editing = s }) { Text(tr("تعديل", "Edit")) }
                            TextButton(onClick = { vm.moveStatus(s, -1) }, enabled = i > 0) { Text(tr("أعلى", "Up")) }
                            TextButton(onClick = { vm.moveStatus(s, 1) }, enabled = i < statuses.size - 1) { Text(tr("أسفل", "Down")) }
                            TextButton(onClick = {
                                if (statuses.count { it.kind == s.kind } <= 1) toast(ctx, lastOfKind) else deleting = s
                            }) { Text(tr("حذف", "Delete"), color = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            }
            FilledTonalButton(onClick = { adding = true }, modifier = Modifier.fillMaxWidth()) {
                Text(tr("إضافة حالة", "Add a status"))
            }
        }
    }

    if (adding) {
        StatusEditDialog(null, { vm.saveStatus(it) }) { adding = false }
    }
    editing?.let { s -> StatusEditDialog(s, { vm.saveStatus(it) }) { editing = null } }

    deleting?.let { s ->
        val used = log.count { it.statusId == s.id }
        val others = statuses.filter { it.kind == s.kind && it.id != s.id }
        var target by remember(s.id) { mutableStateOf(others.first().id) }
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(tr("حذف «", "Delete \"") + s.label(ar) + tr("»", "\"")) },
            text = {
                Column {
                    if (used > 0) {
                        Text(
                            tr(
                                "مستعملة في $used صلاة. اختر الحالة التي تنتقل إليها هذه الأيام:",
                                "Used on $used prayers. Choose the status those days move to:"
                            )
                        )
                        others.forEach { o ->
                            Row(
                                Modifier.fillMaxWidth().clickable { target = o.id }.padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = target == o.id, onClick = null)
                                Spacer(Modifier.width(8.dp))
                                Box(Modifier.size(12.dp).background(Color(o.color), CircleShape))
                                Spacer(Modifier.width(8.dp))
                                Text(o.label(ar))
                            }
                        }
                    } else {
                        Text(tr("لا توجد أيام تستعملها. سيُحذف التعريف فقط.", "No day uses it. Only the definition is deleted."))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteStatus(s.id, if (used > 0) target else null)
                    deleting = null
                }) { Text(tr("حذف", "Delete"), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(tr("إلغاء", "Cancel")) } }
        )
    }
}

@Composable
private fun StatusEditDialog(initial: StatusDef?, onSave: (StatusDef) -> Unit, onDismiss: () -> Unit) {
    var nameAr by remember { mutableStateOf(initial?.nameAr ?: "") }
    var nameEn by remember { mutableStateOf(initial?.nameEn ?: "") }
    var kind by remember { mutableStateOf(initial?.kind ?: StatusKind.PERFORMED) }
    var color by remember { mutableStateOf(initial?.color ?: PALETTE[0]) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) tr("حالة جديدة", "New status") else tr("تعديل الحالة", "Edit status")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = nameAr, onValueChange = { nameAr = it }, singleLine = true,
                    label = { Text(tr("الاسم بالعربية", "Arabic name")) }, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nameEn, onValueChange = { nameEn = it }, singleLine = true,
                    label = { Text(tr("الاسم بالإنجليزية", "English name")) }, modifier = Modifier.fillMaxWidth()
                )
                Text(tr("النوع", "Kind"), style = MaterialTheme.typography.labelLarge)
                listOf(StatusKind.PERFORMED, StatusKind.MISSED, StatusKind.MADE_UP).forEach { k ->
                    FilterChip(
                        selected = kind == k,
                        onClick = { kind = k },
                        enabled = initial == null, // the kind of an existing status cannot change: past days rely on it
                        label = { Text(kindName(k)) }
                    )
                }
                Text(tr("اللون", "Colour"), style = MaterialTheme.typography.labelLarge)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PALETTE.forEach { c ->
                        Box(
                            Modifier.size(34.dp).background(Color(c), CircleShape)
                                .border(
                                    BorderStroke(if (c == color) 3.dp else 0.dp, MaterialTheme.colorScheme.onSurface),
                                    CircleShape
                                )
                                .clickable { color = c }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = nameAr.isNotBlank() || nameEn.isNotBlank(),
                onClick = {
                    val ar = nameAr.trim().ifBlank { nameEn.trim() }
                    val en = nameEn.trim().ifBlank { nameAr.trim() }
                    val base = initial ?: StatusDef(nameAr = ar, nameEn = en, kind = kind, color = color, sortOrder = 0)
                    onSave(base.copy(nameAr = ar, nameEn = en, kind = kind, color = color))
                    onDismiss()
                }
            ) { Text(tr("حفظ", "Save")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("إلغاء", "Cancel")) } }
    )
}
