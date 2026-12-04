package com.stark.habitsystem.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stark.habitsystem.data.Stat
import com.stark.habitsystem.ui.theme.DisplayFamily
import com.stark.habitsystem.ui.theme.Sys
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

val GlowText = Shadow(color = Sys.Line, blurRadius = 14f)

/** Full-screen navy gradient with a faint grid, the backdrop for every screen. */
@Composable
fun SystemBackground(content: @Composable BoxScope.() -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Sys.Bg1, Sys.Bg0)))
            .drawBehind {
                val step = 28.dp.toPx()
                val c = Sys.Line.copy(alpha = 0.05f)
                var x = 0f
                while (x < size.width) { drawLine(c, Offset(x, 0f), Offset(x, size.height * 0.7f)); x += step }
                var y = 0f
                while (y < size.height * 0.7f) { drawLine(c, Offset(0f, y), Offset(size.width, y)); y += step }
                drawRect(Brush.radialGradient(listOf(Sys.Bg2.copy(alpha = 0.9f), Color.Transparent), center = Offset(size.width / 2, -size.height * 0.1f), radius = size.width * 0.9f))
            },
        content = content
    )
}

/** Small rotated square used as a notch on panels and dividers. */
@Composable
fun Diamond(modifier: Modifier = Modifier, size: Dp = 8.dp, color: Color = Sys.Line) {
    Box(modifier.size(size).rotate(45f).background(color))
}

/** The glowing blue System panel. */
@Composable
fun SystemWindow(
    modifier: Modifier = Modifier,
    title: String? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier.drawBehind {
            val r = CornerRadius(6.dp.toPx())
            for (i in 1..4) {
                drawRoundRect(
                    color = Sys.Line.copy(alpha = 0.10f / i),
                    cornerRadius = r,
                    style = Stroke(width = i * 3.dp.toPx())
                )
            }
        }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Brush.verticalGradient(listOf(Sys.Panel, Sys.Panel2)))
                .border(1.5.dp, Sys.Line, shape)
                .padding(contentPadding)
        ) {
            if (title != null) {
                SystemTitle(title)
                Spacer(Modifier.height(10.dp))
            }
            content()
        }
        Diamond(Modifier.align(Alignment.TopCenter).offset(y = (-4).dp))
        Diamond(Modifier.align(Alignment.BottomCenter).offset(y = 4.dp))
    }
}

@Composable
fun SystemTitle(text: String) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            text.uppercase(),
            style = MaterialTheme.typography.headlineMedium.copy(shadow = GlowText, letterSpacing = 6.sp),
            color = Sys.Text,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
        )
        Box(Modifier.fillMaxWidth().height(1.5.dp).background(Sys.Line))
    }
}

/** Thin blue divider with a diamond at the right end. */
@Composable
fun SystemRule(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Box(Modifier.fillMaxWidth().height(1.5.dp).background(Sys.Line).align(Alignment.Center))
        Diamond(Modifier.align(Alignment.CenterEnd), size = 7.dp)
    }
}

/** Label text in the System style: uppercase, condensed, tracked. */
@Composable
fun SysLabel(text: String, color: Color = Sys.Muted, size: Int = 11, modifier: Modifier = Modifier) {
    Text(text.uppercase(), style = MaterialTheme.typography.labelMedium.copy(fontSize = size.sp), color = color, modifier = modifier)
}

@Composable
fun StatBar(value: Int, max: Int, color: Color, modifier: Modifier = Modifier, height: Dp = 8.dp) {
    val target = if (max <= 0) 0f else (value.toFloat() / max).coerceIn(0f, 1f)
    val fraction by animateFloatAsState(targetValue = target, animationSpec = tween(450), label = "bar")
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(2.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Sys.LineDim, RoundedCornerShape(2.dp))
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(fraction)
                .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.8f), color)))
                .drawBehind { drawRect(color.copy(alpha = 0.35f), size = size.copy(height = size.height * 0.4f)) }
        )
    }
}

@Composable
fun LabeledBar(label: String, value: Int, max: Int, color: Color, modifier: Modifier = Modifier, height: Dp = 7.dp) {
    Column(modifier) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            SysLabel(label, size = 12)
            Text("$value / $max", style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp), color = Sys.Text)
        }
        Spacer(Modifier.height(4.dp))
        StatBar(value, max, color, height = height)
    }
}

