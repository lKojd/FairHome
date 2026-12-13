package com.example.fairhome

import android.Manifest
import android.app.DatePickerDialog
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.fairhome.data.Chore
import com.example.fairhome.data.Occurrence
import com.example.fairhome.data.Person
import com.example.fairhome.reminders.ReminderScheduler
import com.example.fairhome.ui.theme.FairHomeTheme
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ReminderScheduler.schedule(this)
        setContent { FairHomeTheme { FairHomeApp() } }
    }
}

private val sk = Locale.forLanguageTag("sk-SK")
private val dateFormat = DateTimeFormatter.ofPattern("d. M. yyyy", sk)
private val dayFormat = DateTimeFormatter.ofPattern("EEEE d. M.", sk)
private val monthFormat = DateTimeFormatter.ofPattern("LLLL yyyy", sk)
private fun showDate(date: Long) = LocalDate.ofEpochDay(date).format(dateFormat)
private fun monthLabel(month: YearMonth) = month.atDay(1).format(monthFormat)
    .replaceFirstChar { it.titlecase(sk) }
private fun personName(id: Int, people: List<Person>): String =
    people.firstOrNull { it.id == id }?.name ?: "Osoba $id"
private fun recurrenceName(value: String) = when (value) {
    "DAILY" -> "Denne"
    "WEEKLY" -> "Týždenne"
    else -> "Mesačne"
}

