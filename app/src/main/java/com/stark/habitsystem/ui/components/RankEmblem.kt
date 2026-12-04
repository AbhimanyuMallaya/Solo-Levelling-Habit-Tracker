package com.stark.habitsystem.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stark.habitsystem.game.Rank
import com.stark.habitsystem.ui.theme.Sys
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Each rank has its own accent. The emblem grows more elaborate as you climb. */
object RankStyle {
    fun color(rank: Rank): Color = when (rank) {
        Rank.E -> Color(0xFF8FB3E6)
        Rank.D -> Color(0xFF4FA3FF)
        Rank.C -> Color(0xFF38E0FF)
        Rank.B -> Color(0xFF39D98A)
        Rank.A -> Color(0xFFFFB020)
        Rank.S -> Color(0xFFB388FF)
    }
}

/**
 * Rank sigil: a diamond core that gains an inner diamond (D), wings (C), a hexagonal frame (B),
 * an eight-point star (A) and a spoked double ring with a crown (S). Small pips on the outer ring
 * count the levels gained inside the current rank.
 */
@Composable
fun RankEmblem(
    rank: Rank,
    level: Int,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    animated: Boolean = false,
    showLetter: Boolean = true
) {
    val color = RankStyle.color(rank)
    val spin = if (animated) {
        val t = rememberInfiniteTransition(label = "emblem")
        val a by t.animateFloat(0f, 360f, infiniteRepeatable(tween(16000, easing = LinearEasing), RepeatMode.Restart), label = "spin")
        a
    } else 0f

    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2f
            val c = center
            drawOuterRing(c, r, color, spin)
            drawPips(c, r, color, rank, level)
            when (rank) {
                Rank.E -> Unit
                Rank.D -> drawInnerDiamond(c, r, color)
                Rank.C -> { drawInnerDiamond(c, r, color); drawWings(c, r, color) }
                Rank.B -> { drawHexagon(c, r, color); drawInnerDiamond(c, r, color) }
                Rank.A -> { drawStar(c, r, color); drawHexagon(c, r, color); drawInnerDiamond(c, r, color) }
                Rank.S -> { drawSpokes(c, r, color); drawCrown(c, r, color); drawHexagon(c, r, color); drawInnerDiamond(c, r, color) }
            }
            drawCoreDiamond(c, r, color)
        }
        if (showLetter) {
            Text(
                rank.letter,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontSize = (size.value * 0.42f).sp,
                    letterSpacing = 0.sp,
                    shadow = Shadow(color = color, blurRadius = 16f)
                ),
                color = Sys.Text
            )
        }
    }
}

private fun DrawScope.diamondPath(c: Offset, d: Float): Path = Path().apply {
    moveTo(c.x, c.y - d); lineTo(c.x + d, c.y); lineTo(c.x, c.y + d); lineTo(c.x - d, c.y); close()
}

private fun DrawScope.drawCoreDiamond(c: Offset, r: Float, color: Color) {
    val path = diamondPath(c, r * 0.62f)
    drawPath(path, color.copy(alpha = 0.14f), style = Stroke(width = 9.dp.toPx()))
    drawPath(path, Sys.Bg2)
    drawPath(path, color.copy(alpha = 0.10f))
    drawPath(path, color, style = Stroke(width = 2.dp.toPx()))
}

private fun DrawScope.drawInnerDiamond(c: Offset, r: Float, color: Color) {
    drawPath(diamondPath(c, r * 0.46f), color.copy(alpha = 0.55f), style = Stroke(width = 1.dp.toPx()))
}

