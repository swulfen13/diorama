package com.diorama.app.scene

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelLibraryTest {

    /** Allowed overshoot of a part beyond the object's box, as a fraction of the box size. */
    private val tolerance = 0.03f

    private fun assertInside(kind: ModelKind, size: V3) {
        val parts = ModelLibrary.parts(kind, size)
        assertTrue("$kind has parts", parts.size >= 3)
        parts.forEachIndexed { i, p ->
            val at = "$kind part $i (${p.shape::class.simpleName})"
            assertTrue("$at x", abs(p.center.x) + p.size.x / 2 <= size.x / 2 * (1 + tolerance))
            assertTrue("$at z", abs(p.center.z) + p.size.z / 2 <= size.z / 2 * (1 + tolerance))
            assertTrue("$at bottom", p.center.y - p.size.y / 2 >= -size.y * tolerance)
            assertTrue("$at top", p.center.y + p.size.y / 2 <= size.y * (1 + tolerance))
            assertTrue("$at positive size", p.size.x >= 0f && p.size.y >= 0f && p.size.z >= 0f)
            val shape = p.shape
            if (shape is PartShape.Mesh) {
                assertTrue("$at whole triangles", shape.triangles.isNotEmpty() && shape.triangles.size % 9 == 0)
            }
        }
    }

    @Test
    fun everyKindFitsItsNaturalBox() {
        ModelKind.entries.forEach { assertInside(it, it.natural) }
    }

    @Test
    fun stretchedModelsFitTheirPlannedBox() {
        ModelKind.entries.forEach { kind ->
            val n = kind.natural
            assertInside(kind, V3(n.x * 0.6f, n.y * 1.3f, n.z * 0.8f))
        }
    }

    @Test
    fun modelsReachTheirBox() {
        // A model should fill most of its box, so it looks like the planned size.
        ModelKind.entries.forEach { kind ->
            val parts = ModelLibrary.parts(kind, kind.natural)
            val top = parts.maxOf { it.center.y + it.size.y / 2 }
            val bottom = parts.minOf { it.center.y - it.size.y / 2 }
            assertTrue("$kind stands on its bottom", abs(bottom) < 1e-4f)
            assertTrue("$kind fills its height", top >= kind.natural.y * 0.9f)
        }
    }

    @Test
    fun kindsAreFoundById() {
        assertEquals(ModelKind.BRIGANTINE, ModelKind.fromId("brigantine"))
        assertNull(ModelKind.fromId("spaceship"))
        assertTrue(ModelKind.ids.containsAll(listOf("rowboat", "house", "temple", "volcano", "person", "cart", "tree")))
    }
}
