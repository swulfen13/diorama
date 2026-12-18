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

    @Test
    fun consoleStandsBetweenUserAndIslandBelowItsGround() {
        val c = IslandLayout.consolePose(1f)
        val distance = kotlin.math.hypot(c.x, c.z)
        assertTrue("console $distance m away", distance < IslandLayout.DISTANCE - IslandLayout.radiusAt(1f))
        assertTrue(distance > 0.3f)
        assertTrue(c.y < IslandLayout.surfaceHeight(1f))
        assertTrue(c.pitch < 0f)
        assertEquals(0f, c.yaw, 1e-3f)
    }

    @Test
    fun consoleStandsOnItsOwnWhenTheIslandSurroundsTheUser() {
        val c = IslandLayout.consolePose(IslandLayout.WALK_IN_ZOOM)
        assertEquals(IslandLayout.CONSOLE_NEAR_HEIGHT, c.y, 1e-5f)
        assertEquals(IslandLayout.CONSOLE_NEAR_DISTANCE, kotlin.math.hypot(c.x, c.z), 1e-4f)
    }

    @Test
    fun infoPanelGoesLeftOfTheIslandAtObjectHeight() {
        val a = IslandLayout.infoAnchor(1f, 0.05f, 1.5f, IslandLayout.CENTER_Z)
        assertTrue("left of the island", a.x < IslandLayout.CENTER_X - IslandLayout.radiusAt(1f))
        assertEquals(1.56f, a.y, 1e-4f)
        assertTrue("turned toward the user", a.yaw > 0f)
    }

    @Test
    fun infoPanelHeightIsClamped() {
        assertEquals(IslandLayout.INFO_MIN_HEIGHT, IslandLayout.infoAnchor(1f, 0f, 0.1f, -1f).y, 1e-5f)
        assertEquals(IslandLayout.INFO_MAX_HEIGHT, IslandLayout.infoAnchor(1f, 0f, 5f, -1f).y, 1e-5f)
    }

    @Test
    fun walkedInTheInfoPanelStaysNearTheObject() {
        val a = IslandLayout.infoAnchor(IslandLayout.WALK_IN_ZOOM, 1f, 0.5f, -2f)
        assertEquals(0.7f, a.x, 1e-4f)
        assertEquals(-2f, a.z, 1e-4f)
    }

    @Test
    fun movedConsoleFollowsTheHandAndFacesTheUser() {
        val start = IslandLayout.consolePose(1f)
        val moved = IslandLayout.movedConsole(start, 0.4f, 0.1f, 0f)
        assertEquals(start.x + 0.4f, moved.x, 1e-5f)
        assertEquals(start.y + 0.1f, moved.y, 1e-5f)
        assertEquals(start.z, moved.z, 1e-5f)
        assertEquals(start.pitch, moved.pitch, 1e-5f)
        // Moved to the right of the user, it turns (negative yaw) back toward them.
        assertEquals(IslandLayout.yawToUser(moved.x, moved.z), moved.yaw, 1e-4f)
        assertTrue(moved.yaw < start.yaw)
    }

    @Test
    fun movedConsoleStaysReachable() {
        val start = IslandLayout.consolePose(1f)
        assertEquals(IslandLayout.CONSOLE_MAX_HEIGHT, IslandLayout.movedConsole(start, 0f, 5f, 0f).y, 1e-5f)
        assertEquals(IslandLayout.CONSOLE_MIN_HEIGHT, IslandLayout.movedConsole(start, 0f, -5f, 0f).y, 1e-5f)
        val close = IslandLayout.movedConsole(start, -start.x, 0f, -start.z)
        assertEquals(IslandLayout.CONSOLE_MIN_DISTANCE, kotlin.math.hypot(close.x, close.z), 1e-4f)
    }

    @Test
    fun noWallsKeepsTheIslandStraightAhead() {
        assertEquals(IslandLayout.HOME, IslandLayout.clearSpot(emptyList()))
        // A wall far away does not move it either.
        assertEquals(IslandLayout.HOME, IslandLayout.clearSpot(listOf(IslandLayout.Wall(-3f, -3f, 3f, -3f))))
    }

    @Test
    fun wallAheadMovesTheIslandOutOfIt() {
        // The user faces a wall 1.2 m ahead that is only 2 m wide: the island at 1.1 m would stand in it.
        val wall = IslandLayout.Wall(-1f, -1.2f, 1f, -1.2f)
        assertFalse(IslandLayout.isClear(IslandLayout.HOME, listOf(wall)))
        val spot = IslandLayout.clearSpot(listOf(wall))
        assertTrue("$spot", IslandLayout.isClear(spot, listOf(wall)))
        assertTrue(IslandLayout.distanceToWall(spot.x, spot.z, wall) >= IslandLayout.radiusAt(1f) + IslandLayout.WALL_MARGIN)
        assertTrue("not behind the user: $spot", spot.z < 0.5f)
    }

    @Test
    fun wideWallAheadTurnsTheIslandToTheFreeSide() {
        // A long wall 0.9 m ahead and one 0.7 m to the left: the island goes to the right.
        val walls = listOf(IslandLayout.Wall(-5f, -0.9f, 5f, -0.9f), IslandLayout.Wall(-0.7f, -5f, -0.7f, 5f))
        val spot = IslandLayout.clearSpot(walls)
        assertTrue("$spot", IslandLayout.isClear(spot, walls))
        assertTrue("right of the user: $spot", spot.x > 0.5f)
    }

    @Test
    fun spotBehindAWallIsNotClear() {
        val wall = IslandLayout.Wall(-0.2f, -0.4f, 0.2f, -0.4f)
        assertTrue(IslandLayout.behindWall(0f, -1.1f, wall))
        assertFalse(IslandLayout.behindWall(1f, -1.1f, wall))
    }

    @Test
    fun consoleAndInfoFollowAMovedIsland() {
        val spot = IslandLayout.Spot(1.1f, 0f)
        val c = IslandLayout.consolePose(1f, spot)
        assertTrue("console between user and island: $c", c.x > 0f && c.x < 1.1f && kotlin.math.abs(c.z) < 1e-4f)
        assertEquals(-90f, spot.facingYaw, 1e-3f)
    }
}
