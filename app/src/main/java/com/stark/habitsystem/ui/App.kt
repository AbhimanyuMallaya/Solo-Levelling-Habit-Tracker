package com.stark.habitsystem.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stark.habitsystem.data.Habit
import com.stark.habitsystem.game.GameEvent
import com.stark.habitsystem.ui.components.SystemBackground
import com.stark.habitsystem.ui.screens.HabitEditorDialog
import com.stark.habitsystem.ui.screens.LogScreen
import com.stark.habitsystem.ui.screens.OnboardingScreen
import com.stark.habitsystem.ui.screens.QuestsScreen
import com.stark.habitsystem.ui.screens.SettingsDialog
import com.stark.habitsystem.ui.screens.StatusScreen
import com.stark.habitsystem.ui.theme.Sys

enum class Tab(val label: String, val icon: ImageVector) {
    QUESTS("Quests", Icons.Rounded.Checklist),
    STATUS("Status", Icons.Rounded.Shield),
    LOG("Log", Icons.Rounded.BarChart)
}

@Composable
fun App(vm: MainViewModel) {
    val ready by vm.ready.collectAsStateWithLifecycle()
    val player by vm.player.collectAsStateWithLifecycle()
    val habits by vm.habits.collectAsStateWithLifecycle()
    val completions by vm.completions.collectAsStateWithLifecycle()
    val events by vm.events.collectAsStateWithLifecycle()
    val records by vm.dayRecords.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()

    var tab by rememberSaveable { mutableStateOf(Tab.QUESTS) }
    var editing by remember { mutableStateOf<Habit?>(null) }
    var creating by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
    val pending = remember { mutableStateListOf<GameEvent>() }

    LaunchedEffect(Unit) { vm.gameEvents.collect { pending.add(it) } }

    SystemBackground {
        val p = player
        when {
            !ready || p == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Sys.Line) }
            !p.onboarded -> Scaffold(containerColor = Color.Transparent) { padding ->
                OnboardingScreen(padding) { name, job, presets -> vm.completeOnboarding(name, job, presets) }
            }
            else -> Scaffold(
                containerColor = Color.Transparent,
                bottomBar = { BottomBar(tab) { tab = it } },
                floatingActionButton = {
                    if (tab == Tab.QUESTS) DiamondFab { creating = true }
                }
            ) { padding ->
                val activeToday = habits.filter { it.isActiveOn(today) }
                when (tab) {
                    Tab.QUESTS -> QuestsScreen(
                        player = p, habits = habits, completions = completions, today = today,
                        onIncrement = vm::increment, onDecrement = vm::decrement, onRest = vm::toggleRest,
                        onEdit = { editing = it }, onArchive = vm::archiveHabit,
                        onOpenSettings = { settingsOpen = true }, contentPadding = padding
                    )
                    Tab.STATUS -> StatusScreen(player = p, onAllocate = vm::allocatePoint, onEditProfile = { settingsOpen = true }, contentPadding = padding)
                    Tab.LOG -> LogScreen(
                        records = records, events = events, today = today,
                        todayActive = activeToday.size,
                        todayCleared = activeToday.count { h -> completions.any { it.habitId == h.id && it.cleared } },
                        contentPadding = padding
                    )
                }
            }
        }

        if (creating) {
            HabitEditorDialog(existing = null, today = today, onDismiss = { creating = false }, onSave = { vm.saveHabit(it); creating = false })
        }
        editing?.let { h ->
            HabitEditorDialog(
                existing = h, today = today,
                onDismiss = { editing = null },
                onSave = { vm.saveHabit(it); editing = null },
                onDelete = { vm.deleteHabit(it); editing = null }
            )
        }
        if (settingsOpen && p != null) {
            SettingsDialog(
                player = p,
                onDismiss = { settingsOpen = false },
                onSaveProfile = vm::updateProfile,
                onSaveSettings = vm::updateSettings
            )
        }
        pending.firstOrNull()?.let { ev ->
            EventOverlay(ev, today) { pending.removeAt(0) }
        }
    }
}

@Composable
private fun BottomBar(current: Tab, onSelect: (Tab) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Sys.Bg0.copy(alpha = 0.85f))
    ) {
        Box(Modifier.fillMaxWidth().height(1.5.dp).background(Sys.LineDim))
        Row(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(top = 8.dp, bottom = 10.dp)
        ) {
            Tab.entries.forEach { t ->
                val selected = t == current
                val color = if (selected) Sys.Text else Sys.Faint
                Column(
                    Modifier
                        .weight(1f)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onSelect(t) }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(t.icon, contentDescription = t.label, tint = color, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.height(3.dp))
                    Text(t.label.uppercase(), style = MaterialTheme.typography.labelMedium, color = color)
                }
            }
        }
    }
}

@Composable
private fun DiamondFab(onClick: () -> Unit) {
    Box(Modifier.size(56.dp).padding(4.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxSize()
                .rotate(45f)
                .background(Sys.Line, RoundedCornerShape(5.dp))
                .clickable(onClick = onClick)
        )
        Icon(Icons.Rounded.Add, contentDescription = "Add quest", tint = Sys.Bg0, modifier = Modifier.size(30.dp))
    }
}
