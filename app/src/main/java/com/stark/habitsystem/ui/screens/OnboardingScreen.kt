package com.stark.habitsystem.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stark.habitsystem.game.PresetQuest
import com.stark.habitsystem.game.Presets
import com.stark.habitsystem.ui.components.GlowText
import com.stark.habitsystem.ui.components.SysLabel
import com.stark.habitsystem.ui.components.SystemRule
import com.stark.habitsystem.ui.components.SystemWindow
import com.stark.habitsystem.ui.theme.Sys

@Composable
fun OnboardingScreen(contentPadding: PaddingValues, onDone: (name: String, job: String, presets: List<PresetQuest>) -> Unit) {
    var name by remember { mutableStateOf("") }
    var job by remember { mutableStateOf("") }
    val chosen = remember { Presets.all.take(4).toMutableStateList() }

    Column(
        Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .padding(horizontal = 14.dp, vertical = 18.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SystemWindow(title = "Notification") {
            Text(
                "You have been awakened.",
                style = MaterialTheme.typography.displayMedium.copy(fontSize = 22.sp, shadow = GlowText, letterSpacing = 2.sp),
                color = Sys.Text, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
            )
            Text(
                "Every habit is a daily quest. Clear quests to earn XP, level up and raise your stats. Miss them and you take damage. Set your name and pick your first quests.",
                style = MaterialTheme.typography.bodyMedium, color = Sys.Muted,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
            )
        }

        SystemWindow(title = "Player") {
            SysLabel("Name", size = 11)
            OutlinedTextField(
                value = name, onValueChange = { name = it.take(20) }, singleLine = true,
                placeholder = { Text("Your name", color = Sys.Faint) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                colors = fieldColors(), modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
            )
            Spacer(Modifier.height(12.dp))
            SysLabel("Job / class (optional)", size = 11)
            OutlinedTextField(
                value = job, onValueChange = { job = it.take(20) }, singleLine = true,
                placeholder = { Text("e.g. Assassin, Mage, Engineer", color = Sys.Faint) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                colors = fieldColors(), modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
            )
        }

        SystemWindow(title = "Starter quests") {
            Text("Tap to select. You can edit every detail later, including which stat each quest trains.", style = MaterialTheme.typography.bodySmall, color = Sys.Muted)
            Spacer(Modifier.height(10.dp))
            Presets.all.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    pair.forEach { p ->
                        val selected = p in chosen
                        Choice(
                            label = p.name,
                            sub = "${p.difficulty.label} · ${p.stat.short}" + if (p.target > 1) " · ×${p.target}" else "",
                            selected = selected,
                            modifier = Modifier.weight(1f)
                        ) { if (selected) chosen.remove(p) else chosen.add(p) }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            SystemRule()
            SystemButton("Awaken", Modifier.fillMaxWidth(), enabled = name.isNotBlank()) {
                onDone(name, job, chosen.toList())
            }
            if (name.isBlank()) Text("Enter a name to continue.", color = Sys.Faint, style = MaterialTheme.typography.bodySmall, modifier = Modifier.fillMaxWidth().padding(top = 6.dp), textAlign = TextAlign.Center)
        }
    }
}
