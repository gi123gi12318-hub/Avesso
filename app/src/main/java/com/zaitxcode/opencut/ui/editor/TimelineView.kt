package com.zaitxcode.opencut.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.FilterChip
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.zaitxcode.opencut.core.model.Material
import com.zaitxcode.opencut.core.model.MaterialKind
import com.zaitxcode.opencut.core.model.Project
import com.zaitxcode.opencut.core.model.Segment
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/** Height of a single track lane, in density independent pixels. */
private val TRACK_HEIGHT = 52.dp

/** Height of the time ruler above the tracks. */
private val RULER_HEIGHT = 22.dp

/** Minimum length of a clip after a trim. */
private const val MIN_CLIP_US = 100_000L

/**
 * The multitrack timeline.
 *
 * Lanes are drawn on a Canvas: the horizontal axis is time, the vertical axis is the
 * track order. Dragging the body of a clip moves it, dragging its edges trims it.
 */
@Composable
fun TimelineView(
    project: Project,
    playheadUs: Long,
    selectedSegmentId: String?,
    onSelect: (String) -> Unit,
    onSeek: (Long) -> Unit,
    onSplit: () -> Unit,
    onDelete: () -> Unit,
    onDuplicate: () -> Unit,
    onMoveSegment: (String, Long) -> Unit,
    onTrimSegment: (String, Long, Long) -> Unit,
    onToggleMarker: () -> Unit,
) {
    val density = LocalDensity.current
    val trackHeightPx = with(density) { TRACK_HEIGHT.toPx() }
    var zoom by rememberSaveable { mutableStateOf(120f) }
    var snapping by rememberSaveable { mutableStateOf(false) }
    var dragState by remember { mutableStateOf<DragState?>(null) }
    val pxPerSecond = with(density) { zoom.dp.toPx() }
    val edgeTolerance = with(density) { 10.dp.toPx() }
    val snapDistance = with(density) { 8.dp.toPx() }
    val viewport by rememberUpdatedState(playheadUs)
    val seek by rememberUpdatedState(onSeek)
    val select by rememberUpdatedState(onSelect)
    val move by rememberUpdatedState(onMoveSegment)
    val trim by rememberUpdatedState(onTrimSegment)
    val context = LocalContext.current.applicationContext
    val trackScroll = rememberScrollState()
    var canvasWidth by remember { mutableIntStateOf(0) }
    val materials = remember(project.materials) { project.materials.all.associateBy { it.id } }
    val visibleMedia by remember(project.tracks, materials, pxPerSecond, trackHeightPx, trackScroll) {
        derivedStateOf {
            val halfWidthUs = (canvasWidth * 500_000.0 / pxPerSecond).roundToLong()
            val center = viewport
            val firstTrack = (trackScroll.value / trackHeightPx).toInt()
            project.tracks.asSequence().drop(firstTrack).take(4)
                .flatMap { it.segments.asSequence() }
                .filter { it.target.end >= center - halfWidthUs && it.target.start <= center + halfWidthUs }
                .mapNotNull { timelineMediaKey(materials[it.materialId], it) }
                .distinct().take(VISIBLE_MEDIA_LIMIT).toList()
        }
    }
    val cache = remember(project.id) { TimelineMediaCache() }
    var media by remember(project.id) { mutableStateOf<Map<TimelineMediaKey, TimelineMediaSample?>>(emptyMap()) }
    LaunchedEffect(project.id, visibleMedia) {
        media = visibleMedia.filter { cache.containsKey(it) }.associateWith { cache[it] }
        for (key in visibleMedia) {
            if (!cache.containsKey(key)) {
                val sample = loadTimelineMedia(context, key)
                cache[key] = sample
                media = media + (key to sample)
            }
        }
    }

    fun timeDelta(pixels: Float) = (pixels * 1_000_000.0 / pxPerSecond).roundToLong()
    fun position(timeUs: Long, center: Float) =
        center + ((timeUs - playheadUs) * pxPerSecond / 1_000_000.0).toFloat()

    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            FilterChip(selected = snapping, onClick = { snapping = !snapping }, label = { Text("Ímã") })
            TextButton(onClick = { zoom = (zoom / 1.5f).coerceAtLeast(15f) }, enabled = zoom > 15f) { Text("− Zoom") }
            TextButton(onClick = { zoom = (zoom * 1.5f).coerceAtMost(480f) }, enabled = zoom < 480f) { Text("+ Zoom") }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onSplit, enabled = selectedSegmentId != null) {
                Icon(Icons.Default.ContentCut, contentDescription = "Dividir")
            }
            IconButton(onClick = onDuplicate, enabled = selectedSegmentId != null) {
                Icon(Icons.Default.ContentCopy, contentDescription = "Duplicar")
            }
            IconButton(onClick = onDelete, enabled = selectedSegmentId != null) {
                Icon(Icons.Default.Delete, contentDescription = "Excluir trecho")
            }
            val marked = playheadUs in project.markersUs
            IconButton(onClick = onToggleMarker, enabled = project.durationUs > 0) {
                Icon(
                    if (marked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                    contentDescription = if (marked) "Remover marcador" else "Adicionar marcador",
                )
            }
            Text(formatTimelineTime(playheadUs), style = MaterialTheme.typography.labelMedium)
        }

        Box(Modifier.fillMaxWidth()) {
            Column {
                Canvas(
                    Modifier.fillMaxWidth().height(RULER_HEIGHT)
                        .pointerInput(pxPerSecond) {
                            detectTapGestures { seek(viewport + timeDelta(it.x - size.width / 2f)) }
                        }
                        .pointerInput(pxPerSecond) {
                            var anchor = 0L
                            var distance = 0f
                            detectHorizontalDragGestures(
                                onDragStart = { anchor = viewport; distance = 0f },
                                onHorizontalDrag = { change, dx ->
                                    change.consume()
                                    distance += dx
                                    seek(anchor - timeDelta(distance))
                                },
                            )
                        },
                ) { drawRuler(playheadUs, project.durationUs, pxPerSecond, project.markersUs) }

                Box(Modifier.fillMaxWidth().heightIn(max = TRACK_HEIGHT * 3).verticalScroll(trackScroll)) {
                    Canvas(
                        Modifier.fillMaxWidth().height(TRACK_HEIGHT * project.tracks.size.coerceAtLeast(1))
                            .onSizeChanged { canvasWidth = it.width }
                            .pointerInput(project.tracks, pxPerSecond, edgeTolerance) {
                                detectTapGestures { offset ->
                                    val at = viewport + timeDelta(offset.x - size.width / 2f)
                                    val hit = hitTest(project, at, offset.y, timeDelta(edgeTolerance), trackHeightPx)
                                    if (hit == null) seek(at) else select(hit.segment.id)
                                }
                            }
                            .pointerInput(project.tracks, pxPerSecond, snapping, edgeTolerance, snapDistance, project.markersUs) {
                                var anchor = 0L
                                var distance = 0f
                                var hit: Hit? = null
                                var magnets = emptyList<Long>()
                                detectHorizontalDragGestures(
                                    onDragStart = { offset ->
                                        anchor = viewport
                                        distance = 0f
                                        val at = anchor + timeDelta(offset.x - size.width / 2f)
                                        val selected = hitTest(project, at, offset.y, timeDelta(edgeTolerance), trackHeightPx)
                                        hit = selected
                                        if (selected != null) {
                                            select(selected.segment.id)
                                            magnets = if (snapping) buildList {
                                                add(0L)
                                                add(anchor)
                                                addAll(project.markersUs.filter { it <= project.durationUs })
                                                project.tracks.forEach { track ->
                                                    track.segments.filter { it.id != selected.segment.id }.forEach {
                                                        add(it.target.start)
                                                        add(it.target.end)
                                                    }
                                                }
                                            } else emptyList()
                                        }
                                    },
                                    onHorizontalDrag = { change, dx ->
                                        change.consume()
                                        distance += dx
                                        val delta = timeDelta(distance)
                                        val selected = hit
                                        if (selected == null) {
                                            seek(anchor - delta)
                                        } else {
                                            val range = dragRange(selected, delta, magnets, timeDelta(snapDistance))
                                            dragState = DragState(selected.segment.id, range.first, range.second)
                                        }
                                    },
                                    onDragEnd = {
                                        val preview = dragState
                                        dragState = null
                                        if (preview != null) {
                                            if (hit?.mode == HitMode.MOVE) move(preview.segmentId, preview.startUs)
                                            else trim(preview.segmentId, preview.startUs, preview.durationUs)
                                        }
                                    },
                                    onDragCancel = { dragState = null },
                                )
                            },
                    ) {
                        drawTracks(project, materials, media, trackHeightPx, selectedSegmentId, dragState) {
                            position(it, size.width / 2f)
                        }
                    }
                }
            }
            Canvas(Modifier.matchParentSize()) {
                drawLine(Color.White, Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height), 1.dp.toPx())
            }
        }
    }
}

