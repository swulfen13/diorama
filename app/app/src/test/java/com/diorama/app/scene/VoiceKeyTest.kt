package com.diorama.app.scene

import org.junit.Assert.assertEquals
import org.junit.Test

/** The keys must match tools/voice/generate_voices.py (Python: sha1(text.strip().encode()).hexdigest()[:16]). */
class VoiceKeyTest {
    @Test
    fun matchesTheGeneratorScript() {
        assertEquals("bf2b2f65866d1550", VoiceKey.of("Keep firing."))
        assertEquals("dd78d0b475db1ebc", VoiceKey.of("  Soldiers, I am pleased with you.  "))
        assertEquals("62b424a91b1d6b27", VoiceKey.of("\u017dur\u00e1\u0148 \u2013 \u00e4"))
    }

    @Test
    fun clipsLiveInTheVoiceFolder() {
        assertEquals("voice/bf2b2f65866d1550.mp3", VoiceKey.assetPath("Keep firing."))
    }
}
