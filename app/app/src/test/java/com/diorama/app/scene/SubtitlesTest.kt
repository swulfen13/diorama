package com.diorama.app.scene

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SubtitlesTest {
    private val text = "Morning. The Trojans look down from their walls and cannot believe it. The beach is empty. " +
        "Ten years of war, and the enemy is simply gone. Only one thing remains: a giant wooden horse."

    @Test
    fun chunksStayShortAndKeepEveryWord() {
        val chunks = Subtitles.chunks(text, 80)
        assertTrue(chunks.size >= 3)
        chunks.forEach { assertTrue(it, it.length <= 80) }
        assertEquals(text, chunks.joinToString(" "))
    }

    @Test
    fun shortTextIsOneChunk() {
        assertEquals(listOf("Keep firing."), Subtitles.chunks("  Keep firing. "))
    }

    @Test
    fun longSentenceStaysWhole() {
        val long = "a".repeat(200) + "."
        assertEquals(listOf(long), Subtitles.chunks(long, 80))
    }

    @Test
    fun abbreviationsAndNumbersDoNotSplit() {
        assertEquals(1, Subtitles.chunks("Troy VII was destroyed around 1180 BC, with signs of fire.").size)
    }

    @Test
    fun indexFollowsTheSpokenFraction() {
        val chunks = listOf("aaaa", "bbbb", "cc")
        assertEquals(0, Subtitles.indexAt(chunks, 0f))
        assertEquals(1, Subtitles.indexAt(chunks, 0.5f))
        assertEquals(2, Subtitles.indexAt(chunks, 0.95f))
        assertEquals(2, Subtitles.indexAt(chunks, 1f))
        assertEquals(0, Subtitles.indexAt(emptyList(), 0.5f))
    }
}
