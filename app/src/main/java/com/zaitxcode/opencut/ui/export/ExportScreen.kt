package com.zaitxcode.opencut.ui.export

import android.content.Intent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.zaitxcode.opencut.OpenCutApp
import com.zaitxcode.opencut.core.editor.projectFrameRates
import com.zaitxcode.opencut.core.export.DuckSelection
import com.zaitxcode.opencut.core.model.TrackType
import com.zaitxcode.opencut.core.export.ExportEngine
import com.zaitxcode.opencut.core.export.ExportPreset
import com.zaitxcode.opencut.core.export.ExportProgress
import com.zaitxcode.opencut.core.export.projectExportSettings
import com.zaitxcode.opencut.core.model.Project
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import androidx.compose.ui.res.stringResource
import com.zaitxcode.opencut.R

/**
 * The export screen.
 *
 * The user picks a resolution and a frame rate, then the project is rendered into an
 * MP4 file with the same pipeline that powers the preview.
 */
@Composable
fun ExportScreen(
    projectId: String,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val app = context.applicationContext as OpenCutApp
    val scope = rememberCoroutineScope()

    var project by remember(projectId) { mutableStateOf<Project?>(null) }
    var resolution by rememberSaveable(projectId) { mutableStateOf<ExportPreset?>(null) }
    var frameRate by rememberSaveable(projectId) { mutableStateOf<Int?>(null) }
    var duckEnabled by rememberSaveable(projectId) { mutableStateOf(false) }
    var voiceId by rememberSaveable(projectId) { mutableStateOf<String?>(null) }
    var musicId by rememberSaveable(projectId) { mutableStateOf<String?>(null) }
    var running by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0) }
    var stage by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<File?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(projectId) {
        project = app.projectStore.readProject(projectId)
        if (project == null) error = "Projeto não encontrado."
    }
    val settings = project?.let { projectExportSettings(it, resolution, frameRate) }

    val audioClips = project?.let { current ->
        current.tracks.filter { it.type == TrackType.AUDIO && !it.muted }.flatMap { track ->
            track.segments.filter { !it.muted && !current.materials.find(it.materialId)?.path.isNullOrBlank() }
        }
    }.orEmpty()
    val selection = if (duckEnabled && voiceId != musicId &&
        audioClips.any { it.id == voiceId } && audioClips.any { it.id == musicId })
        DuckSelection(requireNotNull(voiceId), requireNotNull(musicId)) else null

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(onClick = onBack) { Text(stringResource(R.string.editor_back)) }
                Spacer(Modifier.height(1.dp))
                Text(
                    text = stringResource(R.string.export_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(start = 16.dp),
                )
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
        ) {
            Text(
                text = stringResource(R.string.export_resolution),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = resolution == null,
                    onClick = { resolution = null },
                    enabled = project != null && !running,
                    label = { Text("Original") },
                )
                ExportPreset.entries.forEach { option ->
                    FilterChip(
                        selected = resolution == option,
                        onClick = { resolution = option },
                        enabled = !running && project?.let { projectExportSettings(it, option) } != null,
                        label = { Text(option.label) },
                    )
                }
            }

            Text(
                text = stringResource(R.string.export_frame_rate),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 20.dp),
            )
            Row(
                modifier = Modifier.padding(top = 8.dp).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                projectFrameRates.forEach { option ->
                    FilterChip(
                        selected = settings?.frameRate == option,
                        onClick = { frameRate = option },
                        enabled = project != null && !running,
                        label = { Text(stringResource(R.string.export_frame_rate_value, option)) },
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            FilterChip(selected = duckEnabled, onClick = { duckEnabled = !duckEnabled },
                enabled = !running, label = { Text("Ducking na exportação") })
            if (duckEnabled) {
                Text("Voz (clipe que controla o ganho)")
                audioClips.forEachIndexed { index, clip ->
                    val name = project?.materials?.find(clip.materialId)?.name.orEmpty()
                    val label = "${index + 1}. $name · ${clip.target.start / 1000} ms"
                    FilterChip(selected = voiceId == clip.id, enabled = !running && musicId != clip.id,
                        onClick = { voiceId = if (voiceId == clip.id) null else clip.id }, label = { Text(label) })
                }
                Text("Música (clipe atenuado)")
                audioClips.forEachIndexed { index, clip ->
                    val name = project?.materials?.find(clip.materialId)?.name.orEmpty()
                    val label = "${index + 1}. $name · ${clip.target.start / 1000} ms"
                    FilterChip(selected = musicId == clip.id, enabled = !running && voiceId != clip.id,
                        onClick = { musicId = if (musicId == clip.id) null else clip.id }, label = { Text(label) })
                }
                if (selection == null) Text("Selecione dois clipes de áudio distintos.")
            }
            Spacer(Modifier.height(28.dp))

            if (settings != null) {
                Text("${settings.width} × ${settings.height} · ${settings.frameRate} fps")
            } else if (project != null) {
                Text("Dimensões incompatíveis com a exportação.", color = MaterialTheme.colorScheme.error)
            }

            if (running) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.height(24.dp))
                    Text(
                        text = " $stage",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Spacer(Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { progress / 100f },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            result?.let { file ->
                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.export_saved, file.name),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = {
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${app.packageName}.fileprovider",
                        file,
                    )
                    val intent = Intent(Intent.ACTION_VIEW)
                        .setDataAndType(uri, "video/mp4")
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    runCatching { context.startActivity(intent) }
                }) {
                    Text(stringResource(R.string.export_open))
                }
            }

            error?.let {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.export_failed) + ": $it",
                    style = MaterialTheme.typography.bodyMedium,
                    color = androidx.compose.ui.graphics.Color(0xFFFF6B6B),
                )
            }

            Spacer(Modifier.height(24.dp))

            Button(
                onClick = {
                    val current = project ?: return@Button
                    val currentSettings = settings ?: return@Button
                    running = true
                    progress = 0
                    stage = context.getString(R.string.export_opening)
                    error = null
                    result = null
                    scope.launch {
                        val outcome = withContext(Dispatchers.Default) {
                            runCatching { File.createTempFile("avesso_", ".mp4", app.projectStore.exportDir(context)) }
                                .fold(
                                    onSuccess = { output ->
                                        ExportEngine(context, ducking = selection).export(current, output, currentSettings) { report: ExportProgress ->
                                            progress = report.percent
                                            stage = report.stage
                                        }.onFailure { output.delete() }
                                    },
                                    onFailure = { Result.failure(it) },
                                )
                        }
                        running = false
                        outcome
                            .onSuccess { result = it }
                            .onFailure { error = it.message ?: it::class.java.simpleName }
                    }
                },
                enabled = settings != null && !running && (!duckEnabled || selection != null),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.export_start))
            }
        }
    }
}
