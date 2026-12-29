package com.xpens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs
import kotlin.math.roundToInt

fun Txn.time(withDate: Boolean): String =
    Instant.ofEpochMilli(ts).atZone(ZoneId.systemDefault()).format(df(if (withDate) "d MMM, h:mm a" else "h:mm a"))

fun dayLabel(d: LocalDate): String {
    val t = LocalDate.now()
    return when (d) {
        t -> "Today"
        t.minusDays(1) -> "Yesterday"
        else -> d.format(df("EEE, d MMM"))
    }
}

fun deltaText(total: Double, prev: Double, p: P): String {
    val unit = p.name.lowercase()
    if (prev <= 0) return "no spending in previous $unit"
    val d = (total - prev) / prev * 100
    val sign = if (d >= 0) "▲" else "▼"
    return "$sign ${abs(d).roundToInt()}% vs previous $unit"
}

@Composable
fun Dot(name: String, size: Dp = 40.dp) {
    val c = catColor(name)
    Box(Modifier.size(size).clip(CircleShape).background(c.copy(alpha = 0.16f)), Alignment.Center) {
        Text(name.take(1).uppercase(), color = c, fontWeight = FontWeight.Bold, fontSize = (size.value * 0.4f).sp)
    }
}

@Composable
fun Empty() {
    Box(Modifier.fillMaxWidth().padding(48.dp), Alignment.Center) {
        Text("No payments here", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun PeriodHeader(
    p: P, onP: (P) -> Unit, label: String, canNext: Boolean, onPrev: () -> Unit, onNext: () -> Unit,
    dark: Boolean, onTheme: () -> Unit
    ) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text("xpens", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = cs.primary)
            ThemeToggle(dark, onTheme)
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(cs.surfaceVariant).padding(4.dp)) {
            P.entries.forEach { x ->
                val sel = x == p
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(9.dp))
                        .background(if (sel) cs.surface else Color.Transparent)
                        .clickable { onP(x) }.padding(vertical = 8.dp),
                    Alignment.Center
                ) {
                    Text(
                        x.name,
                        fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (sel) cs.onSurface else cs.onSurfaceVariant
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            TextButton(onPrev) { Text("‹", fontSize = 22.sp) }
            Text(label, fontWeight = FontWeight.Medium)
            TextButton(onNext, enabled = canNext) { Text("›", fontSize = 22.sp) }
        }
    }
}

@Composable
fun TotalStrip(total: Double, count: Int) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.background(cs.surface)) {
        HorizontalDivider(color = cs.outlineVariant)
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            Arrangement.SpaceBetween, Alignment.CenterVertically
        ) {
            Text("Total · $count payment${if (count == 1) "" else "s"}", color = cs.onSurfaceVariant)
            Text(total.fmt(), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
fun Hero(total: Double, prev: Double, n: Int, p: P) {
    val w = Color.White
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF4F46E5), Color(0xFF7C3AED))))
            .padding(20.dp)
    ) {
        Column {
            Text("Total spent", color = w.copy(alpha = 0.8f))
            Text(total.fmt(), color = w, fontSize = 34.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text("$n payments · ${deltaText(total, prev, p)}", color = w.copy(alpha = 0.85f), fontSize = 13.sp)
        }
    }
}

@Composable
fun TxnRow(t: Txn, showCat: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showCat) {
            Dot(t.category, 36.dp)
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(t.payee, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                if (showCat) "${t.category} · ${t.time(false)}" else t.time(true),
                style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(t.amount.fmt(), fontWeight = FontWeight.Medium)
    }
}

@Composable
fun CategoryCard(
    name: String, items: List<Txn>, total: Double, open: Boolean, onToggle: () -> Unit, onEdit: (Txn) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val sum = items.sumOf { it.amount }
    val frac = if (total > 0) (sum / total).toFloat().coerceIn(0f, 1f) else 0f
    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = cs.surface)) {
        Column {
            Column(Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Dot(name)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(name, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${items.size} payment${if (items.size == 1) "" else "s"} · ${(frac * 100).roundToInt()}%",
                            style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant
                        )
                    }
                    Text(sum.fmt(), fontWeight = FontWeight.SemiBold)
                    Text(if (open) "  ▴" else "  ▾", color = cs.onSurfaceVariant)
                }
                Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(cs.surfaceVariant)) {
                    Box(Modifier.fillMaxWidth(frac).fillMaxHeight().background(catColor(name)))
                }
            }
            if (open) {
                HorizontalDivider(color = cs.outlineVariant)
                items.forEach { t -> TxnRow(t, false) { onEdit(t) } }
            }
        }
    }
}