private data class DragState(val segmentId: String, val startUs: Long, val durationUs: Long)

private enum class HitMode { MOVE, LEFT, RIGHT }
private data class Hit(val segment: Segment, val mode: HitMode)

private fun hitTest(project: Project, timeUs: Long, y: Float, edgeUs: Long, trackHeightPx: Float): Hit? {
    val track = project.tracks.getOrNull((y / trackHeightPx).toInt()) ?: return null
    if (track.locked) return null
    val segment = track.segments.lastOrNull { timeUs in it.target.start..it.target.end } ?: return null
    val left = timeUs - segment.target.start
    val right = segment.target.end - timeUs
    val mode = when {
        left <= edgeUs && left <= right -> HitMode.LEFT
        right <= edgeUs -> HitMode.RIGHT
        else -> HitMode.MOVE
    }
    return Hit(segment, mode)
}

internal fun nearestSnap(value: Long, magnets: List<Long>, tolerance: Long): Long =
    magnets.minByOrNull { abs(it - value) }?.takeIf { abs(it - value) <= tolerance } ?: value

private fun dragRange(hit: Hit, delta: Long, magnets: List<Long>, tolerance: Long): Pair<Long, Long> {
    val original = hit.segment.target
    val minimum = minOf(original.duration, MIN_CLIP_US)
    return when (hit.mode) {
        HitMode.MOVE -> {
            val start = original.start + delta
            val end = original.end + delta
            val correction = sequenceOf(start, end).flatMap { edge ->
                magnets.asSequence().map { it - edge }
            }.filter { abs(it) <= tolerance }
                .minByOrNull { abs(it) } ?: 0L
            (start + correction).coerceAtLeast(0L) to original.duration
        }
        HitMode.LEFT -> {
            val start = nearestSnap(original.start + delta, magnets, tolerance).coerceIn(0L, original.end - minimum)
            start to (original.end - start)
        }
        HitMode.RIGHT -> original.start to
            (nearestSnap(original.end + delta, magnets, tolerance) - original.start).coerceAtLeast(minimum)
    }
}

