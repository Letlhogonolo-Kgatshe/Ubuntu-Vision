package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meta.wearable.dat.externalsampleapps.cameraaccess.food.MealStore
import com.meta.wearable.dat.externalsampleapps.cameraaccess.tools.AlertStore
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
    val icon: String,
    val color: Color,
    val open: String? = null,
)

private val EventColor = Color(0xFF7C5CE0)
private val ReminderColor = Color(0xFFE07A7A)
private val PlaceColor = Color(0xFF5BB86B)
private val MealColor = Color(0xFFD9A441)
private val TimerColor = Color(0xFF5A8FB0)

/** Calendar events, meals, timers and reminders on the day starting at [dayStart], in time order. */
fun planItems(context: Context, dayStart: Long): List<PlanItem> {
    val dayEnd = dayStart + 86_400_000L
    val hm = SimpleDateFormat("HH:mm", Locale.getDefault())
    val items = mutableListOf<PlanItem>()
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED) {
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon().also {
            android.content.ContentUris.appendId(it, dayStart); android.content.ContentUris.appendId(it, dayEnd)
        }.build()
        runCatching {
            context.contentResolver.query(
                uri, arrayOf(CalendarContract.Instances.EVENT_ID, CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN, CalendarContract.Instances.END, CalendarContract.Instances.ALL_DAY),
                null, null, "${CalendarContract.Instances.BEGIN} ASC",
            )?.use { c ->
                while (c.moveToNext()) {
                    val allDay = c.getInt(4) == 1
                    val begin = c.getLong(2); val end = c.getLong(3)
                    val mins = ((end - begin) / 60_000).toInt()
                    items += PlanItem(
                        "event:${c.getLong(0)}:$begin", if (allDay) dayStart else begin, if (allDay) null else end,
                        c.getString(1) ?: "(no title)",
                        if (allDay) "All day · calendar" else "${hm.format(Date(begin))} – ${hm.format(Date(end))} ($mins min) · calendar",
                        "📅", EventColor,
                    )
                }
            }
        }
    }
    MealStore.onDay(dayStart).forEach { m ->
        items += PlanItem("meal:${m.id}", m.at, title = m.name, detail = "${m.label} · ${m.kcal} kcal", icon = "🍽", color = MealColor, open = "meal:${m.id}")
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
            icon = if (timer) "⏱" else "🔔", color = if (timer) TimerColor else ReminderColor, open = if (timer) "timer" else null,
        )
    }
    if (dayStart == MealStore.startOfDay(now)) {
        LocationNudges.items.value.forEach { n ->
            items += PlanItem("place:${n.id}", null, title = n.message, detail = "When you get to ${n.place}", icon = "📍", color = PlaceColor)
        }
    }
    return items.sortedWith(compareBy<PlanItem> { it.at == null }.thenBy { it.at ?: 0L })
}

private fun doneKeys(context: Context): Set<String> =
    context.getSharedPreferences("plan", Context.MODE_PRIVATE).getStringSet("done", emptySet()) ?: emptySet()

private fun setDone(context: Context, key: String, done: Boolean) {
    val p = context.getSharedPreferences("plan", Context.MODE_PRIVATE)
    val set = (p.getStringSet("done", emptySet()) ?: emptySet()).toMutableSet()
    if (done) set += key else set -= key
    p.edit().putStringSet("done", set).apply()
}

