package com.example.ui.screens

import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.ui.PlayerView
import com.example.data.Episode
import com.example.ui.theme.OffTaskTheme
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class SourceInfo(val name: String, val durationMs: Long, val hasVideo: Boolean, val hasAudio: Boolean)

private fun parseSeconds(text: String): Long? {
    val n = text.trim().toDoubleOrNull() ?: return null
    if (!n.isFinite() || n < 0 || n > Long.MAX_VALUE / 1000.0) return null
    return kotlin.math.round(n * 1000).toLong()
}

private fun formatSeconds(ms: Long): String =
    String.format(Locale.US, "%.3f", ms / 1000.0).trimEnd('0').trimEnd('.')

private fun safeName(title: String): String =
    title.replace(Regex("[^a-zA-Z0-9_-]+"), "_").trim('_').take(80).ifBlank { "OFF_TASK" }

private fun clipItem(uri: Uri, start: Long, end: Long): MediaItem =
    MediaItem.Builder().setUri(uri)
        .setClippingConfiguration(MediaItem.ClippingConfiguration.Builder()
            .setStartPositionMs(start).setEndPositionMs(end).build())
        .build()

/**
 * A private, on-device editing workspace. The source is opened read-only;
 * rendered files are copied to a destination explicitly selected by the host.
 */
