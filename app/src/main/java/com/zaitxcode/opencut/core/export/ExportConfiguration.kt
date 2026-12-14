package com.zaitxcode.opencut.core.export

import com.zaitxcode.opencut.core.editor.projectFrameRates
import com.zaitxcode.opencut.core.model.Project
import kotlin.math.roundToInt

internal enum class ExportPreset(val label: String, val shortSide: Int, val bitRate: Int) {
    HD("720p", 720, 5_000_000),
    FULL_HD("1080p", 1080, 8_000_000),
    QHD("1440p", 1440, 12_000_000),
    UHD("4K", 2160, 24_000_000),
}

internal fun projectExportSettings(
    project: Project,
    preset: ExportPreset? = null,
    frameRate: Int? = null,
): ExportSettings? {
    val canvas = project.canvas
    if (canvas.width !in 2..8192 || canvas.height !in 2..8192) return null
    val scale = preset?.shortSide?.toDouble()?.div(minOf(canvas.width, canvas.height)) ?: 1.0
    val width = (canvas.width * scale / 2).roundToInt() * 2
    val height = (canvas.height * scale / 2).roundToInt() * 2
    if (width !in 2..8192 || height !in 2..8192) return null

    val projectFps = project.frameRate.takeIf(Float::isFinite)?.roundToInt()
    val fps = (frameRate ?: projectFps)?.takeIf { it in projectFrameRates } ?: 30
    return ExportSettings(
        width = width,
        height = height,
        frameRate = fps,
        bitRate = preset?.bitRate ?: ExportPreset.FULL_HD.bitRate,
    )
}