/** Rotated-square checkbox. */
@Composable
fun DiamondCheck(checked: Boolean, modifier: Modifier = Modifier, dim: Boolean = false, size: Dp = 26.dp) {
    val line = if (dim) Sys.LineDim else Sys.Line
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxSize(0.72f)
                .rotate(45f)
                .background(if (checked && !dim) Sys.Line else Sys.Bg2.copy(alpha = 0.6f))
                .border(1.5.dp, line)
                .drawBehind { if (checked && !dim) drawRect(Sys.Line.copy(alpha = 0.3f), style = Stroke(width = 6.dp.toPx())) }
        )
        if (checked && !dim) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = Sys.Bg0, modifier = Modifier.size(size * 0.6f))
        }
    }
}

/** Outlined tag: difficulty, stat, "Rested". */
@Composable
fun Tag(text: String, color: Color, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
        color = color,
        modifier = modifier
            .border(1.dp, color, RoundedCornerShape(2.dp))
            .padding(horizontal = 5.dp, vertical = 2.dp)
    )
}

/** Small square "+" / "−" button. */
@Composable
fun SquareButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, size: Dp = 28.dp) {
    val color = if (enabled) Sys.Line else Sys.Faint
    Box(
        modifier
            .size(size)
            .border(1.5.dp, color, RoundedCornerShape(2.dp))
            .background(Sys.Bg2.copy(alpha = 0.6f), RoundedCornerShape(2.dp))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(text, style = TextStyle(fontFamily = DisplayFamily, fontSize = (size.value * 0.6f).sp), color = color)
    }
}

/** Five-axis radar chart of the player's stats. */
@Composable
fun RadarChart(values: Map<Stat, Double>, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val labelStyle = TextStyle(fontFamily = DisplayFamily, fontSize = 11.sp, color = Sys.Muted, letterSpacing = 1.sp)
    val order = listOf(Stat.STR, Stat.INT, Stat.SEN, Stat.AGI, Stat.VIT)
    Canvas(modifier) {
        val cx = size.width / 2
        val cy = size.height / 2 + 6.dp.toPx()
        val radius = minOf(size.width, size.height) / 2 - 26.dp.toPx()
        val maxV = max(20.0, (values.values.maxOrNull() ?: 10.0)).toFloat() * 1.1f
        fun point(i: Int, r: Float): Offset {
            val angle = -PI / 2 + i * 2 * PI / 5
            return Offset(cx + (r * cos(angle)).toFloat(), cy + (r * sin(angle)).toFloat())
        }
        val grid = Sys.Line.copy(alpha = 0.35f)
        listOf(1f, 0.66f, 0.33f).forEach { f ->
            val path = Path()
            for (i in 0 until 5) { val p = point(i, radius * f); if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y) }
            path.close()
            drawPath(path, grid, style = Stroke(width = 1.dp.toPx()))
        }
        for (i in 0 until 5) drawLine(grid, Offset(cx, cy), point(i, radius), strokeWidth = 1.dp.toPx())

        val shape = Path()
        val pts = order.mapIndexed { i, s -> point(i, radius * ((values[s] ?: 10.0).toFloat() / maxV).coerceIn(0.05f, 1f)) }
        pts.forEachIndexed { i, p -> if (i == 0) shape.moveTo(p.x, p.y) else shape.lineTo(p.x, p.y) }
        shape.close()
        drawPath(shape, Sys.Line.copy(alpha = 0.32f))
        drawPath(shape, Sys.Line.copy(alpha = 0.5f), style = Stroke(width = 6.dp.toPx()))
        drawPath(shape, Sys.Line, style = Stroke(width = 2.dp.toPx()))
        pts.forEach { drawCircle(Sys.Line, radius = 3.dp.toPx(), center = it) }

        order.forEachIndexed { i, s ->
            val p = point(i, radius + 16.dp.toPx())
            val layout = measurer.measure(s.short, labelStyle)
            drawText(layout, topLeft = Offset(p.x - layout.size.width / 2, p.y - layout.size.height / 2))
        }
    }
}