@OptIn(UnstableApi::class)
@Composable
fun StudioScreen(episodes: List<Episode>, onBusyChanged: (Boolean) -> Unit = {}) {
    val context = LocalContext.current
    val palette = OffTaskTheme.palette
    val scope = rememberCoroutineScope()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var sourceUri by rememberSaveable { mutableStateOf("") }
    var sourceRevision by rememberSaveable { mutableIntStateOf(0) }
    var rangesText by rememberSaveable { mutableStateOf("") }
    var startText by rememberSaveable { mutableStateOf("0") }
    var endText by rememberSaveable { mutableStateOf("") }
    var title by rememberSaveable { mutableStateOf("OFF TASK episode") }
    var associatedEpisode by rememberSaveable { mutableStateOf("") }
    var source by remember { mutableStateOf<SourceInfo?>(null) }
    var loading by remember { mutableStateOf(false) }
    var audioOnly by rememberSaveable { mutableStateOf(false) }
    var message by remember { mutableStateOf("Choose a recording to begin.") }
    var preview by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var transformer by remember { mutableStateOf<Transformer?>(null) }
    var workingFile by remember { mutableStateOf<File?>(null) }
    var resultFile by remember { mutableStateOf<File?>(null) }
    var progress by remember { mutableIntStateOf(0) }
    var saving by remember { mutableStateOf(false) }
    var active by remember { mutableStateOf(true) }
    val busy = transformer != null || saving
    LaunchedEffect(busy) { onBusyChanged(busy) }
    val player = remember { ExoPlayer.Builder(context).build() }

    DisposableEffect(player, lifecycle) {
        active = true
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) player.pause()
        }
        lifecycle.addObserver(observer)
        onDispose {
            active = false
            lifecycle.removeObserver(observer)
            player.release()
            transformer?.cancel()
            workingFile?.delete()
            resultFile?.delete()
            onBusyChanged(false)
        }
    }
    LaunchedEffect(preview) {
        player.stop()
        player.clearMediaItems()
        if (preview.isNotEmpty()) {
            player.setMediaItems(preview)
            player.prepare()
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && !busy) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            resultFile?.delete()
            resultFile = null
            preview = emptyList()
            source = null
            startText = "0"
            endText = ""
            rangesText = ""
            sourceUri = uri.toString()
            sourceRevision++
        }
    }

    LaunchedEffect(sourceUri, sourceRevision) {
        if (sourceUri.isBlank()) return@LaunchedEffect
        loading = true
        source = null
        message = "Reading recording..."
        try {
            val uri = Uri.parse(sourceUri)
            val info = withContext(Dispatchers.IO) {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, uri)
                    val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                        ?.toLongOrNull() ?: error("Recording duration is unavailable.")
                    val video = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO) == "yes"
                    val audio = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) == "yes"
                    require(duration > 0 && (video || audio)) { "No supported audio or video track." }
                    val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                        ?.use { if (it.moveToFirst()) it.getString(0) else null } ?: "Recording"
                    SourceInfo(name, duration, video, audio)
                } finally {
                    retriever.release()
                }
            }
            source = info
            if (endText.isBlank()) endText = formatSeconds(info.durationMs)
            if (!info.hasVideo) audioOnly = true
            if (!info.hasAudio) audioOnly = false
            preview = listOf(MediaItem.fromUri(uri))
            message = "Recording ready. Originals are not modified."
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            message = "Unable to open recording: " + (e.message ?: "Unsupported file.")
        } finally {
            loading = false
        }
    }

    val start = parseSeconds(startText)
    val end = parseSeconds(endText)
    val valid = source?.let { info ->
        start != null && end != null && start < end && end <= info.durationMs &&
            (if (audioOnly) info.hasAudio else info.hasVideo)
    } == true
    val ranges = rangesText.split(";").mapNotNull { entry ->
        val parts = entry.split(":")
        val a = parts.getOrNull(0)?.toLongOrNull()
        val b = parts.getOrNull(1)?.toLongOrNull()
        if (a != null && b != null) a to b else null
    }.sortedBy { it.first }
    val selectedRanges = if (ranges.isNotEmpty()) ranges else if (valid) listOf(start!! to end!!) else emptyList()
    val canRender = source?.let { info ->
        selectedRanges.isNotEmpty() && selectedRanges.all { (a,b) -> a >= 0 && a < b && b <= info.durationMs } &&
            selectedRanges.zipWithNext().all { (a,b) -> a.second <= b.first } &&
            (if (audioOnly) info.hasAudio else info.hasVideo)
    } == true
    val canAdd = valid && ranges.none { (a,b) -> start!! < b && end!! > a }

    LaunchedEffect(transformer) {
        val current = transformer ?: return@LaunchedEffect
        val holder = ProgressHolder()
        while (true) {
            if (current.getProgress(holder) == Transformer.PROGRESS_STATE_AVAILABLE) progress = holder.progress
            delay(250)
        }
    }

    fun saveCopy(destination: Uri?) {
        val file = resultFile ?: return
        if (destination == null) return
        saving = true
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val output = context.contentResolver.openOutputStream(destination, "wt")
                        ?: error("Cannot open selected destination.")
                    output.use { out -> file.inputStream().use { it.copyTo(out) } }
                }
                message = "Saved successfully. Review the exported file before publishing."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                message = "Save failed: " + (e.message ?: "Choose another destination.")
            } finally { saving = false }
        }
    }
    val saveVideo = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("video/mp4"), ::saveCopy)
    val saveAudio = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/mp4"), ::saveCopy)

    fun export() {
        if (!canRender || busy) return
        player.pause()
        val out = File(context.cacheDir, "offtask-studio-" + UUID.randomUUID() + (if (audioOnly) ".m4a" else ".mp4"))
        player.stop()
        player.clearMediaItems()
        preview = selectedRanges.map { (a,b) -> clipItem(Uri.parse(sourceUri), a,b) }
        resultFile?.delete()
        resultFile = null
        workingFile = out
        progress = 0
        message = "Rendering locally. Keep Studio open until finished."
        try {
            val edited = selectedRanges.map { (a,b) ->
                EditedMediaItem.Builder(clipItem(Uri.parse(sourceUri), a, b))
                    .setRemoveVideo(audioOnly).build()
            }
            val builder = Transformer.Builder(context).setAudioMimeType(MimeTypes.AUDIO_AAC)
            if (!audioOnly) builder.setVideoMimeType(MimeTypes.VIDEO_H264)
            val engine = builder.addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    if (!active) { out.delete(); return }
                    transformer = null
                    workingFile = null
                    if (out.exists() && out.length() > 0L) {
                        resultFile = out
                        progress = 100
                        message = "Export ready. Choose Save to keep your file."
                    } else {
                        message = "Export returned an empty file."
                        out.delete()
                    }
                }
                override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                    out.delete()
                    if (!active) return
                    transformer = null
                    workingFile = null
                    message = "Export failed: " + (exportException.message ?: "Device or format not supported.")
                }
            }).build()
            transformer = engine
            if (edited.size == 1) engine.start(edited.first(), out.absolutePath)
            else engine.start(Composition.Builder(EditedMediaItemSequence.Builder(edited).build()).build(), out.absolutePath)
        } catch (e: Exception) {
            transformer?.cancel()
            transformer = null
            workingFile = null
            out.delete()
            message = "Export could not start: " + (e.message ?: "Unknown error.")
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("OFF TASK STUDIO", style = MaterialTheme.typography.headlineMedium, color = palette.strongText)
        Text("OFF-TASK ON SUBJECT.", style = MaterialTheme.typography.labelLarge, color = palette.brandPrimary)
        Text("Import • preview • trim • export", color = palette.mutedText)
        Text("Local processing. No editing subscription, account or paid API required.", color = palette.mutedText)
        Card {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("1 / Episode", style = MaterialTheme.typography.titleLarge)
                var expanded by remember { mutableStateOf(false) }
                Box {
                    OutlinedButton(onClick = { expanded = true }, enabled = !busy) {
                        Text(episodes.firstOrNull { it.id == associatedEpisode }?.title ?: "Choose existing episode (optional)")
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        DropdownMenuItem(text = { Text("No linked episode") }, onClick = {
                            associatedEpisode = ""; expanded = false
                        })
                        episodes.forEach { episode ->
                            DropdownMenuItem(text = { Text(episode.title.ifBlank { "Untitled" }) }, onClick = {
                                associatedEpisode = episode.id
                                title = episode.title
                                expanded = false
                            })
                        }
                    }
                }
                OutlinedTextField(title, { title = it }, label = { Text("Export file name") },
                    enabled = !busy, singleLine = true, modifier = Modifier.fillMaxWidth())
                Button(onClick = { picker.launch(arrayOf("video/*", "audio/*")) }, enabled = !busy && !loading) {
                    Text("Import recording")
                }
                source?.let { Text(it.name + " • " + formatSeconds(it.durationMs) + " seconds") }
                if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        }
        if (source != null) {
            Card {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("2 / Preview and trim", style = MaterialTheme.typography.titleLarge)
                    AndroidView(factory = { ctx -> PlayerView(ctx).apply { this.player = player } },
                        update = { it.player = player },
                        modifier = Modifier.fillMaxWidth().height(220.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(startText, { startText = it }, label = { Text("Start (seconds)") },
                            singleLine = true, enabled = !busy, modifier = Modifier.weight(1f))
                        OutlinedTextField(endText, { endText = it }, label = { Text("End (seconds)") },
                            singleLine = true, enabled = !busy, modifier = Modifier.weight(1f))
                    }
                    if (!valid) Text("Enter a valid range within the recording.", color = palette.errorText)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            preview = listOf(clipItem(Uri.parse(sourceUri), start!!, end!!))
                        }, enabled = valid && !busy) { Text("Preview trim") }
                        TextButton(onClick = {
                            startText = "0"; endText = formatSeconds(source!!.durationMs)
                            preview = listOf(MediaItem.fromUri(Uri.parse(sourceUri)))
                        }, enabled = !busy) { Text("Reset") }
                    }
                    if (valid) Text("Selected duration: " + formatSeconds(end!! - start!!) + " seconds")
                    HorizontalDivider()
                    Text("Keep sections", style = MaterialTheme.typography.titleMedium)
                    Text("Add the portions you want to keep. Gaps between sections are removed. With no saved sections, the current trim is used.")
                    OutlinedButton(onClick = {
                        rangesText = (ranges + (start!! to end!!)).sortedBy { it.first }
                            .joinToString(";") { (a,b) -> "$a:$b" }
                    }, enabled = canAdd && !busy) { Text("Add keep section") }
                    ranges.forEachIndexed { index, (a,b) ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(formatSeconds(a) + " – " + formatSeconds(b) + " sec")
                            TextButton(onClick = {
                                rangesText = ranges.filterIndexed { i,_ -> i != index }.joinToString(";") { (x,y) -> "$x:$y" }
                            }, enabled = !busy) { Text("Remove") }
                        }
                    }
                    if (ranges.isNotEmpty()) {
                        Text("Edited length: " + formatSeconds(ranges.sumOf { it.second - it.first }) + " seconds")
                        OutlinedButton(onClick = {
                            preview = ranges.map { (a,b) -> clipItem(Uri.parse(sourceUri), a,b) }
                        }, enabled = canRender && !busy) { Text("Preview all sections") }
                    }
                }
            }
            Card {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("3 / Export", style = MaterialTheme.typography.titleLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !audioOnly, onClick = { audioOnly = false },
                            label = { Text("MP4 video") }, enabled = !busy && source?.hasVideo == true)
                        FilterChip(selected = audioOnly, onClick = { audioOnly = true },
                            label = { Text("M4A audio") }, enabled = !busy && source?.hasAudio == true)
                    }
                    Button(onClick = ::export, enabled = canRender && !busy) { Text("Render selection") }
                    if (transformer != null) {
                        if (progress > 0) LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth())
                        else LinearProgressIndicator(Modifier.fillMaxWidth())
                        TextButton(onClick = {
                            transformer?.cancel(); transformer = null; workingFile?.delete(); workingFile = null
                            message = "Export cancelled. Original recording unchanged."
                        }) { Text("Cancel export") }
                    }
                    resultFile?.let { file ->
                        Text("Rendered: " + String.format(Locale.US, "%.1f MB", file.length() / 1048576.0))
                        OutlinedButton(onClick = { preview = listOf(MediaItem.fromUri(Uri.fromFile(file))) }, enabled = !busy) { Text("Review rendered file in player") }
                        Button(onClick = {
                            if (file.extension == "m4a") saveAudio.launch(safeName(title) + ".m4a")
                            else saveVideo.launch(safeName(title) + ".mp4")
                        }, enabled = !busy) { Text("Save exported file") }
                        Text("Save before leaving Studio. Temporary exports are discarded when you exit.")
                    }
                }
            }
        }
        Text(message, color = palette.strongText, style = MaterialTheme.typography.bodyMedium)
        HorizontalDivider()
        Text("4 / Publish after crew review", style = MaterialTheme.typography.titleLarge)
        Text("Save the finished file, review the entire export, then upload it directly. Publishing is manual; Studio never posts on your behalf.")
        val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
        OutlinedButton(onClick = { runCatching { uriHandler.openUri("https://creators.spotify.com/") } }) { Text("Open Spotify for Creators") }
        OutlinedButton(onClick = { runCatching { uriHandler.openUri("https://studio.youtube.com/") } }) { Text("Open YouTube Studio") }
        Text("This release supports a single imported recording with multiple keep sections. Multitrack editing, transcription, camera switching, and automatic cleanup are not included.", color = palette.mutedText)
    }
}
