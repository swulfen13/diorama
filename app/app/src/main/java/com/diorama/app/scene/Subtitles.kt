package com.diorama.app.scene

/**
 * Splits a long narration into subtitles that fit the console, and picks the one being spoken. Pure, no SDK.
 * Long tour narrations (up to [ScenePlan.MAX_NARRATION_LENGTH]) would not fit on the console at once, so it
 * shows one or two sentences at a time, in step with the voice.
 */
object Subtitles {
    /** Longest subtitle in characters; sentences are joined up to this length, longer ones stand alone. */
    const val MAX_CHARS = 170

    private val sentenceEnd = Regex("""(?<=[.!?…])["'”’)]*\s+(?=["'“‘(]?[A-Z0-9])""")

    /** [text] cut into sentences, then joined into chunks of at most [maxChars] (a longer sentence stays whole). */
    fun chunks(text: String, maxChars: Int = MAX_CHARS): List<String> {
        val sentences = text.trim().split(sentenceEnd).map { it.trim() }.filter { it.isNotEmpty() }
        val out = mutableListOf<String>()
        for (s in sentences) {
            val last = out.lastOrNull()
            if (last != null && last.length + 1 + s.length <= maxChars) out[out.size - 1] = "$last $s" else out += s
        }
        return out
    }

    /**
     * Index of the chunk being spoken when [fraction] (0..1) of the narration has been read, assuming the
     * voice spends time in proportion to the characters.
     */
    fun indexAt(chunks: List<String>, fraction: Float): Int {
        if (chunks.isEmpty()) return 0
        val total = chunks.sumOf { it.length }.coerceAtLeast(1)
        val target = fraction.coerceIn(0f, 1f) * total
        var sum = 0
        chunks.forEachIndexed { i, c ->
            sum += c.length
            if (target < sum) return i
        }
        return chunks.lastIndex
    }
}
