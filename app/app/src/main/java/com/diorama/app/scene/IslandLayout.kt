package com.diorama.app.scene

import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max

/**
 * Where the hologram island floats in the Stage (Full Space) and how big it is. Pure math, no SDK types.
 *
 * Stage space: meters, origin at the user's feet when the Stage opened, +Y up, -Z in front of the user.
 * The island is the diorama on a round ground disc with a rock underneath. At zoom 1 it floats at table
 * height in front of the user, about 0.8 m wide. Zooming in makes it bigger; it stays at table height
 * while its rock still clears the floor (up to [SINK_START_ZOOM]), then sinks, and from [WALK_IN_ZOOM]
 * on its ground lies on the floor and is wide enough to stand in.
 */
object IslandLayout {
    /** Radius of the island's ground disc in scene units (the square base fits inside it). */
    const val ISLAND_RADIUS = 0.225f

    /** Depth of the rock below the ground disc, in scene units. */
    const val ROCK_DEPTH = 0.2f

    /** World meters per scene unit at zoom 1: the ground disc is then about 0.8 m wide (see [diameterAt]). */
    const val BASE_WORLD_SCALE = 1.8f

    const val MIN_ZOOM = 0.5f
    const val MAX_ZOOM = 8f

    /** Zoom factor of one "bigger" / "smaller" step from the controls. */
    const val ZOOM_STEP = 1.4f

    /** Degrees of one "turn" step from the controls. */
    const val TURN_STEP = 45f

    /** Degrees the island turns per pixel of a one-handed drag. */
    const val DEGREES_PER_PIXEL = 0.3f

    /**
     * Center of the island on the floor plan, in meters from the user's feet: front-left, so the main
     * window (straight ahead) does not cover it and the user turns a little to face it.
     */
    const val CENTER_X = -0.9f
    const val CENTER_Z = -1.15f

    /** Turn (degrees around +Y) that points the scene's front (+Z) at the user's starting position. */
    val FACING_YAW: Float = Math.toDegrees(atan2(-CENTER_X, -CENTER_Z).toDouble()).toFloat()

    /** Horizontal distance from the user's feet to the island's center. */
    val DISTANCE: Float = hypot(CENTER_X, CENTER_Z)

    /** Height of the ground surface above the floor at zoom 1 and below, in meters. */
    const val TABLE_HEIGHT = 0.95f

    /** Up to this zoom the island stays at table height (its rock still clears the floor). */
    const val SINK_START_ZOOM = 2.4f

    /** From this zoom on the ground surface lies on the floor, so the user can walk into the scene. */
    const val WALK_IN_ZOOM = 4f

    /** Height of the ground surface when it lies on the floor (just above it, so it never flickers). */
    const val FLOOR_HEIGHT = 0.01f

    /** Amplitude (meters) and period (seconds) of the gentle floating motion. */
    const val BOB_AMPLITUDE = 0.008f
    const val BOB_PERIOD = 5f

    fun clampZoom(zoom: Float): Float =
        if (zoom.isFinite()) zoom.coerceIn(MIN_ZOOM, MAX_ZOOM) else 1f

    /** World meters per scene unit at [zoom]. */
    fun worldScale(zoom: Float): Float = BASE_WORLD_SCALE * clampZoom(zoom)

    /** Diameter of the ground disc in meters at [zoom]. */
    fun diameterAt(zoom: Float): Float = 2f * ISLAND_RADIUS * worldScale(zoom)

    /**
     * Height of the ground surface above the floor: table height up to [SINK_START_ZOOM], then it sinks
     * smoothly and reaches the floor at [WALK_IN_ZOOM].
     */
    fun surfaceHeight(zoom: Float): Float {
        val z = clampZoom(zoom)
        if (z <= SINK_START_ZOOM) return TABLE_HEIGHT
        if (z >= WALK_IN_ZOOM) return FLOOR_HEIGHT
        val u = (z - SINK_START_ZOOM) / (WALK_IN_ZOOM - SINK_START_ZOOM)
        val s = u * u * (3f - 2f * u)
        return TABLE_HEIGHT + (FLOOR_HEIGHT - TABLE_HEIGHT) * s
    }

    /** Height of the rock's tip above the floor (negative when it would reach below the floor). */
    fun rockTipHeight(zoom: Float): Float = surfaceHeight(zoom) - ROCK_DEPTH * worldScale(zoom)

    /** The rock and the projector beam are shown only while the rock stays above the floor. */
    fun undersideVisible(zoom: Float): Boolean = rockTipHeight(zoom) > 0.05f

    /** Length of the light beam from the floor projector up to the rock's tip (0 when hidden). */
    fun beamLength(zoom: Float): Float = if (undersideVisible(zoom)) max(0f, rockTipHeight(zoom)) else 0f

    /** True when the user, standing at the Stage origin, is inside the island's ground disc. */
    fun userInside(zoom: Float): Boolean = diameterAt(zoom) / 2f > DISTANCE

    /** Wraps a yaw angle to [0, 360). */
    fun wrapYaw(degrees: Float): Float {
        if (!degrees.isFinite()) return 0f
        val r = degrees % 360f
        return if (r < 0f) r + 360f else r
    }
}
