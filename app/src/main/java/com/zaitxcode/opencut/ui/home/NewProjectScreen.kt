package com.zaitxcode.opencut.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.zaitxcode.opencut.OpenCutApp
import com.zaitxcode.opencut.core.editor.createAvessoProject
import com.zaitxcode.opencut.core.editor.projectFrameRates
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
internal fun NewProjectScreen(onBack: () -> Unit, onCreated: (String) -> Unit) {
    val store = (LocalContext.current.applicationContext as OpenCutApp).projectStore
    val scope = rememberCoroutineScope()
    val ratios = listOf("9:16", "16:9", "1:1", "4:5", "21:9", "Personalizar")
    var name by rememberSaveable { mutableStateOf("Sem título") }
    var ratio by rememberSaveable { mutableStateOf("9:16") }
    var shortSide by rememberSaveable { mutableIntStateOf(1080) }
    var width by rememberSaveable { mutableStateOf("1080") }
    var height by rememberSaveable { mutableStateOf("1920") }
    var fps by rememberSaveable { mutableIntStateOf(30) }
    var saving by remember { mutableStateOf(false) }
    var saveFailed by remember { mutableStateOf(false) }
    val w = width.toIntOrNull() ?: 0
    val h = height.toIntOrNull() ?: 0
    val validSize = w in 2..8192 && h in 2..8192 && w % 2 == 0 && h % 2 == 0

    fun applyPreset() {
        val (x, y) = ratio.split(':').map(String::toInt)
        val scale = shortSide.toDouble() / minOf(x, y)
        width = ((x * scale / 2).roundToInt() * 2).toString()
        height = ((y * scale / 2).roundToInt() * 2).toString()
    }

    BackHandler { if (!saving) onBack() }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TextButton(onClick = onBack, enabled = !saving) { Text("Voltar") }
        Text("Novo projeto", style = MaterialTheme.typography.headlineSmall)
        Text("Toda ideia começa em algum lugar.")
        OutlinedTextField(name, { name = it }, label = { Text("Nome") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        if (validSize) {
            Box(Modifier.fillMaxWidth().height(144.dp), contentAlignment = Alignment.Center) {
                val previewRatio = w.toFloat() / h
                val modifier = if (previewRatio >= 1) Modifier.width(216.dp).aspectRatio(previewRatio)
                    else Modifier.height(132.dp).aspectRatio(previewRatio, matchHeightConstraintsFirst = true)
                Box(modifier.border(1.dp, MaterialTheme.colorScheme.primary), contentAlignment = Alignment.Center) {
                    Text("+", color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        OptionRow(ratios, ratio, label = { it }) {
            ratio = it
            if (ratio != "Personalizar") applyPreset()
        }
        if (ratio == "Personalizar") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val numeric = KeyboardOptions(keyboardType = KeyboardType.Number)
                OutlinedTextField(width, { width = it }, label = { Text("Largura (px)") }, keyboardOptions = numeric, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(height, { height = it }, label = { Text("Altura (px)") }, keyboardOptions = numeric, singleLine = true, modifier = Modifier.weight(1f))
            }
            TextButton(onClick = { val previousWidth = width; width = height; height = previousWidth }) { Text("Inverter largura e altura") }
        } else {
            OptionRow(listOf(720, 1080, 1440, 2160), shortSide, label = { if (it == 2160) "4K" else "${it}p" }) {
                shortSide = it
                applyPreset()
            }
        }
        OptionRow(projectFrameRates, fps, label = { "$it fps" }) { fps = it }
        if (validSize) Text("$w × $h px · $fps fps")
        else Text("Use dimensões pares entre 2 e 8192 px.", color = MaterialTheme.colorScheme.error)
        if (saveFailed) Text("Não foi possível salvar o projeto.", color = MaterialTheme.colorScheme.error)
        Button(
            onClick = {
                val project = createAvessoProject(name, w, h, fps) ?: return@Button
                saving = true
                saveFailed = false
                scope.launch {
                    if (store.writeProject(project)) onCreated(project.id) else saveFailed = true
                    saving = false
                }
            },
            enabled = validSize && !saving,
            shape = RoundedCornerShape(4.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
        ) { Text(if (saving) "Salvando…" else "Criar projeto") }
    }
}

@Composable
private fun <T> OptionRow(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            FilterChip(selected = option == selected, onClick = { onSelect(option) }, label = { Text(label(option)) })
        }
    }
}
