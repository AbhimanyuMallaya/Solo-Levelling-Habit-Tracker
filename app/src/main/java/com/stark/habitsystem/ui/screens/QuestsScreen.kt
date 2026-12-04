package com.stark.habitsystem.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stark.habitsystem.data.Completion
import com.stark.habitsystem.data.Habit
import com.stark.habitsystem.data.Player
import com.stark.habitsystem.game.GameRules
import com.stark.habitsystem.game.Rank
import com.stark.habitsystem.game.Titles
import com.stark.habitsystem.ui.components.DiamondCheck
import com.stark.habitsystem.ui.components.GlowText
import com.stark.habitsystem.ui.components.LabeledBar
import com.stark.habitsystem.ui.components.RankEmblem
import com.stark.habitsystem.ui.components.SquareButton
import com.stark.habitsystem.ui.components.StatBar
import com.stark.habitsystem.ui.components.SysLabel
import com.stark.habitsystem.ui.components.SystemRule
import com.stark.habitsystem.ui.components.SystemWindow
import com.stark.habitsystem.ui.components.Tag
import com.stark.habitsystem.ui.theme.Sys
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun QuestsScreen(
    player: Player,
    habits: List<Habit>,
    completions: List<Completion>,
    today: Long,
    onIncrement: (Long) -> Unit,
    onDecrement: (Long) -> Unit,
    onRest: (Long) -> Unit,
    onEdit: (Habit) -> Unit,
    onArchive: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    contentPadding: PaddingValues
) {
    val byHabit = remember(completions) { completions.associateBy { it.habitId } }
    val activeToday = remember(habits, today) { habits.filter { it.isActiveOn(today) } }
    val notToday = remember(habits, today) { habits.filter { !it.isActiveOn(today) } }
    val clearedCount = activeToday.count { byHabit[it.id]?.cleared == true }
    val perfect = activeToday.isNotEmpty() && clearedCount == activeToday.size
    val bonusPreview = GameRules.clearBonus(activeToday.sumOf { it.difficulty.xp }, player.str)
    val dateLabel = LocalDate.ofEpochDay(today).format(DateTimeFormatter.ofPattern("EEE · MMM d", Locale.ENGLISH)).uppercase()

    LazyColumn(
        contentPadding = PaddingValues(
            start = 14.dp, end = 14.dp,
            top = contentPadding.calculateTopPadding() + 6.dp,
            bottom = contentPadding.calculateBottomPadding() + 88.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Header(player, onOpenSettings) }
        item { LevelPanel(player) }
        item {
            SystemWindow(title = "Daily Quests") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    SysLabel(dateLabel, size = 12)
                    SysLabel("$clearedCount / ${activeToday.size} cleared", color = Sys.Text, size = 12)
                }
                Spacer(Modifier.height(4.dp))
                if (activeToday.isEmpty() && notToday.isEmpty()) {
                    Text(
                        "No quests yet. Tap + to add your first daily quest.",
                        color = Sys.Muted, style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp), textAlign = TextAlign.Center
                    )
                }
                activeToday.forEachIndexed { index, habit ->
                    QuestRow(
                        habit = habit,
                        completion = byHabit[habit.id],
                        player = player,
                        enabled = true,
                        onIncrement = { onIncrement(habit.id) },
                        onDecrement = { onDecrement(habit.id) },
                        onRest = { onRest(habit.id) },
                        onEdit = { onEdit(habit) },
                        onArchive = { onArchive(habit.id) }
                    )
                    if (index < activeToday.lastIndex || notToday.isNotEmpty()) RowDivider()
                }
                if (notToday.isNotEmpty()) {
                    SysLabel("Not scheduled today", color = Sys.Faint, modifier = Modifier.padding(top = 10.dp, bottom = 2.dp))
                    notToday.forEachIndexed { index, habit ->
                        QuestRow(
                            habit = habit, completion = null, player = player, enabled = false,
                            onIncrement = {}, onDecrement = {}, onRest = {},
                            onEdit = { onEdit(habit) }, onArchive = { onArchive(habit.id) }
                        )
                        if (index < notToday.lastIndex) RowDivider()
                    }
                }
                if (activeToday.isNotEmpty()) {
                    SystemRule()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        SysLabel(if (perfect) "Daily quest cleared" else "Daily clear bonus", color = if (perfect) Sys.Ok else Sys.Muted)
                        SysLabel(
                            if (perfect) "Bonus earned" else "+$bonusPreview XP · +${GameRules.CLEAR_HP} HP · +${GameRules.CLEAR_MP} MP",
                            color = Sys.Ok
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    StatBar(clearedCount, activeToday.size, Sys.Ok, height = 6.dp)
                }
            }
        }
    }
}

@Composable
private fun RowDivider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(Sys.Line.copy(alpha = 0.18f)))
}

