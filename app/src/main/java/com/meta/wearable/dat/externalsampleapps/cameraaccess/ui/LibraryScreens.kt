package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import android.content.Intent
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.Documents
import com.meta.wearable.dat.externalsampleapps.cameraaccess.assist.PhotoGallery
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Your own documents to ask about by voice: import, list, delete. */
@Composable
fun DocumentsScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val docs by Documents.docs.collectAsStateWithLifecycle()
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var toDelete by remember { mutableStateOf<Documents.Doc?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true; message = "Reading…"
        scope.launch { message = withContext(Dispatchers.IO) { Documents.import(context, uri) }; busy = false }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        SubHeader("Your documents", onBack = onBack)
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                "Add manuals, recipes or guides, then ask about them by voice (“what does my geyser manual say about the reset button?”). They stay on this phone.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = { picker.launch(arrayOf("text/*", "application/pdf")) }, enabled = !busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(26.dp),
            ) { Text("Add a document (PDF or text)", fontWeight = FontWeight.Bold) }
            message?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            if (docs.isNotEmpty()) {
                ScreenCard(padded = false) {
                    docs.forEachIndexed { i, d ->
                        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f).padding(vertical = 12.dp)) {
                                Text(d.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
                                Text("${(d.chars / 1000).coerceAtLeast(1)} k characters", style = MaterialTheme.typography.bodySmall, textAlign = androidx.compose.ui.text.style.TextAlign.Start, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { toDelete = d }) { Icon(Icons.Default.Delete, contentDescription = "Delete ${d.name}") }
                        }
                        if (i < docs.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.background)
                    }
                }
            }
        }
    }

    toDelete?.let { d ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Delete “${d.name}”?") },
            text = { Text("It's removed from Ubuntu Vision. The original file isn't touched.") },
            confirmButton = { TextButton(onClick = { Documents.delete(d.id); toDelete = null }) { Text("Delete", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Cancel") } },
        )
    }
}

/** Photos taken with the Photo button: a grid, and a full view with share and delete. */
@Composable
fun GalleryScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val photos by PhotoGallery.photos.collectAsStateWithLifecycle()
    var open by remember { mutableStateOf<File?>(null) }
    var toDelete by remember { mutableStateOf<File?>(null) }
    BackHandler { if (open != null) open = null else onBack() }

    val current = open
    if (current != null) {
        val bmp = remember(current) { BitmapFactory.decodeFile(current.absolutePath) }
        Column(Modifier.fillMaxSize()) {
            SubHeader(SimpleDateFormat("EEE d MMM, HH:mm", Locale.getDefault()).format(Date(current.lastModified())), onBack = { open = null }) {
                IconButton(onClick = {
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", File(context.cacheDir, "images").apply { mkdirs() }.let { dir ->
                        File(dir, "gallery_share.jpg").also { current.copyTo(it, overwrite = true) }
                    })
                    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("image/jpeg").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), "Share photo"))
                }) { Icon(Icons.Default.Share, contentDescription = "Share") }
                IconButton(onClick = { toDelete = current }) { Icon(Icons.Default.Delete, contentDescription = "Delete photo") }
            }
            bmp?.let { Image(it.asImageBitmap(), contentDescription = "Photo", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(8.dp)) }
        }
    } else {
        Column(Modifier.fillMaxSize()) {
            SubHeader("Photos", onBack = onBack)
            if (photos.isEmpty()) {
                Text(
                    "No photos yet. Tap Photo on the camera screen.", style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp),
                )
            }
            LazyVerticalGrid(GridCells.Fixed(3), Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
                items(photos, key = { it.name }) { f ->
                    val thumb = remember(f) {
                        BitmapFactory.decodeFile(f.absolutePath, BitmapFactory.Options().apply { inSampleSize = 4 })
                    }
                    Box(
                        Modifier.padding(4.dp).aspectRatio(1f).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable(onClickLabel = "Open photo") { open = f },
                    ) { thumb?.let { Image(it.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()) } }
                }
            }
        }
    }

    toDelete?.let { f ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Delete this photo?") },
            text = { Text("It's removed from this phone. This can't be undone.") },
            confirmButton = { TextButton(onClick = { PhotoGallery.delete(f); toDelete = null; open = null }) { Text("Delete", color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Cancel") } },
        )
    }
}
