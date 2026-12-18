package com.diorama.app.plan

/** A hand-written plan shipped in the APK, with the words that make a question pick it. */
data class BundledPlan(val asset: String, val keywords: List<String>)

/** The plans bundled under src/main/assets/scenes. The first one is the default. */
object BundledPlans {
    val MARY_CELESTE = BundledPlan(
        asset = "scenes/mary_celeste.json",
        keywords = listOf(
            "mary celeste", "celeste", "mary", "ghost ship", "ship", "brigantine", "dei gratia",
            "1872", "sailors", "crew", "atlantic", "azores", "sea", "voyage", "abandoned",
        ),
    )
    val POMPEII = BundledPlan(
        asset = "scenes/pompeii.json",
        keywords = listOf(
            "pompeii", "pompei", "vesuvius", "volcano", "eruption", "erupt", "ash", "lava",
            "herculaneum", "pliny", "roman", "romans", "rome", "ancient", "79", "naples",
        ),
    )

    val AUSTERLITZ = BundledPlan(
        asset = "scenes/austerlitz.json",
        keywords = listOf(
            "austerlitz", "napoleon", "napoléon", "bonaparte", "battle", "war", "army", "armies", "soldiers",
            "kutuzov", "tsar", "emperor", "emperors", "three emperors", "1805", "pratzen", "slavkov", "moravia",
            "french", "russian", "austrian", "conquer", "conquered", "victory",
        ),
    )

    val ALL = listOf(AUSTERLITZ, MARY_CELESTE, POMPEII)
    val DEFAULT = AUSTERLITZ
}

/** Picks the bundled plan whose keywords match a question best. Offline fallback for the proxy. */
object PlanMatcher {
    /** Number of keywords found in [question]; multi-word keywords count double, they are more specific. */
    fun score(question: String, plan: BundledPlan): Int {
        val words = tokenize(question)
        if (words.isEmpty()) return 0
        val joined = " " + words.joinToString(" ") + " "
        return plan.keywords.sumOf { keyword ->
            val kw = tokenize(keyword)
            when {
                kw.isEmpty() -> 0
                kw.size > 1 -> if (joined.contains(" " + kw.joinToString(" ") + " ")) 2 else 0
                kw[0] in words -> 1
                else -> 0
            }.toInt()
        }
    }

    /** Best match, or [default] when nothing matches (ties go to the earlier plan). */
    fun bestMatch(
        question: String,
        plans: List<BundledPlan> = BundledPlans.ALL,
        default: BundledPlan = BundledPlans.DEFAULT,
    ): BundledPlan {
        val best = plans.maxByOrNull { score(question, it) } ?: return default
        return if (score(question, best) > 0) best else default
    }

    internal fun tokenize(text: String): List<String> =
        text.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }
}
