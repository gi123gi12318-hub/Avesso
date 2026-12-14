package com.zaitxcode.opencut.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.zaitxcode.opencut.core.model.Project
import com.zaitxcode.opencut.core.render.PreviewRenderer
import androidx.compose.ui.res.stringResource
import com.zaitxcode.opencut.R
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * The preview surface.
 *
 * [GlTextureView] renders the project with OpenGL. The renderer receives an
 * immutable snapshot of the project on every change, so the UI thread never blocks
 * on the GL thread.
 */
@Composable
fun PreviewPane(
    project: Project,
    playheadUs: Long,
    playing: Boolean,
    onTogglePlay: () -> Unit,
    onSeek: (Long) -> Unit,
    fullscreen: Boolean,
    onToggleFullscreen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val renderer = remember { PreviewRenderer(context) }
    val textureView = remember { GlTextureView(context, renderer) }

    DisposableEffect(Unit) {
        onDispose {
            textureView.release()
        }
    }

    // Reuse seek's existing pause semantics on backgrounding or leaving the Studio.
    // Do not key this effect on the playhead (which changes on every frame).
    val owner = LocalLifecycleOwner.current
    val latestPosition = rememberUpdatedState(playheadUs)
    val latestSeek = rememberUpdatedState(onSeek)
    DisposableEffect(owner) {
        // Pause even if the composition has not observed a recent play request yet.
        fun pauseTransport() = latestSeek.value(latestPosition.value)
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) pauseTransport()
        }
        owner.lifecycle.addObserver(observer)
        onDispose {
            owner.lifecycle.removeObserver(observer)
            pauseTransport()
        }
    }

    LaunchedEffect(project, playheadUs) {
        renderer.state = PreviewRenderer.buildState(project, playheadUs, emptyMap())
    }

    fun step(forward: Boolean) {
        if (playing) onTogglePlay()
        onSeek(stepPreviewFrame(playheadUs, project.durationUs, project.frameRate, forward))
    }

    Column(modifier) {
        Box(Modifier.weight(1f).fillMaxWidth().background(Color(0xFF080808))) {
            AndroidView(factory = { textureView }, modifier = Modifier.fillMaxSize())
        }
        Row(
            modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(
                    R.string.avesso_playback_time,
                    formatTimelineTime(playheadUs),
                    formatTimelineTime(project.durationUs),
                ),
                modifier = Modifier.weight(1f).padding(start = 8.dp, end = 4.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            IconButton(onClick = { step(forward = false) }, enabled = project.durationUs > 0) {
                Icon(Icons.Default.SkipPrevious, stringResource(R.string.avesso_previous_frame))
            }
            IconButton(onClick = onTogglePlay, enabled = project.durationUs > 0) {
                Icon(
                    imageVector = if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (playing) stringResource(R.string.editor_pause) else stringResource(R.string.editor_play),
                )
            }
            IconButton(onClick = { step(forward = true) }, enabled = project.durationUs > 0) {
                Icon(Icons.Default.SkipNext, stringResource(R.string.avesso_next_frame))
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                IconButton(onClick = onToggleFullscreen) {
                    Icon(
                        imageVector = if (fullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                        contentDescription = stringResource(
                            if (fullscreen) R.string.avesso_exit_fullscreen else R.string.avesso_enter_fullscreen,
                        ),
                    )
                }
            }
        }
    }
}

internal fun stepPreviewFrame(playheadUs: Long, durationUs: Long, frameRate: Float, forward: Boolean): Long {
    if (durationUs <= 0) return 0L
    val fps = frameRate.toDouble().takeIf { it > 0 && it <= 1_000_000 } ?: 30.0

    fun timestamp(index: Long) = (index * 1_000_000.0 / fps).toLong()

    fun frameAt(timeUs: Long): Long {
        val index = (timeUs * fps / 1_000_000).toLong()
        // Export truncates frame timestamps to whole microseconds.
        return if (timestamp(index + 1) <= timeUs) index + 1 else index
    }

    val time = playheadUs.coerceIn(0L, durationUs)
    val current = frameAt(time)
    val target = when {
        forward -> current + 1
        timestamp(current) == time -> current - 1
        else -> current
    }
    return timestamp(target.coerceIn(0L, frameAt(durationUs - 1)))
}
