package com.zaitxcode.opencut.core.editor

import com.zaitxcode.opencut.core.model.Canvas

internal val projectFrameRates = listOf(24, 25, 30, 50, 60)

internal fun createAvessoProject(name: String, width: Int, height: Int, fps: Int) =
    if (width !in 2..8192 || height !in 2..8192 || width % 2 != 0 || height % 2 != 0 || fps !in projectFrameRates) {
        null
    } else {
        val divisor = gcd(width, height)
        newProject(
            name.trim().ifEmpty { "Sem título" },
            Canvas(width, height, "${width / divisor}:${height / divisor}", 0xFF141211.toInt()),
        ).copy(frameRate = fps.toFloat())
    }

private tailrec fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)
