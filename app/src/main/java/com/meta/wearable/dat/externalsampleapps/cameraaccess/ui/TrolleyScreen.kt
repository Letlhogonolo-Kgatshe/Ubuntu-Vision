package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.meta.wearable.dat.externalsampleapps.cameraaccess.sa.Grocery
import com.meta.wearable.dat.externalsampleapps.cameraaccess.sa.SaFirst

/**
 * The grocery trolley (owner's approved mockup, 28 Nov): the running total in rand against a budget, every item with
 * its price, add by hand, take one off, scan a price label or check your change with the camera, and start a new shop.
 * The same list the voice tool `grocery_total` keeps ("add milk", "what's my total?").
 */
@Composable
fun TrolleyScreen(onBack: () -> Unit, onOpenCamera: () -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var items by remember { mutableStateOf(Grocery.items(context)) }
    var budget by remember { mutableStateOf(Grocery.budget(context)) }
    fun save(new: List<Grocery.Item>) { items = new; Grocery.save(context, new) }
    val total = items.sumOf { it.cents }
    var name by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var editBudget by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    fun camera(hint: String) { Toast.makeText(context, hint, Toast.LENGTH_LONG).show(); onOpenCamera() }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SubHeader("Trolley", onBack = onBack)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Total against the budget
            Surface(color = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary, shape = RoundedCornerShape(22.dp)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("So far · ${items.size} item${if (items.size == 1) "" else "s"}", style = MaterialTheme.typography.bodyMedium)
                    Text(SaFirst.rand(total), fontSize = 40.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { contentDescription = "Total so far ${SaFirst.rand(total)}" })
                    if (budget > 0) {
                        LinearProgressIndicator(
                            progress = { (total.toFloat() / budget).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(10.dp),
                            color = if (total > budget) Color(0xFFFCA5A5) else MaterialTheme.colorScheme.onPrimary,
                            trackColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.3f),
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (budget > 0) "Budget ${SaFirst.rand(budget)} · ${Grocery.budgetLine(total, budget)}" else "No budget set",
                            style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { editBudget = true }) {
                            Text(if (budget > 0) "Change" else "Set budget", color = MaterialTheme.colorScheme.onPrimary)
                        }
                    }
                }
            }

            // Each button is as wide as its label; at large text the second moves to its own row. Labels never clip.
            @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
            androidx.compose.foundation.layout.FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(onClick = { camera("Point at the price label and say: add this to my trolley") },
                    modifier = Modifier.heightIn(min = PillHeight), shape = RoundedCornerShape(50), contentPadding = PillPadding) { Text("Scan an item") }
                PillButton(onClick = { camera("Hold your change in view and say: count my money") }) { Text("Check my change") }
            }

            // The items
            if (items.isEmpty()) {
                Text("The trolley is empty. Scan a price label, type an item below, or say “add milk, R33.89”.",
                    style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else ScreenCard(Modifier.fillMaxWidth(), padded = false) {
                Grocery.lines(items).forEachIndexed { i, line ->
                    if (i > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                            Text((if (line.qty > 1) "${line.name} × ${line.qty}" else line.name), style = MaterialTheme.typography.bodyLarge)
                            if (line.qty > 1) Text("${SaFirst.rand(line.cents)} each", style = MaterialTheme.typography.bodySmall, textAlign = androidx.compose.ui.text.style.TextAlign.Start, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(SaFirst.rand(line.total), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                        IconButton(onClick = { save(Grocery.removeOne(items, line)) }) {
                            Icon(Icons.Default.RemoveCircleOutline, contentDescription = "Take one ${line.name} off")
                        }
                    }
                }
            }

            // Add by hand
            ScreenCard(Modifier.fillMaxWidth()) {
                Text("Add an item", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(name, { name = it.take(40) }, label = { Text("Item") }, singleLine = true, modifier = Modifier.weight(1.4f))
                    OutlinedTextField(price, { price = it.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(9) }, label = { Text("Price (R)") },
                        singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                }
                val cents = parseRand(price)
                Button(
                    onClick = { save(items + Grocery.Item(name.trim().ifBlank { "item" }, cents!!)); name = ""; price = "" },
                    enabled = cents != null, modifier = Modifier.fillMaxWidth().heightIn(min = MainActionHeight),
                ) { Text("Add to trolley") }
            }

            if (items.isNotEmpty() || budget > 0) TextButton(onClick = { confirmClear = true }, modifier = Modifier.fillMaxWidth()) { Text("Start a new shop") }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (editBudget) {
        var text by remember { mutableStateOf(if (budget > 0) "%d".format(budget / 100) else "") }
        AlertDialog(
            onDismissRequest = { editBudget = false },
            title = { Text("Budget for this shop") },
            text = {
                OutlinedTextField(text, { text = it.filter { c -> c.isDigit() || c == '.' || c == ',' }.take(9) }, label = { Text("Rand") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            },
            confirmButton = {
                TextButton(onClick = {
                    val c = parseRand(text) ?: 0L
                    Grocery.setBudget(context, c); budget = c; editBudget = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editBudget = false }) { Text("Cancel") } },
        )
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Start a new shop?") },
            text = { Text("This empties the trolley (${items.size} items, ${SaFirst.rand(total)}) and clears the budget.") },
            confirmButton = { TextButton(onClick = { save(emptyList()); Grocery.setBudget(context, 0); budget = 0; confirmClear = false }) { Text("Empty it") } },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Keep it") } },
        )
    }
}

/** "33.89", "33,89" or "34" → cents; null when it isn't a price between R0.01 and R100 000. */
internal fun parseRand(text: String): Long? {
    val v = text.trim().replace(',', '.').toDoubleOrNull() ?: return null
    val cents = Math.round(v * 100)
    return cents.takeIf { it in 1..10_000_000 }
}
