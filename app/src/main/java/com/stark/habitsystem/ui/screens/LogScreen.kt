package com.stark.habitsystem.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stark.habitsystem.data.DayRecord
import com.stark.habitsystem.data.EventLog
import com.stark.habitsystem.data.EventType
import com.stark.habitsystem.ui.components.SysLabel
import com.stark.habitsystem.ui.components.SystemRule
import com.stark.habitsystem.ui.components.SystemWindow
import com.stark.habitsystem.ui.theme.Sys
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun LogScreen(
    records: List<DayRecord>,
    events: List<EventLog>,
    today: Long,
    todayActive: Int,
    todayCleared: Int,
    contentPadding: PaddingValues
) {
    val byDay = records.associateBy { it.day }
    val timeFmt = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)
    val dateFmt = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
    val dayLetters = listOf("M", "T", "W", "T", "F", "S", "S")
    // 5 rows of 7, ending on today, aligned so columns are Mon..Sun.
    val todayDow = LocalDate.ofEpochDay(today).dayOfWeek.value // 1..7
    val gridEnd = today + (7 - todayDow)
    val gridStart = gridEnd - 34

    LazyColumn(
        contentPadding = PaddingValues(
            start = 14.dp, end = 14.dp,
            top = contentPadding.calculateTopPadding() + 10.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SystemWindow(title = "Last 5 weeks") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    dayLetters.forEach {
                        Text(
                            it,
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                            color = Sys.Faint,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f).padding(bottom = 2.dp)
                        )
                    }
                }
                for (row in 0 until 5) {
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (col in 0 until 7) {
                            val day = gridStart + row * 7 + col
                            val isToday = day == today
                            val (fill, borderColor) = when {
                                day > today -> Color.Transparent to Sys.Line.copy(alpha = 0.12f)
                                isToday -> cellColor(todayActive, todayCleared, false) to Sys.Line
                                else -> {
                                    val r = byDay[day]
                                    if (r == null) Color.Transparent to Sys.Line.copy(alpha = 0.18f)
                                    else cellColor(r.active, r.done, r.perfect) to Sys.Line.copy(alpha = 0.18f)
                                }
                            }
                            Box(
                                Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .background(fill, RoundedCornerShape(2.dp))
                                    .border(if (isToday) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(2.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (day <= today) {
                                    Text(
                                        LocalDate.ofEpochDay(day).dayOfMonth.toString(),
                                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp, letterSpacing = 0.sp),
                                        color = if (fill == Color.Transparent) Sys.Faint else Sys.Bg0
                                    )
                                }
                            }
                        }
                    }
                }
                SystemRule()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Legend(Sys.Ok, "Perfect")
                    Legend(Sys.Xp, "Partial")
                    Legend(Sys.Hp.copy(alpha = 0.6f), "Missed all")
                    Legend(Color.Transparent, "No quests")
                }
            }
        }
        item {
            SystemWindow(title = "System log") {
                if (events.isEmpty()) {
                    Text("Nothing logged yet.", color = Sys.Muted, modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp), textAlign = TextAlign.Center)
                }
                events.forEachIndexed { index, e ->
                    val zdt = Instant.ofEpochMilli(e.time).atZone(ZoneId.systemDefault())
                    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.Top) {
                        Column(Modifier.width(50.dp)) {
                            Text(zdt.format(timeFmt), style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.5.sp), color = Sys.Muted)
                            Text(zdt.format(dateFmt), style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp), color = Sys.Faint)
                        }
                        Box(Modifier.padding(top = 5.dp, end = 10.dp).size(7.dp).background(typeColor(e.type), RoundedCornerShape(1.dp)))
                        Text(e.message, style = MaterialTheme.typography.bodyMedium, color = if (e.type == EventType.QUEST) Sys.Muted else Sys.Text, modifier = Modifier.weight(1f))
                        if (e.xpDelta != 0) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                (if (e.xpDelta > 0) "+" else "") + "${e.xpDelta} XP",
                                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 0.5.sp),
                                color = if (e.xpDelta > 0) Sys.Xp else Sys.Hp
                            )
                        }
                    }
                    if (index < events.lastIndex) Box(Modifier.fillMaxWidth().height(1.dp).background(Sys.Line.copy(alpha = 0.12f)))
                }
            }
        }
    }
}

private fun cellColor(active: Int, done: Int, perfect: Boolean): Color = when {
    active == 0 -> Color.Transparent
    perfect || done >= active -> Sys.Ok
    done == 0 -> Sys.Hp.copy(alpha = 0.6f)
    else -> Sys.Xp.copy(alpha = 0.35f + 0.65f * done / active)
}

private fun typeColor(t: EventType): Color = when (t) {
    EventType.QUEST -> Sys.Xp
    EventType.CLEAR -> Sys.Ok
    EventType.LEVEL_UP -> Sys.Warn
    EventType.PENALTY, EventType.PENALTY_ZONE -> Sys.Hp
    EventType.TITLE -> Sys.Mp
    EventType.REST -> Sys.Mp
    EventType.SYSTEM -> Sys.Muted
}

@Composable
private fun Legend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).background(color, RoundedCornerShape(2.dp)).border(1.dp, Sys.Line.copy(alpha = 0.3f), RoundedCornerShape(2.dp)))
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = Sys.Muted)
    }
}
