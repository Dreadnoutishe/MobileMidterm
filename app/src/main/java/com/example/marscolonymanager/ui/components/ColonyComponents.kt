package com.example.marscolonymanager.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.marscolonymanager.model.*
import com.example.marscolonymanager.ui.theme.*

@Composable fun SectionLabel(text: String, color: Color = TextSecondary) {
    Text(text.uppercase(), style = MaterialTheme.typography.labelSmall, color = color)
}
@Composable fun ColonyPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier, shape = RoundedCornerShape(22.dp), color = SpaceSurface, border = BorderStroke(1.dp, SpaceOutline.copy(alpha = .65f))) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}
fun signed(value: Float): String = if (value >= 0) "+${value.toInt()}" else "${value.toInt()}"
fun missionIcon(id: Int): ImageVector = when (id) { 1 -> Icons.Rounded.WaterDrop; 2 -> Icons.Rounded.Bolt; else -> Icons.Rounded.Eco }
fun missionColor(id: Int): Color = when (id) { 1 -> OxygenColor; 2 -> EnergyColor; else -> FoodColor }

@Composable fun MissionProgressCard(colony: ColonyState) {
    val mission = ColonyRules.missions.find { it.id == colony.activeMissionId } ?: return
    val member = ColonyRules.crew.find { it.id == colony.activeCrewId } ?: return
    val duration = ColonyRules.durationSeconds(member)
    ColonyPanel {
        SectionLabel("MISSION IN PROGRESS", MarsOrange)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.RocketLaunch, null, tint = MarsOrange)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(mission.name, style = MaterialTheme.typography.titleMedium)
                Text("${member.name} · ${duration - colony.progressSeconds} seconds remaining", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
            }
        }
        LinearProgressIndicator(progress = { (colony.progressSeconds.toFloat() / duration).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(6.dp)), color = MarsOrange,
            trackColor = SpaceSurfaceVariant, drawStopIndicator = {})
        Text("Explore other screens while the mission runs. One mission advances one sol.", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable fun ResourceForecast(colony: ColonyState, result: MissionForecast) {
    SectionLabel("AFTER MISSION + DAILY CONSUMPTION")
    listOf(Triple("Oxygen", colony.oxygen, result.oxygen), Triple("Energy", colony.energy, result.energy), Triple("Food", colony.food, result.food)).forEach { (name, before, after) ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(name, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Text("${before.toInt()} → ${after.toInt()} (${signed(after - before)})", style = MaterialTheme.typography.bodyMedium,
                color = if (after <= 0) CriticalColor else if (after < before) EnergyColor else FoodColor)
        }
    }
}

/** Native vector artwork, so there are no remote images or extra asset dependencies. */
@Composable fun MarsLandscape(modifier: Modifier = Modifier) {
    Canvas(modifier.semantics { contentDescription = "Ares-1 habitat under the Martian sky" }) {
        val w = size.width
        val h = size.height
        val sun = Offset(w * .77f, h * .45f)
        drawRect(Brush.verticalGradient(listOf(SpaceSurface, Color(0xFF543B4B), Color(0xFFE47F50))))
        drawRect(Brush.radialGradient(
            listOf(MarsOrange.copy(alpha = .52f), Color.Transparent), center = sun, radius = h * .45f
        ))
        repeat(32) { index ->
            val position = Offset(w * ((index * 37 % 101) / 101f), h * ((index * 13 % 47) / 100f))
            drawCircle(TextPrimary.copy(alpha = .6f), if (index % 5 == 0) 1.dp.toPx() else .5.dp.toPx(), position)
        }
        drawCircle(Color(0xFFFFD49D), h * .19f, sun)
        val ridge = Path().apply {
            moveTo(0f, h * .58f)
            lineTo(w * .13f, h * .42f)
            lineTo(w * .22f, h * .55f)
            lineTo(w * .35f, h * .49f)
            lineTo(w * .49f, h * .67f)
            lineTo(w * .68f, h * .54f)
            lineTo(w * .80f, h * .61f)
            lineTo(w * .93f, h * .40f)
            lineTo(w, h * .48f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(ridge, Color(0xFFB95E47))
        val terrain = Path().apply {
            moveTo(0f, h * .66f)
            quadraticTo(w * .20f, h * .52f, w * .48f, h * .74f)
            quadraticTo(w * .65f, h * .82f, w, h * .57f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(terrain, Color(0xFF743E3D))

        // Anchor the habitat to the horizon and keep its proportions on wide displays.
        val base = Offset(w * .32f, h * .83f)
        val radius = minOf(w * .17f, h * .43f)
        val domeSize = Size(radius * 2, radius * 1.6f)
        val domeOrigin = Offset(base.x - radius, base.y - domeSize.height / 2)
        val glass = Brush.verticalGradient(listOf(Color(0xFF6396AC), SpaceSurface), domeOrigin.y, base.y)
        drawArc(glass, 180f, 180f, true, domeOrigin, domeSize)
        drawArc(OxygenColor, 180f, 180f, false, domeOrigin, domeSize, style = Stroke(1.dp.toPx()))
        drawArc(OxygenColor.copy(alpha = .6f), 180f, 180f, false,
            domeOrigin + Offset(radius * .5f, 0f), domeSize.copy(width = radius), style = Stroke(1.dp.toPx()))
        drawRect(SpaceSurface, Offset(base.x - radius * .75f, base.y - h * .17f), Size(radius * 1.5f, h * .18f))
        repeat(5) { index ->
            val x = base.x + radius * (index * .27f - .62f)
            drawRect(EnergyColor, Offset(x, base.y - h * .13f), Size(radius * .16f, h * .07f))
        }
        val beacon = Offset(base.x + radius * 1.36f, h * .34f)
        drawLine(SpaceBackground, beacon, Offset(beacon.x, base.y), 2.dp.toPx())
        drawCircle(MarsOrange, 2.dp.toPx(), beacon)
        val foreground = Path().apply {
            moveTo(0f, h * .75f)
            quadraticTo(w * .27f, h * .85f, w * .56f, h * .79f)
            quadraticTo(w * .76f, h * .71f, w, h * .83f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(foreground, Brush.verticalGradient(listOf(Color(0xFF412E38), SpaceSurface), h * .75f, h))
    }
}
