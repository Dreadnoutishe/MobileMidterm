package com.example.marscolonymanager.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.marscolonymanager.model.*
import com.example.marscolonymanager.ui.components.*
import com.example.marscolonymanager.ui.theme.*

@Composable
fun DashboardScreen(
    colony: ColonyState,
    onMissions: () -> Unit,
    onReports: () -> Unit,
    onArchive: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ExpeditionOverview(colony)
        ColonyReserves(colony)
        if (colony.missionInProgress) MissionProgressCard(colony)
        Button(
            onClick = if (colony.isFinished) onReports else onMissions,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(if (colony.isFinished) Icons.Rounded.History else Icons.Rounded.RocketLaunch, null)
            Spacer(Modifier.width(8.dp))
            Text(when {
                colony.isFinished -> "View expedition results"
                colony.missionInProgress -> "View active mission"
                else -> "Plan the next mission"
            })
        }
        OutlinedButton(
            onClick = onArchive,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Browse Mars Archive")
        }
        ColonyPanel {
            SectionLabel(if (colony.isFinished) "EXPEDITION OUTCOME" else "YOUR OBJECTIVE", MarsOrange)
            Text(when { colony.hasWon -> "Ares-1 survived all seven sols. Your colony has a future."
                !colony.isOperational -> "A vital resource reached zero. Review your choices and try again."
                else -> "Keep oxygen, energy, and food above zero for seven missions." }, style = MaterialTheme.typography.titleMedium)
            if (!colony.isFinished) {
                Text("Every completed mission consumes 14 oxygen, 12 energy, and 13 food. Mission energy costs are additional.", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                Text("Matching skills earn +8 supplies and +25 research. A leader rests during the following mission.", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
            }
        }
        colony.reports.lastOrNull()?.let { report ->
            TextButton(onClick = onReports, modifier = Modifier.fillMaxWidth()) { Text("Last mission: ${report.missionName}") }
        }
    }
}

@Composable
private fun ExpeditionOverview(colony: ColonyState) {
    val statusColor = when {
        colony.hasWon || colony.status == ColonyStatus.OPERATIONAL -> FoodColor
        colony.status == ColonyStatus.WARNING -> EnergyColor
        else -> CriticalColor
    }
    Surface(
        color = SpaceSurface,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, SpaceOutline)
    ) {
        Column {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    SectionLabel(colony.name, MarsOrange)
                    Text("Sol ${colony.sol} / ${ColonyRules.TARGET_SOLS}", style = MaterialTheme.typography.headlineMedium)
                }
                Surface(color = statusColor.copy(alpha = .12f), shape = RoundedCornerShape(12.dp)) {
                    Text(
                        if (colony.hasWon) "Survived" else colony.status.name.lowercase().replaceFirstChar { it.uppercase() },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = statusColor
                    )
                }
            }
            MarsLandscape(Modifier.fillMaxWidth().height(106.dp))
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    repeat(ColonyRules.TARGET_SOLS) { index ->
                        val color = if (index < colony.completedSols) MarsOrange else SpaceOutline
                        Box(Modifier.weight(1f).height(5.dp).background(color, RoundedCornerShape(5.dp)))
                    }
                }
                Text(
                    "${colony.completedSols} of ${ColonyRules.TARGET_SOLS} sols completed · ${colony.researchPoints} research",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun ColonyReserves(colony: ColonyState) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val fontScale = LocalDensity.current.fontScale
        if (maxWidth >= 270.dp * fontScale) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ResourceCard("Oxygen", colony.oxygen, Modifier.weight(1f))
                ResourceCard("Energy", colony.energy, Modifier.weight(1f))
                ResourceCard("Food", colony.food, Modifier.weight(1f))
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ResourceCard("Oxygen", colony.oxygen, Modifier.fillMaxWidth())
                ResourceCard("Energy", colony.energy, Modifier.fillMaxWidth())
                ResourceCard("Food", colony.food, Modifier.fillMaxWidth())
            }
        }
    }
}
