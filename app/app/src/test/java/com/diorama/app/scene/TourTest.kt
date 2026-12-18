package com.diorama.app.scene

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TourTest {

    private fun valid(text: String): ScenePlan {
        val result = ScenePlanParser.parse(text)
        assertTrue("Expected valid plan, got $result", result is ScenePlanResult.Valid)
        return (result as ScenePlanResult.Valid).plan
    }

    private fun errorsOf(text: String): List<String> =
        (ScenePlanParser.parse(text) as ScenePlanResult.Invalid).errors

    private val objects = """
        "objects": [
          { "id": "a", "label": "A", "size": [0.01, 0.01, 0.01], "group": "g" },
          { "id": "b", "label": "B", "size": [0.01, 0.01, 0.01], "group": "g" },
          { "id": "c", "label": "C", "size": [0.01, 0.01, 0.01] }
        ]
    """

    private fun planWith(moments: String) = """{ "version": 1, "title": "T", $objects, "moments": [ $moments ] }"""

    @Test
    fun narrationAndFocusAreOptional() {
        val plan = valid(planWith("""{ "title": "One", "text": "First." }, { "title": "Two!", "text": "Second." }"""))
        assertEquals(null, plan.moments[0].narration)
        assertTrue(plan.moments[0].focus.isEmpty())
        val stops = Tour.stops(plan)
        assertEquals(listOf("One. First.", "Two! Second."), stops.map { it.narration })
        assertTrue(stops.all { it.focus.isEmpty() })
    }

    @Test
    fun narrationFallsBackToTitleWhenTextIsMissing() {
        assertEquals("Only title", Tour.narrationOf(Moment(title = "Only title")))
        assertEquals("Told.", Tour.narrationOf(Moment(title = "X", text = "Ignored", narration = "  Told.  ")))
        assertEquals("X. Text", Tour.narrationOf(Moment(title = "X", text = "Text", narration = " ")))
    }

    @Test
    fun focusExpandsGroupsAndSkipsHiddenObjects() {
        val plan = valid(
            planWith(
                """
                { "title": "One", "narration": "Look.", "focus": ["g", "c", "c"] },
                { "title": "Two", "focus": ["g", "c"], "changes": { "b": { "visible": false }, "c": { "visible": false } } }
                """,
            ),
        )
        val stops = Tour.stops(plan)
        assertEquals(listOf(setOf("a", "b"), setOf("c")), stops[0].focus)
        // b and c are hidden at moment 2: only a remains, the empty step is dropped.
        assertEquals(listOf(setOf("a")), stops[1].focus)
        assertEquals("Look.", stops[0].narration)
    }

    @Test
    fun rejectsLongNarrationAndUnknownFocus() {
        val long = "x".repeat(ScenePlan.MAX_NARRATION_LENGTH + 1)
        val errors = errorsOf(planWith("""{ "title": "One", "narration": "$long", "focus": ["a", "nope"] }"""))
        assertEquals(2, errors.size)
        assertTrue(errors[0], errors[0].contains("narration is longer"))
        assertTrue(errors[1], errors[1].contains("'nope'"))
        valid(planWith("""{ "title": "One", "narration": "${"x".repeat(ScenePlan.MAX_NARRATION_LENGTH)}" }"""))
    }

    @Test
    fun easeAndPositionMoveSmoothlyBetweenMoments() {
        assertEquals(0f, Tour.ease(0f), 1e-6f)
        assertEquals(0.5f, Tour.ease(0.5f), 1e-6f)
        assertEquals(1f, Tour.ease(1f), 1e-6f)
        assertEquals(1f, Tour.ease(2f), 1e-6f)
        assertTrue(Tour.ease(0.1f) < 0.1f) // slow start
        assertTrue(Tour.ease(0.9f) > 0.9f) // slow end
        assertEquals(1f, Tour.positionAt(1f, 2f, 0L, 3000L), 1e-6f)
        assertEquals(1.5f, Tour.positionAt(1f, 2f, 1500L, 3000L), 1e-6f)
        assertEquals(2f, Tour.positionAt(1f, 2f, 5000L, 3000L), 1e-6f)
        assertEquals(2f, Tour.positionAt(1f, 2f, 0L, 0L), 1e-6f)
        var last = 0f
        for (ms in 0L..3000L step Tour.FRAME_MS) {
            val p = Tour.positionAt(0f, 4f, ms, 3000L)
            assertTrue("not monotonic at $ms", p >= last)
            last = p
        }
        assertEquals(0L, Tour.moveMs(2f, 2.001f))
        assertEquals(Tour.MOVE_MS, Tour.moveMs(4f, 0f))
    }

    @Test
    fun highlightsCycleThroughFocusSteps() {
        val stop = TourStop(0, "Text", listOf(setOf("a", "b"), setOf("c")))
        assertEquals(setOf("a", "b"), Tour.highlightAt(stop, 0L))
        assertEquals(setOf("c"), Tour.highlightAt(stop, Tour.HIGHLIGHT_MS))
        assertEquals(setOf("a", "b"), Tour.highlightAt(stop, 2 * Tour.HIGHLIGHT_MS + 1))
        assertEquals(emptySet<String>(), Tour.highlightAt(TourStop(0, "T", emptyList()), 1000L))
    }

    @Test
    fun readingTimeHasAFloorAndDwellCoversEveryFocusStep() {
        assertEquals(Tour.MIN_NARRATION_MS, Tour.readingTimeMs("Short."))
        assertEquals(200 * Tour.MS_PER_CHAR, Tour.readingTimeMs("x".repeat(200)))
        val manySteps = TourStop(0, "Short.", List(4) { setOf("o$it") })
        assertEquals(4 * Tour.HIGHLIGHT_MS, Tour.dwellMs(manySteps))
    }

    @Test
    fun bundledToursLastOneToOneAndAHalfMinutes() {
        listOf("mary_celeste", "pompeii").forEach { name ->
            val plan = valid(File("src/main/assets/scenes/$name.json").readText())
            val stops = Tour.stops(plan)
            assertEquals(plan.moments.size, stops.size)
            plan.moments.forEachIndexed { i, moment ->
                assertTrue("$name moment ${i + 1} has no narration", !moment.narration.isNullOrBlank())
                assertTrue("$name moment ${i + 1} has no focus", stops[i].focus.isNotEmpty())
            }
            val total = Tour.estimatedTotalMs(stops)
            assertTrue("$name tour lasts $total ms", total in 60_000L..90_000L)
        }
    }
}