@Composable
fun HomeScreen(
    txns: List<Txn>, prevTotal: Double, p: P, expanded: Set<String>,
    onToggle: (String) -> Unit, onEdit: (Txn) -> Unit
) {
    val total = txns.sumOf { it.amount }
    val groups = txns.groupBy { it.category }.entries.sortedByDescending { e -> e.value.sumOf { it.amount } }
    LazyColumn(
        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { Hero(total, prevTotal, txns.size, p) }
        if (groups.isEmpty()) item { Empty() }
        items(groups, key = { it.key }) { g ->
            CategoryCard(g.key, g.value, total, g.key in expanded, { onToggle(g.key) }, onEdit)
        }
    }
}

@Composable
fun DayHeader(d: LocalDate, sum: Double) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        Arrangement.SpaceBetween, Alignment.CenterVertically
    ) {
        Text(dayLabel(d), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(sum.fmt(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun ActivityScreen(
    all: List<Txn>, shown: List<Txn>, query: String, onQuery: (String) -> Unit,
    cat: String?, onCat: (String?) -> Unit, onEdit: (Txn) -> Unit
) {
    val cats = all.groupBy { it.category }.entries.sortedByDescending { e -> e.value.sumOf { it.amount } }.map { it.key }
    val chips = if (cat != null && cat !in cats) cats + cat else cats
    // shown is already newest-first, so grouping keeps days in descending order
    val days = shown.groupBy { Instant.ofEpochMilli(it.ts).atZone(ZoneId.systemDefault()).toLocalDate() }
    Column {
        OutlinedTextField(
            value = query, onValueChange = onQuery,
            placeholder = { Text("Search payee or category") },
            singleLine = true, shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        )
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(selected = cat == null, onClick = { onCat(null) }, label = { Text("All") })
            chips.forEach { c ->
                FilterChip(selected = cat == c, onClick = { onCat(if (cat == c) null else c) }, label = { Text(c) })
            }
        }
        LazyColumn(contentPadding = PaddingValues(bottom = 96.dp)) {
            if (days.isEmpty()) item { Empty() }
            days.forEach { (d, list) ->
                item(key = d.toString()) { DayHeader(d, list.sumOf { it.amount }) }
                items(list, key = { it.id }) { t -> TxnRow(t, true) { onEdit(t) } }
            }
        }
    }
}

@Composable
fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
fun Stat(label: String, value: String, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Card(modifier, shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = cs.surface)) {
        Column(Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(value, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun InsightsScreen(txns: List<Txn>, p: P, a: LocalDate, b: LocalDate, onReview: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val total = txns.sumOf { it.amount }
    val groups = txns.groupBy { it.category }.map { (k, v) -> k to v.sumOf { it.amount } }.sortedByDescending { it.second }
    val unc = txns.count { it.category == Categorizer.NONE }
    val chart = remember(txns, p, a) { buckets(p, a, b, txns) }
    val today = LocalDate.now()
    val daysCounted = (minOf(b.toEpochDay(), today.toEpochDay() + 1) - a.toEpochDay()).coerceAtLeast(1)
    val topPayees = txns.groupBy { it.payee }.map { (k, v) -> k to v.sumOf { it.amount } }
        .sortedByDescending { it.second }.take(5)
    val biggest = txns.maxByOrNull { it.amount }

    LazyColumn(
        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (txns.isEmpty()) {
            item { Empty() }
        } else {
            if (unc > 0) item {
                Card(
                    Modifier.fillMaxWidth().clickable(onClick = onReview),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = cs.primaryContainer)
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "$unc payment${if (unc == 1) "" else "s"} need a category",
                            Modifier.weight(1f), color = cs.onPrimaryContainer, fontWeight = FontWeight.Medium
                        )
                        Text("Review ›", color = cs.primary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Stat("Daily avg", (total / daysCounted).fmt(0), Modifier.weight(1f))
                    Stat("Payments", "${txns.size}", Modifier.weight(1f))
                    Stat("Largest", (biggest?.amount ?: 0.0).fmt(0), Modifier.weight(1f))
                }
            }
            item {
                SectionCard("By category") {
                    Box(Modifier.fillMaxWidth(), Alignment.Center) { Donut(groups, total, cs.surfaceVariant) }
                    Spacer(Modifier.height(8.dp))
                    groups.forEach { (n, v) ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(catColor(n)))
                            Spacer(Modifier.width(8.dp))
                            Text(n, Modifier.weight(1f))
                            Text("${(v / total * 100).roundToInt()}%", color = cs.onSurfaceVariant)
                            Spacer(Modifier.width(12.dp))
                            Text(v.fmt(0), fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
            item {
                SectionCard(
                    when (p) {
                        P.Day -> "Spending by time of day"
                        P.Week -> "Spending by weekday"
                        P.Month -> "Spending by day"
                    }
                ) {
                    BarChart(chart.first, chart.second, cs.primary, cs.outlineVariant, cs.onSurfaceVariant)
                }
            }
            item {
                SectionCard("Top payees") {
                    topPayees.forEach { (n, v) ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                            Text(n, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.width(8.dp))
                            Text(v.fmt(0), fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}
