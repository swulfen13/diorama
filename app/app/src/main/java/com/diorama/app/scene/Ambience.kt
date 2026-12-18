package com.diorama.app.scene

import kotlin.math.floor

/**
 * Mood of the diorama at one moment: light, sky and weather. A mood, not a claim about the actual
 * weather; plans use it to make the passing of time readable.
 */
enum class Ambience(val id: String, val look: AmbienceLook) {
    DAY(
        "day",
        AmbienceLook(
            tint = rgb("#FFFFFF"), haze = rgb("#FFFFFF"), hazeAmount = 0f,
            skyTop = rgb("#5E9BD6"), skyHorizon = rgb("#CFE6F5"),
            sunX = 0f, sunHeight = 1f, sunColor = rgb("#FFF1A8"), sunVisibility = 1f,
        ),
    ),
    DUSK(
        "dusk",
        AmbienceLook(
            tint = rgb("#FFC79E"), haze = rgb("#D9784A"), hazeAmount = 0.12f,
            skyTop = rgb("#3B3F7A"), skyHorizon = rgb("#F2995E"),
            sunX = 0.8f, sunHeight = 0.12f, sunColor = rgb("#FF8A3D"), sunVisibility = 1f,
        ),
    ),
    NIGHT(
        "night",
        AmbienceLook(
            tint = rgb("#5E72AD"), haze = rgb("#0E1A33"), hazeAmount = 0.18f,
            skyTop = rgb("#060A1C"), skyHorizon = rgb("#1C2B50"),
            sunX = -0.55f, sunHeight = 0.8f, sunColor = rgb("#DCE5F5"), sunVisibility = 1f,
        ),
    ),
    STORM(
        "storm",
        AmbienceLook(
            tint = rgb("#99A3B3"), haze = rgb("#596170"), hazeAmount = 0.25f,
            skyTop = rgb("#2C323B"), skyHorizon = rgb("#5E6670"),
            sunX = 0f, sunHeight = 0.7f, sunColor = rgb("#C9CED6"), sunVisibility = 0f,
            rain = 1f,
        ),
    ),
    FOG(
        "fog",
        AmbienceLook(
            tint = rgb("#E6E6E6"), haze = rgb("#C9CDD1"), hazeAmount = 0.45f,
            skyTop = rgb("#AEB4BA"), skyHorizon = rgb("#D8DBDE"),
            sunX = 0.2f, sunHeight = 0.6f, sunColor = rgb("#F5F1E0"), sunVisibility = 0.25f,
        ),
    ),
    ASH(
        "ash",
        AmbienceLook(
            tint = rgb("#8C8078"), haze = rgb("#5E5248"), hazeAmount = 0.35f,
            skyTop = rgb("#231E1B"), skyHorizon = rgb("#6E5A4A"),
            sunX = 0.3f, sunHeight = 0.45f, sunColor = rgb("#FF6A2A"), sunVisibility = 0.2f,
            ash = 1f,
        ),
    ),

    /** Near-total darkness by day, e.g. under a thick ash cloud or smoke. */
    DARKNESS(
        "darkness",
        AmbienceLook(
            tint = rgb("#4A4440"), haze = rgb("#1E1A18"), hazeAmount = 0.35f,
            skyTop = rgb("#0C0A09"), skyHorizon = rgb("#2A2320"),
            sunX = 0.3f, sunHeight = 0.45f, sunColor = rgb("#B4502A"), sunVisibility = 0f,
            ash = 0.6f,
        ),
    );

    companion object {
        val DEFAULT = DAY
        val ids: List<String> = entries.map { it.id }
        fun fromId(id: String): Ambience? = entries.firstOrNull { it.id == id }

        /**
         * Blended look at timeline position [t] (0 = first moment), linear between the two neighbouring
         * moments. Without moments the scene is in daylight. Unknown ambience ids count as [DEFAULT].
         */
        fun lookAt(moments: List<Moment>, t: Float): AmbienceLook {
            if (moments.isEmpty()) return DEFAULT.look
            fun look(i: Int) = (fromId(moments[i].ambience) ?: DEFAULT).look
            if (moments.size == 1) return look(0)
            val clamped = t.coerceIn(0f, (moments.size - 1).toFloat())
            val i = floor(clamped).toInt().coerceAtMost(moments.size - 2)
            val f = clamped - i
            return if (f <= 0f) look(i) else if (f >= 1f) look(i + 1) else look(i).blend(look(i + 1), f)
        }
    }
}

/**
 * Everything the renderer needs for one mood. Scene colors are shaded with [shade]; the sky backdrop
 * fades from [skyHorizon] to [skyTop]; the sun (or moon) sits at [sunX] (-1 left .. 1 right) and
 * [sunHeight] (0 horizon .. 1 top of the sky); [rain] and [ash] are particle strengths 0..1.
 */
data class AmbienceLook(
    val tint: Rgba,
    val haze: Rgba,
    val hazeAmount: Float,
    val skyTop: Rgba,
    val skyHorizon: Rgba,
    val sunX: Float,
    val sunHeight: Float,
    val sunColor: Rgba,
    val sunVisibility: Float,
    val rain: Float = 0f,
    val ash: Float = 0f,
) {
    /** A scene color under this mood: multiplied by [tint], then mixed toward [haze] by [hazeAmount]. */
    fun shade(c: Rgba): Rgba =
        Rgba(c.r * tint.r, c.g * tint.g, c.b * tint.b, c.a).mix(haze.copy(a = c.a), hazeAmount)

    /** Linear blend toward [other] by [f] (0 = this, 1 = other). */
    fun blend(other: AmbienceLook, f: Float): AmbienceLook {
        fun l(a: Float, b: Float) = a + (b - a) * f
        return AmbienceLook(
            tint = tint.mix(other.tint, f),
            haze = haze.mix(other.haze, f),
            hazeAmount = l(hazeAmount, other.hazeAmount),
            skyTop = skyTop.mix(other.skyTop, f),
            skyHorizon = skyHorizon.mix(other.skyHorizon, f),
            sunX = l(sunX, other.sunX),
            sunHeight = l(sunHeight, other.sunHeight),
            sunColor = sunColor.mix(other.sunColor, f),
            sunVisibility = l(sunVisibility, other.sunVisibility),
            rain = l(rain, other.rain),
            ash = l(ash, other.ash),
        )
    }
}

private fun rgb(hex: String): Rgba = requireNotNull(Rgba.parse(hex)) { "Bad color $hex" }
