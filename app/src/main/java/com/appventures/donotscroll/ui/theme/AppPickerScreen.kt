package com.appventures.donotscroll.ui.theme

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.appventures.donotscroll.data.LimitSettings

data class InstalledAppUi(
    val label: String,
    val packageName: String,
    val iconBitmap: Bitmap?
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppPickerScreen(
    settings: LimitSettings,
    onSave: (LimitSettings) -> Unit
) {
    val ctx = LocalContext.current
    val pm = ctx.packageManager
    val apps by remember {
        mutableStateOf(loadApps(pm, ctx.packageName))
    }

    var selected by remember { mutableStateOf(settings.targets.toMutableSet()) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Uygulama Seç") }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = {
                onSave(settings.copy(targets = selected))
            }) { Text("Kaydet") }
        }
    ) { p ->
        LazyColumn(Modifier.padding(p).padding(16.dp)) {
            items(apps) { a ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                        .clickable {
                            if (selected.contains(a.packageName)) selected.remove(a.packageName)
                            else selected.add(a.packageName)
                        }
                        .padding(vertical = 8.dp)
                ) {
                    if (a.iconBitmap != null) {
                        Image(a.iconBitmap.asImageBitmap(), contentDescription = null, modifier = Modifier.size(40.dp))
                    } else {
                        Box(Modifier.size(40.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(a.label, style = MaterialTheme.typography.bodyLarge)
                        Text(a.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Checkbox(checked = selected.contains(a.packageName), onCheckedChange = {
                        if (it) selected.add(a.packageName) else selected.remove(a.packageName)
                    })
                }
                Divider()
            }
        }
    }
}

private fun loadApps(pm: PackageManager, selfPkg: String): List<InstalledAppUi> {
    val intent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
    val resolved = pm.queryIntentActivities(intent, 0)

    val list = resolved.mapNotNull { ri ->
        val ai = ri.activityInfo?.applicationInfo ?: return@mapNotNull null
        if (ai.packageName == selfPkg) return@mapNotNull null  // kendini gösterme
        val label = pm.getApplicationLabel(ai)?.toString() ?: ai.packageName
        val icon = try { pm.getApplicationIcon(ai.packageName) } catch (_: Throwable) { null }
        val bmp = icon?.let { d ->
            val w = maxOf(d.intrinsicWidth, 1)
            val h = maxOf(d.intrinsicHeight, 1)
            val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val c = Canvas(b); d.setBounds(0,0,w,h); d.draw(c); b
        }
        InstalledAppUi(label, ai.packageName, bmp)
    }
    // Benzersizleştir + ada göre sırala
    return list
        .distinctBy { it.packageName }
        .sortedBy { it.label.lowercase() }
}