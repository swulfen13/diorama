package com.diorama.app.plan

import java.io.File
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlanRepositoryTest {

    private val readAsset: (String) -> String = { File("src/main/assets/$it").readText() }

    private val livePlan = """
        { "version": 1, "title": "Live plan",
          "objects": [ { "id": "a", "label": "A", "shape": "box", "size": [0.1, 0.1, 0.1] } ] }
    """.trimIndent()

    @Test
    fun withoutProxyPicksBundledPlanByKeyword() {
        var fetched = false
        val repo = PlanRepository("", readAsset, fetch = { _, _ -> fetched = true; livePlan })
        val answer = repo.answer("pompeii")
        assertEquals(PlanOrigin.OFFLINE_NO_PROXY, answer.origin)
        assertEquals(BundledPlans.POMPEII, answer.bundled)
        assertEquals("Pompeii, AD 79", answer.plan.title)
        assertEquals(false, fetched)
    }

    @Test
    fun validProxyPlanIsUsed() {
        var sentQuestion: String? = null
        val repo = PlanRepository("https://proxy.example", readAsset, fetch = { _, q -> sentQuestion = q; livePlan })
        val answer = repo.answer("Anything")
        assertEquals(PlanOrigin.LIVE, answer.origin)
        assertEquals("Live plan", answer.plan.title)
        assertNull(answer.bundled)
        assertEquals("Anything", sentQuestion)
    }

    @Test
    fun proxyErrorFallsBackToBundledPlan() {
        val repo = PlanRepository("https://proxy.example", readAsset, fetch = { _, _ -> throw IOException("offline") })
        val answer = repo.answer("vesuvius")
        assertEquals(PlanOrigin.OFFLINE_PROXY_FAILED, answer.origin)
        assertEquals(BundledPlans.POMPEII, answer.bundled)
    }

    @Test
    fun invalidProxyPlanFallsBackToBundledPlan() {
        val offBase = livePlan.replace("\"size\"", "\"position\": [0.5, 0], \"size\"")
        listOf("not json", "{}", offBase).forEach { body ->
            val repo = PlanRepository("https://proxy.example", readAsset, fetch = { _, _ -> body })
            val answer = repo.answer("something unknown")
            assertEquals(body, PlanOrigin.OFFLINE_PROXY_FAILED, answer.origin)
            assertEquals(body, BundledPlans.DEFAULT, answer.bundled)
        }
    }

    @Test
    fun namedCuratedTourWinsOverTheProxy() {
        var fetched = false
        val repo = PlanRepository("https://proxy.example", readAsset, fetch = { _, _ -> fetched = true; livePlan })
        val answer = repo.answer("Show me the fall of Troy")
        assertEquals(PlanOrigin.CURATED, answer.origin)
        assertEquals(BundledPlans.TROY, answer.bundled)
        assertEquals(false, fetched)
    }

    @Test
    fun questionWithoutATourNameStillGoesToTheProxy() {
        val repo = PlanRepository("https://proxy.example", readAsset, fetch = { _, _ -> livePlan })
        assertEquals(PlanOrigin.LIVE, repo.answer("What was the horse of Alexander called?").origin)
    }
}
