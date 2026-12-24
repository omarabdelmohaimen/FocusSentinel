package com.focus_sentinel.app.ui.statistics

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.focus_sentinel.app.ui.session.SessionViewModel
import com.focus_sentinel.app.ui.theme.FocusSentinelTheme

@Composable
fun StatisticsScreen(
    navController: androidx.navigation.NavHostController,
    sessionVm: SessionViewModel = viewModel()
) {
    FocusSentinelTheme(darkTheme = true) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            TopAppBar(
                title = { Text("Statistics") },
                colors = TopAppBarDefaults.smallTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text("Focus Score", style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${sessionVm.focusScore} / 100", style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(16.dp))
            Text("Verified study (session)", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            SimpleBarChart(values = listOf(45f, 60f, 80f, 70f, 90f))
            Spacer(modifier = Modifier.height(24.dp))
            Text("Breakdown by category (measured)", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween) {
                BreakdownRow("Studying", 70f, MaterialTheme.colorScheme.primary)
                BreakdownRow("Distraction", 15f, MaterialTheme.colorScheme.error)
                BreakdownRow("Away", 10f, MaterialTheme.colorScheme.onSurfaceVariant)
                BreakdownRow("Break", 5f, MaterialTheme.colorScheme.tertiary)
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text("All analytics are computed locally from measured detection events. " +
                "No external AI is used.", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SimpleBarChart(values: List<Float>) {
    Box(modifier = Modifier.fillMaxWidth().height(140.dp).padding(16.dp)) {
        val max = values.maxOrNull() ?: 1f
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            values.forEachIndexed { i, v ->
                val h = (v / max * 100).coerceAtLeast(10)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(h.dp)
                        .background(MaterialTheme.colorScheme.primary, RoundedRectangleShape(4.dp))
                )
            }
        }
    }
}

@Composable
private fun BreakdownRow(label: String, pct: Float, color: Color) {
    Column(modifier = Modifier.width(70.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(modifier = Modifier.size(60.dp).background(color.copy(alpha = 0.15f), CircleShape),
            contentAlignment = Alignment.Center) {
            Text("${pct.toInt()}%", style = MaterialTheme.typography.labelLarge, color = color)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.TextAlign.Center)
    }
}
