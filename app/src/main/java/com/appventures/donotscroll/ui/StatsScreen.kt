package com.appventures.donotscroll.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.appventures.donotscroll.data.Prefs
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONObject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(prefs: Prefs) {
    val scope = rememberCoroutineScope()
    var today by remember { mutableStateOf("--") }
    var list by remember { mutableStateOf(listOf<Pair<String,Int>>()) }

    LaunchedEffect(Unit) {
        val (d, j) = prefs.usageFlow().first()
        today = d
        val jo = JSONObject(j)
        val tmp = mutableListOf<Pair<String,Int>>()
        jo.keys().forEach { k -> tmp.add(k to jo.getInt(k)) }
        list = tmp.sortedByDescending { it.second }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("İstatistikler") }) }) { p ->
        Column(Modifier.padding(p).padding(16.dp)) {
            Text("Tarih: $today", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(12.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(list) { (pkg, min) ->
                    ElevatedCard {
                        Row(Modifier.fillMaxWidth().padding(12.dp), Arrangement.SpaceBetween) {
                            Text(pkg)
                            Text("$min dk")
                        }
                    }
                }
            }
        }
    }
}
