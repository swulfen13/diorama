package com.diorama.app.scene

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimelineTest {

    private fun obj(id: String, x: Float, group: String? = null) =
        SceneObject(id = id, label = id, shape = Shape.BOX, size = listOf(0.01f, 0.01f, 0.01f),
            position = listOf(x, 0f), group = group)

    private val plan = ScenePlan(
        version = 1, title = "T",
        objects = listOf(obj("hull", 0f, "ship"), obj("mast", 0.01f, "ship"), obj("rock", -0.1f)),
        moments = listOf(
            Moment(title = "a", changes = mapOf("rock" to ObjectChange(visible = false))),
            Moment(title = "b", changes = mapOf("ship" to ObjectChange(offset = listOf(0.1f, 0.02f)))),
            Moment(title = "c", changes = mapOf("rock" to ObjectChange(visible = true))),
        ),
    )

    private val eps = 1e-6f

    @Test
    fun groupOffsetMovesEveryMember() {
        val b = Timeline.resolve(plan)[1]
        assertEquals(0.1f, b.getValue("hull").x, eps)
        assertEquals(0.11f, b.getValue("mast").x, eps)
        assertEquals(0.02f, b.getValue("mast").z, eps)
        assertEquals(-0.1f, b.getValue("rock").x, eps)
    }

    @Test
    fun changesPersistIntoLaterMoments() {
        val resolved = Timeline.resolve(plan)
        assertFalse(resolved[1].getValue("rock").visible)
        assertTrue(resolved[2].getValue("rock").visible)
        assertEquals(0.1f, resolved[2].getValue("hull").x, eps)
    }

    @Test
    fun positionsInterpolateBetweenMoments() {
        val mid = Timeline.stateAt(Timeline.resolve(plan), 0.5f)
        assertEquals(0.05f, mid.getValue("hull").x, eps)
        assertEquals(0.01f, mid.getValue("hull").z, eps)
    }

    @Test
    fun visibilitySwitchesAtHalfway() {
        val resolved = Timeline.resolve(plan)
        assertFalse(Timeline.stateAt(resolved, 1.49f).getValue("rock").visible)
        assertTrue(Timeline.stateAt(resolved, 1.5f).getValue("rock").visible)
    }

    @Test
    fun positionIsClampedToTheTimeline() {
        val resolved = Timeline.resolve(plan)
        assertEquals(Timeline.stateAt(resolved, 2f), Timeline.stateAt(resolved, 99f))
        assertEquals(Timeline.stateAt(resolved, 0f), Timeline.stateAt(resolved, -5f))
    }

    @Test
    fun planWithoutMomentsHasOneStaticState() {
        val static = plan.copy(moments = emptyList())
        val resolved = Timeline.resolve(static)
        assertEquals(1, resolved.size)
        assertEquals(0.01f, Timeline.stateAt(resolved, 3f).getValue("mast").x, eps)
    }

    @Test
    fun nearestMomentRounds() {
        assertEquals(1, Timeline.nearestMoment(3, 0.6f))
        assertEquals(2, Timeline.nearestMoment(3, 7f))
        assertEquals(0, Timeline.nearestMoment(0, 1f))
    }

    @Test
    fun unknownChangeTargetIsRejected() {
        val bad = plan.copy(moments = listOf(Moment(title = "x", changes = mapOf("ghost" to ObjectChange(visible = false)))))
        assertTrue(ScenePlanParser.validate(bad).single().contains("unknown object or group 'ghost'"))
    }

    @Test
    fun movingOffTheBaseIsRejected() {
        val bad = plan.copy(moments = listOf(Moment(title = "x", changes = mapOf("ship" to ObjectChange(offset = listOf(0.2f, 0f))))))
        assertTrue(ScenePlanParser.validate(bad).any { it.contains("moves off the base") })
    }
}
