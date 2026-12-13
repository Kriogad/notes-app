@file:OptIn(ExperimentalMaterial3Api::class)

package ru.notes.app

import androidx.activity.compose.BackHandler
import android.app.Activity
import android.view.WindowManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.size
import android.widget.Toast
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Scaffold
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.zIndex
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val timeFmt = DateTimeFormatter.ofPattern("d MMM, HH:mm")
private fun formatTime(ms: Long) = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(timeFmt)

@Composable
fun NotesApp(host: Host, openRequest: Long?, onOpenHandled: () -> Unit) {
    val context = LocalContext.current
    val notes by Notes.notes.collectAsState()
    val vaultOpen by Vault.unlocked.collectAsState()
    var section by rememberSaveable { mutableStateOf(Section.Main) }
    var editing by rememberSaveable { mutableStateOf<Long?>(null) }

    LaunchedEffect(openRequest) {
        openRequest?.let {
            section = Section.Main
            editing = if (it == NEW_NOTE) System.currentTimeMillis() else it
            onOpenHandled()
        }
    }

    val secret = section == Section.Vault
    var sharedCode by rememberSaveable { mutableStateOf<String?>(null) }

    // Секретный раздел: в списке недавних приложений карточка пустая, скриншоты запрещены
    val activity = LocalContext.current as? Activity
    DisposableEffect(activity, secret) {
        val window = activity?.window
        if (window != null) {
            if (secret) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose { }
    }

    val id = editing
    when {
        id != null && (!secret || vaultOpen) -> key(id) {
            EditorScreen(id, if (secret) Vault else Notes, secret, host, onClose = { editing = null }, onOpen = { editing = it })
        }
        section == Section.Settings -> SettingsScreen(host, onBack = { section = Section.Main })
        section == Section.Calendar -> CalendarScreen(host, onBack = { section = Section.Main }, onOpen = { editing = it })
        section == Section.Today -> TodayScreen(notes, onBack = { section = Section.Main }, onOpen = { editing = it })
        section == Section.Templates -> TemplatesScreen(onBack = { section = Section.Main }, onCreate = { template ->
            val newId = System.currentTimeMillis()
            Notes.upsert(NoteTemplates.fresh(template, newId))
            editing = newId
        })
        sharedCode != null -> SharedProjectScreen(host, sharedCode!!, onBack = { sharedCode = null })
        section == Section.Shared -> SharedScreen(host, onBack = { section = Section.Main }, onOpen = { sharedCode = it })
        secret -> VaultScreen(
            host,
            onBack = { Vault.lock(); section = Section.Main },
            onOpen = { editing = it },
            onNew = { cat ->
                val nid = System.currentTimeMillis()
                // Заметка создаётся сразу в выбранной категории; если останется пустой — удалится
                if (cat.isNotEmpty() && cat != "*") Vault.upsert(Note(nid, category = cat))
                editing = nid
            },
        )
        else -> ListScreen(
            notes, host,
            onOpen = { editing = it },
            onNew = { editing = System.currentTimeMillis() },
            onVoice = { context.startActivity(android.content.Intent(context, VoiceActivity::class.java)) },
            onToday = { section = Section.Today },
            onTemplates = { section = Section.Templates },
            onVault = { section = Section.Vault },
            onShared = { section = Section.Shared },
            onSettings = { section = Section.Settings },
            onCalendar = { section = Section.Calendar },
        )
    }
}

enum class Section { Main, Vault, Settings, Calendar, Shared, Today, Templates }

/** Что экранам нужно от Activity. */
interface Host {
    fun listen(onText: (String) -> Unit)
    fun askNotificationPermission()
    fun bioAvailable(): Boolean
    fun biometric(cipher: javax.crypto.Cipher, title: String, onOk: (javax.crypto.Cipher) -> Unit)
    fun pickPhotos(onPicked: (List<android.net.Uri>) -> Unit)
    fun pickFiles(onPicked: (List<android.net.Uri>) -> Unit)
    fun takePhoto(onTaken: (android.net.Uri?) -> Unit)
    fun pickSound(current: android.net.Uri?, onPicked: (android.net.Uri?) -> Unit)
    fun pickAudio(onPicked: (android.net.Uri) -> Unit)
}

// ---------------- Список, архив, поиск ----------------

fun Note.matches(q: String) = title.contains(q, true) || text.contains(q, true) ||
    items.any { it.text.contains(q, true) }

@Composable
private fun ListScreen(
    notes: List<Note>,
    host: Host,
    onOpen: (Long) -> Unit,
    onNew: () -> Unit,
    onVoice: () -> Unit,
    onToday: () -> Unit,
    onTemplates: () -> Unit,
    onVault: () -> Unit,
    onShared: () -> Unit,
    onSettings: () -> Unit,
    onCalendar: () -> Unit,
) {
    var searching by rememberSaveable { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val archived = notes.filter { it.done }.sortedByDescending { it.doneAt ?: it.updated }
    val trash by Notes.trash.collectAsState()
    var askClear by remember { mutableStateOf(false) }
    var askClearTrash by remember { mutableStateOf(false) }
    if (askClear) AlertDialog(
        onDismissRequest = { askClear = false },
        title = { Text("Очистить архив?") },
        text = { Text("Выполненные заметки (${archived.size}) уйдут в корзину, включая историю повторяющихся.") },
        confirmButton = {
            TextButton(onClick = { archived.forEach { Notes.delete(it.id) }; askClear = false }) { Text("В корзину") }
        },
        dismissButton = { TextButton(onClick = { askClear = false }) { Text("Отмена") } },
    )
    if (askClearTrash) AlertDialog(
        onDismissRequest = { askClearTrash = false },
        title = { Text("Очистить корзину?") },
        text = { Text("Заметки (${trash.size}) и их фото удалятся навсегда, восстановить будет нельзя.") },
        confirmButton = {
            TextButton(onClick = { Notes.emptyTrash(); askClearTrash = false }) { Text("Удалить навсегда") }
        },
        dismissButton = { TextButton(onClick = { askClearTrash = false }) { Text("Отмена") } },
    )

    // Экраны свайпом, как рабочие столы
    var catFilter by rememberSaveable { mutableStateOf("") }
    val active = notes.filter { !it.done }
    fun List<Note>.byCat() = if (catFilter.isBlank()) this else filter { it.category == catFilter }
    val tabs = listOf(
        "Активные" to active.byCat().filter { !it.isRecurring },
        "Повторы" to active.byCat().filter { it.isRecurring },
        "Архив" to archived.byCat(),
        "Корзина" to trash,
    )
    val pager = rememberPagerState { tabs.size }
    val tabScope = rememberCoroutineScope()
    BackHandler(enabled = searching || pager.currentPage != 0) {
        if (searching) { searching = false; query = "" } else tabScope.launch { pager.animateScrollToPage(0) }
    }
    val ctx = LocalContext.current
    val bg by Background.image.collectAsState()
    LaunchedEffect(Unit) { Background.load(ctx) }

    Box(Modifier.fillMaxSize()) {
    bg?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
    Scaffold(
        containerColor = if (bg != null) Color.Transparent else MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background.copy(alpha = if (bg != null) 0.85f else 1f)
                ),
                title = {
                    if (searching) {
                        val focus = remember { FocusRequester() }
                        LaunchedEffect(Unit) { focus.requestFocus() }
                        PlainField(query, { query = it }, "Поиск", MaterialTheme.typography.titleMedium,
                            Modifier.fillMaxWidth().focusRequester(focus))
                    } else Text("Заметки", style = MaterialTheme.typography.displayMedium)
                },
                navigationIcon = {
                    if (searching) IconButton(onClick = { searching = false; query = "" }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад")
                    }
                },
                actions = {
                    if (!searching) {
                        if (pager.currentPage == 2 && archived.isNotEmpty()) {
                            TextButton(onClick = { askClear = true }) { Text("Очистить") }
                        }
                        if (pager.currentPage == 3 && trash.isNotEmpty()) {
                            TextButton(onClick = { askClearTrash = true }) { Text("Очистить") }
                        }
                        Box {
                            IconButton(onClick = { menuOpen = true }) { Icon(Icons.Filled.MoreVert, "Разделы и настройки") }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                listOf(
                                    "Календарь" to onCalendar, "Общие списки" to onShared,
                                    "Секретные заметки" to onVault, "Настройки" to onSettings,
                                ).forEach { (label, action) ->
                                    DropdownMenuItem(text = { Text(label) }, onClick = { menuOpen = false; action() })
                                }
                            }
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            if (!searching && pager.currentPage <= 1) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FloatingActionButton(
                        onClick = onVoice,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ) { Icon(painterResource(R.drawable.ic_mic), "Надиктовать заметку") }
                    androidx.compose.material3.ExtendedFloatingActionButton(
                        onClick = onNew, icon = { Icon(Icons.Filled.Add, null) },
                        text = { Text("Новая заметка") },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
        },
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.TopCenter) {
        if (searching) {
            // Поиск идёт по всем заметкам, включая архив
            val found = if (query.isBlank()) emptyList() else notes.filter { it.matches(query.trim()) }
            NoteList(found, if (query.isBlank()) "Введите слово для поиска" else "Ничего не найдено",
                Modifier.widthIn(max = 680.dp), host, onOpen)
        } else {
            Column(Modifier.widthIn(max = 680.dp).fillMaxWidth()) {
                Surface(
                    onClick = { searching = true },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.large,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        Modifier.heightIn(min = 52.dp).padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(Icons.Filled.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Поиск по заметкам", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HomeShortcut("Сегодня", Icons.Filled.DateRange, onToday, Modifier.weight(1f), prominent = true)
                    HomeShortcut("Шаблоны", Icons.Filled.Add, onTemplates, Modifier.weight(1f))
                }
                SegmentedTabs(
                    tabs = tabs.map { it.first },
                    selected = pager.currentPage,
                    onSelect = { tabScope.launch { pager.animateScrollToPage(it) } },
                )
                // Фильтр по категориям — виден, только если категории есть
                val cats = notes.map { it.category }.filter { it.isNotBlank() }.distinct().sorted()
                if (cats.isNotEmpty()) {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        androidx.compose.material3.FilterChip(
                            selected = catFilter.isEmpty(),
                            onClick = { catFilter = "" },
                            label = { Text("Все") },
                        )
                        cats.forEach { c ->
                            androidx.compose.material3.FilterChip(
                                selected = catFilter == c,
                                onClick = { catFilter = if (catFilter == c) "" else c },
                                label = { Text(c, maxLines = 1) },
                            )
                        }
                    }
                }
                HorizontalPager(pager, Modifier.fillMaxSize()) { page ->
                    if (page == 3) {
                        TrashList(tabs[3].second, Modifier)
                    } else NoteList(
                        tabs[page].second,
                        when (page) {
                            0 -> if (catFilter.isBlank()) "Здесь появятся ваши заметки" else "В этой категории пока нет заметок"
                            1 -> "Здесь будут заметки с повтором: «каждый месяц», «каждый день»…\nПовтор ставится в напоминании 🔔."
                            else -> "В архиве пусто.\nСюда попадают выполненные заметки."
                        },
                        Modifier, host, onOpen,
                    )
                }
            }
        }
        }
    }
    }
}

@Composable
private fun HomeShortcut(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier,
    prominent: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick, modifier = modifier, shape = MaterialTheme.shapes.large,
        color = if (prominent) colors.primaryContainer else colors.surfaceVariant,
        contentColor = if (prominent) colors.onPrimaryContainer else colors.onSurfaceVariant,
    ) {
        Column(
            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, null, Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.titleSmall)
        }
    }
}

