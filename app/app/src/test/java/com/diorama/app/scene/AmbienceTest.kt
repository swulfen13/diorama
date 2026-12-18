package com.diorama.app.scene

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AmbienceTest {

    private val eps = 1e-5f

    private fun planWithMoments(moments: String) = """
        { "version": 1, "title": "T",
          "objects": [ { "id": "a", "label": "A", "size": [0.1, 0.1, 0.1] } ],
          "moments": [ $moments ] }
    """.trimIndent()

    private fun parse(text: String) = ScenePlanParser.parse(text)

    @Test
    fun ambienceDefaultsToDay() {
        val result = parse(planWithMoments("""{ "title": "m1" }, { "title": "m2" }"""))
        val plan = (result as ScenePlanResult.Valid).plan
        assertEquals("day", plan.moments[0].ambience)
        assertEquals(Ambience.DAY.look, Ambience.lookAt(plan.moments, 0.5f))
    }

    @Test
    fun knownAmbiencesParse() {
        val moments = Ambience.ids.joinToString { """{ "title": "$it", "ambience": "$it" }""" }
        val result = parse(planWithMoments(moments))
        assertTrue("Expected valid, got $result", result is ScenePlanResult.Valid)
        val plan = (result as ScenePlanResult.Valid).plan
        assertEquals(Ambience.ids, plan.moments.map { it.ambience })
    }

    @Test
    fun unknownAmbienceIsAParserError() {
        val result = parse(planWithMoments("""{ "title": "m1", "ambience": "sunset" }"""))
        val errors = (result as ScenePlanResult.Invalid).errors
        assertTrue(errors.toString(), errors.any { "unknown ambience 'sunset'" in it })
    }

    private fun moments(vararg ids: String) = ids.map { Moment(title = it, ambience = it) }

    @Test
    fun lookAtMomentsIsThatAmbience() {
        val m = moments("day", "night", "ash")
        assertEquals(Ambience.DAY.look, Ambience.lookAt(m, 0f))
        assertEquals(Ambience.NIGHT.look, Ambience.lookAt(m, 1f))
        assertEquals(Ambience.ASH.look, Ambience.lookAt(m, 2f))
    }

    @Test
    fun lookBlendsBetweenNeighbours() {
        val m = moments("day", "storm")
        val half = Ambience.lookAt(m, 0.5f)
        val day = Ambience.DAY.look
        val storm = Ambience.STORM.look
        assertEquals(0.5f, half.rain, eps)
        assertEquals((day.sunVisibility + storm.sunVisibility) / 2f, half.sunVisibility, eps)
        assertEquals((day.tint.g + storm.tint.g) / 2f, half.tint.g, eps)
        assertEquals((day.skyTop.b + storm.skyTop.b) / 2f, half.skyTop.b, eps)
        assertEquals((day.hazeAmount + storm.hazeAmount) / 2f, half.hazeAmount, eps)
    }

    @Test
    fun lookIsClampedOutsideTheTimeline() {
        val m = moments("dusk", "night")
        assertEquals(Ambience.DUSK.look, Ambience.lookAt(m, -3f))
        assertEquals(Ambience.NIGHT.look, Ambience.lookAt(m, 9f))
        assertEquals(Ambience.DAY.look, Ambience.lookAt(emptyList(), 1f))
    }

    @Test
    fun dayKeepsPlanColorsAndNightDarkens() {
        val c = Rgba(0.8f, 0.6f, 0.4f, 1f)
        assertEquals(c, Ambience.DAY.look.shade(c))
        val night = Ambience.NIGHT.look.shade(c)
        assertTrue("Night is darker", night.r + night.g + night.b < c.r + c.g + c.b)
        assertTrue("Night is bluer than red", night.b / night.r > c.b / c.r)
        assertEquals("Alpha is kept", 1f, night.a, eps)
    }

    @Test
    fun ashFallsOnlyInAshAndDarknessAndRainOnlyInStorm() {
        assertEquals(1f, Ambience.ASH.look.ash, eps)
        assertTrue(Ambience.DARKNESS.look.ash > 0f)
        assertEquals(1f, Ambience.STORM.look.rain, eps)
        Ambience.entries.filter { it != Ambience.ASH && it != Ambience.DARKNESS }.forEach { assertEquals(0f, it.look.ash, eps) }
        Ambience.entries.filter { it != Ambience.STORM }.forEach { assertEquals(0f, it.look.rain, eps) }
    }

    @Test
    fun bundledPlansUseAmbience() {
        listOf("mary_celeste", "pompeii").forEach { name ->
            val plan = (parse(File("src/main/assets/scenes/$name.json").readText()) as ScenePlanResult.Valid).plan
            assertTrue("$name: first moment is day", plan.moments.first().ambience == "day")
        }
        val pompeii = (parse(File("src/main/assets/scenes/pompeii.json").readText()) as ScenePlanResult.Valid).plan
        assertTrue("Pompeii gets ash", pompeii.moments.any { it.ambience == "ash" })
        assertEquals("Rediscovery in daylight", "day", pompeii.moments.last().ambience)
    }
}
