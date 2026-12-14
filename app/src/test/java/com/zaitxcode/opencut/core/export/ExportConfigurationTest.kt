package com.zaitxcode.opencut.core.export

import com.zaitxcode.opencut.core.editor.newProject
import com.zaitxcode.opencut.core.model.Canvas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExportConfigurationTest {
    @Test
    fun defaultsToProjectDimensionsAndFrameRate() {
        val project = newProject("Avesso", Canvas(2048, 1152, "16:9")).copy(frameRate = 25f)

        val settings = projectExportSettings(project)

        assertEquals(2048, settings?.width)
        assertEquals(1152, settings?.height)
        assertEquals(25, settings?.frameRate)
    }

    @Test
    fun presetsScaleTheShortEdgeInEitherOrientation() {
        val landscape = newProject("Paisagem", Canvas(1920, 1080, "16:9"))
        val portrait = newProject("Retrato", Canvas(1080, 1920, "9:16"))

        val landscapeSettings = projectExportSettings(landscape, ExportPreset.HD, 50)
        val portraitSettings = projectExportSettings(portrait, ExportPreset.HD, 50)

        assertEquals(1280, landscapeSettings?.width)
        assertEquals(720, landscapeSettings?.height)
        assertEquals(720, portraitSettings?.width)
        assertEquals(1280, portraitSettings?.height)
        assertEquals(50, landscapeSettings?.frameRate)
    }

    @Test
    fun presetsRejectOversizedOutputForVeryWideCanvas() {
        val project = newProject("Panorama", Canvas(4000, 400, "10:1"))

        assertNull(projectExportSettings(project, ExportPreset.UHD))
    }
}
