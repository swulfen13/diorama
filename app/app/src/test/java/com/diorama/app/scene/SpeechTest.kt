package com.diorama.app.scene

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechTest {

    private fun valid(text: String): ScenePlan {
        val result = ScenePlanParser.parse(text)
        assertTrue("Expected valid plan, got $result", result is ScenePlanResult.Valid)
        return (result as ScenePlanResult.Valid).plan
    }

    private fun errorsOf(text: String): List<String> =
        (ScenePlanParser.parse(text) as ScenePlanResult.Invalid).errors

    private val threeMoments = """
        "moments": [
          { "title": "One" },
          { "title": "Two", "changes": { "p": { "visible": false } } },
          { "title": "Three" }
        ]
    """

    private val plainMoments = """ "moments": [ { "title": "One" }, { "title": "Two" }, { "title": "Three" } ] """

    private fun planWith(person: String, moments: String = threeMoments) = """
        { "version": 1, "title": "T", "objects": [ $person ], $moments }
    """

    private val speakingPerson = """
        { "id": "p", "label": "Sailor", "model": "person", "size": [0.005, 0.01, 0.003],
          "speaker": "A sailor", "speech": ["Hello.", "Hidden now.", "  "] }
    """

    @Test
    fun objectsWithoutSpeechStaySilent() {
        val plan = valid(planWith("""{ "id": "p", "label": "Box", "size": [0.01, 0.01, 0.01] }"""))
        assertTrue(plan.objects[0].speech.isEmpty())
        assertNull(plan.objects[0].speaker)
        assertFalse(Speech.speaks(plan.objects[0]))
        assertNull(Speech.lineAt(plan, Timeline.resolve(plan), "p", 0f))
    }

    @Test
    fun lineFollowsNearestMoment() {
        val plan = valid(planWith(speakingPerson))
        val resolved = Timeline.resolve(plan)
        val line = Speech.lineAt(plan, resolved, "p", 0.3f)
        assertEquals(SpokenLine("p", "A sailor", "Hello.", 0), line)
        // Hidden at moment 2: says nothing even though a line exists.
        assertNull(Speech.lineAt(plan, resolved, "p", 1f))
        // Blank line at moment 3 = silent.
        assertNull(Speech.lineAt(plan, resolved, "p", 2f))
        assertNull(Speech.lineAt(plan, resolved, "missing", 0f))
        assertNull(Speech.lineAt(plan, resolved, null, 0f))
    }

    @Test
    fun speakerDefaultsToLabelAndShortListsAreSilentLater() {
        val plan = valid(planWith("""{ "id": "q", "label": "Baker", "size": [0.01, 0.01, 0.01], "speech": [null, "Bread!"] }""", plainMoments))
        val resolved = Timeline.resolve(plan)
        assertNull(Speech.lineAt(plan, resolved, "q", 0f))
        assertEquals("Baker", Speech.lineAt(plan, resolved, "q", 1f)?.speaker)
        assertNull(Speech.lineAt(plan, resolved, "q", 2f))
    }

    @Test
    fun staticPlanUsesTheFirstLine() {
        val plan = valid("""{ "version": 1, "title": "T", "objects": [
            { "id": "q", "label": "Baker", "size": [0.01, 0.01, 0.01], "speech": ["Bread!"] } ] }""")
        assertEquals("Bread!", Speech.lineAt(plan, Timeline.resolve(plan), "q", 0f)?.text)
    }

    @Test
    fun tooManyLinesAreRejected() {
        val errors = errorsOf(planWith("""{ "id": "q", "label": "B", "size": [0.01, 0.01, 0.01], "speech": ["a", "b", "c", "d"] }""", plainMoments))
        assertTrue(errors.toString(), errors.any { "speech has 4 lines" in it })
    }

    @Test
    fun overlongLineAndSpeakerAreRejected() {
        val line = "x".repeat(ScenePlan.MAX_SPEECH_LENGTH + 1)
        val speaker = "y".repeat(ScenePlan.MAX_SPEAKER_LENGTH + 1)
        val errors = errorsOf(planWith("""{ "id": "q", "label": "B", "size": [0.01, 0.01, 0.01], "speaker": "$speaker", "speech": ["$line"] }""", plainMoments))
        assertTrue(errors.toString(), errors.any { "speech line 1 is longer" in it })
        assertTrue(errors.toString(), errors.any { "speaker is longer" in it })
    }

    /** Roadmap "done when": at least two figures per example scene answer, matching the current moment. */
    private fun assertTwoFiguresSpeak(asset: String) {
        val plan = valid(File("src/main/assets/scenes/$asset").readText())
        val resolved = Timeline.resolve(plan)
        val speakers = plan.objects.filter { Speech.speaks(it) }
        assertTrue("$asset: at least 2 speaking figures", speakers.size >= 2)
        speakers.forEach { obj ->
            assertTrue("$asset: ${obj.id} speech aligned with moments", obj.speech.size <= plan.moments.size)
            obj.speech.forEachIndexed { i, line ->
                if (!line.isNullOrBlank()) {
                    assertTrue("$asset: ${obj.id} speaks at moment ${i + 1} while hidden", resolved[i].getValue(obj.id).visible)
                    assertNotNull(Speech.lineAt(plan, resolved, obj.id, i.toFloat()))
                }
            }
        }
        val answering = plan.moments.indices.map { i -> speakers.count { Speech.lineAt(plan, resolved, it.id, i.toFloat()) != null } }
        assertTrue("$asset: some moment has two figures answering, got $answering", answering.any { it >= 2 })
        // Different moments give different lines.
        assertTrue("$asset: lines change over time", speakers.any { o -> o.speech.filterNotNull().filter { it.isNotBlank() }.toSet().size >= 2 })
    }

    @Test
    fun maryCelesteFiguresSpeak() = assertTwoFiguresSpeak("mary_celeste.json")

    @Test
    fun pompeiiFiguresSpeak() = assertTwoFiguresSpeak("pompeii.json")

    @Test
    fun austerlitzFiguresSpeak() = assertTwoFiguresSpeak("austerlitz.json")
}