/** Structured-style day planner: the week, then the chosen day as a timeline you can tick off. */
@Composable
fun PlanScreen(onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val today = remember { MealStore.startOfDay(System.currentTimeMillis()) }
    var day by rememberSaveable { mutableLongStateOf(today) }
    // Recompute when meals, alerts or reminders change.
    val meals by MealStore.meals.collectAsStateWithLifecycle()
    val alerts by AlertStore.items.collectAsStateWithLifecycle()
    val nudges by LocationNudges.items.collectAsStateWithLifecycle()
    val items = remember(day, meals, alerts, nudges) { planItems(context, day) }
    var done by remember { mutableStateOf(doneKeys(context)) }
    var addMenu by remember { mutableStateOf(false) }
    val accent = MaterialTheme.colorScheme.primary

    val weekStart = remember(day) {
        Calendar.getInstance().apply { timeInMillis = day; set(Calendar.DAY_OF_WEEK, firstDayOfWeek) }.timeInMillis.let { MealStore.startOfDay(it) }
    }
    val days = (0 until 7).map { weekStart + it * 86_400_000L }
    val counts = remember(weekStart, meals, alerts) { days.associateWith { planItems(context, it).count { i -> i.at != null } } }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Column(Modifier.statusBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val c = Calendar.getInstance().apply { timeInMillis = day }
                Text(
                    buildAnnotatedString {
                        append(SimpleDateFormat("MMMM d, ", Locale.getDefault()).format(Date(day)))
                        withStyle(SpanStyle(color = accent)) { append("${c.get(Calendar.YEAR)}") }
                    },
                    style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold,
                )
                Row(Modifier.fillMaxWidth().selectableGroup()) {
                    days.forEach { d ->
                        val selected = d == day
                        val isToday = d == today
                        val cal = Calendar.getInstance().apply { timeInMillis = d }
                        Column(
                            Modifier.weight(1f).heightIn(min = 72.dp)
                                .selectable(selected = selected, role = Role.Tab, onClick = { day = d })
                                .semantics { contentDescription = SimpleDateFormat("EEEE d MMMM", Locale.getDefault()).format(Date(d)) + ", ${counts[d] ?: 0} items" },
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(SimpleDateFormat("EEE", Locale.getDefault()).format(Date(d)), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Box(
                                Modifier.size(34.dp)
                                    .background(if (selected) accent else Color.Transparent, CircleShape)
                                    .then(if (isToday && !selected) Modifier.border(1.5.dp, accent, CircleShape) else Modifier),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("${cal.get(Calendar.DAY_OF_MONTH)}", fontWeight = FontWeight.Bold, color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground)
                            }
                            Text("•".repeat((counts[d] ?: 0).coerceAtMost(3)).ifEmpty { " " }, color = accent, fontSize = 10.sp)
                        }
                    }
                }
            }

            // Timeline sheet
            Column(
                Modifier.fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(start = 12.dp, end = 16.dp, top = 20.dp),
            ) {
                if (items.isEmpty()) {
                    Text(
                        if (day == today) "Nothing planned today. Tap + to add an event, set a timer or log a meal, or say “remind me to…”."
                        else "Nothing on this day.",
                        style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(8.dp),
                    )
                }
                var lastEnd: Long? = null
                items.forEach { item ->
                    // A free stretch of 3 hours or more gets a gentle hint.
                    val gapFrom = lastEnd
                    if (item.at != null && gapFrom != null && item.at - gapFrom >= 3 * 3_600_000L && day == today) {
                        Text(
                            "☕ ${(item.at - gapFrom) / 3_600_000} h free",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 64.dp, top = 2.dp, bottom = 14.dp),
                        )
                    }
                    TimelineRow(item, item.key in done, onToggle = { d -> setDone(context, item.key, d); done = doneKeys(context) }, onOpen = item.open?.let { o -> { onOpen(o) } })
                    if (item.at != null) lastEnd = item.end ?: item.at
                }
                Spacer(Modifier.height(120.dp))
            }
        }

        // Add
        Box(Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 100.dp)) {
            FloatingActionButton(onClick = { addMenu = true }, shape = CircleShape) { Text("+", fontSize = 28.sp) }
            DropdownMenu(expanded = addMenu, onDismissRequest = { addMenu = false }) {
                DropdownMenuItem(text = { Text("Add a calendar event") }, onClick = {
                    addMenu = false
                    val start = day + 9 * 3_600_000L
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)
                                .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start)
                                .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, start + 3_600_000L),
                        )
                    }
                })
                DropdownMenuItem(text = { Text("Set a timer") }, onClick = { addMenu = false; onOpen("timer") })
                DropdownMenuItem(text = { Text("Log a meal") }, onClick = { addMenu = false; onOpen("meals") })
            }
        }
    }
}

@Composable
private fun TimelineRow(item: PlanItem, done: Boolean, onToggle: (Boolean) -> Unit, onOpen: (() -> Unit)?) {
    val hm = SimpleDateFormat("HH:mm", Locale.getDefault())
    val tall = item.end != null && item.at != null && item.end - item.at >= 30 * 60_000L
    Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(if (item.detail.startsWith("All day")) "All day" else item.at?.let { hm.format(Date(it)) } ?: "📍", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(44.dp))
        Box(
            Modifier.width(40.dp).height(if (tall) 88.dp else 40.dp).background(item.color, RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center,
        ) { Text(item.icon, fontSize = 18.sp) }
        Column(
            Modifier.weight(1f).then(if (onOpen != null) Modifier.clickable(onClick = onOpen) else Modifier),
        ) {
            Text(item.detail, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                textDecoration = if (done) androidx.compose.ui.text.style.TextDecoration.LineThrough else null,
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
            ) { if (done) Text("✓", color = Color.White, fontSize = 13.sp) }
        }
    }
}
