package com.stark.habitsystem.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.stark.habitsystem.data.Difficulty
import com.stark.habitsystem.data.Habit
import com.stark.habitsystem.data.Stat
import com.stark.habitsystem.game.GameRules
import com.stark.habitsystem.ui.components.SquareButton
import com.stark.habitsystem.ui.components.SysLabel
import com.stark.habitsystem.ui.components.SystemRule
import com.stark.habitsystem.ui.components.SystemWindow
import com.stark.habitsystem.ui.theme.Sys

/** Create or edit a quest. Pass [existing] = null for a new one. */
@Composable
fun HabitEditorDialog(
    existing: Habit?,
    today: Long,
    onDismiss: () -> Unit,
    onSave: (Habit) -> Unit,
    onDelete: ((Long) -> Unit)? = null
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var stat by remember { mutableStateOf(existing?.stat ?: Stat.STR) }
    var difficulty by remember { mutableStateOf(existing?.difficulty ?: Difficulty.NORMAL) }
    var target by remember { mutableIntStateOf(existing?.target ?: 1) }
    var daysMask by remember { mutableIntStateOf(existing?.daysMask ?: Habit.EVERY_DAY) }
    var confirmDelete by remember { mutableStateOf(false) }
    val canSave = name.isNotBlank() && daysMask != 0

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 24.dp)) {
            SystemWindow(title = if (existing == null) "New Quest" else "Edit Quest") {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    SysLabel("Quest name", size = 11)
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it.take(40) },
                        singleLine = true,
                        placeholder = { Text("e.g. Gym, Read 20 pages, Drink water", color = Sys.Faint) },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                        colors = fieldColors(),
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                    )

                    SystemRule()
                    SysLabel("Trains which stat", size = 11)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Stat.entries.forEach { s ->
                            Choice(
                                label = s.short, sub = s.label, selected = stat == s,
                                modifier = Modifier.weight(1f)
                            ) { stat = s }
                        }
                    }
                    Text(
                        statHint(stat),
                        style = MaterialTheme.typography.bodySmall, color = Sys.Muted,
                        modifier = Modifier.padding(top = 8.dp)
                    )

                    SystemRule()
                    SysLabel("Difficulty", size = 11)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Difficulty.entries.forEach { d ->
                            Choice(
                                label = d.label, sub = "${d.xp} XP · +${d.statGain} ${stat.short}/wk", selected = difficulty == d,
                                color = Sys.difficultyColor(d), modifier = Modifier.weight(1f)
                            ) { difficulty = d }
                        }
                    }
                    val sessions = Integer.bitCount(daysMask and Habit.EVERY_DAY).coerceAtLeast(1)
                    val perClear = GameRules.fmtGain(difficulty.statGain.toDouble() / sessions)
                    Text(
                        "Each clear earns +$perClear ${stat.short} (${difficulty.statGain} per week ÷ $sessions session${if (sessions == 1) "" else "s"}). Missing it costs ${difficulty.damage} HP and resets the XP streak.",
                        style = MaterialTheme.typography.bodySmall, color = Sys.Muted, modifier = Modifier.padding(top = 8.dp)
                    )

                    SystemRule()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            SysLabel("Times per day", size = 11)
                            Text(
                                if (target == 1) "One tap clears it." else "Clears after $target taps (e.g. glasses, sets, pages).",
                                style = MaterialTheme.typography.bodySmall, color = Sys.Muted, modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SquareButton("−", onClick = { if (target > 1) target-- }, enabled = target > 1)
                            Text(target.toString(), style = MaterialTheme.typography.titleLarge, color = Sys.Text, modifier = Modifier.width(28.dp), textAlign = TextAlign.Center)
                            SquareButton("+", onClick = { if (target < 50) target++ }, enabled = target < 50)
                        }
                    }

                    SystemRule()
                    SysLabel("Active days", size = 11)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("M", "T", "W", "T", "F", "S", "S").forEachIndexed { i, letter ->
                            val bit = 1 shl i
                            val on = daysMask and bit != 0
                            Choice(label = letter, sub = null, selected = on, modifier = Modifier.weight(1f)) {
                                daysMask = if (on) daysMask and bit.inv() else daysMask or bit
                            }
                        }
                    }
                    if (daysMask == 0) Text("Pick at least one day.", color = Sys.Hp, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))

                    SystemRule()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SystemButton("Cancel", Modifier.weight(1f), filled = false, onClick = onDismiss)
                        SystemButton(if (existing == null) "Create quest" else "Save", Modifier.weight(1f), enabled = canSave) {
                            val base = existing ?: Habit(name = "", stat = stat, difficulty = difficulty, createdDay = today)
                            onSave(base.copy(name = name.trim(), stat = stat, difficulty = difficulty, target = target, daysMask = daysMask))
                        }
                    }
                    if (existing != null && onDelete != null) {
                        Spacer(Modifier.height(12.dp))
                        if (!confirmDelete) {
                            Text(
                                "Delete quest and its history",
                                color = Sys.Hp, style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.fillMaxWidth().clickable { confirmDelete = true },
                                textAlign = TextAlign.Center
                            )
                        } else {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                SystemButton("Keep it", Modifier.weight(1f), filled = false) { confirmDelete = false }
                                SystemButton("Delete forever", Modifier.weight(1f), color = Sys.Hp) { onDelete(existing.id) }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun statHint(s: Stat): String = when (s) {
    Stat.STR -> "Strength: gym, lifting, push-ups, cold showers. Boosts your Daily Clear bonus."
    Stat.VIT -> "Vitality: water, sleep, nutrition, no junk food. Raises max HP."
    Stat.AGI -> "Agility: running, walking, stretching, sports. Reduces penalty damage."
    Stat.INT -> "Intelligence: reading, study, deep work, courses. Raises max MP."
    Stat.SEN -> "Sense: meditation, journaling, reflection, focus. Boosts all quest XP."
}

@Composable
fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Sys.Line,
    unfocusedBorderColor = Sys.LineDim,
    focusedTextColor = Sys.Text,
    unfocusedTextColor = Sys.Text,
    cursorColor = Sys.Line,
    focusedContainerColor = Sys.Bg2.copy(alpha = 0.5f),
    unfocusedContainerColor = Sys.Bg2.copy(alpha = 0.5f)
)

/** Selectable System-style tile. */
@Composable
fun Choice(label: String, sub: String?, selected: Boolean, modifier: Modifier = Modifier, color: Color = Sys.Line, onClick: () -> Unit) {
    val shape = RoundedCornerShape(3.dp)
    Column(
        modifier
            .background(if (selected) color.copy(alpha = 0.18f) else Sys.Bg2.copy(alpha = 0.5f), shape)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) color else Sys.LineDim, shape)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            label.uppercase(),
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp, letterSpacing = 1.sp),
            color = if (selected) Sys.Text else Sys.Muted,
            textAlign = TextAlign.Center
        )
        if (sub != null) {
            Text(
                sub,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 9.sp),
                color = if (selected) color else Sys.Faint,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}

@Composable
fun SystemButton(
    text: String,
    modifier: Modifier = Modifier,
    filled: Boolean = true,
    enabled: Boolean = true,
    color: Color = Sys.Line,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(3.dp)
    val c = if (enabled) color else Sys.Faint
    Box(
        modifier
            .height(44.dp)
            .background(if (filled) c.copy(alpha = if (enabled) 1f else 0.4f) else Color.Transparent, shape)
            .border(1.5.dp, c, shape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            color = if (filled) Sys.Bg0 else c
        )
    }
}

@Composable
fun SpacerH(h: Int) = Spacer(Modifier.size(h.dp))
