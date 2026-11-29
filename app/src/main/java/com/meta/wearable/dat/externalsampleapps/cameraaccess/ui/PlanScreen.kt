package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Place
import androidx.compose.ui.graphics.luminance
import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meta.wearable.dat.externalsampleapps.cameraaccess.food.MealStore
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.AlertStore
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.AppEvents
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.LocationNudges
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Something on the day's timeline. [at] null = no fixed time (a "when I arrive" reminder). */
data class PlanItem(
    val key: String,
    val at: Long?,
    val end: Long? = null,
    val title: String,
    val detail: String,
    val icon: ImageVector,
    val color: Color,
    val open: String? = null,
    val allDay: Boolean = false,
    /** Can be deleted from Plan: timers, reminders, meals and calendar events Ubuntu Vision added. */
    val deletable: Boolean = false,
)

private val EventColor = Color(0xFF7C5CE0)
private val ReminderColor = Color(0xFFE07A7A)
private val PlaceColor = Color(0xFF5BB86B)
private val MealColor = Color(0xFFD9A441)
private val TimerColor = Color(0xFF5A8FB0)

private fun hasCalendar(context: Context) =
    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

/** Calendar events, meals, timers and reminders on the day starting at [dayStart], in time order. */
fun planItems(context: Context, dayStart: Long): List<PlanItem> {
    val dayEnd = dayStart + 86_400_000L
    val hm = SimpleDateFormat("HH:mm", Locale.getDefault())
    val items = mutableListOf<PlanItem>()
    if (hasCalendar(context)) {
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
            android.content.ContentUris.appendId(it, dayStart); android.content.ContentUris.appendId(it, dayEnd)
        }.build()
        runCatching {
            context.contentResolver.query(
                uri, arrayOf(CalendarContract.Instances.EVENT_ID, CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN, CalendarContract.Instances.END, CalendarContract.Instances.ALL_DAY),
                null, null, "${CalendarContract.Instances.BEGIN} ASC",
            )?.use { c ->
                while (c.moveToNext()) {
                    val eventId = c.getLong(0)
                    val allDay = c.getInt(4) == 1
                    val begin = c.getLong(2); val end = c.getLong(3)
                    val mins = ((end - begin) / 60_000).toInt()
                    val ours = AppEvents.isOurs(context, eventId)
                    items += PlanItem(
                        "event:$eventId:$begin", if (allDay) dayStart else begin, if (allDay) null else end,
                        c.getString(1) ?: "(no title)",
                        (if (allDay) "All day" else "${hm.format(Date(begin))} – ${hm.format(Date(end))} ($mins min)") + if (ours) " · added by Ubuntu Vision" else " · calendar",
                        Icons.Default.Event, EventColor, allDay = allDay, deletable = ours,
                    )
                }
            }
        }
    }
    MealStore.onDay(dayStart).forEach { m ->
        items += PlanItem("meal:${m.id}", m.at, title = m.name, detail = "${m.label} · ${m.kcal} kcal", icon = Icons.Default.Restaurant, color = MealColor, open = "meal:${m.id}", deletable = true)
    }
    val now = System.currentTimeMillis()
    AlertStore.items.value.filter { it.atMillis in dayStart until dayEnd }.forEach { a ->
        val timer = a.kind != AlertStore.REMINDER
        items += PlanItem(
            "alert:${a.id}", a.atMillis, title = a.title,
            detail = when {
                timer && a.atMillis > now -> "Timer · ends ${hm.format(Date(a.atMillis))}"
                timer -> "Timer · done"
                else -> "${hm.format(Date(a.atMillis))} · reminder"
            },
            icon = if (timer) Icons.Default.Timer else Icons.Default.NotificationsActive, color = if (timer) TimerColor else ReminderColor,
            open = if (timer) "timer" else null, deletable = true,
        )
    }
    if (dayStart == MealStore.startOfDay(now)) {
        LocationNudges.items.value.forEach { n ->
            items += PlanItem("place:${n.id}", null, title = n.message, detail = "When you get to ${n.place}", icon = Icons.Default.Place, color = PlaceColor)
        }
    }
    return items.sortedWith(compareBy<PlanItem> { it.at == null }.thenBy { it.at ?: 0L })
}

