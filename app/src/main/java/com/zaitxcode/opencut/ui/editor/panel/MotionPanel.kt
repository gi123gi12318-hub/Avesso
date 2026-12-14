package com.zaitxcode.opencut.ui.editor.panel

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zaitxcode.opencut.core.model.MotionEasing
import com.zaitxcode.opencut.core.model.MotionProperty
import com.zaitxcode.opencut.core.model.Project
import com.zaitxcode.opencut.core.model.Scale
import com.zaitxcode.opencut.core.model.Segment
import com.zaitxcode.opencut.core.model.Transform
import com.zaitxcode.opencut.ui.editor.EditorViewModel

@Composable
internal fun MotionPanel(project: Project, segment: Segment?, viewModel: EditorViewModel) {
    if (segment == null) {
        Text("Selecione uma camada para animar.", Modifier.padding(16.dp))
        return
    }
    LaunchedEffect(segment.id) { viewModel.setPlaying(false) }
    val playhead by viewModel.playheadUs.collectAsStateWithLifecycle()
    val time = playhead - segment.target.start
    val frames = project.keyframes.forLayer(segment.id)
    val frame = project.keyframes.evaluate(segment.id, time)
    val exact = frames.lastOrNull { it.timeOffsetUs == time }
    val previous = frames.filter { it.timeOffsetUs < time }.maxOfOrNull { it.timeOffsetUs }
    val next = frames.filter { it.timeOffsetUs > time }.minOfOrNull { it.timeOffsetUs }
    val canvas = project.canvas
    val pose = segment.clip.let { clip ->
        frame?.let { clip.copy(transform = it.position, scale = it.scale, rotation = it.rotation, alpha = it.alpha) } ?: clip
    }

    var x by remember(segment.id, time, pose, canvas.width) { mutableStateOf((pose.transform.x * canvas.width).toString()) }
    var y by remember(segment.id, time, pose, canvas.height) { mutableStateOf((pose.transform.y * canvas.height).toString()) }
    var scaleX by remember(segment.id, time, pose) { mutableStateOf((pose.scale.x * 100f).toString()) }
    var scaleY by remember(segment.id, time, pose) { mutableStateOf((pose.scale.y * 100f).toString()) }
    var rotation by remember(segment.id, time, pose) { mutableStateOf(pose.rotation.toString()) }
    var alpha by remember(segment.id, time, pose) { mutableStateOf((pose.alpha * 100f).toString()) }
    var sharedEasing by remember(segment.id, time, frame) {
        mutableStateOf(frame?.outgoingEasing ?: MotionEasing.LINEAR)
    }
    var property by remember(segment.id) { mutableStateOf<MotionProperty?>(null) }
    var propertyEasings by remember(segment.id, time, frame) {
        mutableStateOf(frame?.propertyEasings.orEmpty())
    }
    val easing = property?.let { propertyEasings[it] } ?: sharedEasing

    val values = listOf(x, y, scaleX, scaleY, rotation, alpha)
        .map { it.replace(',', '.').toFloatOrNull()?.takeIf(Float::isFinite) }
    val valid = values.all { it != null } &&
        (values[2] ?: 0f) in 1f..1000f && (values[3] ?: 0f) in 1f..1000f && (values[5] ?: -1f) in 0f..100f
    val canSave = valid && time in 0L..segment.target.duration && canvas.width > 0 && canvas.height > 0

    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Transformação e keyframes", style = MaterialTheme.typography.titleMedium)
        Row {
            TextButton(onClick = { previous?.let { viewModel.seek(segment.target.start + it) } }, enabled = previous != null) { Text("Anterior") }
            TextButton(onClick = { next?.let { viewModel.seek(segment.target.start + it) } }, enabled = next != null) { Text("Próximo") }
            TextButton(onClick = { exact?.let { viewModel.removeSelectedKeyframe(it.id) } }, enabled = exact != null) { Text("Remover") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MotionField("Posição X (px)", x, { x = it }, Modifier.weight(1f))
            MotionField("Posição Y (px)", y, { y = it }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MotionField("Escala X (%)", scaleX, { scaleX = it }, Modifier.weight(1f))
            MotionField("Escala Y (%)", scaleY, { scaleY = it }, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MotionField("Rotação (°)", rotation, { rotation = it }, Modifier.weight(1f))
            MotionField("Opacidade (%)", alpha, { alpha = it }, Modifier.weight(1f))
        }
        Text("Curva até o próximo keyframe", style = MaterialTheme.typography.labelLarge)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = property == null, onClick = { property = null }, label = { Text("Curva geral") })
            MotionProperty.entries.forEach { option ->
                FilterChip(selected = property == option, onClick = { property = option }, label = { Text(option.label) })
            }
        }
        EasingGraph(easing)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MotionEasing.entries.forEach { option ->
                FilterChip(selected = easing == option, onClick = {
                    val selectedProperty = property
                    if (selectedProperty == null) {
                        sharedEasing = option
                    } else {
                        propertyEasings = if (option == sharedEasing) propertyEasings - selectedProperty
                            else propertyEasings + (selectedProperty to option)
                    }
                }, label = { Text(option.label) })
            }
        }
        if (!valid) Text("Use números válidos, escala de 1 a 1000% e opacidade de 0 a 100%.", color = MaterialTheme.colorScheme.error)
        if (time !in 0L..segment.target.duration) Text("Posicione o cursor sobre o trecho.")
        Button(
            enabled = canSave,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val (px, py, sx, sy, degrees, opacity) = values.map { requireNotNull(it) }.let {
                    PoseValues(it[0], it[1], it[2], it[3], it[4], it[5])
                }
                viewModel.saveTransformKeyframe(
                    pose.copy(
                        transform = Transform(px / canvas.width, py / canvas.height),
                        scale = Scale(sx / 100f, sy / 100f),
                        rotation = degrees,
                        alpha = opacity / 100f,
                    ),
                    sharedEasing,
                    propertyEasings,
                )
            },
        ) { Text(if (exact == null) "Adicionar keyframe" else "Salvar keyframe") }
    }
}

