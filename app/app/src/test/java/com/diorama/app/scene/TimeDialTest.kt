package com.diorama.app.scene

import org.junit.Assert.assertEquals
import org.junit.Test

class TimeDialTest {
    @Test
    fun angleSweepsWholeTimeline() {
        assertEquals(0f, TimeDial.angleFor(0f, 5), 1e-4f)
        assertEquals(135f, TimeDial.angleFor(2f, 5), 1e-4f)
        assertEquals(270f, TimeDial.angleFor(4f, 5), 1e-4f)
    }

    @Test
    fun turningMovesTimeAndClamps() {
        assertEquals(2f, TimeDial.turn(0f, 5, 135f), 1e-4f)
        assertEquals(4f, TimeDial.turn(3.5f, 5, 400f), 1e-4f)
        assertEquals(0f, TimeDial.turn(0.5f, 5, -90f), 1e-4f)
    }

    @Test
    fun singleMomentNeverMoves() {
        assertEquals(0f, TimeDial.turn(0f, 1, 90f), 1e-4f)
        assertEquals(0f, TimeDial.angleFor(0f, 1), 1e-4f)
    }

    @Test
    fun angleDeltaTakesShortWayAcrossWrap() {
        assertEquals(20f, TimeDial.angleDelta(170f, -170f), 1e-4f)
        assertEquals(-20f, TimeDial.angleDelta(-170f, 170f), 1e-4f)
        assertEquals(10f, TimeDial.angleDelta(5f, 15f), 1e-4f)
    }
}