/** How many things are on each day from [from] to [to] (one calendar query for the whole range). */
private fun dayCounts(context: Context, from: Long, to: Long): Map<Long, Int> {
    val counts = HashMap<Long, Int>()
    fun bump(ms: Long) { val d = MealStore.startOfDay(ms); counts[d] = (counts[d] ?: 0) + 1 }
    if (hasCalendar(context)) {
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
            android.content.ContentUris.appendId(it, from); android.content.ContentUris.appendId(it, to)
        }.build()
        runCatching {
            context.contentResolver.query(uri, arrayOf(CalendarContract.Instances.BEGIN), null, null, null)?.use { c -> while (c.moveToNext()) bump(c.getLong(0)) }
        }
    }
    MealStore.meals.value.filter { it.at in from until to }.forEach { bump(it.at) }
    AlertStore.items.value.filter { it.atMillis in from until to }.forEach { bump(it.atMillis) }
    return counts
}

/** Deletes [item] (after the user confirmed). */
private fun deleteItem(context: Context, item: PlanItem) {
    val (kind, id) = item.key.split(":").let { it[0] to it.getOrElse(1) { "" } }
    when (kind) {
        "alert" -> id.toIntOrNull()?.let { AlertStore.cancel(context, it) }
        "meal" -> MealStore.delete(id)
        "event" -> id.toLongOrNull()?.let { AppEvents.delete(context, it) }
    }
}

private fun doneKeys(context: Context): Set<String> =
    context.getSharedPreferences("plan", Context.MODE_PRIVATE).getStringSet("done", emptySet()) ?: emptySet()

private fun setDone(context: Context, key: String, done: Boolean) {
    val p = context.getSharedPreferences("plan", Context.MODE_PRIVATE)
    val set = (p.getStringSet("done", emptySet()) ?: emptySet()).toMutableSet()
    if (done) set += key else set -= key
    p.edit().putStringSet("done", set).apply()
}

