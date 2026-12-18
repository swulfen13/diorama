package com.diorama.app.scene

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FactCheckTest {

    private fun plan(extra: String, objectExtra: String = "", momentExtra: String = "") = """
        { "version": 1, "title": "Test", $extra
          "objects": [ { "id": "a", "label": "A", "size": [0.1, 0.1, 0.1] $objectExtra } ],
          "moments": [ { "title": "M1" $momentExtra }, { "title": "M2" } ] }
    """.trimIndent()

    private val twoSources = """
        "sources": [
          { "id": "s1", "title": "One", "url": "https://example.org/1" },
          { "id": "s2", "title": "Two", "status": "legend" }
        ],
    """

    private fun valid(text: String) = (ScenePlanParser.parse(text) as ScenePlanResult.Valid).plan
    private fun errorsOf(text: String) = (ScenePlanParser.parse(text) as ScenePlanResult.Invalid).errors

    @Test
    fun statusDefaultsToEstablishedAndOldPlansStillParse() {
        val p = valid(plan(""" "sources": [ { "title": "Old style source" } ], """))
        assertEquals("", p.sources.single().id)
        assertEquals(FactStatus.ESTABLISHED, FactStatus.fromId(p.sources.single().status))
        assertTrue(p.claims.isEmpty())
        assertTrue(p.objects.single().sourceIds.isEmpty())
    }

    @Test
    fun allFourStatusesAreKnown() {
        assertEquals(listOf("established", "disputed", "theory", "legend"), FactStatus.ids)
        assertNull(FactStatus.fromId("rumour"))
    }

    @Test
    fun unknownStatusIsRejected() {
        val errors = errorsOf(plan(""" "sources": [ { "title": "X", "status": "rumour" } ], """))
        assertTrue(errors.single(), errors.single().contains("unknown status 'rumour'"))
    }

    @Test
    fun claimsAndReferencesAreParsed() {
        val p = valid(
            plan(
                twoSources + """ "claims": [ { "text": "A myth", "status": "legend", "sourceIds": ["s2"] } ], """,
                objectExtra = """, "sourceIds": ["s1", "s2"]""",
                momentExtra = """, "sourceIds": ["s2"]""",
            ),
        )
        assertEquals(FactStatus.LEGEND, FactStatus.fromId(p.claims.single().status))
        assertEquals(listOf("s1", "s2"), p.objects.single().sourceIds)
        assertEquals(listOf("s2"), p.moments.first().sourceIds)
    }

    @Test
    fun unknownReferencesAreRejectedEverywhere() {
        val errors = errorsOf(
            plan(
                twoSources + """ "claims": [ { "text": "X", "sourceIds": ["nope"] } ], """,
                objectExtra = """, "sourceIds": ["s9"]""",
                momentExtra = """, "sourceIds": ["s8"]""",
            ),
        )
        assertEquals(3, errors.size)
        assertTrue(errors.any { it.startsWith("object 'a'") && it.contains("'s9'") })
        assertTrue(errors.any { it.startsWith("moment 1") && it.contains("'s8'") })
        assertTrue(errors.any { it.startsWith("claim 1") && it.contains("'nope'") })
    }

    @Test
    fun duplicateSourceIdsAndBadClaimsAreRejected() {
        val long = "x".repeat(ScenePlan.MAX_CLAIM_LENGTH + 1)
        val errors = errorsOf(
            plan(
                """ "sources": [ { "id": "s", "title": "A" }, { "id": "s", "title": "B" } ],
                    "claims": [ { "text": " " }, { "text": "$long", "status": "maybe" } ], """,
            ),
        )
        assertTrue(errors.any { it.contains("duplicate source id 's'") })
        assertTrue(errors.any { it.startsWith("claim 1") && it.contains("empty text") })
        assertTrue(errors.any { it.startsWith("claim 2") && it.contains("longer than") })
        assertTrue(errors.any { it.startsWith("claim 2") && it.contains("unknown status 'maybe'") })
    }

    @Test
    fun markersFollowSourceOrder() {
        val p = valid(plan(twoSources))
        assertEquals(1, Citations.number(p, "s1"))
        assertEquals(2, Citations.number(p, "s2"))
        assertNull(Citations.number(p, ""))
        assertEquals("[1][2]", Citations.markers(p, listOf("s2", "s1", "s2", "unknown")))
        assertEquals("Text [2]", Citations.cite(p, "Text", listOf("s2")))
        assertEquals("Text", Citations.cite(p, "Text", emptyList()))
    }

    @Test
    fun bundledPlansCarryAFactCheck() {
        listOf("mary_celeste", "pompeii", "austerlitz").forEach { name ->
            val p = valid(File("src/main/assets/scenes/$name.json").readText())
            assertTrue("$name: every source has an id", p.sources.all { it.id.isNotBlank() })
            assertTrue("$name: has claims", p.claims.size >= 3)
            assertTrue("$name: every claim cites a source", p.claims.all { it.sourceIds.isNotEmpty() })
            assertTrue("$name: every object cites a source", p.objects.all { it.sourceIds.isNotEmpty() })
            assertTrue("$name: every moment cites a source", p.moments.all { it.sourceIds.isNotEmpty() })
            val statuses = (p.sources.map { it.status } + p.claims.map { it.status }).toSet()
            assertTrue("$name: shows more than established facts", statuses.size >= 3)
        }
        val mc = valid(File("src/main/assets/scenes/mary_celeste.json").readText())
        assertEquals(FactStatus.ids.toSet(), mc.claims.map { it.status }.toSet())
    }
}
