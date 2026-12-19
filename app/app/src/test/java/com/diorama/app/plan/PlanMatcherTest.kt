package com.diorama.app.plan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanMatcherTest {

    @Test
    fun pompeiiQuestionsPickPompeii() {
        listOf(
            "pompeii",
            "Pompeii, the day of the eruption",
            "What happened when Vesuvius erupted?",
            "Show me the Roman town buried by volcanic ash",
        ).forEach { assertEquals(it, BundledPlans.POMPEII, PlanMatcher.bestMatch(it)) }
    }

    @Test
    fun maryCelesteQuestionsPickMaryCeleste() {
        listOf(
            "mary celeste",
            "The last voyage of the Mary Celeste",
            "Why was the ghost ship abandoned in 1872?",
        ).forEach { assertEquals(it, BundledPlans.MARY_CELESTE, PlanMatcher.bestMatch(it)) }
    }

    @Test
    fun napoleonQuestionsPickAusterlitz() {
        listOf(
            "Napoleon at Austerlitz, 1805",
            "How did Napoleon win the battle of the three emperors?",
            "Napoleons Schlacht gegen die Russen",
        ).forEach { assertEquals(it, BundledPlans.AUSTERLITZ, PlanMatcher.bestMatch(it)) }
    }

    @Test
    fun troyQuestionsPickTroy() {
        listOf(
            "Show me the fall of Troy", "What was the Trojan Horse?", "Did the wooden horse really exist?",
            "Tell me about Odysseus and the Greeks", "Where did Schliemann dig?",
        ).forEach { assertEquals(it, BundledPlans.TROY, PlanMatcher.bestMatch(it)) }
        assertEquals(BundledPlans.TROY, PlanMatcher.curatedMatch("show me the fall of troy!"))
        assertEquals(null, PlanMatcher.curatedMatch("Napoleon at Austerlitz"))
    }

    @Test
    fun titanicQuestionsPickTitanic() {
        listOf("Show me the sinking of the Titanic", "Why did the iceberg sink the ship in 1912?", "Who rescued the survivors in the lifeboats?")
            .forEach { assertEquals(it, BundledPlans.TITANIC, PlanMatcher.bestMatch(it)) }
        assertEquals(BundledPlans.TITANIC, PlanMatcher.curatedMatch("What happened to the Titanic?"))
    }

    @Test
    fun hannibalQuestionsPickHannibal() {
        listOf("How did Hannibal cross the Alps with elephants?", "Why did Carthage fight the Punic Wars?", "How did elephants cross the Rhône?")
            .forEach { assertEquals(it, BundledPlans.HANNIBAL, PlanMatcher.bestMatch(it)) }
        assertEquals(BundledPlans.HANNIBAL, PlanMatcher.curatedMatch("Show me Hannibal!"))
    }

    @Test
    fun apolloQuestionsPickApollo() {
        listOf("Show me the first moon landing", "The moon landing in 1969", "What did Armstrong and Aldrin do on the Moon?")
            .forEach { assertEquals(it, BundledPlans.APOLLO_11, PlanMatcher.bestMatch(it)) }
        assertEquals(BundledPlans.APOLLO_11, PlanMatcher.curatedMatch("Show me the first moon landing"))
    }

    @Test
    fun enduranceQuestionsPickEndurance() {
        listOf("What happened to Shackleton's Endurance?", "How did the men survive on Elephant Island?", "Tell me about the Antarctic expedition of 1914")
            .forEach { assertEquals(it, BundledPlans.ENDURANCE, PlanMatcher.bestMatch(it)) }
        assertEquals(BundledPlans.ENDURANCE, PlanMatcher.curatedMatch("What happened to Shackleton's Endurance?"))
    }

    @Test
    fun unknownOrEmptyQuestionFallsBackToDefault() {
        assertEquals(BundledPlans.DEFAULT, PlanMatcher.bestMatch("The history of chocolate"))
        assertEquals(BundledPlans.DEFAULT, PlanMatcher.bestMatch(""))
        assertEquals(BundledPlans.DEFAULT, PlanMatcher.bestMatch("   ?!  "))
    }

    @Test
    fun matchingIsCaseAndPunctuationInsensitive() {
        assertEquals(BundledPlans.POMPEII, PlanMatcher.bestMatch("VESUVIUS!!!"))
        assertEquals(BundledPlans.MARY_CELESTE, PlanMatcher.bestMatch("mary-celeste?"))
    }

    @Test
    fun keywordsMatchWholeWordsOnly() {
        // "ash" must not match inside "washington".
        assertEquals(0, PlanMatcher.score("Washington crossing", BundledPlans.POMPEII))
    }

    @Test
    fun multiWordKeywordsScoreHigher() {
        assertTrue(
            PlanMatcher.score("dei gratia", BundledPlans.MARY_CELESTE) >
                PlanMatcher.score("gratia", BundledPlans.MARY_CELESTE),
        )
    }

    @Test
    fun bundledAssetsExist() {
        BundledPlans.ALL.forEach {
            assertTrue(it.asset, java.io.File("src/main/assets/${it.asset}").exists())
        }
    }
}
