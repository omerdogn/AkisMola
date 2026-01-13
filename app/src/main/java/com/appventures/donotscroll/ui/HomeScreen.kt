package com.appventures.donotscroll.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.appventures.donotscroll.data.LimitSettings
import com.appventures.donotscroll.data.Prefs
import com.appventures.donotscroll.util.Security
import androidx.compose.ui.platform.LocalContext
import com.appventures.donotscroll.ui.theme.AppPickerScreen
import android.net.Uri

enum class Tab { SETTINGS, APPS, SCHEDULE, STATS, LOCK }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenAccessibility: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    vm: FocusViewModel = viewModel()
) {
    val settings by vm.settings.collectAsState()
    var tab by remember { mutableStateOf(Tab.SETTINGS) }

    val context = LocalContext.current.applicationContext
    val prefsField: Prefs = remember(context) { Prefs(context) }

    var showDisclosure by remember { mutableStateOf(!settings.onboardingAccepted) }
    var askPin by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf("") }

    // Eğer kilit etkin ve ayarlar sekmesine geçiliyorsa PIN sor
    LaunchedEffect(tab, settings.lockEnabled) {
        if (tab == Tab.SETTINGS && settings.lockEnabled) {
            askPin = true
            pinInput = ""; pinError = ""
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("AkışMola") }) }
    ) { p ->
        Column(Modifier.padding(p)) {

            ScrollableTabRow(selectedTabIndex = tab.ordinal) {
                Tab.entries.forEachIndexed { idx, t ->
                    Tab(
                        selected = tab.ordinal == idx,
                        onClick = { tab = t },
                        text = { Text( when(t){
                            Tab.SETTINGS -> "Ayarlar"
                            Tab.APPS -> "Uygulamalar"
                            Tab.SCHEDULE -> "Zaman Planı"
                            Tab.STATS -> "İstatistik"
                            Tab.LOCK -> "Kilit"
                        }) }
                    )
                }
            }

            when (tab) {
                Tab.SETTINGS -> SettingsPane(
                    settings = settings,
                    onOpenAccessibility = onOpenAccessibility,
                    onOpenUsageAccess = onOpenUsageAccess,
                    onSave = { vm.updateSettings(it) },
                    askPin = askPin,
                    pinInput = pinInput,
                    onPinInput = { pinInput = it },
                    pinError = pinError,
                    onPinConfirm = {
                        if (settings.pinHash != null && Security.sha256(pinInput) != settings.pinHash) {
                            pinError = "PIN yanlış"
                        } else {
                            askPin = false
                            pinInput = ""; pinError = ""
                        }
                    }
                )
                Tab.APPS -> AppPickerScreen(settings) { vm.updateSettings(it) }
                Tab.SCHEDULE -> ScheduleScreen(settings) { vm.updateSettings(it) }
                Tab.STATS -> StatsScreen(prefsField)
                Tab.LOCK -> PinLockScreen(settings) { vm.updateSettings(it) }
            }
        }

        if (showDisclosure) {
            AlertDialog(
                onDismissRequest = {},
                title = { Text("Erişilebilirlik İzni Hakkında") },
                text = { Text("AkışMola, kısa video tüketimini sınırlamak için Android Erişilebilirlik Servisini kullanır. Bu izin, hangi uygulamanın ekranda olduğunu anlamamızı ve süre dolduğunda nazik bir mola ekranı göstermemizi sağlar. Bu izni Ayarlar > Erişilebilirlik’ten istediğin zaman kapatabilirsin.") },
                confirmButton = {
                    Button(onClick = {
                        val s = settings.copy(onboardingAccepted = true)
                        vm.updateSettings(s)
                        showDisclosure = false
                    }) { Text("Anladım") }
                },
                dismissButton = {
                    OutlinedButton(onClick = {
                        // İzni hemen açmak isteyebilir
                        onOpenAccessibility()
                    }) { Text("Erişilebilirliği Aç") }
                }
            )
        }
    }
}

@Composable
private fun SettingsPane(
    settings: LimitSettings,
    onOpenAccessibility: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onSave: (LimitSettings) -> Unit,
    askPin: Boolean,
    pinInput: String,
    onPinInput: (String) -> Unit,
    pinError: String,
    onPinConfirm: () -> Unit
) {
    var daily by remember { mutableStateOf(settings.dailyMinutes.toString()) }
    var session by remember { mutableStateOf(settings.sessionMinutes.toString()) }
    var brk by remember { mutableStateOf(settings.breakMinutes.toString()) }
    var enabled by remember { mutableStateOf(settings.enabled) }

    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {

        if (askPin) {
            OutlinedTextField(
                value = pinInput, onValueChange = onPinInput,
                label = { Text("PIN") },
                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation()
            )
            if (pinError.isNotBlank()) Text(pinError, color = MaterialTheme.colorScheme.error)
            Button(onClick = onPinConfirm) { Text("Devam") }
            return@Column
        }

        Text("Shorts/Reels izleme sınırlarını ayarla", style = MaterialTheme.typography.titleMedium)

        OutlinedTextField(daily, { daily = it }, label = { Text("Günlük dakika") })
        OutlinedTextField(session, { session = it }, label = { Text("Seans dakika") })
        OutlinedTextField(brk, { brk = it }, label = { Text("Mola (dk)") })

        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Switch(checked = enabled, onCheckedChange = { enabled = it })
            Spacer(Modifier.width(8.dp)); Text(if (enabled) "Etkin" else "Kapalı")
        }

        Button(onClick = {
            onSave(
                settings.copy(
                    dailyMinutes = daily.toIntOrNull() ?: 20,
                    sessionMinutes = session.toIntOrNull() ?: 10,
                    breakMinutes = brk.toIntOrNull() ?: 5,
                    enabled = enabled
                )
            )
        }) { Text("Kaydet") }

        Divider()
        Text("Gerekli izinler", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onOpenAccessibility) { Text("Erişilebilirlik Aç") }
            OutlinedButton(onClick = onOpenUsageAccess) { Text("Kullanım Erişimi (opsiyonel)") }
        }
        Text("Not: Erişilebilirliği açtığınızda uygulama, siz kapatana kadar arka planda açık kalır.")
    }
}