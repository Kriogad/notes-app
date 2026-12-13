package ru.notes.app

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.json.JSONArray
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val reminderFormat = DateTimeFormatter.ofPattern("d MMMM, HH:mm", Locale("ru"))
private fun reminderLabel(at: Long) =
    Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).format(reminderFormat)

private data class TodayEntry(val note: Note, val item: CheckItem?, val at: Long) {
    val itemId get() = item?.id ?: 0L
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TodayScreen(notes: List<Note>, onBack: () -> Unit, onOpen: (Long) -> Unit) {
    BackHandler(onBack = onBack)
    val ctx = LocalContext.current
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(10_000)
        }
    }
    val zone = ZoneId.systemDefault()
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val start = today.atStartOfDay(zone).toInstant().toEpochMilli()
    val end = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val entries = notes.filterNot { it.done }.flatMap { note ->
        listOfNotNull(note.remindAt?.takeIf { it < end || note.due }?.let { TodayEntry(note, null, it) }) +
            note.items.filterNot { it.checked }.mapNotNull { item ->
                item.remindAt?.takeIf { it < end }?.let { TodayEntry(note, item, it) }
            }
    }.sortedBy { it.at }
    Scaffold(topBar = {
        TopAppBar(title = { Text("Сегодня") }, navigationIcon = {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") }
        })
    }) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (entries.isEmpty()) item {
                Text("На сегодня нет напоминаний", style = MaterialTheme.typography.titleMedium)
            }
            listOf(
                "Просрочено" to entries.filter { it.at < start || it.item == null && it.note.due && it.at >= end },
                "На сегодня" to entries.filter { it.at in start until end },
            ).forEach { (heading, group) ->
                if (group.isNotEmpty()) item { Text(heading, style = MaterialTheme.typography.titleLarge) }
                group.forEach { entry ->
                    item(key = "${entry.note.id}/${entry.itemId}") {
                        Card {
                            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                                TextButton(onClick = { onOpen(entry.note.id) }) {
                                    Text(entry.item?.text ?: entry.note.displayTitle, style = MaterialTheme.typography.titleMedium)
                                }
                                if (entry.item != null) Text(entry.note.displayTitle, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    if (entry.item == null && entry.note.due) "Ожидает выполнения"
                                    else reminderLabel(entry.at),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(onClick = { Reminders.completeFromToday(ctx, entry.note.id, entry.itemId) }) {
                                        Text("Выполнено")
                                    }
                                    TextButton(onClick = {
                                        Reminders.postponeFromToday(ctx, entry.note.id, entry.itemId)
                                        Toast.makeText(ctx, "Напоминание отложено", Toast.LENGTH_SHORT).show()
                                    }) {
                                        Text("На 1 час")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

internal object NoteTemplates {
    val builtIn = listOf(
        Note(-1, title = "Покупки", items = listOf("Овощи и фрукты", "Хлеб", "Молочное").map(::templateItem)),
        Note(-2, title = "Сборы", items = listOf("Документы", "Зарядка", "Ключи").map(::templateItem)),
        Note(-3, title = "Еженедельные дела", items = listOf("Проверить планы", "Разобрать список дел", "Подготовиться к неделе").map(::templateItem)),
    )

    private fun templateItem(text: String) = CheckItem(text)
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("note_templates", Context.MODE_PRIVATE)

    fun fresh(source: Note, id: Long): Note = Note(
        id = id, title = source.title.ifBlank { source.displayTitle }, text = source.text,
        category = source.category, urgent = source.urgent,
        items = source.items.filter { it.text.isNotBlank() }.map { CheckItem(it.text, urgent = it.urgent) },
    )

    fun load(ctx: Context): List<Note> {
        val data = runCatching { JSONArray(prefs(ctx).getString("templates", "[]") ?: "[]") }.getOrNull()
            ?: return emptyList()
        return (0 until data.length()).mapNotNull { i ->
            data.optJSONObject(i)?.let { runCatching { Notes.fromJson(it) }.getOrNull() }
        }
    }

    private fun store(ctx: Context, notes: List<Note>) {
        val data = JSONArray()
        notes.forEach { data.put(Notes.toJson(it)) }
        prefs(ctx).edit().putString("templates", data.toString()).apply()
    }

    fun save(ctx: Context, note: Note) {
        store(ctx, listOf(fresh(note, System.currentTimeMillis())) + load(ctx))
    }

    fun delete(ctx: Context, id: Long) = store(ctx, load(ctx).filterNot { it.id == id })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TemplatesScreen(onBack: () -> Unit, onCreate: (Note) -> Unit) {
    BackHandler(onBack = onBack)
    val ctx = LocalContext.current
    var custom by remember { mutableStateOf(NoteTemplates.load(ctx)) }
    Scaffold(topBar = {
        TopAppBar(title = { Text("Шаблоны") }, navigationIcon = {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") }
        })
    }) { pad ->
        LazyColumn(
            Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            (NoteTemplates.builtIn + custom).forEach { template ->
                item(key = template.id) {
                    Card {
                        Column(Modifier.fillMaxWidth().padding(16.dp)) {
                            Text(template.displayTitle, style = MaterialTheme.typography.titleLarge)
                            Text(
                                template.items.joinToString(" · ") { it.text }.ifBlank { template.text },
                                maxLines = 2,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                            Row {
                                TextButton(onClick = { onCreate(template) }) { Text("Создать заметку") }
                                if (template.id > 0) TextButton(onClick = {
                                    NoteTemplates.delete(ctx, template.id)
                                    custom = NoteTemplates.load(ctx)
                                }) { Text("Удалить шаблон") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun VoiceReview(
    draft: List<CheckItem>,
    allowReminder: Boolean = true,
    onDismiss: () -> Unit,
    onConfirm: (List<CheckItem>) -> Unit,
) {
    val ctx = LocalContext.current
    val rows = rememberSaveable(draft, saver = listSaver(
        save = { rows -> rows.map { Notes.toJson(Note(0, items = listOf(it))).toString() } },
        restore = { data ->
            mutableStateListOf<CheckItem>().apply {
                addAll(data.map { Notes.fromJson(org.json.JSONObject(it)).items.single() })
            }
        },
    )) { mutableStateListOf<CheckItem>().apply { addAll(draft) } }
    var target by rememberSaveable { mutableStateOf<Int?>(null) }
    var day by rememberSaveable { mutableStateOf<Long?>(null) }
    val selected = target
    if (selected != null && selected in rows.indices) {
        val selectedDay = day
        val dismiss = { target = null; day = null }
        if (selectedDay == null) DayDialog(rows[selected].remindAt, dismiss) { day = it }
        else TimeDialog(rows[selected].remindAt, dismiss) { hour, minute ->
            val date = Instant.ofEpochMilli(selectedDay).atZone(ZoneOffset.UTC).toLocalDate()
            val at = date.atTime(hour, minute).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            if (at <= System.currentTimeMillis()) {
                Toast.makeText(ctx, "Выберите время в будущем", Toast.LENGTH_SHORT).show()
            } else {
                rows[selected] = rows[selected].copy(remindAt = at)
                dismiss()
            }
        }
        return
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Проверьте голосовой ввод") },
        text = {
            Column(
                Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rows.forEachIndexed { index, row ->
                    OutlinedTextField(
                        value = row.text, onValueChange = { rows[index] = row.copy(text = it) },
                        label = { Text("Текст") }, modifier = Modifier.fillMaxWidth(),
                    )
                    FilterChip(selected = row.urgent, onClick = {
                        rows[index] = row.copy(urgent = !row.urgent)
                    }, label = { Text("Срочно") })
                    if (allowReminder) {
                        TextButton(onClick = { target = index }) {
                            Text(row.remindAt?.let(::reminderLabel) ?: "Добавить напоминание")
                        }
                        if (row.remindAt != null) {
                            if (row.repeat != Repeat.NONE) Text("Повтор: ${row.repeat.label}")
                            TextButton(onClick = {
                                rows[index] = row.copy(remindAt = null, repeat = Repeat.NONE)
                            }) { Text("Убрать напоминание") }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = rows.any { it.text.isNotBlank() },
                onClick = { onConfirm(rows.filter { it.text.isNotBlank() }.map { it.copy(text = it.text.trim()) }) },
            ) { Text("Готово") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}