private data class PoseValues(val x: Float, val y: Float, val sx: Float, val sy: Float, val rotation: Float, val alpha: Float)

@Composable
private fun MotionField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier) {
    OutlinedTextField(value, onChange, modifier = modifier, label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
}

private val MotionProperty.label: String
    get() = when (this) {
        MotionProperty.POSITION_X -> "Posição X"
        MotionProperty.POSITION_Y -> "Posição Y"
        MotionProperty.SCALE_X -> "Escala X"
        MotionProperty.SCALE_Y -> "Escala Y"
        MotionProperty.ROTATION -> "Rotação"
        MotionProperty.OPACITY -> "Opacidade"
    }

private val MotionEasing.label: String
    get() = when (this) {
        MotionEasing.LINEAR -> "Linear"
        MotionEasing.EASE_IN -> "Acelerar"
        MotionEasing.EASE_OUT -> "Desacelerar"
        MotionEasing.EASE_IN_OUT -> "Suave"
        MotionEasing.IMPACT -> "Impacto"
    }

@Composable
private fun EasingGraph(easing: MotionEasing) {
    val colors = MaterialTheme.colorScheme
    Canvas(
        Modifier.fillMaxWidth().height(112.dp).background(colors.background)
            .semantics { contentDescription = "Curva ${easing.label}" },
    ) {
        val inset = 8.dp.toPx()
        val span = size.width - inset * 2
        val rise = size.height - inset * 2
        val range = if (easing == MotionEasing.IMPACT) 1.3f else 1f
        fun point(t: Float) = Offset(inset + t * span, size.height - inset - easing.progress(t) / range * rise)
        repeat(5) { index ->
            val x = inset + span * index / 4f
            val y = inset + rise * index / 4f
            drawLine(colors.outline, Offset(x, inset), Offset(x, size.height - inset))
            drawLine(colors.outline, Offset(inset, y), Offset(size.width - inset, y))
        }
        val graph = Path().apply {
            for (step in 0..64) {
                val point = point(step / 64f)
                if (step == 0) moveTo(point.x, point.y) else lineTo(point.x, point.y)
            }
        }
        drawPath(graph, colors.onBackground, style = Stroke(2.dp.toPx()))
        drawCircle(colors.primary, 4.dp.toPx(), point(0f))
        drawCircle(colors.primary, 4.dp.toPx(), point(1f))
    }
}