@Composable
fun SegmentedTabs(tabs: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(2.dp),
    ) {
        tabs.forEachIndexed { i, t ->
            val sel = i == selected
            Box(
                Modifier.weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (sel) MaterialTheme.colorScheme.surface else Color.Transparent)
                    .selectable(selected = sel, role = Role.Tab, onClick = { onSelect(i) })
                    .heightIn(min = 48.dp)
                    .padding(vertical = 6.dp, horizontal = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    t,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (sel) androidx.compose.ui.text.font.FontWeight.SemiBold
                        else androidx.compose.ui.text.font.FontWeight.Normal,
                    color = if (sel) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun NoteList(list: List<Note>, empty: String, modifier: Modifier, host: Host, onOpen: (Long) -> Unit) {
    var adding by remember { mutableStateOf<Long?>(null) }
    var deleting by remember { mutableStateOf<Note?>(null) }
    adding?.let { QuickAdd(it, host) { adding = null } }
    deleting?.let { n ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Удалить «${n.displayTitle}»?") },
            text = { Text("Заметка уйдёт в корзину — ${Notes.TRASH_DAYS} дней её можно будет восстановить.") },
            confirmButton = { TextButton(onClick = { Notes.delete(n.id); deleting = null }) { Text("В корзину") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Отмена") } },
        )
    }
    if (list.isEmpty()) {
        Box(modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(empty, color = MaterialTheme.colorScheme.outline, textAlign = TextAlign.Center)
        }
        return
    }
    Box(modifier.fillMaxSize().imePadding()) {
        // Перетаскивание: зажать карточку и тащить; порядок сохраняется, когда отпустили
        val listState = rememberLazyListState()
        val haptic = LocalHapticFeedback.current
        var order by remember { mutableStateOf<List<Long>?>(null) }
        var dragging by remember { mutableStateOf<Long?>(null) }
        var dragOffset by remember { mutableStateOf(0f) }
        val currentList by rememberUpdatedState(list)
        val byId = list.associateBy { it.id }
        val shown = (order ?: list.map { it.id }).mapNotNull { byId[it] }
        val canDrag = list.none { it.done } // архив не переставляем
        LazyColumn(
            Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 88.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(shown, key = { it.id }) { note ->
                val isDragged = dragging == note.id
                val drag = if (!canDrag) Modifier else Modifier.pointerInput(note.id) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            order = currentList.map { it.id }; dragging = note.id; dragOffset = 0f
                        },
                        onDrag = { change, amount ->
                            change.consume()
                            dragOffset += amount.y
                            val info = listState.layoutInfo.visibleItemsInfo
                            val cur = info.firstOrNull { it.key == dragging } ?: return@detectDragGesturesAfterLongPress
                            val mid = cur.offset + dragOffset + cur.size / 2f
                            val target = info.firstOrNull { it.key != dragging && mid > it.offset && mid < it.offset + it.size }
                            val o = order
                            if (target != null && o != null) {
                                val from = o.indexOf(dragging ?: return@detectDragGesturesAfterLongPress)
                                val to = o.indexOf(target.key as? Long ?: return@detectDragGesturesAfterLongPress)
                                if (from >= 0 && to >= 0) {
                                    order = o.toMutableList().apply { add(to, removeAt(from)) }
                                    dragOffset -= (target.offset - cur.offset)
                                }
                            }
                        },
                        onDragEnd = { order?.let { Notes.reorder(it) }; order = null; dragging = null; dragOffset = 0f },
                        onDragCancel = { order = null; dragging = null; dragOffset = 0f },
                    )
                }
                val m = (if (isDragged) Modifier.zIndex(1f).graphicsLayer {
                    translationY = dragOffset; scaleX = 1.03f; scaleY = 1.03f; shadowElevation = 16f
                } else Modifier.animateItem()).then(drag)
                // Свайпы: влево — в корзину, вправо — выполнить/вернуть в работу
                val dismissState = androidx.compose.material3.rememberSwipeToDismissBoxState(
                    confirmValueChange = { v ->
                        when (v) {
                            androidx.compose.material3.SwipeToDismissBoxValue.EndToStart -> { Notes.delete(note.id); true }
                            androidx.compose.material3.SwipeToDismissBoxValue.StartToEnd -> { Notes.setDone(note.id, !note.done); true }
                            else -> false
                        }
                    }
                )
                androidx.compose.material3.SwipeToDismissBox(
                    state = dismissState,
                    modifier = m,
                    backgroundContent = {
                        val toRight = dismissState.dismissDirection ==
                            androidx.compose.material3.SwipeToDismissBoxValue.StartToEnd
                        Box(
                            Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp))
                                .background(if (toRight) Color(0xFF34C759) else MaterialTheme.colorScheme.error)
                                .padding(horizontal = 24.dp),
                            contentAlignment = if (toRight) Alignment.CenterStart else Alignment.CenterEnd,
                        ) {
                            Text(
                                if (toRight) (if (note.done) "Вернуть" else "Готово ✓") else "В корзину 🗑",
                                color = Color.White,
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                    },
                ) {
                    HomeNoteCard(
                        note = note,
                        onOpen = { onOpen(note.id) },
                        onDone = { Notes.setDone(note.id, it) },
                        onItem = { itemId, checked ->
                            Notes.get(note.id)?.let { latest ->
                                Notes.upsert(latest.copy(
                                    items = latest.items.map { if (it.id == itemId) it.copy(checked = checked) else it },
                                    updated = System.currentTimeMillis(),
                                ))
                            }
                        },
                        onAction = { if (note.done) deleting = note else adding = note.id },
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeNoteCard(
    note: Note,
    onOpen: () -> Unit,
    onDone: (Boolean) -> Unit,
    onItem: (Long, Boolean) -> Unit,
    onAction: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val urgent = note.urgent && !note.done
    val checklist = note.items.filter { it.text.isNotBlank() }
    val completed = checklist.count { it.checked }
    val preview = checklist.sortedWith(compareBy({ it.checked }, { !it.urgent })).take(2)
    val reminder = note.nextRemind
    val body = if (note.title.isBlank()) note.text.lineSequence().dropWhile { it.isBlank() }.drop(1).joinToString("\n").trim()
        else note.text

    Card(
        onClick = onOpen, modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = colors.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, if (urgent) colors.error.copy(alpha = .55f) else colors.outlineVariant),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            CircleCheck(note.done, onDone, Modifier.semantics {
                contentDescription = if (note.done) "Вернуть заметку в работу" else "Выполнить заметку"
            })
            Column(Modifier.weight(1f).padding(vertical = 12.dp)) {
                if (urgent) Text("Срочно", color = colors.error, style = MaterialTheme.typography.labelMedium)
                Text(
                    note.displayTitle, style = MaterialTheme.typography.titleMedium.strike(note.done),
                    color = if (urgent) colors.error else colors.onSurface,
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = onAction) {
                if (note.done) Icon(Icons.Filled.Delete, "В корзину", tint = colors.onSurfaceVariant)
                else Icon(Icons.Filled.Add, "Добавить пункт", tint = colors.primary)
            }
        }
        if (body.isNotBlank()) Text(
            body, modifier = Modifier.padding(start = 48.dp, end = 16.dp, bottom = 8.dp),
            style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant,
            maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
        if (preview.isNotEmpty()) {
            HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = colors.outlineVariant)
            preview.forEach { item ->
                val itemColor = if (item.urgent && !item.checked) colors.error else colors.onSurfaceVariant
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .toggleable(value = item.checked, role = Role.Checkbox, onValueChange = { onItem(item.id, it) })
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (item.urgent && !item.checked) {
                        Text("!", color = itemColor, modifier = Modifier.semantics { contentDescription = "Срочно" })
                    } else Checkbox(checked = item.checked, onCheckedChange = null, modifier = Modifier.size(20.dp))
                    Text(
                        item.text, color = itemColor, style = MaterialTheme.typography.bodyMedium.strike(item.checked),
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        val metadata = listOfNotNull(
            note.category.takeIf(String::isNotBlank),
            if (checklist.isNotEmpty()) "$completed/${checklist.size} выполнено" else null,
            reminder?.let { "Напоминание " + formatTime(it) },
            note.doneAt?.let { "Выполнено " + formatTime(it) },
            if (note.attachments.isNotEmpty()) "Вложения: ${note.attachments.size}" else null,
        )
        if (note.attachments.any { it.isImage }) {
            var viewing by remember { mutableStateOf<Attachment?>(null) }
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                note.attachments.filter { it.isImage }.take(3).forEach { image ->
                    Thumb(image, 56.dp) { viewing = image }
                }
            }
            viewing?.let { PhotoViewer(it) { viewing = null } }
        }
        if (metadata.isNotEmpty()) Text(
            metadata.joinToString(" · "), modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant,
        )
    }
}

@Preview(name = "Карточка заметки", widthDp = 360, showBackground = true)
@Preview(name = "Карточка заметки — тёмная", widthDp = 360, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun HomeNoteCardPreview() {
    NotesTheme {
        HomeNoteCard(
            Note(1, title = "Перед поездкой", category = "Личное", urgent = true, items = listOf(
                CheckItem("Проверить документы", urgent = true),
                CheckItem("Зарядить наушники", checked = true),
            )),
            onOpen = {}, onDone = {}, onItem = { _, _ -> }, onAction = {},
        )
    }
}

/** Корзина: удалённые заметки с восстановлением. */
@Composable
private fun TrashList(list: List<Note>, modifier: Modifier) {
    if (list.isEmpty()) {
        Box(modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text("Корзина пуста.\nУдалённые заметки хранятся здесь ${Notes.TRASH_DAYS} дней.",
                color = MaterialTheme.colorScheme.outline, textAlign = TextAlign.Center)
        }
        return
    }
    var askForever by remember { mutableStateOf<Note?>(null) }
    askForever?.let { n ->
        AlertDialog(
            onDismissRequest = { askForever = null },
            title = { Text("Удалить навсегда?") },
            text = { Text("«${n.displayTitle}» и её фото будут стёрты без возможности восстановления.") },
            confirmButton = { TextButton(onClick = { Notes.deleteForever(n.id); askForever = null }) { Text("Удалить") } },
            dismissButton = { TextButton(onClick = { askForever = null }) { Text("Отмена") } },
        )
    }
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 88.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(
                "Хранятся ${Notes.TRASH_DAYS} дней, потом удаляются сами",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            )
        }
        items(list, key = { it.id }) { n ->
            Card(
                Modifier.fillMaxWidth().animateItem(),
                shape = MaterialTheme.shapes.medium,
                colors = androidx.compose.material3.CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface),
                elevation = androidx.compose.material3.CardDefaults.cardElevation(defaultElevation = 0.dp),
            ) {
                Row(Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(n.displayTitle, style = MaterialTheme.typography.titleMedium,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        n.deletedAt?.let {
                            Text("Удалена " + formatTime(it), style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.outline)
                        }
                    }
                    TextButton(onClick = { Notes.restore(n.id) }) { Text("Вернуть") }
                    IconButton(onClick = { askForever = n }) {
                        Icon(Icons.Filled.Delete, "Удалить навсегда", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
fun NoteCard(
    note: Note,
    store: NoteStore,
    modifier: Modifier,
    maxItems: Int = 4,
    number: Int? = null,
    onAdd: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    // Галочка у пункта прямо на карточке, без захода в заметку
    fun toggle(item: CheckItem) = store.upsert(
        note.copy(items = note.items.map { if (it.id == item.id) it.copy(checked = !it.checked) else it })
    )
    // В секретном разделе пункты (пароли) скрыты за точками; глаз — подглядеть
    val isVault = store === Vault
    var revealed by remember(note.id) { mutableStateOf(false) }
    var viewing by remember { mutableStateOf<Attachment?>(null) } // фото на весь экран
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface),
        elevation = androidx.compose.material3.CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(Modifier.padding(end = 12.dp, top = 4.dp, bottom = 8.dp)) {
            CircleCheck(checked = note.done, onToggle = { store.setDone(note.id, it) })
            Column(Modifier.weight(1f).padding(top = 12.dp).alpha(if (note.done) 0.6f else 1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (number != null) {
                        Text(
                            "$number.",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (note.urgent && !note.done) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                            modifier = Modifier.padding(end = 6.dp),
                        )
                    }
                    Text(
                        note.displayTitle,
                        style = MaterialTheme.typography.titleMedium.strike(note.done),
                        color = if (note.urgent && !note.done) MaterialTheme.colorScheme.error else Color.Unspecified,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (isVault && (note.items.isNotEmpty() || note.text.isNotBlank())) {
                        IconButton(onClick = { revealed = !revealed }) {
                            Text(if (revealed) "🙈" else "👁")
                        }
                    }
                }
                if (isVault && note.category.isNotBlank()) {
                    Text("🏷 ${note.category}", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline)
                }
                if (note.title.isNotBlank() && note.text.isNotBlank()) {
                    Text(
                        if (isVault && !revealed) "••••••••" else note.text,
                        style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis,
                    )
                }
                // Невыполненные пункты первыми — их важнее видеть.
                // Не влезли — прокрутка внутри карточки, полоса прокрутки справа.
                val items = note.items.sortedWith(compareBy({ it.checked }, { !it.urgent }))
                if (items.isNotEmpty()) {
                    val scroll = rememberScrollState()
                    val density = LocalDensity.current
                    var boxH by remember { mutableStateOf(0) }
                    Box(
                        Modifier.fillMaxWidth().heightIn(max = 26.dp * maxItems)
                            .onGloballyPositioned { boxH = it.size.height }
                    ) {
                        Column(
                            Modifier.fillMaxWidth().verticalScroll(scroll)
                                .padding(end = if (scroll.maxValue > 0) 10.dp else 0.dp)
                        ) {
                            items.forEach { item ->
                                Text(
                                    (if (item.checked) "☑ " else "☐ ") +
                                        (if (isVault && !revealed) "••••••••" else item.text) +
                                        (item.remindAt?.let { r -> "  🔔 " + formatTime(r) } ?: ""),
                                    style = MaterialTheme.typography.bodyMedium.strike(item.checked),
                                    color = if (item.urgent && !item.checked) MaterialTheme.colorScheme.error else Color.Unspecified,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth().clickable { toggle(item) }.padding(vertical = 3.dp),
                                )
                            }
                        }
                        if (scroll.maxValue > 0 && boxH > 0) {
                            val totalPx = (scroll.maxValue + boxH).toFloat()
                            val minThumb = with(density) { 18.dp.toPx() }
                            val thumbH = maxOf(boxH.toFloat() * boxH / totalPx, minThumb)
                            val thumbTop = (boxH - thumbH) * scroll.value / scroll.maxValue
                            Box(
                                Modifier.align(Alignment.TopEnd)
                                    .padding(top = with(density) { thumbTop.toDp() })
                                    .width(3.dp)
                                    .height(with(density) { thumbH.toDp() })
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(MaterialTheme.colorScheme.outline)
                            )
                        }
                    }
                }
                if (note.attachments.isNotEmpty()) {
                    Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        note.attachments.filter { it.isImage }.take(3).forEach { a -> Thumb(a, 56.dp) { viewing = a } }
                        Text("📎 ${note.attachments.size}", style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(start = 4.dp))
                    }
                }
                note.doneAt?.let {
                    Text("✓ выполнено " + formatTime(it), style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(top = 4.dp))
                }
                note.remindAt?.let {
                    val past = it < System.currentTimeMillis()
                    Text(
                        "🔔 " + formatTime(it) + if (note.repeat != Repeat.NONE) " · ${note.repeat.label.lowercase()}" else "",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (past) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            if (onAdd != null && !note.done) {
                IconButton(onClick = onAdd, modifier = Modifier.padding(top = 4.dp)) {
                    Icon(Icons.Filled.Add, "Добавить пункт", tint = MaterialTheme.colorScheme.primary)
                }
            }
            if (onDelete != null && note.done) {
                IconButton(onClick = onDelete, modifier = Modifier.padding(top = 4.dp)) {
                    Icon(Icons.Filled.Delete, "Удалить", tint = MaterialTheme.colorScheme.outline)
                }
            }
        }
    }
    // Фото — на весь экран внутри приложения
    viewing?.let { PhotoViewer(it) { viewing = null } }
}

/** Круглая галочка, как в iOS-напоминаниях. */
@Composable
fun CircleCheck(checked: Boolean, onToggle: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Box(modifier.size(48.dp).toggleable(value = checked, role = Role.Checkbox, onValueChange = onToggle),
        contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(24.dp)
                .clip(androidx.compose.foundation.shape.CircleShape)
                .background(if (checked) cs.primary else Color.Transparent)
                .border(2.dp, if (checked) cs.primary else cs.outlineVariant,
                    androidx.compose.foundation.shape.CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) Text(
                "✓", color = cs.onPrimary,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            )
        }
    }
}

/** Быстрое добавление пунктов с главного экрана: вписал → Enter → следующий; или голосом. */
@Composable
private fun QuickAdd(noteId: Long, host: Host, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val note = Notes.notes.collectAsState().value.find { it.id == noteId }
    if (note == null) { LaunchedEffect(Unit) { onDismiss() }; return }
    var text by remember { mutableStateOf("") }
    var voiceDraft by remember { mutableStateOf<List<CheckItem>?>(null) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    fun add(new: List<CheckItem>) {
        if (new.isEmpty()) return
        DateParser.toast(ctx, new)
        val n = Notes.get(noteId) ?: return
        val (urgent, rest) = new.partition { it.urgent }
        Notes.upsert(n.copy(items = urgent + n.items.filter { it.text.isNotBlank() } + rest))
    }
    voiceDraft?.let { draft ->
        VoiceReview(draft, onDismiss = { voiceDraft = null }) {
            add(it)
            voiceDraft = null
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("В «${note.displayTitle}»", maxLines = 1, overflow = TextOverflow.Ellipsis) },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = text, onValueChange = { text = it },
                        placeholder = { Text("Новый пункт") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done, capitalization = KeyboardCapitalization.Sentences),
                        keyboardActions = KeyboardActions(onDone = {
                            if (text.isNotBlank()) add(listOf(DateParser.item(text.trim())))
                            text = ""
                        }),
                        modifier = Modifier.weight(1f).focusRequester(focus),
                    )
                    IconButton(onClick = { host.listen { t -> voiceDraft = splitItems(t).map(DateParser::item) } }) {
                        Icon(painterResource(R.drawable.ic_mic), "Надиктовать пункты")
                    }
                }
                val last = note.items.filter { it.text.isNotBlank() }.takeLast(3)
                if (last.isNotEmpty()) Text(
                    "Последние: " + last.joinToString(", ") { it.text },
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.padding(top = 8.dp), maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
        },
        confirmButton = { TextButton(onClick = {
            if (text.isNotBlank()) add(listOf(DateParser.item(text.trim())))
            onDismiss()
        }) { Text("Готово") } },
    )
}

/** Делит надиктованную фразу на пункты: по запятым и союзам «и», «потом», «затем». */
fun splitItems(phrase: String): List<String> =
    phrase.split(Regex("[,;.]|\\s+(?:и|потом|затем|а также)\\s+", RegexOption.IGNORE_CASE))
        .map { it.trim() }.filter { it.isNotEmpty() }
        .map { it.replaceFirstChar { c -> c.uppercase() } }

private fun TextStyle.strike(on: Boolean) = if (on) copy(textDecoration = TextDecoration.LineThrough) else this

// ---------------- Редактор ----------------

@Composable
private fun EditorScreen(id: Long, store: NoteStore, secret: Boolean, host: Host, onClose: () -> Unit, onOpen: (Long) -> Unit) {
    var note by remember { mutableStateOf(store.get(id) ?: Note(id)) }
    var voiceText by remember { mutableStateOf<List<CheckItem>?>(null) }
    var voiceItems by remember { mutableStateOf<List<CheckItem>?>(null) }
    var pickDate by remember { mutableStateOf(false) }
    // Для чего ставим напоминание: 0 — вся заметка, иначе id пункта
    var target by remember { mutableStateOf(0L) }
    val targetItem = note.items.find { it.id == target }
    val targetAt = if (target == 0L) note.remindAt else targetItem?.remindAt
    val targetRepeat = if (target == 0L) note.repeat else targetItem?.repeat ?: Repeat.NONE
    val targetSound = if (target == 0L) note.sound else targetItem?.sound
    val targetVolume = if (target == 0L) note.volume else targetItem?.volume
    var pickedDay by remember { mutableStateOf<Long?>(null) }
    var pickedTime by remember { mutableStateOf<Long?>(null) }
    var askDelete by remember { mutableStateOf(false) }
    var attachMenu by remember { mutableStateOf(false) }
    var voiceMenu by remember { mutableStateOf(false) }
    var focusItem by remember { mutableStateOf<Long?>(null) }
    var viewing by remember { mutableStateOf<Attachment?>(null) } // фото на весь экран
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val onPicked: (List<android.net.Uri>) -> Unit = { uris ->
        scope.launch {
            val new = uris.mapNotNull { Attachments.import(ctx, it, secret) }
            if (new.size < uris.size) Toast.makeText(ctx, "Не все файлы удалось прикрепить", Toast.LENGTH_LONG).show()
            note = note.copy(attachments = note.attachments + new)
        }
    }

    // Автосохранение: через полсекунды после правки и при выходе.
    // В секретке — только вручную кнопкой «Сохранить»: случайная правка не должна затирать пароли.
    var finished by remember { mutableStateOf(false) }
    fun persist() {
        if (finished) return
        val stored = store.get(id)
        when {
            // Пустую заготовку выбрасываем мимо корзины, чтобы не мусорить
            note.isBlank -> if (stored != null) { if (store === Notes) Notes.discard(id) else store.delete(id) }
            !note.sameContent(stored) -> store.upsert(note.copy(updated = System.currentTimeMillis()))
        }
    }
    if (!secret) {
        LaunchedEffect(note) { delay(500); persist() }
        DisposableEffect(Unit) { onDispose { persist() } }
    }
    // Несохранённые правки в секретке
    val secretDirty = secret && run {
        val stored = store.get(id)
        if (stored == null) !note.isBlank else !note.sameContent(stored)
    }
    var askDiscard by remember { mutableStateOf(false) }
    fun closeEditor() { if (secretDirty) askDiscard = true else onClose() }
    BackHandler(onBack = { closeEditor() })

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (secret) "Секретка" else "Заметка", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = { closeEditor() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Назад") }
                },
                actions = {
                    // Секретка сохраняется только по явной кнопке
                    if (secret) {
                        TextButton(
                            enabled = secretDirty,
                            onClick = { persist(); Toast.makeText(ctx, "Сохранено", Toast.LENGTH_SHORT).show() },
                        ) { Text("Сохранить") }
                    }
                    if (!secret) TextButton(onClick = {
                        persist()
                        finished = true
                        onClose()
                    }) { Text("Готово") }
                    var exportMenu by remember { mutableStateOf(false) }
                    Box {
                        IconButton(onClick = { exportMenu = true }) { Icon(Icons.Filled.MoreVert, "Действия с заметкой") }
                        DropdownMenu(expanded = exportMenu, onDismissRequest = { exportMenu = false }) {
                            DropdownMenuItem(text = { Text("Отправить текстом") }, onClick = {
                                exportMenu = false; Share.send(ctx, note, secret)
                            })
                            DropdownMenuItem(text = { Text("Экспорт в TXT") }, onClick = {
                                exportMenu = false; Share.exportTxt(ctx, note)
                            })
                            DropdownMenuItem(text = { Text("Экспорт в PDF") }, onClick = {
                                exportMenu = false; Share.exportPdf(ctx, note)
                            })
                            if (!secret && !note.isBlank) DropdownMenuItem(
                                text = { Text("Сохранить как шаблон") },
                                onClick = {
                                    exportMenu = false
                                    NoteTemplates.save(ctx, note)
                                    Toast.makeText(ctx, "Шаблон сохранён", Toast.LENGTH_SHORT).show()
                                },
                            )
                            DropdownMenuItem(text = { Text("Удалить заметку") }, onClick = {
                                exportMenu = false; askDelete = true
                            })
                        }
                    }
                },
            )
        },
        bottomBar = {
            Surface(
                modifier = Modifier.imePadding(), color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
            ) {
                Column(Modifier.fillMaxWidth().navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        Modifier.widthIn(max = 680.dp).fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        EditorAction("Пункт", Modifier.weight(1f), onClick = {
                            val item = CheckItem("")
                            note = note.copy(items = note.items + item)
                            focusItem = item.id
                        }) { Icon(Icons.Filled.Add, null) }
                        Box(Modifier.weight(1f)) {
                            EditorAction("Голос", Modifier.fillMaxWidth(), onClick = { voiceMenu = true }) {
                                Icon(painterResource(R.drawable.ic_mic), null)
                            }
                            DropdownMenu(expanded = voiceMenu, onDismissRequest = { voiceMenu = false }) {
                                DropdownMenuItem(text = { Text("Надиктовать текст") }, onClick = {
                                    voiceMenu = false
                                    host.listen { transcript ->
                                        val (text, urgent) = DateParser.stripUrgent(transcript)
                                        voiceText = listOf(if (secret) CheckItem(text, urgent = urgent) else
                                            DateParser.item(transcript).let {
                                                if (note.remindAt == null) it else
                                                    it.copy(remindAt = note.remindAt, repeat = note.repeat)
                                            })
                                    }
                                })
                                DropdownMenuItem(text = { Text("Надиктовать пункты") }, onClick = {
                                    voiceMenu = false
                                    host.listen { transcript ->
                                        voiceItems = splitItems(transcript).map {
                                            if (secret) {
                                                val (text, urgent) = DateParser.stripUrgent(it)
                                                CheckItem(text, urgent = urgent)
                                            } else DateParser.item(it)
                                        }
                                    }
                                })
                            }
                        }
                        Box(Modifier.weight(1f)) {
                            EditorAction("Файл", Modifier.fillMaxWidth(), onClick = { attachMenu = true }) {
                                Icon(painterResource(R.drawable.ic_attach), null)
                            }
                            DropdownMenu(expanded = attachMenu, onDismissRequest = { attachMenu = false }) {
                                DropdownMenuItem(text = { Text("Фото из галереи") }, onClick = {
                                    attachMenu = false; host.pickPhotos(onPicked)
                                })
                                DropdownMenuItem(text = { Text("Файл") }, onClick = {
                                    attachMenu = false; host.pickFiles(onPicked)
                                })
                            }
                        }
                        if (!secret) EditorAction("Напомнить", Modifier.weight(1f), onClick = {
                            target = 0L
                            pickDate = true
                        }) { Icon(Icons.Filled.Notifications, null) }
                    }
                }
            }
        },
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 680.dp).fillMaxSize()
                .verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.large,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(Modifier.padding(horizontal = 4.dp, vertical = 6.dp)) {
                    PlainField(note.title, { note = note.copy(title = it) }, "Заголовок", MaterialTheme.typography.displayMedium)
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    PlainField(note.text, { note = note.copy(text = it) }, "Начните писать…", MaterialTheme.typography.bodyLarge)
                }
            }

            // Категория («Пароли», «Контакты», «Дом»…)
            run {
                var catDialog by remember { mutableStateOf(false) }
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 8.dp, start = 4.dp)) {
                    AssistChip(
                        onClick = { catDialog = true },
                        label = { Text(if (note.category.isBlank()) "Категория" else note.category) },
                    )
                    // «Срочно»: красный заголовок и первое место в списке
                    AssistChip(
                        onClick = { note = note.copy(urgent = !note.urgent) },
                        modifier = Modifier.padding(start = 8.dp),
                        label = {
                            Text(if (note.urgent) "❗ Срочно" else "Срочно",
                                color = if (note.urgent) MaterialTheme.colorScheme.error else Color.Unspecified)
                        },
                    )
                }
                if (catDialog) {
                    val cats = store.notes.collectAsState().value.map { it.category }.filter { it.isNotBlank() }.distinct()
                    var newCat by remember { mutableStateOf(note.category) }
                    AlertDialog(
                        onDismissRequest = { catDialog = false },
                        title = { Text("Категория заметки") },
                        text = {
                            Column {
                                OutlinedTextField(newCat, { newCat = it }, label = { Text("Название") },
                                    singleLine = true, modifier = Modifier.fillMaxWidth())
                                if (cats.isNotEmpty()) {
                                    Text("Существующие:", style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
                                    cats.chunked(3).forEach { row ->
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            row.forEach { c -> TextButton(onClick = { newCat = c }) { Text(c, maxLines = 1) } }
                                        }
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { note = note.copy(category = newCat.trim()); catDialog = false }) { Text("Готово") }
                        },
                        dismissButton = {
                            TextButton(onClick = { note = note.copy(category = ""); catDialog = false }) { Text("Без категории") }
                        },
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
                Checkbox(note.done, { checked ->
                    note = note.copy(done = checked)
                    // Повторяющаяся: копия уходит в историю, открывать дальше нечего
                    if (checked && !secret && note.repeat != Repeat.NONE && note.remindAt != null) {
                        persist(); finished = true; onClose()
                    }
                })
                Text("Выполнено", modifier = Modifier.weight(1f))
                if (!secret) {
                    var pinned by remember { mutableStateOf(Pinned.isPinned(ctx, id)) }
                    TextButton(onClick = {
                        if (!pinned && store.get(id) == null) store.upsert(note) // новую сначала сохранить
                        pinned = !pinned
                        Pinned.set(ctx, id, pinned)
                        if (pinned) host.askNotificationPermission()
                    }) { Text(if (pinned) "Открепить" else "Закрепить") }
                }
            }
            // Напоминание — отдельной строкой, чтобы всё поместилось на узком экране
            note.remindAt?.let { at ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp)) {
                    AssistChip(
                        onClick = { target = 0L; pickDate = true },
                        label = { Text(formatTime(at) + if (note.repeat != Repeat.NONE) " · ${note.repeat.label.lowercase()}" else "") },
                        leadingIcon = { Icon(Icons.Filled.Notifications, null) },
                    )
                    IconButton(onClick = { note = note.copy(remindAt = null, repeat = Repeat.NONE) }) {
                        Icon(Icons.Filled.Close, "Убрать напоминание")
                    }
                }
            }

            if (!secret && (note.repeat != Repeat.NONE || note.series != 0L)) {
                ReadingField(note) { note = note.copy(reading = it) }
            }

            fun remove(a: Attachment) {
                Attachments.delete(ctx, a)
                note = note.copy(attachments = note.attachments - a)
            }
            val images = note.attachments.filter { it.isImage }
            if (images.isNotEmpty()) Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                images.forEach { a ->
                    Box {
                        Thumb(a, 110.dp) { viewing = a }
                        IconButton(onClick = { remove(a) }, modifier = Modifier.align(Alignment.TopEnd).size(32.dp)) {
                            Icon(Icons.Filled.Close, "Убрать фото", tint = Color.White)
                        }
                    }
                }
            }
            note.attachments.filter { !it.isImage }.forEach { a ->
                Card(onClick = { Attachments.open(ctx, a) }, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 12.dp)) {
                        Icon(painterResource(R.drawable.ic_attach), null)
                        Text(a.name, Modifier.weight(1f).padding(start = 8.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        IconButton(onClick = { remove(a) }) { Icon(Icons.Filled.Close, "Убрать файл") }
                    }
                }
            }

            // Перетаскивание пунктов: тяни за «≡» справа; порядок сохраняется, когда отпустил
            var dragOrder by remember { mutableStateOf<List<CheckItem>?>(null) }
            var dragId by remember { mutableStateOf<Long?>(null) }
            var dragOff by remember { mutableStateOf(0f) }
            val itemHeights = remember { mutableStateMapOf<Long, Float>() }
            val hapticItems = LocalHapticFeedback.current
            val shownItems = dragOrder ?: note.items

            if (shownItems.isNotEmpty()) Text(
                "Список", modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
                style = MaterialTheme.typography.titleLarge,
            )
            shownItems.forEachIndexed { i, item ->
                val fieldFocus = remember(item.id) { FocusRequester() }
                LaunchedEffect(item.id, focusItem) {
                    if (focusItem == item.id) {
                        fieldFocus.requestFocus()
                        focusItem = null
                    }
                }
                fun update(new: CheckItem?) {
                    val base = (dragOrder ?: note.items).toMutableList()
                        .apply { if (new == null) removeAt(i) else set(i, new) }
                    if (dragOrder != null) dragOrder = base else note = note.copy(items = base)
                }
                Column(
                    Modifier.onGloballyPositioned { itemHeights[item.id] = it.size.height.toFloat() }
                        .then(
                            if (dragId == item.id) Modifier.zIndex(1f)
                                .background(MaterialTheme.colorScheme.surface)
                                .graphicsLayer {
                                    translationY = dragOff; shadowElevation = 12f
                                } else Modifier
                        )
                ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 4.dp)) {
                    Checkbox(item.checked, { update(item.copy(checked = it)) })
                    PlainField(
                        item.text, { update(item.copy(text = it)) }, "Пункт",
                        MaterialTheme.typography.bodyLarge.strike(item.checked)
                            .let { style -> if (item.urgent) style.copy(color = MaterialTheme.colorScheme.error) else style },
                        Modifier.weight(1f).focusRequester(fieldFocus),
                    )
                    var itemMenu by remember(item.id) { mutableStateOf(false) }
                    Box {
                        IconButton(onClick = { itemMenu = true }) {
                            Icon(Icons.Filled.MoreVert, "Действия с пунктом", tint = if (item.urgent)
                                MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        DropdownMenu(expanded = itemMenu, onDismissRequest = { itemMenu = false }) {
                            DropdownMenuItem(
                                text = { Text(if (item.urgent) "Снять срочность" else "Пометить срочным") },
                                onClick = { itemMenu = false; update(item.copy(urgent = !item.urgent)) },
                            )
                            if (!secret) DropdownMenuItem(text = { Text("Напоминание") }, onClick = {
                                itemMenu = false; target = item.id; pickDate = true
                            })
                            DropdownMenuItem(text = { Text("Удалить пункт") }, onClick = {
                                itemMenu = false; update(null)
                            })
                        }
                    }
                    // Ручка перетаскивания (жест живёт, пока палец на экране, даже если пункты меняются местами)
                    Text(
                        "≡",
                        style = MaterialTheme.typography.titleLarge,
                        color = if (dragId == item.id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            .pointerInput(Unit) {
                                try {
                                detectDragGestures(
                                    onDragStart = {
                                        hapticItems.performHapticFeedback(HapticFeedbackType.LongPress)
                                        dragOrder = (dragOrder ?: note.items); dragId = item.id; dragOff = 0f
                                    },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        dragOff += amount.y
                                        val order = dragOrder ?: return@detectDragGestures
                                        val cur = order.indexOfFirst { it.id == dragId }
                                        if (cur < 0) return@detectDragGestures
                                        if (dragOff > 0 && cur < order.lastIndex) {
                                            val nh = itemHeights[order[cur + 1].id] ?: return@detectDragGestures
                                            if (dragOff > nh / 2) {
                                                dragOrder = order.toMutableList().apply {
                                                    val t = this[cur]; this[cur] = this[cur + 1]; this[cur + 1] = t
                                                }
                                                dragOff -= nh
                                            }
                                        } else if (dragOff < 0 && cur > 0) {
                                            val ph = itemHeights[order[cur - 1].id] ?: return@detectDragGestures
                                            if (-dragOff > ph / 2) {
                                                dragOrder = order.toMutableList().apply {
                                                    val t = this[cur]; this[cur] = this[cur - 1]; this[cur - 1] = t
                                                }
                                                dragOff += ph
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        dragOrder?.let { note = note.copy(items = it) }
                                        dragOrder = null; dragId = null; dragOff = 0f
                                    },
                                    onDragCancel = { dragOrder = null; dragId = null; dragOff = 0f },
                                )
                                } finally {
                                    // Страховка: при обрыве жеста не оставляем строку «висеть» поверх других
                                    if (dragId != null) {
                                        dragOrder?.let { note = note.copy(items = it) }
                                        dragOrder = null; dragId = null; dragOff = 0f
                                    }
                                }
                            },
                    )
                }
                item.remindAt?.let { at ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 52.dp)) {
                        TextButton(onClick = { target = item.id; pickDate = true }) {
                            Text("🔔 " + formatTime(at) + if (item.repeat != Repeat.NONE) " · ${item.repeat.label.lowercase()}" else "",
                                style = MaterialTheme.typography.labelMedium)
                        }
                        TextButton(onClick = { update(item.copy(remindAt = null, repeat = Repeat.NONE)) }) {
                            Text("убрать", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                }
            }
            if (!secret) History(note, onOpen)
        }
        }
    }

    voiceText?.let { draft ->
        VoiceReview(draft, allowReminder = !secret, onDismiss = { voiceText = null }) { confirmed ->
            val spoken = confirmed.single()
            note = note.copy(
                text = listOf(note.text.trimEnd(), spoken.text).filter { it.isNotBlank() }.joinToString("\n"),
                urgent = note.urgent || spoken.urgent,
                remindAt = if (secret) note.remindAt else spoken.remindAt,
                repeat = if (secret) note.repeat else spoken.repeat,
            )
            voiceText = null
        }
    }
    voiceItems?.let { draft ->
        VoiceReview(draft, allowReminder = !secret, onDismiss = { voiceItems = null }) { confirmed ->
            val (urgent, rest) = confirmed.partition { it.urgent }
            note = note.copy(items = urgent + note.items.filter { it.text.isNotBlank() } + rest)
            voiceItems = null
        }
    }

    if (askDiscard) AlertDialog(
        onDismissRequest = { askDiscard = false },
        title = { Text("Сохранить изменения?") },
        text = { Text("В записи есть несохранённые правки — без «Сохранить» они пропадут.") },
        confirmButton = {
            TextButton(onClick = { askDiscard = false; persist(); finished = true; onClose() }) { Text("Сохранить") }
        },
        dismissButton = {
            TextButton(onClick = { askDiscard = false; finished = true; onClose() }) { Text("Не сохранять") }
        },
    )
    if (askDelete) AlertDialog(
        onDismissRequest = { askDelete = false },
        title = { Text("Удалить заметку?") },
        text = {
            Text(if (secret) "Секретная заметка удалится навсегда."
                else "Заметка уйдёт в корзину — ${Notes.TRASH_DAYS} дней её можно будет восстановить.")
        },
        confirmButton = {
            TextButton(onClick = { note = Note(id); store.delete(id); onClose() }) { Text("Удалить") }
        },
        dismissButton = { TextButton(onClick = { askDelete = false }) { Text("Отмена") } },
    )
    // Фото — на весь экран внутри приложения
    viewing?.let { PhotoViewer(it) { viewing = null } }
    if (pickDate) DayDialog(
        initial = targetAt,
        onDismiss = { pickDate = false },
        onPick = { pickDate = false; pickedDay = it },
    )
    pickedDay?.let { day ->
        TimeDialog(
            initial = targetAt,
            onDismiss = { pickedDay = null },
            onPick = { h, m ->
                pickedDay = null
                val date = Instant.ofEpochMilli(day).atZone(ZoneOffset.UTC).toLocalDate()
                val at = LocalDateTime.of(date, LocalTime.of(h, m))
                    .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                pickedTime = at
            },
        )
    }
    pickedTime?.let { at ->
        RepeatDialog(
            initial = targetRepeat,
            initialSound = targetSound,
            initialVolume = targetVolume,
            host = host,
            onDismiss = { pickedTime = null },
            onPick = { rep, snd, vol ->
                pickedTime = null
                note = if (target == 0L) note.copy(remindAt = at, repeat = rep, sound = snd, volume = vol, done = false)
                else note.copy(items = note.items.map {
                    if (it.id == target) it.copy(remindAt = at, repeat = rep, sound = snd, volume = vol, checked = false) else it
                })
                host.askNotificationPermission()
            },
        )
    }
}

@Composable
private fun EditorAction(
    label: String,
    modifier: Modifier,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick, modifier = modifier, shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.primary,
    ) {
        Column(
            Modifier.heightIn(min = 52.dp).padding(horizontal = 2.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            icon()
            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 2, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun PlainField(
    value: String,
    onChange: (String) -> Unit,
    hint: String,
    style: TextStyle,
    modifier: Modifier = Modifier.fillMaxWidth(),
) {
    TextField(
        value = value,
        onValueChange = onChange,
        placeholder = { Text(hint, style = style) },
        textStyle = style,
        modifier = modifier,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
    )
}

@Composable
internal fun DayDialog(initial: Long?, onDismiss: () -> Unit, onPick: (Long) -> Unit) {
    val todayUtc = LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val initialUtc = initial?.let {
        Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate()
            .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }
    val state = rememberDatePickerState(
        initialSelectedDateMillis = maxOf(initialUtc ?: todayUtc, todayUtc),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis >= todayUtc
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { state.selectedDateMillis?.let(onPick) }) { Text("Далее") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    ) { DatePicker(state) }
}

private val numFmt = java.text.NumberFormat.getNumberInstance(java.util.Locale("ru")).apply { maximumFractionDigits = 3 }
fun fmtNum(d: Double): String = numFmt.format(d)
private fun fmtDelta(d: Double) = (if (d >= 0) "+" else "−") + fmtNum(kotlin.math.abs(d))
private val dayFmt = DateTimeFormatter.ofPattern("d MMM")
private fun fmtDay(ms: Long) = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).format(dayFmt)

/** Поле «Показание счётчика» у повторяющейся заметки, с расходом относительно прошлого раза. */
@Composable
private fun ReadingField(note: Note, onChange: (Double?) -> Unit) {
    val all by Notes.notes.collectAsState()
    val prev = all.filter { it.done && it.seriesId == note.seriesId && it.id != note.id && it.reading != null && it.doneAt != null }
        .maxByOrNull { it.doneAt!! }
    var text by remember { mutableStateOf(note.reading?.let { fmtNum(it).replace('\u00A0', ' ') } ?: "") }
    Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
        OutlinedTextField(
            value = text,
            onValueChange = { v ->
                text = v
                onChange(v.replace(" ", "").replace('\u00A0'.toString(), "").replace(',', '.').toDoubleOrNull())
            },
            label = { Text("Показание счётчика") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth(),
        )
        prev?.let { p ->
            val cur = note.reading
            Text(
                "Прошлый раз (${fmtDay(p.doneAt!!)}): ${fmtNum(p.reading!!)}" +
                    (cur?.let { "   расход: ${fmtDelta(it - p.reading)}" } ?: ""),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

/** Прошлые разы повторяющейся заметки (с фото и показаниями) — например, счётчики по месяцам. */
@Composable
private fun History(note: Note, onOpen: (Long) -> Unit) {
    val all by Notes.notes.collectAsState()
    val history = all.filter { it.done && it.doneAt != null && it.id != note.id && it.seriesId == note.seriesId }
        .sortedByDescending { it.doneAt }
    if (history.isEmpty()) return
    // Расход: разница с предыдущим показанием (по времени)
    val chrono = history.filter { it.reading != null }.reversed()
    val delta = chrono.zipWithNext { a, b -> b.id to b.reading!! - a.reading!! }.toMap()

    Text("История (${history.size})", style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp))
    if (delta.size >= 2) UsageChart(chrono.filter { it.id in delta }.takeLast(12).map { fmtDay(it.doneAt!!) to delta[it.id]!! })
    history.forEach { h ->
        Card(onClick = { onOpen(h.id) }, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                h.attachments.firstOrNull { it.isImage }?.let { Thumb(it, 56.dp) }
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text("✓ " + formatTime(h.doneAt!!), style = MaterialTheme.typography.titleSmall)
                    val about = h.reading?.let { r -> fmtNum(r) + (delta[h.id]?.let { "  (${fmtDelta(it)})" } ?: "") }
                        ?: h.text.lineSequence().firstOrNull { it.isNotBlank() }
                        ?: "📎 ${h.attachments.size}".takeIf { h.attachments.isNotEmpty() } ?: ""
                    if (about.isNotBlank()) Text(about, style = MaterialTheme.typography.bodyMedium, maxLines = 1,
                        overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** Столбики расхода по месяцам. */
@Composable
private fun UsageChart(data: List<Pair<String, Double>>) {
    val max = data.maxOf { kotlin.math.abs(it.second) }.takeIf { it > 0 } ?: 1.0
    val avg = data.map { it.second }.average()
    Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
        Column(Modifier.padding(12.dp)) {
            Text("Расход · в среднем ${fmtNum(avg)}", style = MaterialTheme.typography.labelLarge)
            Row(
                Modifier.fillMaxWidth().height(150.dp).padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                data.forEach { (label, v) ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(fmtNum(v), style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        // Заметно больше среднего — выделяем: может, что-то течёт
                        val high = v > avg * 1.3 && data.size >= 3
                        Box(
                            Modifier.fillMaxWidth().height((100 * kotlin.math.abs(v) / max).dp.coerceAtLeast(2.dp))
                                .background(
                                    if (high) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                    RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp),
                                )
                        )
                        Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun RepeatDialog(
    initial: Repeat,
    initialSound: String?,
    initialVolume: Int?,
    host: Host,
    onDismiss: () -> Unit,
    onPick: (Repeat, String?, Int?) -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var sel by remember { mutableStateOf(initial) }
    var snd by remember { mutableStateOf(initialSound) }
    var vol by remember { mutableStateOf(initialVolume) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Повторять") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Repeat.entries.forEach { r ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().selectable(selected = sel == r, onClick = { sel = r }),
                    ) {
                        RadioButton(selected = sel == r, onClick = { sel = r })
                        Text(r.label)
                    }
                }
                Text("Мелодия: " + Reminders.titleOf(ctx, snd), style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))
                TextButton(onClick = {
                    host.pickSound(snd?.let(android.net.Uri::parse) ?: Reminders.soundUri(ctx)) { u -> if (u != null) snd = u.toString() }
                }) { Text("Из телефона") }
                TextButton(onClick = {
                    host.pickAudio { src ->
                        scope.launch {
                            val u = Reminders.importSound(ctx, src)
                            if (u == null) Toast.makeText(ctx, "Не удалось взять этот файл", Toast.LENGTH_LONG).show()
                            else snd = u.toString()
                        }
                    }
                }) { Text("Свой MP3") }
                if (snd != null) TextButton(onClick = { snd = null }) { Text("Как в настройках") }

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 12.dp)) {
                    Text("Своя громкость" + (vol?.let { " — $it%" } ?: ""), Modifier.weight(1f),
                        style = MaterialTheme.typography.titleSmall)
                    Switch(checked = vol != null, onCheckedChange = { vol = if (it) Reminders.volume(ctx) else null })
                }
                vol?.let { v ->
                    Slider(value = v.toFloat(), onValueChange = { vol = it.toInt() }, valueRange = 10f..100f, steps = 8)
                }
                TextButton(onClick = { Reminders.test(ctx, snd, vol) }) { Text("▶ Послушать") }
            }
        },
        confirmButton = { TextButton(onClick = { SoundService.stop(ctx); onPick(sel, snd, vol) }) { Text("Готово") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}

@Composable
fun TimeDialog(initial: Long?, onDismiss: () -> Unit, onPick: (Int, Int) -> Unit) {
    val t = initial?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalTime() }
        ?: LocalTime.now().plusHours(1).withMinute(0)
    var h by remember { mutableStateOf(t.hour) }
    var m by remember { mutableStateOf(t.minute) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Время") },
        confirmButton = { TextButton(onClick = { onPick(h, m) }) { Text("Далее") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
        text = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Wheel(24, t.hour) { h = it }
                Text(":", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(horizontal = 8.dp))
                Wheel(60, t.minute) { m = it }
            }
        },
    )
}
