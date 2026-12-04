package com.stark.habitsystem.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.stark.habitsystem.game.GameEvent
import com.stark.habitsystem.game.GameRules
import com.stark.habitsystem.game.SystemVoice
import com.stark.habitsystem.ui.components.GlowText
import com.stark.habitsystem.ui.components.RankEmblem
import com.stark.habitsystem.ui.components.RankStyle
import com.stark.habitsystem.ui.components.SysLabel
import com.stark.habitsystem.ui.components.SystemRule
import com.stark.habitsystem.ui.components.SystemWindow
import com.stark.habitsystem.ui.components.drawLevelUpFx
import com.stark.habitsystem.ui.screens.SystemButton
import com.stark.habitsystem.ui.theme.Sys
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/** System notification window for level-ups, clears, titles and penalties. */
@Composable
fun EventOverlay(event: GameEvent, today: Long, onDismiss: () -> Unit) {
    // Window pop-in shared by every notification.
    val enter = remember { Animatable(0f) }
    LaunchedEffect(event) { enter.snapTo(0f); enter.animateTo(1f, tween(380, easing = FastOutSlowInEasing)) }
    val e = enter.value

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp)
                .graphicsLayer {
                    val s = 0.92f + 0.08f * e
                    scaleX = s; scaleY = s; alpha = e
                }
        ) {
            SystemWindow(title = "Notification") {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    when (event) {
                        is GameEvent.LevelUp -> LevelUpContent(event)
                        is GameEvent.DailyClear -> {
                            Headline("Daily quest cleared", Sys.Ok)
                            Spacer(Modifier.height(8.dp))
                            PulseNumber("+${event.bonusXp} XP", Sys.Ok)
                            Spacer(Modifier.height(8.dp))
                            Body("Every quest done today. +${GameRules.CLEAR_HP} HP and +${GameRules.CLEAR_MP} MP restored. Your perfect-day streak continues.")
                            Voice(SystemVoice.forClear(today))
                        }
                        is GameEvent.TitleUnlocked -> {
                            Headline("Title acquired", Sys.Mp)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                event.title.name.uppercase(),
                                style = MaterialTheme.typography.displayMedium.copy(fontSize = 26.sp, shadow = GlowText),
                                color = Sys.Text, textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(8.dp))
                            Body("${event.title.requirement}. Equip it in Settings.")
                        }
                        is GameEvent.PenaltyZone -> {
                            Headline("Penalty zone", Sys.Hp)
                            Spacer(Modifier.height(8.dp))
                            PulseNumber("LV. ${event.newLevel}", Sys.Hp)
                            Spacer(Modifier.height(8.dp))
                            Body("Your HP reached 0. You lost a level. HP has been restored. Clear today's quests to recover.")
                            Voice(SystemVoice.forPenalty(event.newLevel))
                        }
                        is GameEvent.Settled -> {
                            Headline("While you were away", Sys.Warn)
                            Spacer(Modifier.height(8.dp))
                            PulseNumber("−${event.damage} HP", Sys.Hp)
                            Spacer(Modifier.height(8.dp))
                            Body(
                                "${event.missed} quest${if (event.missed == 1) "" else "s"} missed over " +
                                    "${event.daysProcessed} day${if (event.daysProcessed == 1) "" else "s"}. Streaks on missed quests were reset."
                            )
                            Voice(SystemVoice.forPenalty(event.missed))
                        }
                    }
                    SystemRule()
                    SystemButton("Continue", Modifier.fillMaxWidth(), onClick = onDismiss)
                }
            }
        }
    }
}

/**
 * Level-up sequence: headline flickers in, the number counts up from the old level, the rank emblem
 * spins in with an overshoot while particles burst outward and pulse rings keep radiating.
 */
@Composable
private fun LevelUpContent(event: GameEvent.LevelUp) {
    val color = RankStyle.color(event.newRank)
    val enter = remember { Animatable(0f) }
    val burst = remember { Animatable(0f) }
    LaunchedEffect(event) {
        launch { enter.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) }
        launch { delay(200); burst.animateTo(1f, tween(1500, easing = LinearOutSlowInEasing)) }
    }
    val infinite = rememberInfiniteTransition(label = "levelup")
    val pulse by infinite.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart), label = "pulse")
    val glow by infinite.animateFloat(0.6f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "glow")

    val t = enter.value
    val shownLevel = (event.from + (event.to - event.from) * t).roundToInt()
    val flicker = if (t < 0.45f && ((t * 30).toInt() % 3 == 0)) 0.25f else 1f

    Headline(if (event.rankUp) "Rank up" else "Level up", if (event.rankUp) color else Sys.Text, alpha = flicker)
    Text(
        shownLevel.toString(),
        style = MaterialTheme.typography.displayLarge.copy(fontSize = 64.sp, shadow = GlowText.copy(color = color, blurRadius = 22f * glow)),
        color = Sys.Text,
        modifier = Modifier.graphicsLayer {
            val s = 0.75f + 0.25f * t
            scaleX = s; scaleY = s; alpha = (t * 2f).coerceIn(0f, 1f)
        }
    )
    Spacer(Modifier.height(4.dp))
    Box(Modifier.size(170.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) { drawLevelUpFx(color, pulse, burst.value) }
        RankEmblem(
            event.newRank, event.to, size = 104.dp, animated = true,
            modifier = Modifier.graphicsLayer {
                val s = 0.35f + 0.65f * t + 0.14f * sin(t * PI).toFloat() * (1f - t)
                scaleX = s; scaleY = s
                rotationZ = -140f * (1f - t)
                alpha = (t * 1.5f).coerceIn(0f, 1f)
            }
        )
    }
    SysLabel("Rank ${event.newRank.letter} · ${event.newRank.title}", color = color, size = 12)
    Spacer(Modifier.height(10.dp))
    val pts = event.pointsGained
    Body("Level ${event.from} → ${event.to}. +$pts free stat point${if (pts == 1) "" else "s"} to place on the Status screen.")
    Voice(if (event.rankUp) SystemVoice.forRank(event.newRank) else SystemVoice.forLevel(event.to))
}

@Composable
private fun PulseNumber(text: String, color: Color) {
    val infinite = rememberInfiniteTransition(label = "num")
    val glow by infinite.animateFloat(0.5f, 1f, infiniteRepeatable(tween(1000), RepeatMode.Reverse), label = "g")
    Text(
        text,
        style = MaterialTheme.typography.displayMedium.copy(shadow = GlowText.copy(color = color, blurRadius = 20f * glow)),
        color = color
    )
}

@Composable
private fun Headline(text: String, color: Color, alpha: Float = 1f) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 18.sp, letterSpacing = 4.sp),
        color = color.copy(alpha = alpha), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun Body(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = Sys.Muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
}

/** A line from the System, set apart in quotes. */
@Composable
private fun Voice(line: String) {
    Text(
        "“$line”",
        style = MaterialTheme.typography.bodyMedium, color = Sys.Text.copy(alpha = 0.9f),
        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
    )
}
