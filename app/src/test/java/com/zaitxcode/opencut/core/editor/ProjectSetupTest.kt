package com.zaitxcode.opencut.core.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProjectSetupTest {
    @Test fun createsPortraitDraftWithSelectedFrameRate() {
        val project = createAvessoProject("  ", 1080, 1920, 60)!!
        assertEquals("Sem título", project.name)
        assertEquals("9:16", project.canvas.ratio)
        assertEquals(60f, project.frameRate)
        assertEquals(0xFF141211.toInt(), project.canvas.backgroundColor)
    }

    @Test fun rejectsDimensionsIncompatibleWithEvenPixelSizes() {
        assertNull(createAvessoProject("Teste", 1079, 1920, 30))
        assertNull(createAvessoProject("Teste", 0, 1920, 30))
        assertNull(createAvessoProject("Teste", 1080, 1920, 12))
    }
}
