package com.diorama.app.scene

import java.security.MessageDigest

/**
 * Name of the pre-recorded clip for a spoken text: `voice/<key>.mp3` in the assets, where the key is the
 * first 16 hex digits of SHA-1 over the trimmed UTF-8 text. tools/voice/generate_voices.py uses the same rule,
 * so any narration or figure line finds its clip without a lookup table.
 */
object VoiceKey {
    fun of(text: String): String =
        MessageDigest.getInstance("SHA-1").digest(text.trim().toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }.take(16)

    fun assetPath(text: String): String = "voice/${of(text)}.mp3"
}
