package com.appventures.donotscroll.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.appventures.donotscroll.data.LimitSettings
import com.appventures.donotscroll.util.Security

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PinLockScreen(
    settings: LimitSettings,
    onSave: (LimitSettings) -> Unit
) {
    var enabled by remember { mutableStateOf(settings.lockEnabled) }
    var pin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var current by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Ayar Kilidi (PIN)") }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = {
                // Eğer daha önce pin varsa ve değişiklik yapılacaksa mevcut doğrulansın
                if (settings.lockEnabled && settings.pinHash != null) {
                    if (Security.sha256(current) != settings.pinHash) {
                        msg = "Mevcut PIN yanlış"
                        return@ExtendedFloatingActionButton
                    }
                }
                val newHash = if (enabled) {
                    if (pin.isBlank() || pin != confirm) {
                        msg = "PIN doğrulanamadı"; return@ExtendedFloatingActionButton
                    }
                    Security.sha256(pin)
                } else null

                onSave(settings.copy(lockEnabled = enabled, pinHash = newHash))
                msg = if (enabled) "PIN ayarlandı" else "Kilit kapatıldı"
                pin = ""; confirm = ""; current = ""
            }) { Text("Kaydet") }
        }
    ) { p ->
        Column(
            Modifier.padding(p).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(enabled, onCheckedChange = { enabled = it })
                Spacer(Modifier.width(8.dp))
                Text(if (enabled) "Kilit etkin" else "Kilit kapalı")
            }
            if (settings.lockEnabled && settings.pinHash != null) {
                OutlinedTextField(current, { current = it }, label = { Text("Mevcut PIN") },
                    visualTransformation = PasswordVisualTransformation())
            }
            if (enabled) {
                OutlinedTextField(pin, { pin = it }, label = { Text("Yeni PIN") },
                    visualTransformation = PasswordVisualTransformation())
                OutlinedTextField(confirm, { confirm = it }, label = { Text("Yeni PIN (tekrar)") },
                    visualTransformation = PasswordVisualTransformation())
            }
            if (msg.isNotBlank()) Text(msg, color = MaterialTheme.colorScheme.primary)
            Text("Not: PIN’i unutursanız uygulama verilerini temizleyerek sıfırlayabilirsiniz.")
        }
    }
}