private fun DrawScope.drawRuler(playheadUs: Long, durationUs: Long, pxPerSecond: Float, markers: List<Long>) {
    val halfVisibleUs = (size.width / 2 * 1_000_000.0 / pxPerSecond).roundToLong()
    val step = when {
        pxPerSecond >= 60f -> 1L
        pxPerSecond >= 30f -> 2L
        else -> 5L
    } * 1_000_000L
    var time = (playheadUs - halfVisibleUs).coerceAtLeast(0L) / step * step
    val end = minOf(durationUs.coerceAtLeast(5_000_000L), playheadUs + halfVisibleUs)
    while (time <= end) {
        val x = size.width / 2 + ((time - playheadUs) * pxPerSecond / 1_000_000.0).toFloat()
        drawLine(Color.White.copy(alpha = 0.36f), Offset(x, size.height - 10.dp.toPx()), Offset(x, size.height))
        time += step
    }
    markers.forEach { marker ->
        if (marker in 0..durationUs && kotlin.math.abs(marker - playheadUs) <= halfVisibleUs) {
            val x = size.width / 2 + ((marker - playheadUs) * pxPerSecond / 1_000_000.0).toFloat()
            drawCircle(Color(0xFFFF642E), 3.dp.toPx(), Offset(x, size.height / 2f))
        }
    }
}

