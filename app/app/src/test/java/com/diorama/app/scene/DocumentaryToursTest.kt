package com.diorama.app.scene

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The long bundled tours (several minutes each, eight moments): valid, narrated, fact-checked, voiced lines. */
class DocumentaryToursTest {
    private val names = listOf("troy", "titanic", "hannibal", "apollo11", "endurance")

    private fun plans(): List<Pair<String, ScenePlan>> = names.mapNotNull { name ->
        val file = File("src/main/assets/scenes/$name.json").takeIf { it.exists() } ?: return@mapNotNull null
        val result = ScenePlanParser.parse(file.readText())
        assertTrue("$name: $result", result is ScenePlanResult.Valid)
        name to (result as ScenePlanResult.Valid).plan
    }

    @Test
    fun atLeastOneTourIsBundled() {
        assertTrue(plans().isNotEmpty())
    }

    @Test
    fun everyMomentIsNarratedWithAVisibleFocus() {
        plans().forEach { (name, plan) ->
            assertEquals("$name moments", 8, plan.moments.size)
            val stops = Tour.stops(plan)
            plan.moments.forEachIndexed { i, m ->
                assertTrue("$name moment ${i + 1} narration", (m.narration?.length ?: 0) >= 200)
                assertTrue("$name moment ${i + 1} focus", stops[i].focus.isNotEmpty())
                assertTrue("$name moment ${i + 1} sources", m.sourceIds.isNotEmpty())
            }
        }
    }

    @Test
    fun toursAreDocumentaryLength() {
        plans().forEach { (name, plan) ->
            // Estimate without recorded voices (60 ms per character); the recorded clips run a little faster.
            val total = Tour.estimatedTotalMs(Tour.stops(plan))
            assertTrue("$name tour lasts $total ms", total in 3 * 60_000L..12 * 60_000L)
        }
    }

    @Test
    fun factCheckShowsAllShadesAndEverythingCitesASource() {
        plans().forEach { (name, plan) ->
            assertTrue("$name claims", plan.claims.size >= 6)
            assertTrue("$name claims cite", plan.claims.all { it.sourceIds.isNotEmpty() })
            assertTrue("$name objects cite", plan.objects.all { it.sourceIds.isNotEmpty() && !it.info.isNullOrBlank() })
            assertTrue("$name statuses", plan.claims.map { it.status }.toSet().size >= 3)
            assertTrue("$name https sources", plan.sources.all { it.url.startsWith("https://") })
        }
    }

    @Test
    fun peopleSpeakAndAreMarkedAsImaginedOrRecorded() {
        plans().forEach { (name, plan) ->
            val speakers = plan.objects.filter { it.speaker != null }
            assertTrue("$name has at least four speakers", speakers.size >= 4)
            speakers.forEach { s ->
                assertTrue("${s.id} says something", s.speech.any { !it.isNullOrBlank() })
                // Invented lines say "imagined"; real quotes (e.g. Apollo radio) say "recorded words".
                assertTrue("${s.id} is marked imagined or recorded", s.speaker!!.let { it.contains("imagined") || it.contains("recorded") })
            }
        }
    }
}
