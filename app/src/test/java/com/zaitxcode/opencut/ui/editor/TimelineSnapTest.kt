package com.zaitxcode.opencut.ui.editor

import org.junit.Assert.assertEquals
import org.junit.Test

class TimelineSnapTest {
    @Test
    fun snapsOnlyToTheNearestEdgeWithinTolerance() {
        assertEquals(100L, nearestSnap(96L, listOf(90L, 100L), 8L))
        assertEquals(70L, nearestSnap(70L, listOf(90L, 100L), 8L))
        assertEquals(96L, nearestSnap(96L, emptyList(), 8L))
    }
}