@Composable
private fun Header(player: Player, onOpenSettings: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                player.name.uppercase(),
                style = MaterialTheme.typography.displayMedium.copy(fontSize = 24.sp, letterSpacing = 3.sp),
                color = Sys.Text
            )
            SysLabel("Title · ${Titles.byId(player.titleId).name}", color = Sys.Xp, size = 11, modifier = Modifier.padding(top = 2.dp))
        }
        IconButton(onClick = onOpenSettings) {
            Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = Sys.Muted)
        }
        RankEmblem(Rank.forLevel(player.level), player.level, size = 50.dp)
    }
}

@Composable
private fun LevelPanel(player: Player) {
    val need = GameRules.xpForLevel(player.level)
    SystemWindow {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            SysLabel("Level", size = 13, modifier = Modifier.padding(bottom = 6.dp, end = 10.dp))
            Text(
                player.level.toString(),
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 40.sp, shadow = GlowText, lineHeight = 40.sp),
                color = Sys.Text
            )
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                SysLabel("%,d / %,d XP".format(player.xp, need), size = 12)
                SysLabel("${"%,d".format(need - player.xp)} to Lv. ${player.level + 1}", color = Sys.Xp, size = 12)
            }
        }
        Spacer(Modifier.height(10.dp))
        StatBar(player.xp, need, Sys.Xp, height = 10.dp)
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            LabeledBar("HP", player.hp, GameRules.maxHp(player.vit), Sys.Hp, Modifier.weight(1f), height = 6.dp)
            LabeledBar("MP", player.mp, GameRules.maxMp(player.intel), Sys.Mp, Modifier.weight(1f), height = 6.dp)
        }
    }
}

@Composable
private fun QuestRow(
    habit: Habit,
    completion: Completion?,
    player: Player,
    enabled: Boolean,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onRest: () -> Unit,
    onEdit: () -> Unit,
    onArchive: () -> Unit
) {
    val done = completion?.done == true
    val rested = completion?.rested == true
    val count = completion?.count ?: 0
    val cleared = done || rested
    var menuOpen by remember { mutableStateOf(false) }
    val textColor = when {
        !enabled -> Sys.Faint
        cleared -> Sys.Muted
        else -> Sys.Text
    }

    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        DiamondCheck(
            checked = cleared,
            dim = !enabled || rested,
            modifier = Modifier.clickable(enabled = enabled && !rested) {
                if (done) onDecrement() else onIncrement()
            }
        )
        Column(Modifier.weight(1f)) {
            Text(
                habit.name.uppercase(),
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 16.sp, letterSpacing = 0.8.sp),
                color = textColor,
                textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                maxLines = 2
            )
            Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (rested) Tag("Rested · −${GameRules.REST_COST} MP", Sys.Mp) else Tag(habit.difficulty.label, Sys.difficultyColor(habit.difficulty))
                Tag("+${GameRules.fmtGain(GameRules.statGainPerClear(habit))} ${habit.stat.short}", Sys.Muted)
                if (habit.streak > 0) {
                    Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = Sys.Warn, modifier = Modifier.size(13.dp))
                    Text(
                        if (rested) "${habit.streak} kept" else habit.streak.toString(),
                        style = MaterialTheme.typography.bodySmall, color = Sys.Warn
                    )
                } else if (enabled) {
                    Text("no streak", style = MaterialTheme.typography.bodySmall, color = Sys.Faint)
                }
            }
            if (habit.target > 1 && enabled && !cleared) {
                Spacer(Modifier.height(7.dp))
                StatBar(count, habit.target, Sys.Ok, Modifier.fillMaxWidth(0.6f), height = 5.dp)
            }
        }
        if (enabled && habit.target > 1 && !cleared) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                SquareButton("−", onClick = onDecrement, enabled = count > 0, size = 26.dp)
                Text("$count / ${habit.target}", style = MaterialTheme.typography.titleMedium, color = Sys.Text)
                SquareButton("+", onClick = onIncrement, size = 26.dp)
            }
        } else {
            Column(horizontalAlignment = Alignment.End) {
                val xpText = when {
                    rested -> "—"
                    done -> "+${completion?.xpEarned ?: 0}"
                    else -> "+${GameRules.previewXp(habit, player)}"
                }
                Text(
                    xpText,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                    color = if (rested || !enabled) Sys.Faint else Sys.Xp
                )
                if (!rested) SysLabel("XP", color = Sys.Faint, size = 9)
            }
        }
        Box {
            IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "Quest options", tint = Sys.Faint, modifier = Modifier.size(18.dp))
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(text = { Text("Edit quest") }, onClick = { menuOpen = false; onEdit() })
                if (enabled && !done) {
                    val label = if (rested) "Cancel rest (+${GameRules.REST_COST} MP)" else "Rest today (−${GameRules.REST_COST} MP, keeps streak)"
                    DropdownMenuItem(
                        text = { Text(label, color = if (rested || player.mp >= GameRules.REST_COST) Color.Unspecified else Sys.Faint) },
                        onClick = { menuOpen = false; onRest() },
                        enabled = rested || player.mp >= GameRules.REST_COST
                    )
                }
                DropdownMenuItem(text = { Text("Archive quest", color = Sys.Hp) }, onClick = { menuOpen = false; onArchive() })
            }
        }
    }
}
