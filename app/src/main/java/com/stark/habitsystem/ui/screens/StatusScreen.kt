package com.stark.habitsystem.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stark.habitsystem.data.Player
import com.stark.habitsystem.data.Stat
import com.stark.habitsystem.game.GameRules
import com.stark.habitsystem.game.Rank
import com.stark.habitsystem.game.SystemVoice
import com.stark.habitsystem.game.Titles
import com.stark.habitsystem.ui.components.LabeledBar
import com.stark.habitsystem.ui.components.RadarChart
import com.stark.habitsystem.ui.components.RankEmblem
import com.stark.habitsystem.ui.components.RankStyle
import com.stark.habitsystem.ui.components.SquareButton
import com.stark.habitsystem.ui.components.SysLabel
import com.stark.habitsystem.ui.components.SystemRule
import com.stark.habitsystem.ui.components.SystemWindow
import com.stark.habitsystem.ui.theme.Sys
import kotlin.math.roundToInt

@Composable
fun StatusScreen(player: Player, onAllocate: (Stat) -> Unit, onEditProfile: () -> Unit, contentPadding: PaddingValues) {
    val rank = Rank.forLevel(player.level)
    val nextRank = Rank.entries.firstOrNull { it.minLevel > player.level }

    LazyColumn(
        contentPadding = PaddingValues(
            start = 14.dp, end = 14.dp,
            top = contentPadding.calculateTopPadding() + 10.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SystemWindow(title = "Status") {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        KeyValue("Name", player.name)
                        KeyValue("Level", player.level.toString())
                        KeyValue("Job", player.job)
                        KeyValue("Title", Titles.byId(player.titleId).name)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        RankEmblem(rank, player.level, size = 88.dp, animated = true)
                        SysLabel("Rank ${rank.letter} · ${rank.title}", color = RankStyle.color(rank), size = 11)
                        if (nextRank != null) SysLabel("${nextRank.letter} at Lv. ${nextRank.minLevel}", color = Sys.Faint, size = 9)
                    }
                }
                Text(
                    "“${SystemVoice.forRank(rank)}”",
                    style = MaterialTheme.typography.bodySmall, color = Sys.Muted,
                    modifier = Modifier.padding(top = 10.dp)
                )
                Text(
                    "Edit name, job or title",
                    style = MaterialTheme.typography.labelMedium, color = Sys.Xp,
                    modifier = Modifier.padding(top = 8.dp).clickable(onClick = onEditProfile)
                )

                SystemRule()
                LabeledBar("HP", player.hp, GameRules.maxHp(player.vit), Sys.Hp, height = 9.dp)
                Spacer(Modifier.height(10.dp))
                LabeledBar("MP", player.mp, GameRules.maxMp(player.intel), Sys.Mp, height = 9.dp)
                SystemRule()

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatRow("Strength", player.str, player.freePoints > 0) { onAllocate(Stat.STR) }
                        StatRow("Agility", player.agi, player.freePoints > 0) { onAllocate(Stat.AGI) }
                        StatRow("Sense", player.sen, player.freePoints > 0) { onAllocate(Stat.SEN) }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatRow("Vitality", player.vit, player.freePoints > 0) { onAllocate(Stat.VIT) }
                        StatRow("Intelligence", player.intel, player.freePoints > 0) { onAllocate(Stat.INT) }
                        Row(Modifier.fillMaxWidth().height(28.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            SysLabel("Remaining points", color = Sys.Xp, size = 12)
                            Text(player.freePoints.toString(), style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp), color = Sys.Xp)
                        }
                    }
                }

                RadarChart(
                    values = Stat.entries.associateWith { player.stat(it) },
                    modifier = Modifier.fillMaxWidth().height(230.dp).padding(top = 6.dp)
                )

                SystemRule()
                SysLabel("Passives", size = 11)
                Text(
                    "Stats grow with every clear: a quest's weekly gain is split across its scheduled sessions, so 4 of 5 workouts earns 80% of the week's points. Free points from level-ups go wherever you like.",
                    style = MaterialTheme.typography.bodySmall, color = Sys.Faint, modifier = Modifier.padding(top = 4.dp, bottom = 6.dp)
                )
                Passive("+${(GameRules.senXpBonus(player.sen) * 100).roundToInt()}%", "quest XP (SEN)")
                Passive("+${(GameRules.strClearBonus(player.str) * 100).roundToInt()}%", "Daily Clear bonus (STR)")
                Passive("−${(GameRules.agiDamageReduction(player.agi) * 100).roundToInt()}%", "penalty damage (AGI)")
                Passive("${GameRules.maxHp(player.vit)}", "max HP (VIT)")
                Passive("${GameRules.maxMp(player.intel)}", "max MP (INT)")
            }
        }
        item {
            SystemWindow(title = "Record") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Record("Total XP", "%,d".format(player.totalXp))
                    Record("Quests cleared", player.totalCompletions.toString())
                    Record("Perfect days", player.perfectDays.toString())
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Record("Perfect streak", player.perfectStreak.toString())
                    Record("Best streak", player.bestPerfectStreak.toString())
                    Record("Penalty zones", player.penaltyZones.toString())
                }
            }
        }
    }
}

@Composable
private fun KeyValue(key: String, value: String) {
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(color = Sys.Muted)) { append(key.uppercase()); append(":  ") }
            withStyle(SpanStyle(color = Sys.Text)) { append(value.uppercase()) }
        },
        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, letterSpacing = 1.5.sp)
    )
}

@Composable
private fun StatRow(label: String, value: Double, canAllocate: Boolean, onPlus: () -> Unit) {
    Row(Modifier.fillMaxWidth().height(28.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        SysLabel(label, size = 12)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(GameRules.fmtStat(value), style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp), color = Sys.Text)
            if (canAllocate) {
                Spacer(Modifier.width(8.dp))
                SquareButton("+", onClick = onPlus, size = 22.dp)
            }
        }
    }
}

@Composable
private fun Passive(value: String, label: String) {
    Row(Modifier.padding(vertical = 2.dp)) {
        Text(value, style = MaterialTheme.typography.bodyMedium, color = Sys.Text, modifier = Modifier.width(60.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Sys.Muted)
    }
}

@Composable
private fun Record(label: String, value: String) {
    Column {
        SysLabel(label, color = Sys.Faint, size = 10)
        Text(value, style = MaterialTheme.typography.titleLarge, color = Sys.Text)
    }
}
