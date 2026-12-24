package com.focus_sentinel.app.ui.settings

import android.content.Intent
import android.net.Uri
import android.os.Environment
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.focus_sentinel.app.domain.model.FocusMode
import com.focus_sentinel.app.domain.repository.RepositoryFactory
import com.focus_sentinel.app.ui.theme.FocusSentinelTheme
import com.focus_sentinel.app.util.DI

@Composable
fun SettingsScreen(navController: androidx.navigation.NavHostController) {
    val repo = DI.repositoryFactory!!
    val focusMode by remember { mutableStateOf(FocusMode.SMART) }
    val sensitivity by remember { mutableIntStateOf(5) }
    val alarmVolume by remember { mutableFloatStateOf(0.8f) }
    val graceful by remember { mutableBooleanOf(true) }
    val blockApps by remember { mutableBooleanOf(false) }
    val encryptedBackup by remember { mutableBooleanOf(false) }

    FocusSentinelTheme(darkTheme = true) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            TopAppBar(
                title = { Text("Settings") },
                colors = TopAppBarDefaults.smallTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
            Spacer(modifier = Modifier.height(16.dp))
            SectionTitle("Focus Mode")
            SettingRow("Smart Focus", "Balanced monitoring, normal tolerance", selected = focusMode == FocusMode.SMART) {
                focusMode = FocusMode.SMART
            }
            SettingRow("Strict Mode", "Faster detection, loud alarms, minimal grace", selected = focusMode == FocusMode.STRICT) {
                focusMode = FocusMode.STRICT
            }
            SettingRow("Exam Mode", "Minimal interface, continuous monitoring", selected = focusMode == FocusMode.EXAM) {
                focusMode = FocusMode.EXAM
            }
            SettingRow("Computer Study", "Allow keyboard/monitor as studying", selected = focusMode == FocusMode.COMPUTER_STUDY) {
                focusMode = FocusMode.COMPUTER_STUDY
            }
            SettingRow("Reading & Writing", "Allow looking down at books/notes", selected = focusMode == FocusMode.READING_WRITING) {
                focusMode = FocusMode.READING_WRITING
            }
            Divider()
            SectionTitle("Detection")
            SettingRow("Detection sensitivity", "$sensitivity / 10", onClick = {})
            Slider(value = sensitivity.toFloat(), onValueChange = { sensitivity = it.toInt() }, valueRange = 1f..10f)
            SettingRow("Grace periods enabled", "Allow short delays before alarms", checked = graceful) { graceful = !graceful }
            Divider()
            SectionTitle("Alarms")
            SettingRow("Alarm volume", "Attention-grabbing but within safe limits", onClick = {})
            Slider(value = alarmVolume, onValueChange = { alarmVolume = it }, valueRange = 0f..1f)
            SettingRow("Block distracting apps", "Requires Usage Access permission", checked = blockApps) { blockApps = !blockApps }
            Divider()
            SectionTitle("Data & Privacy")
            SettingRow("Export statistics (CSV/JSON)", "Save to Downloads", onClick = { })
            SettingRow("Encrypted backups", encryptedBackup) { encryptedBackup = !encryptedBackup }
            SettingRow("Delete all data", "Irreversible. Clears local database.", onClick = { },
                color = MaterialTheme.colorScheme.error)
            Spacer(modifier = Modifier.height(24.dp))
            Text("FocusSentinel runs fully offline. Camera frames are processed on-device and " +
                "no footage is saved or uploaded.", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(modifier = Modifier.height(8.dp))
}

@Composable
private fun SettingRow(
    title: String,
    subtitle: String = "",
    checked: Boolean = false,
    onClick: () -> Unit = {},
    color: Color = MaterialTheme.colorScheme.primary,
    selected: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .clickable { onClick() },
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            if (subtitle.isNotEmpty()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (checked) {
            Checkbox(checked = checked, onChecked = { onClick() })
        } else if (selected) {
            Icon(androidx.compose.material3.Icons.Default.Check, contentDescription = null,
                tint = color)
        }
    }
}
