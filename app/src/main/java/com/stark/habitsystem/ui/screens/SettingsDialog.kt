package com.stark.habitsystem.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.stark.habitsystem.data.Player
import com.stark.habitsystem.game.Titles
import com.stark.habitsystem.ui.components.SquareButton
import com.stark.habitsystem.ui.components.SysLabel
import com.stark.habitsystem.ui.components.SystemRule
import com.stark.habitsystem.ui.components.SystemWindow
import com.stark.habitsystem.ui.theme.Sys

@Composable
fun SettingsDialog(
    player: Player,
    onDismiss: () -> Unit,
    onSaveProfile: (name: String, job: String, titleId: String) -> Unit,
    onSaveSettings: (dayEndHour: Int, reminders: Boolean, morning: Int, evening: Int) -> Unit
) {
    var name by remember { mutableStateOf(player.name) }
    var job by remember { mutableStateOf(player.job) }
    var titleId by remember { mutableStateOf(player.titleId) }
    var dayEnd by remember { mutableIntStateOf(player.dayEndHour) }
    var reminders by remember { mutableStateOf(player.remindersEnabled) }
    var morning by remember { mutableIntStateOf(player.morningHour) }
    var evening by remember { mutableIntStateOf(player.eveningHour) }
    val unlocked = player.unlockedTitleIds

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 24.dp)) {
            SystemWindow(title = "Settings") {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    SysLabel("Name", size = 11)
                    OutlinedTextField(
                        value = name, onValueChange = { name = it.take(20) }, singleLine = true, colors = fieldColors(),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    SysLabel("Job / class", size = 11)
                    OutlinedTextField(
                        value = job, onValueChange = { job = it.take(20) }, singleLine = true, colors = fieldColors(),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                    )

                    SystemRule()
                    SysLabel("Title (${unlocked.size} / ${Titles.all.size} unlocked)", size = 11)
                    Spacer(Modifier.height(8.dp))
                    Titles.all.chunked(2).forEach { pair ->
                        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            pair.forEach { t ->
                                val isUnlocked = t.id in unlocked
                                Choice(
                                    label = if (isUnlocked) t.name else "Locked",
                                    sub = t.requirement,
                                    selected = titleId == t.id,
                                    color = if (isUnlocked) Sys.Line else Sys.Faint,
                                    modifier = Modifier.weight(1f)
                                ) { if (isUnlocked) titleId = t.id }
                            }
                        }
                    }

                    SystemRule()
                    HourRow(
                        "Day ends at", "Quests reset and misses are counted at this hour. Pick 4 if you're up past midnight.",
                        dayEnd, 0, 12
                    ) { dayEnd = it }
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            SysLabel("Reminders", size = 11)
                            Text("Morning briefing and an evening warning with the quests still open.", style = MaterialTheme.typography.bodySmall, color = Sys.Muted, modifier = Modifier.padding(top = 4.dp))
                        }
                        Switch(
                            checked = reminders, onCheckedChange = { reminders = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = Sys.Bg0, checkedTrackColor = Sys.Line, uncheckedThumbColor = Sys.Muted, uncheckedTrackColor = Sys.Bg2, uncheckedBorderColor = Sys.LineDim)
                        )
                    }
                    if (reminders) {
                        Spacer(Modifier.height(12.dp))
                        HourRow("Morning reminder", null, morning, 0, 23) { morning = it }
                        Spacer(Modifier.height(12.dp))
                        HourRow("Evening reminder", null, evening, 0, 23) { evening = it }
                    }

                    SystemRule()
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SystemButton("Cancel", Modifier.weight(1f), filled = false, onClick = onDismiss)
                        SystemButton("Save", Modifier.weight(1f)) {
                            onSaveProfile(name, job, titleId)
                            onSaveSettings(dayEnd, reminders, morning, evening)
                            onDismiss()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HourRow(label: String, hint: String?, value: Int, min: Int, max: Int, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            SysLabel(label, size = 11)
            if (hint != null) Text(hint, style = MaterialTheme.typography.bodySmall, color = Sys.Muted, modifier = Modifier.padding(top = 4.dp, end = 8.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SquareButton("−", onClick = { onChange(value - 1) }, enabled = value > min)
            Text("%02d:00".format(value), style = MaterialTheme.typography.titleMedium, color = Sys.Text, modifier = Modifier.width(48.dp), textAlign = TextAlign.Center)
            SquareButton("+", onClick = { onChange(value + 1) }, enabled = value < max)
        }
    }
}
