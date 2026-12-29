package com.xpens

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.cos
import kotlin.math.sin
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

// Spend per bucket: Day = 3-hour blocks, Week = Mon..Sun, Month = each day
fun buckets(p: P, a: LocalDate, b: LocalDate, txns: List<Txn>): Pair<List<String>, List<Double>> {
    val zone = ZoneId.systemDefault()
    return when (p) {
        P.Day -> {
            val sums = DoubleArray(8)
            txns.forEach { sums[Instant.ofEpochMilli(it.ts).atZone(zone).hour / 3] += it.amount }
            listOf("12a", "3a", "6a", "9a", "12p", "3p", "6p", "9p") to sums.toList()
        }
        P.Week -> {
            val sums = DoubleArray(7)
            txns.forEach { sums[Instant.ofEpochMilli(it.ts).atZone(zone).dayOfWeek.value - 1] += it.amount }
            listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun") to sums.toList()
        }
        P.Month -> {
            val n = (b.toEpochDay() - a.toEpochDay()).toInt()
            val sums = DoubleArray(n)
            txns.forEach {
                val i = (Instant.ofEpochMilli(it.ts).atZone(zone).toLocalDate().toEpochDay() - a.toEpochDay()).toInt()
                sums[i.coerceIn(0, n - 1)] += it.amount
            }
            List(n) { i -> if (i == 0 || (i + 1) % 5 == 0) (i + 1).toString() else "" } to sums.toList()
        }
    }
}

@Composable
fun BarChart(labels: List<String>, values: List<Double>, bar: Color, grid: Color, text: Color) {
    val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER } }
    val max = (values.maxOrNull() ?: 0.0).coerceAtLeast(1.0)
    Canvas(Modifier.fillMaxWidth().height(170.dp)) {
        paint.textSize = 10.sp.toPx()
        paint.color = text.toArgb()
        val labelH = 22.dp.toPx()
        val base = size.height - labelH
        val slot = size.width / values.size
        val bw = slot * 0.62f
        drawLine(grid, Offset(0f, base), Offset(size.width, base), 1.dp.toPx())
        values.forEachIndexed { i, v ->
            if (v > 0) {
                val h = (v / max).toFloat() * (base - 6.dp.toPx())
                drawRoundRect(
                    color = bar,
                    topLeft = Offset(i * slot + (slot - bw) / 2, base - h),
                    size = Size(bw, h),
                    cornerRadius = CornerRadius(minOf(bw / 2, 5.dp.toPx()))
                )
            }
            if (labels[i].isNotEmpty()) {
                drawIntoCanvas { it.nativeCanvas.drawText(labels[i], i * slot + slot / 2, size.height - 4.dp.toPx(), paint) }
            }
        }
    }
}

@Composable
fun Donut(slices: List<Pair<String, Double>>, total: Double, track: Color) {
    Box(Modifier.size(190.dp), Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 26.dp.toPx()
            val tl = Offset(stroke / 2, stroke / 2)
            val sz = Size(size.width - stroke, size.height - stroke)
            drawArc(color = track, startAngle = 0f, sweepAngle = 360f, useCenter = false, topLeft = tl, size = sz, style = Stroke(stroke))
            var start = -90f
            if (total > 0) {
                slices.forEach { (n, v) ->
                    val sweep = (v / total * 360.0).toFloat()
                    drawArc(
                        color = catColor(n), startAngle = start, sweepAngle = (sweep - 1.5f).coerceAtLeast(0.6f),
                        useCenter = false, topLeft = tl, size = sz, style = Stroke(stroke)
                    )
                    start += sweep
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Total", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(total.fmt(0), fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun NavIcon(t: Screen) {
    val col = LocalContentColor.current
    Canvas(Modifier.size(24.dp)) {
        val s = size.width
        val w = 2.dp.toPx()
        when (t) {
            Screen.Home -> {
                val path = Path().apply {
                    moveTo(s * 0.12f, s * 0.48f); lineTo(s * 0.5f, s * 0.14f); lineTo(s * 0.88f, s * 0.48f)
                    moveTo(s * 0.22f, s * 0.42f); lineTo(s * 0.22f, s * 0.86f)
                    lineTo(s * 0.78f, s * 0.86f); lineTo(s * 0.78f, s * 0.42f)
                }
                drawPath(path, col, style = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            Screen.Activity -> listOf(0.25f, 0.5f, 0.75f).forEach { y ->
                drawLine(col, Offset(s * 0.15f, s * y), Offset(s * 0.85f, s * y), w, StrokeCap.Round)
            }
            Screen.Insights -> listOf(0.25f to 0.55f, 0.5f to 0.2f, 0.75f to 0.4f).forEach { (x, top) ->
                drawLine(col, Offset(s * x, s * 0.85f), Offset(s * x, s * top), 3.dp.toPx(), StrokeCap.Round)
            }
        }
    }
}
@Composable
fun ThemeToggle(dark: Boolean, onClick: () -> Unit) {
    var taps by remember { mutableIntStateOf(0) }
    val rot by animateFloatAsState(taps * 180f, tween(500), label = "rot")
    val k by animateFloatAsState(if (dark) 1f else 0f, tween(500), label = "k")
    val col = MaterialTheme.colorScheme.primary
    Canvas(Modifier.size(40.dp).clip(CircleShape).clickable { taps++; onClick() }.padding(8.dp)) {
        val r = size.minDimension / 2
        drawCircle(col, r * (0.38f + 0.12f * k), center)
        rotate(rot, center) {
            for (i in 0 until 8) {
                val ang = Math.toRadians(i * 45.0)
                val d = Offset(cos(ang).toFloat(), sin(ang).toFloat())
                drawLine(col, center + d * (r * 0.62f), center + d * (r * (0.95f - 0.2f * k)), 2.dp.toPx(), StrokeCap.Round)
            }
        }
    }
}
