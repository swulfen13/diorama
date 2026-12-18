package com.diorama.app.scene

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScenePlanParserTest {

    private fun plan(objects: String, extra: String = "") = """
        { "version": 1, "title": "Test", $extra "objects": [ $objects ] }
    """.trimIndent()

    private val box = """{ "id": "a", "label": "A", "shape": "box", "size": [0.1, 0.1, 0.1] }"""

    private fun errorsOf(text: String): List<String> =
        (ScenePlanParser.parse(text) as ScenePlanResult.Invalid).errors

    @Test
    fun bundledExamplePlanIsValid() {
        val file = File("src/main/assets/scenes/mary_celeste.json")
        val result = ScenePlanParser.parse(file.readText())
        assertTrue("Expected valid plan, got $result", result is ScenePlanResult.Valid)
        val plan = (result as ScenePlanResult.Valid).plan
        assertEquals(8, plan.objects.size)
        assertTrue("Ships are brigantine models", plan.objects.count { it.modelKind == ModelKind.BRIGANTINE } == 2)
        assertEquals(7, plan.sources.size)
        assertEquals(5, plan.moments.size)
        assertTrue("Every example object explains itself", plan.objects.all { !it.info.isNullOrBlank() })
    }

    @Test
    fun bundledAusterlitzPlanIsValid() {
        val result = ScenePlanParser.parse(File("src/main/assets/scenes/austerlitz.json").readText())
        assertTrue("Expected valid plan, got $result", result is ScenePlanResult.Valid)
        val plan = (result as ScenePlanResult.Valid).plan
        assertTrue("5-6 moments", plan.moments.size in 5..6)
        assertTrue("Every source has a link", plan.sources.all { it.url.startsWith("https://") })
        assertTrue("Every object explains itself", plan.objects.all { !it.info.isNullOrBlank() })
        assertTrue("Many things to tap", plan.objects.size >= 25)
        // Soult's divisions climb the heights at the third moment; the Allied left flees over the ponds.
        val states = Timeline.resolve(plan)
        assertTrue(states[0].getValue("fr_vandamme").visible && !states[0].getValue("fr_vandamme_up").visible)
        assertTrue(!states[2].getValue("fr_vandamme").visible && states[2].getValue("fr_vandamme_up").visible)
        assertTrue(states[4].getValue("al_left_2").visible && !states[5].getValue("al_left_2").visible)
    }

    @Test
    fun bundledPompeiiPlanIsValid() {
        val result = ScenePlanParser.parse(File("src/main/assets/scenes/pompeii.json").readText())
        assertTrue("Expected valid plan, got $result", result is ScenePlanResult.Valid)
        val plan = (result as ScenePlanResult.Valid).plan
        assertTrue("4-5 moments", plan.moments.size in 4..5)
        assertTrue("At least 3 sources", plan.sources.size >= 3)
        assertTrue("Every source has a link", plan.sources.all { it.url.startsWith("https://") })
        assertTrue("Every object explains itself", plan.objects.all { !it.info.isNullOrBlank() })
        // The eruption only appears after the first moment and the ash only at the end.
        val first = Timeline.resolve(plan).first()
        assertTrue(first.getValue("eruption_column").visible.not())
        assertTrue(first.getValue("ash_layer").visible.not())
    }

    @Test
    fun overlongInfoIsRejected() {
        val info = "x".repeat(ScenePlan.MAX_INFO_LENGTH + 1)
        val text = plan("""{ "id": "a", "label": "A", "shape": "box", "size": [0.1, 0.1, 0.1], "info": "$info" }""")
        assertTrue(errorsOf(text).single().contains("info is longer"))
    }

    @Test
    fun minimalPlanUsesDefaults() {
        val result = ScenePlanParser.parse(plan(box)) as ScenePlanResult.Valid
        val obj = result.plan.objects.single()
        assertEquals(Shape.BOX, obj.shape)
        assertEquals(listOf(0f, 0f), obj.position)
        assertEquals(0f, obj.elevation)
    }

    @Test
    fun unknownFieldsAreIgnored() {
        val text = plan(box, extra = """ "futureField": 42, """)
        assertTrue(ScenePlanParser.parse(text) is ScenePlanResult.Valid)
    }

    @Test
    fun malformedJsonIsReportedNotThrown() {
        assertTrue(errorsOf("{ not json").single().startsWith("Not a valid scene plan"))
    }

    @Test
    fun unknownShapeIsRejected() {
        val text = plan("""{ "id": "a", "label": "A", "shape": "pyramid", "size": [1, 1, 1] }""")
        assertTrue(ScenePlanParser.parse(text) is ScenePlanResult.Invalid)
    }

    @Test
    fun wrongVersionIsRejected() {
        val text = """{ "version": 2, "title": "T", "objects": [ $box ] }"""
        assertTrue(errorsOf(text).any { it.contains("Unsupported version") })
    }

    @Test
    fun emptyObjectListIsRejected() {
        assertTrue(errorsOf(plan("")).contains("Plan has no objects"))
    }

    @Test
    fun positionOutsideBaseIsRejected() {
        val text = plan("""{ "id": "a", "label": "A", "shape": "box", "size": [0.1, 0.1, 0.1], "position": [0.2, 0] }""")
        assertTrue(errorsOf(text).single().contains("outside the base"))
    }

    @Test
    fun badSizeAndDuplicateIdAreReported() {
        val bad = """{ "id": "a", "label": "A", "shape": "box", "size": [0.1, -1, 0.1] }"""
        val errors = errorsOf(plan("$box, $bad"))
        assertTrue(errors.any { it.contains("duplicate id") })
        assertTrue(errors.any { it.contains("size must be") })
    }

    @Test
    fun modelWithoutAssetIsRejected() {
        val text = plan("""{ "id": "m", "label": "M", "shape": "model", "size": [0.1, 0.1, 0.1] }""")
        assertTrue(errorsOf(text).single().contains("needs an asset"))
    }

    @Test
    fun colorsParse() {
        assertEquals(Rgba(1f, 0f, 0f, 1f), Rgba.parse("#FF0000"))
        assertEquals(Rgba(0f, 0f, 1f, 0f), Rgba.parse("0000FF00"))
        assertNull(Rgba.parse("#12345"))
        assertNull(Rgba.parse("#GGGGGG"))
    }

    @Test
    fun invalidColorIsRejected() {
        val text = plan("""{ "id": "a", "label": "A", "shape": "box", "size": [0.1, 0.1, 0.1], "color": "red" }""")
        assertTrue(errorsOf(text).single().contains("invalid color"))
    }

    @Test
    fun builtInModelIsParsed() {
        val text = plan("""{ "id": "s", "label": "Ship", "model": "brigantine", "size": [0.16, 0.15, 0.05] }""")
        val obj = (ScenePlanParser.parse(text) as ScenePlanResult.Valid).plan.objects.single()
        assertEquals(ModelKind.BRIGANTINE, obj.modelKind)
        assertEquals(Shape.BOX, obj.shape)
    }

    @Test
    fun unknownModelIsRejected() {
        val text = plan("""{ "id": "s", "label": "Ship", "model": "spaceship", "size": [0.1, 0.1, 0.1] }""")
        val error = errorsOf(text).single()
        assertTrue(error, error.contains("unknown model 'spaceship'") && error.contains("brigantine"))
    }

    @Test
    fun builtInModelAndAssetModelAreExclusive() {
        val text = plan("""{ "id": "s", "label": "S", "shape": "model", "asset": "a.usdz", "model": "house", "size": [0.1, 0.1, 0.1] }""")
        assertTrue(errorsOf(text).single().contains("either a built-in model"))
    }

    @Test
    fun objectsWithoutShapeOrModelAreBoxes() {
        val text = plan("""{ "id": "a", "label": "A", "size": [0.1, 0.1, 0.1] }""")
        val obj = (ScenePlanParser.parse(text) as ScenePlanResult.Valid).plan.objects.single()
        assertEquals(Shape.BOX, obj.shape)
        assertNull(obj.modelKind)
    }
}