private fun DrawScope.drawOuterRing(c: Offset, r: Float, color: Color, spin: Float) {
    val ringR = r * 0.94f
    rotate(spin, c) {
        for (i in 0 until 8) {
            drawArc(
                color = color.copy(alpha = 0.35f),
                startAngle = i * 45f + 6f,
                sweepAngle = 33f,
                useCenter = false,
                topLeft = Offset(c.x - ringR, c.y - ringR),
                size = Size(ringR * 2, ringR * 2),
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }
}

private fun DrawScope.drawPips(c: Offset, r: Float, color: Color, rank: Rank, level: Int) {
    val next = rank.next ?: return
    val span = next.minLevel - rank.minLevel
    val gained = (level - rank.minLevel).coerceIn(0, span - 1)
    if (span <= 1) return
    val step = 14f
    val start = -90f - step * (span - 2) / 2f
    for (i in 0 until span - 1) {
        val ang = Math.toRadians((start + i * step).toDouble())
        val pos = Offset(c.x + (r * 0.80f * cos(ang)).toFloat(), c.y + (r * 0.80f * sin(ang)).toFloat())
        if (i < gained) drawCircle(color, radius = 2.2.dp.toPx(), center = pos)
        else drawCircle(color.copy(alpha = 0.3f), radius = 1.6.dp.toPx(), center = pos)
    }
}

private fun DrawScope.drawWings(c: Offset, r: Float, color: Color) {
    val w = Stroke(width = 2.dp.toPx())
    listOf(-1f, 1f).forEach { s ->
        val p = Path().apply {
            moveTo(c.x + s * r * 0.84f, c.y - r * 0.26f)
            lineTo(c.x + s * r * 0.70f, c.y)
            lineTo(c.x + s * r * 0.84f, c.y + r * 0.26f)
        }
        drawPath(p, color, style = w)
    }
}

private fun DrawScope.drawHexagon(c: Offset, r: Float, color: Color) {
    val hr = r * 0.82f
    val p = Path()
    for (i in 0 until 6) {
        val ang = Math.toRadians((60.0 * i) - 90.0)
        val x = c.x + (hr * cos(ang)).toFloat()
        val y = c.y + (hr * sin(ang)).toFloat()
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    drawPath(p, color.copy(alpha = 0.75f), style = Stroke(width = 1.5.dp.toPx()))
}

private fun DrawScope.drawStar(c: Offset, r: Float, color: Color) {
    val d = r * 0.86f
    val s = Stroke(width = 1.2.dp.toPx())
    drawPath(diamondPath(c, d), color.copy(alpha = 0.5f), style = s)
    drawRect(color.copy(alpha = 0.5f), topLeft = Offset(c.x - d * 0.707f, c.y - d * 0.707f), size = Size(d * 1.414f, d * 1.414f), style = s)
}

private fun DrawScope.drawSpokes(c: Offset, r: Float, color: Color) {
    val w = Stroke(width = 1.2.dp.toPx())
    drawCircle(color.copy(alpha = 0.6f), radius = r * 0.88f, center = c, style = w)
    for (i in 0 until 12) {
        val ang = Math.toRadians(30.0 * i)
        val inner = r * 0.74f
        val outer = r * 0.88f
        drawLine(
            color.copy(alpha = 0.6f),
            Offset(c.x + (inner * cos(ang)).toFloat(), c.y + (inner * sin(ang)).toFloat()),
            Offset(c.x + (outer * cos(ang)).toFloat(), c.y + (outer * sin(ang)).toFloat()),
            strokeWidth = 1.2.dp.toPx()
        )
    }
}

private fun DrawScope.drawCrown(c: Offset, r: Float, color: Color) {
    listOf(-26.0, 0.0, 26.0).forEachIndexed { i, deg ->
        val ang = Math.toRadians(-90.0 + deg)
        val base = r * 0.94f
        val tip = if (i == 1) r * 1.0f else r * 0.98f
        val half = Math.toRadians(5.5)
        val p = Path().apply {
            moveTo(c.x + (base * cos(ang - half)).toFloat(), c.y + (base * sin(ang - half)).toFloat())
            lineTo(c.x + (tip * cos(ang)).toFloat(), c.y + (tip * sin(ang)).toFloat())
            lineTo(c.x + (base * cos(ang + half)).toFloat(), c.y + (base * sin(ang + half)).toFloat())
            close()
        }
        drawPath(p, color)
    }
}

/** Pulse rings plus a one-shot particle burst, drawn behind an emblem during a level-up. */
fun DrawScope.drawLevelUpFx(color: Color, pulse: Float, burst: Float) {
    val c = center
    val maxR = size.minDimension / 2f
    for (k in 0..1) {
        val ph = (pulse + k * 0.5f) % 1f
        drawCircle(color.copy(alpha = (1f - ph) * 0.35f), radius = (0.35f + 0.65f * ph) * maxR, center = c, style = Stroke(width = 2.dp.toPx()))
    }
    if (burst < 1f) {
        val n = 28
        for (i in 0 until n) {
            val ang = i * (2 * PI / n) + (i % 3) * 0.11
            val speed = 0.55f + ((i * 37) % 10) / 20f
            val dist = burst * speed * maxR
            val pos = Offset(c.x + (dist * cos(ang)).toFloat(), c.y + (dist * sin(ang)).toFloat())
            val radius = (1.5f + (i % 4)) * (1f - burst * 0.6f)
            drawCircle(color.copy(alpha = (1f - burst).coerceIn(0f, 1f)), radius = radius.dp.toPx(), center = pos)
        }
    }
    val flash = (1f - min(1f, burst * 2.5f))
    if (flash > 0f) drawCircle(color.copy(alpha = flash * 0.25f), radius = maxR * 0.6f, center = c)
}
