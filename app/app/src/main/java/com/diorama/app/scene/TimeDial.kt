package com.diorama.app.scene

/**
 * Math for the time dial on the diorama base: a knob that sweeps the whole timeline over
 * [SWEEP_DEGREES], like a volume knob. Turning clockwise (seen from above) moves time forward.
 */
object TimeDial {
    const val SWEEP_DEGREES = 270f

    /** Dial turn for this many degrees of horizontal drag per pixel (ray / mouse input). */
    const val DEGREES_PER_PIXEL = 0.35f

    /** Dial angle (degrees, 0 = first moment) for timeline position [t] of [count] moments. */
    fun angleFor(t: Float, count: Int): Float {
        if (count < 2) return 0f
        return t.coerceIn(0f, (count - 1).toFloat()) / (count - 1) * SWEEP_DEGREES
    }

    /** Timeline position after turning the dial by [deltaDegrees] from position [t]. */
    fun turn(t: Float, count: Int, deltaDegrees: Float): Float {
        if (count < 2) return 0f
        val next = t + deltaDegrees / SWEEP_DEGREES * (count - 1)
        return next.coerceIn(0f, (count - 1).toFloat())
    }

    /** Smallest signed difference [to] - [from] between two angles in degrees, in (-180, 180]. */
    fun angleDelta(from: Float, to: Float): Float {
        var d = (to - from) % 360f
        if (d > 180f) d -= 360f
        if (d <= -180f) d += 360f
        return d
    }
}
