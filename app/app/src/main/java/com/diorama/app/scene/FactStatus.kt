package com.diorama.app.scene

/**
 * How well a statement is established. Shown as a colored chip with its label in the Sources window,
 * so the user sees what is known, what is argued about, what is an explanation and what is a myth.
 */
enum class FactStatus(val id: String) {
    /** Documented and accepted by mainstream sources. */
    ESTABLISHED("established"),

    /** Sources or scholars disagree. */
    DISPUTED("disputed"),

    /** A proposed explanation that fits the evidence but is not proven. */
    THEORY("theory"),

    /** A myth or fiction that is often told as fact. */
    LEGEND("legend"),
    ;

    companion object {
        val DEFAULT = ESTABLISHED
        val ids: List<String> = entries.map { it.id }

        fun fromId(id: String): FactStatus? = entries.firstOrNull { it.id == id }
    }
}

/**
 * Source numbers for citation markers. Sources are numbered 1..n in plan order, exactly as the
 * Sources window lists them, so "[2]" next to a text points to the second entry there.
 */
object Citations {
    /** 1-based number of the source with [id], or null if no source has that id. */
    fun number(plan: ScenePlan, id: String): Int? =
        plan.sources.indexOfFirst { it.id.isNotEmpty() && it.id == id }.takeIf { it >= 0 }?.plus(1)

    /** Sorted, distinct source numbers for [ids]; unknown ids are skipped. */
    fun numbers(plan: ScenePlan, ids: List<String>): List<Int> = ids.mapNotNull { number(plan, it) }.distinct().sorted()

    /** Markers like "[1][3]", or "" when nothing resolves. */
    fun markers(plan: ScenePlan, ids: List<String>): String = numbers(plan, ids).joinToString("") { "[$it]" }

    /** [text] followed by its markers, separated by a space; [text] alone without citations. */
    fun cite(plan: ScenePlan, text: String, ids: List<String>): String =
        markers(plan, ids).let { if (it.isEmpty()) text else "$text $it" }
}