@Composable
fun FairHomeApp(vm: FairHomeViewModel = viewModel()) {
    var tab by remember { mutableIntStateOf(0) }
    var editing by remember { mutableStateOf<Chore?>(null) }
    var formOpen by remember { mutableStateOf(false) }

    vm.error?.let { message ->
        AlertDialog(
            onDismissRequest = vm::dismissError,
            title = { Text("Upozornenie") },
            text = { Text(message) },
            confirmButton = { TextButton(onClick = vm::dismissError) { Text("OK") } }
        )
    }
    if (vm.loading && vm.people.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    if (vm.people.size != 2) {
        NamesScreen { a, b -> vm.saveNames(a, b) }
        return
    }

    Scaffold(
        topBar = {
            Surface(tonalElevation = 2.dp, color = MaterialTheme.colorScheme.surfaceContainerLow) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
                    Text("FairHome", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Spoločne a spravodlivo", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        bottomBar = {
            NavigationBar {
                listOf("Týždeň", "Úlohy", "Mesiac", "Nastavenia").forEachIndexed { index, label ->
                    NavigationBarItem(
                        selected = tab == index,
                        onClick = { tab = index; vm.refresh() },
                        icon = { Text(listOf("T", "Ú", "M", "N")[index], fontWeight = FontWeight.Bold) },
                        label = { Text(label) }
                    )
                }
            }
        }
    ) { padding ->
        when (tab) {
            0 -> WeekTab(vm, Modifier.padding(padding), onAdd = { editing = null; formOpen = true })
            1 -> ChoreTab(vm, Modifier.padding(padding), onAdd = { editing = null; formOpen = true },
                onEdit = { editing = it; formOpen = true })
            2 -> MonthTab(vm, Modifier.padding(padding))
            3 -> SettingsTab(vm, Modifier.padding(padding))
        }
    }

    if (formOpen) {
        key(editing?.id ?: -1L) {
            ChoreFormDialog(
                chore = editing,
                onDismiss = { formOpen = false },
                onSave = { name, points, recurrence, date ->
                    vm.saveChore(editing, name, points, recurrence, date)
                    formOpen = false
                }
            )
        }
    }
}

@Composable
private fun NamesScreen(onSave: (String, String) -> Unit) {
    var first by remember { mutableStateOf("") }
    var second by remember { mutableStateOf("") }
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Vitajte vo FairHome", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("Zadajte mená dvoch členov domácnosti.")
        Spacer(Modifier.height(22.dp))
        OutlinedTextField(first, { first = it }, label = { Text("Prvá osoba") }, singleLine = true)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(second, { second = it }, label = { Text("Druhá osoba") }, singleLine = true)
        Spacer(Modifier.height(20.dp))
        Button(onClick = { onSave(first, second) },
            enabled = first.isNotBlank() && second.isNotBlank()) { Text("Vytvoriť domácnosť") }
    }
}

@Composable
private fun BalanceCard(title: String, occurrences: List<Occurrence>, people: List<Person>) {
    val a = occurrences.filter { it.personId == 1 }.sumOf { it.points }
    val b = occurrences.filter { it.personId == 2 }.sumOf { it.points }
    val total = a + b
    ElevatedCard(Modifier.fillMaxWidth(), colors = CardDefaults.elevatedCardColors(
        containerColor = MaterialTheme.colorScheme.primaryContainer
    )) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(personName(1, people), style = MaterialTheme.typography.bodyMedium)
                    Text("$a bodov", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(personName(2, people), style = MaterialTheme.typography.bodyMedium)
                    Text("$b bodov", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { if (total == 0) 0.5f else a.toFloat() / total },
                modifier = Modifier.fillMaxWidth().height(9.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.secondaryContainer
            )
            Spacer(Modifier.height(8.dp))
            Text("Pridelená náročnosť · rozdiel ${kotlin.math.abs(a - b)} bodov",
                style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun PeriodNavigation(title: String, onPrevious: () -> Unit, onNext: () -> Unit,
                             onToday: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPrevious) { Text("‹", style = MaterialTheme.typography.headlineMedium) }
        Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold)
        IconButton(onClick = onNext) { Text("›", style = MaterialTheme.typography.headlineMedium) }
    }
    TextButton(onClick = onToday) { Text("Späť na aktuálne obdobie") }
}

@Composable
private fun PersonFilters(selected: Int, people: List<Person>, onSelect: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        (0..2).forEach { id ->
            FilterChip(
                selected = selected == id,
                onClick = { onSelect(id) },
                label = { Text(if (id == 0) "Všetci" else personName(id, people)) }
            )
        }
    }
}

@Composable
private fun WeekTab(vm: FairHomeViewModel, modifier: Modifier, onAdd: () -> Unit) {
    var filter by remember { mutableIntStateOf(0) }
    val start = vm.selectedWeek
    val end = start.plusDays(6)
    val all = vm.weekOccurrences
    val shown = all.filter { filter == 0 || it.personId == filter }
    Column(modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text("Môj týždenný plán", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        PeriodNavigation("${start.format(dateFormat)} – ${end.format(dateFormat)}",
            onPrevious = { vm.moveWeek(-1) }, onNext = { vm.moveWeek(1) }, onToday = vm::currentWeek)
        BalanceCard("Rozdelenie tento týždeň", all, vm.people)
        Spacer(Modifier.height(8.dp))
        PersonFilters(filter, vm.people) { filter = it }
        Spacer(Modifier.height(4.dp))
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            for (offset in 0..6) {
                val day = start.plusDays(offset.toLong())
                val tasks = shown.filter { it.dueDate == day.toEpochDay() }
                item(key = "day-$day") {
                    Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 3.dp)) {
                        Text(day.format(dayFormat).replaceFirstChar { it.titlecase(sk) },
                            fontWeight = FontWeight.SemiBold,
                            color = if (day == LocalDate.now()) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.weight(1f))
                        Text("${tasks.size} úloh", style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (tasks.isEmpty()) item(key = "empty-$day") {
                    Text("Bez povinností", modifier = Modifier.padding(start = 12.dp, bottom = 4.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall)
                }
                items(tasks, key = { "task-${it.id}" }) { item ->
                    OccurrenceCard(item, vm.people) { vm.toggleComplete(item) }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Button(onClick = onAdd, modifier = Modifier.fillMaxWidth()) { Text("Pridať novú pravidelnú úlohu") }
    }
}

@Composable
private fun OccurrenceCard(item: Occurrence, people: List<Person>, onToggle: () -> Unit) {
    val complete = item.completedAt != null
    val overdue = !complete && item.dueDate < LocalDate.now().toEpochDay()
    ElevatedCard(Modifier.fillMaxWidth(), colors = CardDefaults.elevatedCardColors(
        containerColor = if (complete) MaterialTheme.colorScheme.surfaceContainerLow
        else MaterialTheme.colorScheme.surfaceContainer
    )) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = complete, onCheckedChange = { onToggle() })
            Spacer(Modifier.width(5.dp))
            Column(Modifier.weight(1f)) {
                Text(item.title, fontWeight = FontWeight.SemiBold,
                    textDecoration = if (complete) TextDecoration.LineThrough else null)
                Text("${personName(item.personId, people)} · ${item.points} b.",
                    style = MaterialTheme.typography.bodySmall)
                if (overdue) Text("Po termíne", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error)
                if (complete) Text("Hotovo", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun ChoreTab(vm: FairHomeViewModel, modifier: Modifier,
                     onAdd: () -> Unit, onEdit: (Chore) -> Unit) {
    var deleting by remember { mutableStateOf<Chore?>(null) }
    Column(modifier.fillMaxSize().padding(16.dp)) {
        Text("Pravidelné úlohy", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Tu upravuješ pravidlá. Rozpis tvorí FairHome automaticky.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(14.dp))
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (vm.chores.isEmpty()) item { Text("Zatiaľ nemáš žiadne pravidelné úlohy.") }
            items(vm.chores, key = { it.id }) { chore ->
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text(chore.title, fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text("${chore.points} bodov · ${recurrenceName(chore.recurrence)} · od ${showDate(chore.firstDate)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row {
                            TextButton(onClick = { onEdit(chore) }) { Text("Upraviť") }
                            TextButton(onClick = { deleting = chore }) { Text("Odstrániť") }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Button(onClick = onAdd, modifier = Modifier.fillMaxWidth()) { Text("Nová úloha") }
    }
    deleting?.let { chosen ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Odstrániť úlohu?") },
            text = { Text("Budúce nesplnené termíny sa odstránia. Dokončená história zostane.") },
            confirmButton = { TextButton(onClick = { vm.removeChore(chosen); deleting = null }) { Text("Odstrániť") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Zrušiť") } }
        )
    }
}

@Composable
private fun ChoreFormDialog(chore: Chore?, onDismiss: () -> Unit,
                            onSave: (String, Int, String, LocalDate) -> Unit) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(chore?.title ?: "") }
    var points by remember { mutableIntStateOf(chore?.points ?: 1) }
    var repeat by remember { mutableStateOf(chore?.recurrence ?: "WEEKLY") }
    var first by remember {
        mutableStateOf(chore?.let { LocalDate.ofEpochDay(it.firstDate) } ?: LocalDate.now())
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (chore == null) "Pridať úlohu" else "Upraviť úlohu") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Názov") }, singleLine = true)
                Text("Náročnosť: $points bodov")
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    (1..5).forEach { n ->
                        if (n == points) Button(onClick = { points = n }, contentPadding = PaddingValues(9.dp)) {
                            Text("$n")
                        } else OutlinedButton(onClick = { points = n }, contentPadding = PaddingValues(9.dp)) {
                            Text("$n")
                        }
                    }
                }
                Text("Ako často sa má opakovať?")
                listOf("DAILY", "WEEKLY", "MONTHLY").forEach { value ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = repeat == value, onClick = { repeat = value })
                        Text(recurrenceName(value))
                    }
                }
                OutlinedButton(onClick = {
                    DatePickerDialog(context,
                        { _, y, m, d -> first = LocalDate.of(y, m + 1, d) },
                        first.year, first.monthValue - 1, first.dayOfMonth
                    ).show()
                }) { Text("Prvý termín: ${first.format(dateFormat)}") }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, points, repeat, first) }, enabled = name.isNotBlank()) {
                Text("Uložiť")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Zrušiť") } }
    )
}

@Composable
private fun MonthTab(vm: FairHomeViewModel, modifier: Modifier) {
    val month = vm.selectedMonth
    val all = vm.monthOccurrences
    val done = all.count { it.completedAt != null }
    Column(modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text("Mesačný rozpis", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        PeriodNavigation(monthLabel(month), onPrevious = { vm.moveMonth(-1) },
            onNext = { vm.moveMonth(1) }, onToday = vm::currentMonth)
        BalanceCard("Rozdelenie na celý mesiac", all, vm.people)
        Spacer(Modifier.height(10.dp))
        Text("Hotovo $done z ${all.size} úloh", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(8.dp))
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            if (all.isEmpty()) item { Text("Na tento mesiac zatiaľ nie je rozpis.") }
            all.groupBy { it.dueDate }.forEach { (epochDay, tasks) ->
                item(key = "month-$epochDay") {
                    Text(LocalDate.ofEpochDay(epochDay).format(dayFormat)
                        .replaceFirstChar { it.titlecase(sk) },
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
                }
                items(tasks, key = { "month-item-${it.id}" }) { item ->
                    OccurrenceCard(item, vm.people) { vm.toggleComplete(item) }
                }
            }
            item {
                Spacer(Modifier.height(22.dp))
                Text("Posledné dokončené úlohy", style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
            }
            if (vm.history.isEmpty()) item { Text("Zatiaľ nemáš dokončené úlohy.") }
            items(vm.history.take(12), key = { "history-${it.id}" }) { item ->
                val whenDone = item.completedAt?.let {
                    Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofPattern("d. M. yyyy HH:mm"))
                } ?: ""
                Text("${item.title} · ${personName(item.personId, vm.people)} · $whenDone",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(vertical = 4.dp))
            }
        }
    }
}

@Composable
private fun SettingsTab(vm: FairHomeViewModel, modifier: Modifier) {
    val context = LocalContext.current
    var first by remember(vm.people) {
        mutableStateOf(vm.people.firstOrNull { it.id == 1 }?.name ?: "")
    }
    var second by remember(vm.people) {
        mutableStateOf(vm.people.firstOrNull { it.id == 2 }?.name ?: "")
    }
    var enabled by remember { mutableStateOf(ReminderScheduler.isEnabled(context)) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) { ReminderScheduler.change(context, true); enabled = true }
    }
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("Nastavenia domácnosti", style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(14.dp))
        OutlinedTextField(first, { first = it }, label = { Text("Prvá osoba") }, singleLine = true)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(second, { second = it }, label = { Text("Druhá osoba") }, singleLine = true)
        Spacer(Modifier.height(10.dp))
        Button(onClick = { vm.saveNames(first, second) },
            enabled = first.isNotBlank() && second.isNotBlank()) { Text("Uložiť mená") }
        HorizontalDivider(Modifier.padding(vertical = 18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Denné pripomienky", modifier = Modifier.weight(1f))
            Switch(checked = enabled, onCheckedChange = { checked ->
                if (!checked) { ReminderScheduler.change(context, false); enabled = false }
                else if (Build.VERSION.SDK_INT >= 33 &&
                    androidx.core.content.ContextCompat.checkSelfPermission(
                        context, Manifest.permission.POST_NOTIFICATIONS
                    ) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else { ReminderScheduler.change(context, true); enabled = true }
            })
        }
        Text("Pripomienky sa plánujú približne na 9:00. Android môže čas posunúť.",
            style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(16.dp))
        Text("Aplikácia funguje offline. Plány a dokončené úlohy sa ukladajú iba v tomto telefóne.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
