package com.diorama.app.plan

/**
 * A hand-written plan shipped in the APK, with the words that make a question pick it. A plan with [names]
 * is a curated, voiced documentary tour: a question that names it gets this tour even when the proxy could
 * write a live plan.
 */
data class BundledPlan(val asset: String, val keywords: List<String>, val names: List<String> = emptyList())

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

    val TROY = BundledPlan(
        asset = "scenes/troy.json",
        keywords = listOf(
            "troy", "trojan", "trojans", "wooden horse", "horse", "helen", "paris", "odysseus", "ulysses", "achilles",
            "hector", "priam", "homer", "iliad", "odyssey", "virgil", "aeneid", "sinon", "laocoon", "cassandra",
            "schliemann", "hisarlik", "greeks", "greek", "bronze age", "siege", "myth", "legend",
        ),
        names = listOf("troy", "trojan horse", "wooden horse", "trojan war", "fall of troy", "hisarlik"),
    )

    val TITANIC = BundledPlan(
        asset = "scenes/titanic.json",
        keywords = listOf(
            "titanic", "iceberg", "ice", "1912", "liner", "ocean liner", "white star", "carpathia", "californian",
            "lifeboat", "lifeboats", "sinking", "sank", "sink", "unsinkable", "atlantic", "smith", "andrews", "ballard",
        ),
        names = listOf("titanic", "carpathia"),
    )

    val HANNIBAL = BundledPlan(
        asset = "scenes/hannibal.json",
        keywords = listOf(
            "hannibal", "barca", "carthage", "carthaginian", "carthaginians", "punic", "elephant", "elephants",
            "war elephants", "alps", "alpine", "mountain pass", "rhône", "rhone", "trebia", "cannae", "polybius",
            "livy", "218", "218 bc", "zama",
        ),
        names = listOf("hannibal", "punic war", "alps with elephants"),
    )

    val APOLLO_11 = BundledPlan(
        asset = "scenes/apollo11.json",
        keywords = listOf(
            "apollo", "apollo 11", "moon", "lunar", "moon landing", "armstrong", "aldrin", "buzz", "collins",
            "1969", "eagle", "columbia", "nasa", "astronaut", "astronauts", "saturn v", "rocket", "tranquility",
            "one small step", "space",
        ),
        names = listOf("apollo", "moon landing", "landing on the moon", "neil armstrong"),
    )

    val ENDURANCE = BundledPlan(
        asset = "scenes/endurance.json",
        keywords = listOf(
            "endurance", "shackleton", "antarctic", "antarctica", "south pole", "polar", "weddell", "weddell sea",
            "pack ice", "elephant island", "james caird", "south georgia", "worsley", "crean", "hurley", "yelcho",
            "1914", "1915", "1916", "expedition", "explorer", "explorers",
        ),
        names = listOf("endurance", "shackleton"),
    )

    val ALL = listOf(AUSTERLITZ, MARY_CELESTE, POMPEII, TROY, TITANIC, HANNIBAL, APOLLO_11, ENDURANCE)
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

    /** The curated tour whose name appears in [question] (e.g. "troy" in "Show me the fall of Troy"), or null. */
    fun curatedMatch(question: String, plans: List<BundledPlan> = BundledPlans.ALL): BundledPlan? {
        val joined = " " + tokenize(question).joinToString(" ") + " "
        return plans.firstOrNull { plan -> plan.names.any { joined.contains(" " + tokenize(it).joinToString(" ") + " ") } }
    }

    internal fun tokenize(text: String): List<String> =
        text.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }
}
