package com.appventures.donotscroll.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.appventures.donotscroll.data.LimitSettings
import com.appventures.donotscroll.data.TimeRange
import com.appventures.donotscroll.data.WeekSchedule
import java.time.DayOfWeek

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(
    settings: LimitSettings,
    onSave: (LimitSettings) -> Unit
) {
    var enabled by remember { mutableStateOf(settings.schedule.enabled) }
    var start by remember { mutableStateOf(settings.schedule.blocks[DayOfWeek.MONDAY.value]?.firstOrNull()?.start ?: "22:00") }
    var end by remember { mutableStateOf(settings.schedule.blocks[DayOfWeek.MONDAY.value]?.firstOrNull()?.end ?: "07:00") }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Zaman Planı") }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = {
                val block = TimeRange(start, end)
                val map = DayOfWeek.values().associate { it.value to listOf(block) }
                val s = settings.copy(schedule = WeekSchedule(enabled, map))
                onSave(s)
            }) { Text("Kaydet") }
        }
    ) { p ->
        Column(Modifier.padding(p).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row {
                Switch(enabled, onCheckedChange = { enabled = it })
                Spacer(Modifier.width(8.dp))
                Text(if (enabled) "Plan etkin" else "Plan kapalı")
            }
            Text("Tüm günlere uygulanacak blok aralığı:")
            OutlinedTextField(start, { start = it }, label = { Text("Başlangıç (HH:mm)") })
            OutlinedTextField(end, { end = it }, label = { Text("Bitiş (HH:mm)") })
            Text("Örn: 22:00 - 07:00 aralığı her gün geçerli olur (geceyi aşabilir).")
        }
    }
}