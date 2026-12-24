package com.focus_sentinel.app.ui.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.focus_sentinel.app.domain.model.SessionState
import com.focus_sentinel.app.ui.session.SessionViewModel
import com.focus_sentinel.app.ui.theme.FocusSentinelTheme

@Composable
fun DashboardScreen(
    navController: androidx.navigation.NavHostController,
    sessionVm: SessionViewModel = viewModel()
) {
    FocusSentinelTheme(darkTheme = true) {
        val state by sessionVm.uiState.collectAsState()
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            TopAppBar(
                title = { Text("Dashboard") },
                colors = TopAppBarDefaults.smallTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text("Focus Score", style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${sessionVm.focusScore}", style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(24.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween) {
                StatCard("Verified Today", "${sessionVm.verifiedStudyMs / 60_000} min")
                StatCard("Distractions", "${sessionVm.phonePickups}")
                StatCard("Away", "${sessionVm.awayMs / 60_000} min")
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text("Subjects", style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(8.dp))
            SubjectChip("German", "00:42")
            SubjectChip("MRCP Part 1", "01:10")
            SubjectChip("USMLE Step 1", "00:55")
            Spacer(modifier = Modifier.height(32.dp))
            Button(
                onClick = { navController.navigate("focus") },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Start Focus Session")
            }
        }
    }
}

@Composable
private fun StatCard(title: String, value: String) {
    Column(
        modifier = Modifier
            .width(120.dp)
            .padding(12.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedRectangleShape(12.dp)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
        Spacer(modifier = Modifier.height(4.dp))
        Text(title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SubjectChip(name: String, time: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(32.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(name.first().uppercase(), style = MaterialTheme.typography.labelLarge.copy(color = Color.White))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        Spacer(modifier = Modifier.weight(1f))
        Text(time, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