/** Draws every track and its clips. */
private fun DrawScope.drawTracks(
    project: Project,
    materials: Map<String, Material>,
    media: Map<TimelineMediaKey, TimelineMediaSample?>,
    trackHeight: Float,
    selectedSegmentId: String?,
    dragState: DragState?,
    position: (Long) -> Float,
) {
    project.tracks.forEachIndexed { index, track ->
        val top = index * trackHeight
        drawRect(
            color = Color.White.copy(alpha = 0.03f),
            topLeft = Offset(0f, top),
            size = Size(size.width, trackHeight),
        )
        track.segments.forEach { segment ->
            val drag = dragState?.takeIf { it.segmentId == segment.id }
            val startUs = drag?.startUs ?: segment.target.start
            val durationUs = drag?.durationUs ?: segment.target.duration
            val left = position(startUs)
            val right = position(startUs + durationUs)
            if (right < 0 || left > size.width) return@forEach
            val width = (right - left).coerceAtLeast(6f)
            val material = materials[segment.materialId]
            val color = when {
                material?.kind == MaterialKind.AUDIO -> Color(0xFF65AE91)
                material?.kind == MaterialKind.TEXT -> Color(0xFF78523C)
                material?.kind == MaterialKind.STICKER -> Color(0xFF585074)
                else -> Color(0xFF393431)
            }
            val selected = segment.id == selectedSegmentId
            drawRoundRect(
                color = color.copy(alpha = if (selected) 1f else 0.75f),
                topLeft = Offset(left, top + 4f),
                size = Size(width, trackHeight - 8f),
                cornerRadius = CornerRadius(6f, 6f),
            )
            val sample = timelineMediaKey(material, segment)?.let(media::get)
            drawMediaSample(sample, segment, left, width, top + 6f, trackHeight - 12f)
            if (selected) {
                drawRoundRect(
                    color = Color(0xFFFF642E),
                    topLeft = Offset(left, top + 4f),
                    size = Size(width, trackHeight - 8f),
                    cornerRadius = CornerRadius(6f, 6f),
                    style = Stroke(width = 2f),
                )
                for (x in listOf(left, left + width)) {
                    drawLine(Color(0xFFFF642E), Offset(x, top + 8f), Offset(x, top + trackHeight - 8f), 4.dp.toPx())
                }
            }
        }
    }
}

private fun DrawScope.drawMediaSample(
    sample: TimelineMediaSample?,
    segment: Segment,
    left: Float,
    width: Float,
    top: Float,
    height: Float,
) {
    val visibleStart = maxOf(left + 2, 0f)
    val visibleEnd = minOf(left + width - 2, size.width)
    if (visibleEnd - visibleStart < 2f) return
    when (sample) {
        is TimelineMediaSample.Thumbnail -> {
            val image = sample.image
            val scale = minOf(height / image.height, (visibleEnd - visibleStart) / image.width)
            drawImage(
                image,
                dstOffset = IntOffset(visibleStart.roundToInt(), (top + (height - image.height * scale) / 2).roundToInt()),
                dstSize = IntSize(
                    (image.width * scale).roundToInt().coerceAtLeast(1),
                    (image.height * scale).roundToInt().coerceAtLeast(1),
                ),
            )
        }

        is TimelineMediaSample.Waveform -> {
            val source = segment.source
            if (source.duration <= 0L) return
            val center = top + height / 2
            clipRect(left = visibleStart, right = visibleEnd, top = top, bottom = top + height) {
                sample.peaks.forEachIndexed { index, peak ->
                    if (peak > 0f) {
                        val timeUs = (index + 0.5) * sample.durationUs / sample.peaks.size
                        val position = (timeUs - source.start) / source.duration
                        if (position in 0.0..1.0) {
                            val fraction = if (segment.reverse) 1.0 - position else position
                            val x = left + (fraction * width).toFloat()
                            if (x in visibleStart..visibleEnd) {
                                val halfBar = peak * height / 2
                                drawLine(Color(0xFF141211), Offset(x, center - halfBar), Offset(x, center + halfBar), 1.dp.toPx())
                            }
                        }
                    }
                }
            }
        }

        null -> Unit
    }
}

/** Formats microseconds as `m:ss.f`. */
fun formatTimelineTime(timeUs: Long): String {
    val totalSeconds = timeUs / 1_000_000f
    val minutes = (totalSeconds / 60).toInt()
    val seconds = totalSeconds % 60
    return "%d:%05.2f".format(minutes, seconds)
}