/**
 * Structured-style planner: the whole month on top, the chosen day's timeline in a sheet you can pull up.
 * Hold an item (timer, reminder, meal, or an event Ubuntu Vision added) to delete it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanScreen(onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val today = remember { MealStore.startOfDay(System.currentTimeMillis()) }
    var day by rememberSaveable { mutableLongStateOf(today) }
    var monthOffset by rememberSaveable { mutableIntStateOf(0) }
    val meals by MealStore.meals.collectAsStateWithLifecycle()
    val alerts by AlertStore.items.collectAsStateWithLifecycle()
    val nudges by LocationNudges.items.collectAsStateWithLifecycle()
    var refresh by remember { mutableIntStateOf(0) }
    val items = remember(day, meals, alerts, nudges, refresh) { planItems(context, day) }
    var done by remember { mutableStateOf(doneKeys(context)) }
    var adding by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<PlanItem?>(null) }
    val accent = MaterialTheme.colorScheme.primary

    // The month shown: this month plus [monthOffset].
    val monthStart = remember(monthOffset) {
        Calendar.getInstance().apply {
            timeInMillis = today; set(Calendar.DAY_OF_MONTH, 1); add(Calendar.MONTH, monthOffset)
        }.timeInMillis
    }
    val gridStart = remember(monthStart) {
        val c = Calendar.getInstance().apply { timeInMillis = monthStart }
        val back = (c.get(Calendar.DAY_OF_WEEK) - c.firstDayOfWeek + 7) % 7
        c.add(Calendar.DAY_OF_YEAR, -back)
        MealStore.startOfDay(c.timeInMillis)
    }
    val gridDays = remember(gridStart) {
        (0 until 42).map { i -> Calendar.getInstance().apply { timeInMillis = gridStart; add(Calendar.DAY_OF_YEAR, i) }.let { MealStore.startOfDay(it.timeInMillis) } }
    }
    val counts = remember(gridStart, meals, alerts, refresh) { dayCounts(context, gridDays.first(), gridDays.last() + 86_400_000L) }
    val monthOf = Calendar.getInstance().apply { timeInMillis = monthStart }.get(Calendar.MONTH)

    val scaffold = rememberBottomSheetScaffoldState()
    BottomSheetScaffold(
        scaffoldState = scaffold,
        sheetPeekHeight = 330.dp,
        sheetContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        containerColor = MaterialTheme.colorScheme.background,
        sheetContent = {
            Column(
                Modifier.fillMaxWidth().heightIn(min = 300.dp).verticalScroll(rememberScrollState()).padding(start = 12.dp, end = 16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 4.dp, bottom = 12.dp)) {
                    Text(
                        if (day == today) "Today" else SimpleDateFormat("EEEE d MMMM", Locale.getDefault()).format(Date(day)),
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).semantics { heading() },
                    )
                    if (items.any { it.deletable }) Text("Hold an item to delete it", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (items.isEmpty()) {
                    Text(
                        if (day == today) "Nothing planned today. Tap + to add an event, set a timer or log a meal, or say “remind me to…”."
                        else "Nothing on this day.",
                        style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(8.dp),
                    )
                }
                var lastEnd: Long? = null
                items.forEach { item ->
                    val gapFrom = lastEnd
                    if (!item.allDay && item.at != null && gapFrom != null && item.at - gapFrom >= 3 * 3_600_000L) {
                        Text(
                            "${(item.at - gapFrom) / 3_600_000} h free",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 64.dp, top = 2.dp, bottom = 14.dp),
                        )
                    }
                    TimelineRow(
                        item, item.key in done,
                        onToggle = { d -> setDone(context, item.key, d); done = doneKeys(context) },
                        onOpen = item.open?.let { o -> { onOpen(o) } },
                        onDelete = if (item.deletable) ({ toDelete = item }) else null,
                    )
                    if (item.at != null && !item.allDay) lastEnd = item.end ?: item.at
                }
                Spacer(Modifier.height(130.dp))
            }
        },
    ) { inner ->
        Box(Modifier.fillMaxSize().padding(inner)) {
            Column(Modifier.statusBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Month header with year in the accent, and month arrows
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val c = Calendar.getInstance().apply { timeInMillis = monthStart }
                    Text(
                        buildAnnotatedString {
                            append(SimpleDateFormat("MMMM ", Locale.getDefault()).format(Date(monthStart)))
                            withStyle(SpanStyle(color = accent)) { append("${c.get(Calendar.YEAR)}") }
                        },
                        style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f).semantics { heading() },
                    )
                    IconButton(onClick = { monthOffset-- }) { Icon(Icons.Default.ChevronLeft, contentDescription = "Previous month") }
                    IconButton(onClick = { monthOffset++ }) { Icon(Icons.Default.ChevronRight, contentDescription = "Next month") }
                }
                // Weekday names
                Row(Modifier.fillMaxWidth()) {
                    (0 until 7).forEach { i ->
                        Text(
                            SimpleDateFormat("EEEEE", Locale.getDefault()).format(Date(gridDays[i])),
                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center, modifier = Modifier.weight(1f),
                        )
                    }
                }
                // Six weeks of days
                gridDays.chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth()) {
                        week.forEach { d ->
                            val cal = Calendar.getInstance().apply { timeInMillis = d }
                            val inMonth = cal.get(Calendar.MONTH) == monthOf
                            val selected = d == day
                            val n = counts[d] ?: 0
                            Column(
                                Modifier.weight(1f).heightIn(min = 48.dp)
                                    .selectable(selected = selected, role = Role.Tab, onClick = { day = d })
                                    .semantics { contentDescription = SimpleDateFormat("EEEE d MMMM", Locale.getDefault()).format(Date(d)) + if (n > 0) ", $n items" else "" },
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    Modifier.size(36.dp)
                                        .background(if (selected) accent else Color.Transparent, CircleShape)
                                        .then(if (d == today && !selected) Modifier.border(1.5.dp, accent, CircleShape) else Modifier),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        "${cal.get(Calendar.DAY_OF_MONTH)}", fontWeight = if (inMonth) FontWeight.SemiBold else FontWeight.Normal,
                                        color = when {
                                            selected -> MaterialTheme.colorScheme.onPrimary
                                            inMonth -> MaterialTheme.colorScheme.onBackground
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                        },
                                    )
                                }
                                Text("•".repeat(n.coerceAtMost(3)).ifEmpty { " " }, color = accent, fontSize = 9.sp, lineHeight = 9.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    // Add: a sheet in the app's own style (was a plain dropdown)
    if (adding) {
        ModalBottomSheet(onDismissRequest = { adding = false }, containerColor = MaterialTheme.colorScheme.background) {
            Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Add to " + if (day == today) "today" else SimpleDateFormat("EEE d MMM", Locale.getDefault()).format(Date(day)),
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 4.dp),
                )
                AddOption(Icons.Default.Event, EventColor, "Calendar event", "Opens your calendar with this day filled in") {
                    adding = false
                    val start = day + 9 * 3_600_000L
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)
                                .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start)
                                .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, start + 3_600_000L),
                        )
                    }
                }
                AddOption(Icons.Default.Timer, TimerColor, "Timer", "Set a countdown") { adding = false; onOpen("timer") }
                AddOption(Icons.Default.Restaurant, MealColor, "Meal", "Scan your plate or a barcode") { adding = false; onOpen("meals") }
                Text(
                    "Tip: say “remind me to call Mom at 5” or “add dentist on Friday at 9”.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    toDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Delete “${item.title}”?") },
            text = {
                Text(
                    when {
                        item.key.startsWith("event") -> "It's removed from your calendar. This can't be undone."
                        item.key.startsWith("meal") -> "The meal and its photo are removed from this phone. This can't be undone."
                        item.detail.startsWith("Timer · ends") -> "The timer stops and won't go off."
                        else -> "It's removed from your plan and won't remind you. This can't be undone."
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = { deleteItem(context, item); toDelete = null; refresh++ }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Cancel") } },
        )
    }

    // The + button, above the floating tab bar
    Box(Modifier.fillMaxSize()) {
        FloatingActionButton(
            onClick = { adding = true }, shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 104.dp).semantics { contentDescription = "Add to this day" },
        ) { Icon(Icons.Default.Add, contentDescription = null) }
    }
}

@Composable
private fun AddOption(icon: ImageVector, color: Color, title: String, subtitle: String, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.heightIn(min = 68.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(42.dp).background(color, CircleShape), contentAlignment = Alignment.Center) { Icon(icon, contentDescription = null, tint = iconOn(color), modifier = Modifier.size(22.dp)) }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, textAlign = androidx.compose.ui.text.style.TextAlign.Start, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TimelineRow(item: PlanItem, done: Boolean, onToggle: (Boolean) -> Unit, onOpen: (() -> Unit)?, onDelete: (() -> Unit)?) {
    val hm = SimpleDateFormat("HH:mm", Locale.getDefault())
    val tall = item.end != null && item.at != null && item.end - item.at >= 30 * 60_000L
    Row(
        Modifier.fillMaxWidth().padding(bottom = 14.dp)
            .combinedClickable(
                onClick = { onOpen?.invoke() },
                onLongClick = onDelete,
                onLongClickLabel = if (onDelete != null) "Delete" else null,
            )
            .semantics {
                if (onDelete != null) customActions = listOf(CustomAccessibilityAction("Delete") { onDelete(); true })
            },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            if (item.allDay) "All day" else item.at?.let { hm.format(Date(it)) } ?: "Arrive",
            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(48.dp),
        )
        Box(
            Modifier.width(40.dp).height(if (tall) 88.dp else 40.dp).background(item.color, RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center,
        ) { Icon(item.icon, contentDescription = null, tint = iconOn(item.color), modifier = Modifier.size(22.dp)) }
        Column(Modifier.weight(1f)) {
            Text(item.detail, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                textDecoration = if (done) TextDecoration.LineThrough else null,
            )
        }
        Box(
            Modifier.size(44.dp).toggleable(value = done, role = Role.Checkbox, onValueChange = onToggle)
                .semantics { contentDescription = "Done: ${item.title}" },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.size(26.dp).border(2.dp, item.color, CircleShape).background(if (done) item.color else Color.Transparent, CircleShape),
                contentAlignment = Alignment.Center,
            ) { if (done) Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp)) }
        }
    }
}

/** Dark or white icon, whichever reads on the coloured circle behind it. */
internal fun iconOn(bg: Color): Color = if (bg.luminance() > 0.5f) Color(0xFF1A1625) else Color.White
