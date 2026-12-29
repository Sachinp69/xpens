package com.xpens

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.activity.SystemBarStyle
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class P { Day, Week, Month }
enum class Screen { Home, Activity, Insights }

fun Double.fmt(dec: Int = 2): String =
    "₹" + NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
        minimumFractionDigits = dec
        maximumFractionDigits = dec
    }.format(this)

fun LocalDate.ms() = atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
fun df(pat: String): DateTimeFormatter = DateTimeFormatter.ofPattern(pat)

// [start, end) of the selected day/week(Mon-Sun)/month, offset o periods from now
fun period(p: P, o: Int): Pair<LocalDate, LocalDate> {
    val t = LocalDate.now()
    return when (p) {
        P.Day -> t.plusDays(o.toLong()).let { it to it.plusDays(1) }
        P.Week -> t.with(DayOfWeek.MONDAY).plusWeeks(o.toLong()).let { it to it.plusWeeks(1) }
        P.Month -> t.withDayOfMonth(1).plusMonths(o.toLong()).let { it to it.plusMonths(1) }
    }
}

fun periodLabel(p: P, a: LocalDate, b: LocalDate) = when (p) {
    P.Day -> a.format(df("EEE, d MMM yyyy"))
    P.Week -> a.format(df("d MMM")) + " – " + b.minusDays(1).format(df("d MMM"))
    P.Month -> a.format(df("MMMM yyyy"))
}

class MainActivity : ComponentActivity() {
    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        enableEdgeToEdge()
        setContent {
            val sys = isSystemInDarkTheme()
            val prefs = remember { getSharedPreferences("xpens", MODE_PRIVATE) }
            var dark by remember { mutableStateOf(prefs.getBoolean("dark", sys)) }
            SideEffect {
                val bar = if (dark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                enableEdgeToEdge(bar, bar)
            }
            XTheme(dark) { App(dark) { dark = !dark; prefs.edit().putBoolean("dark", dark).apply() } }
        }
    }
}

@Composable
fun App(dark: Boolean, onToggleTheme: () -> Unit) {
    val ctx = LocalContext.current
    val dao = remember { Db.get(ctx).dao() }
    val sc = rememberCoroutineScope()
    var screen by remember { mutableStateOf(Screen.Home) }
    var p by remember { mutableStateOf(P.Month) }
    var off by remember { mutableIntStateOf(0) }
    var exp by remember { mutableStateOf(setOf<String>()) }
    var query by remember { mutableStateOf("") }
    var catFilter by remember { mutableStateOf<String?>(null) }
    var edit by remember { mutableStateOf<Txn?>(null) }
    var add by remember { mutableStateOf(false) }
    var known by remember { mutableStateOf(listOf<String>()) }

    val (a, b) = period(p, off)
    val (pa, pb) = period(p, off - 1)
    val txns by remember(p, off) { dao.range(a.ms(), b.ms()) }.collectAsState(emptyList())
    val prev by remember(p, off) { dao.range(pa.ms(), pb.ms()) }.collectAsState(emptyList())
    val shown = txns.filter { t ->
        (catFilter == null || t.category == catFilter) &&
            (query.isBlank() || t.payee.contains(query, true) || t.category.contains(query, true))
    }
    LaunchedEffect(txns) { known = dao.topCats(50) }
    val cats = (listOf("Food", "Utility", "Groceries", "Transport", "Shopping", "Other") + known + txns.map { it.category })
        .distinct().filter { it != Categorizer.NONE }

    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        sc.launch { runCatching { SmsImport.run(ctx) } }
    }
    LaunchedEffect(Unit) {
        perm.launch(arrayOf(Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS, Manifest.permission.POST_NOTIFICATIONS))
    }

    val cs = MaterialTheme.colorScheme
    Scaffold(
        containerColor = cs.background,
        floatingActionButton = {
            FloatingActionButton(onClick = { add = true }, containerColor = cs.primary, contentColor = cs.onPrimary) {
                Text("+", fontSize = 24.sp)
            }
        },
        bottomBar = {
            Column {
                if (screen != Screen.Insights) {
                    val list = if (screen == Screen.Activity) shown else txns
                    TotalStrip(list.sumOf { it.amount }, list.size)
                }
                NavigationBar(containerColor = cs.surface) {
                    Screen.entries.forEach { t ->
                        NavigationBarItem(
                            selected = screen == t, onClick = { screen = t },
                            icon = { NavIcon(t) }, label = { Text(t.name) }
                        )
                    }
                }
            }
        }
    ) { pad ->
        Column(Modifier.padding(pad)) {
            PeriodHeader(p, { p = it; off = 0 }, periodLabel(p, a, b), off < 0, { off-- }, { off++ }, dark, onToggleTheme)
            when (screen) {
                Screen.Home -> HomeScreen(
                    txns, prev.sumOf { it.amount }, p, exp,
                    { k -> exp = if (k in exp) exp - k else exp + k }, { edit = it }
                )
                Screen.Activity -> ActivityScreen(
                    txns, shown, query, { query = it }, catFilter, { catFilter = it }, { edit = it }
                )
                Screen.Insights -> InsightsScreen(txns, p, a, b) {
                    catFilter = Categorizer.NONE
                    screen = Screen.Activity
                }
            }
        }
    }

    if (add) TxnDialog(null, cats, { sc.launch { dao.insert(it) }; add = false }, null) { add = false }
    edit?.let { t ->
        TxnDialog(t, cats, { sc.launch { runCatching { dao.upd(it) } }; edit = null }, { sc.launch { dao.del(t.id) }; edit = null }) { edit = null }
    }
}

@Composable
fun TxnDialog(init: Txn?, cats: List<String>, onSave: (Txn) -> Unit, onDelete: (() -> Unit)?, onDismiss: () -> Unit) {
    var amt by remember { mutableStateOf(init?.amount?.toString() ?: "") }
    var who by remember { mutableStateOf(init?.payee ?: "") }
    var cat by remember { mutableStateOf(init?.category?.takeIf { it != Categorizer.NONE } ?: "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(if (init == null) "Add expense" else "Edit expense") },
        confirmButton = {
            TextButton({
                val a = amt.toDoubleOrNull()
                if (a != null) {
                    val base = init ?: Txn(amount = 0.0, payee = "", category = "", ts = System.currentTimeMillis())
                    onSave(base.copy(amount = a, payee = who.ifBlank { "Manual" }, category = cat.trim().ifBlank { Categorizer.NONE }))
                }
            }) { Text("Save") }
        },
        dismissButton = {
            Row {
                onDelete?.let { d -> TextButton(d) { Text("Delete") } }
                TextButton(onDismiss) { Text("Cancel") }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    amt, { amt = it }, label = { Text("Amount") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                OutlinedTextField(who, { who = it }, label = { Text("Payee / note") }, singleLine = true)
                OutlinedTextField(cat, { cat = it }, label = { Text("Category (type a new one)") }, singleLine = true)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    cats.forEach { c -> FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(c) }) }
                }
            }
        }
    )
}
