package com.diorama.app.scene

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IslandLayoutTest {
    @Test
    fun zoomIsClampedAndSafe() {
        assertEquals(IslandLayout.MIN_ZOOM, IslandLayout.clampZoom(0.01f), 1e-6f)
        assertEquals(IslandLayout.MAX_ZOOM, IslandLayout.clampZoom(100f), 1e-6f)
        assertEquals(1f, IslandLayout.clampZoom(Float.NaN), 1e-6f)
    }

    @Test
    fun atZoomOneItIsATableSizedHologramWithItsRockAndBeam() {
        assertEquals(IslandLayout.TABLE_HEIGHT, IslandLayout.surfaceHeight(1f), 1e-6f)
        val d = IslandLayout.diameterAt(1f)
        assertTrue("diameter $d", d in 0.6f..1.0f)
        assertTrue(IslandLayout.undersideVisible(1f))
        assertTrue(IslandLayout.beamLength(1f) > 0.3f)
        assertFalse(IslandLayout.userInside(1f))
    }

    @Test
    fun itStaysAtTableHeightWhileTheRockClearsTheFloor() {
        val z = IslandLayout.SINK_START_ZOOM
        assertEquals(IslandLayout.TABLE_HEIGHT, IslandLayout.surfaceHeight(z), 1e-6f)
        assertTrue(IslandLayout.rockTipHeight(z) > 0.05f)
    }

    @Test
    fun surfaceSinksMonotonicallyToTheFloor() {
        var last = Float.MAX_VALUE
        var z = IslandLayout.MIN_ZOOM
        while (z <= IslandLayout.MAX_ZOOM) {
            val h = IslandLayout.surfaceHeight(z)
            assertTrue("height rose at zoom $z", h <= last + 1e-6f)
            last = h
            z += 0.1f
        }
        assertEquals(IslandLayout.FLOOR_HEIGHT, IslandLayout.surfaceHeight(IslandLayout.WALK_IN_ZOOM), 1e-6f)
    }

    @Test
    fun walkInZoomPutsTheUserInsideWithTheUndersideHidden() {
        val z = IslandLayout.WALK_IN_ZOOM
        assertTrue(IslandLayout.userInside(z))
        assertFalse(IslandLayout.undersideVisible(z))
        assertEquals(0f, IslandLayout.beamLength(z), 1e-6f)
    }

    @Test
    fun rockNeverShowsBelowTheFloor() {
        var z = IslandLayout.MIN_ZOOM
        while (z <= IslandLayout.MAX_ZOOM) {
            if (IslandLayout.undersideVisible(z)) assertTrue(IslandLayout.rockTipHeight(z) > 0f)
            z += 0.05f
        }
    }

    @Test
    fun theIslandFacesTheUser() {
        // Straight ahead of the user (-Z): not turned, its front (+Z) already points at the user.
        assertEquals(0f, IslandLayout.CENTER_X, 1e-6f)
        assertTrue(IslandLayout.CENTER_Z < 0f)
        assertEquals(0f, IslandLayout.FACING_YAW, 1e-4f)
    }

    @Test
    fun yawWraps() {
        assertEquals(315f, IslandLayout.wrapYaw(-45f), 1e-4f)
        assertEquals(10f, IslandLayout.wrapYaw(370f), 1e-4f)
        assertEquals(0f, IslandLayout.wrapYaw(Float.POSITIVE_INFINITY), 1e-6f)
    }
}
