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
     * Center of the island on the floor plan, in meters from the user's feet: straight ahead, a little
     * closer than the main window so the island floats in front of it, not behind it.
     */
    const val CENTER_X = 0f
    const val CENTER_Z = -1.1f

    /** Turn (degrees around +Y) that points the scene's front (+Z) at the user's starting position. */
    val FACING_YAW: Float = Math.toDegrees(atan2(-CENTER_X, -CENTER_Z).toDouble()).toFloat()

    /** Horizontal distance from the user's feet to the island's center. */
    val DISTANCE: Float = hypot(CENTER_X, CENTER_Z)

    /** Height of the ground surface above the floor at zoom 1 and below, in meters. */
    const val TABLE_HEIGHT = 1.35f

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

    /** Gap (meters) between the island's rim and the console in front of it. */
    const val CONSOLE_GAP = 0.1f

    /** The console sits this far below the ground surface, like a lectern in front of the island. */
    const val CONSOLE_DROP = 0.05f

    /** Tilt of the console (degrees around X): its top leans away so it faces up toward the eyes. */
    const val CONSOLE_PITCH = -35f

    /** When the island's front edge is closer than this to the user, the console stands on its own. */
    const val CONSOLE_MIN_CLEARANCE = 0.5f

    /** Where the console stands when the island is too big to put it in front (meters ahead / height). */
    const val CONSOLE_NEAR_DISTANCE = 0.55f
    const val CONSOLE_NEAR_HEIGHT = 1.15f

    /** Gap (meters) between the island's rim and the info panel's inner edge. */
    const val INFO_GAP = 0.08f

    /** Height range (meters) for the info panel, so it never sinks to the floor or floats over the head. */
    const val INFO_MIN_HEIGHT = 0.9f
    const val INFO_MAX_HEIGHT = 1.8f

    /** A panel's place in Stage space, turned by [yaw] (around Y) and tilted by [pitch] (around X), in degrees. */
    data class PanelPose(val x: Float, val y: Float, val z: Float, val yaw: Float, val pitch: Float = 0f)

    /** Unit vector on the floor from the user's start toward the island. */
    private fun towardIsland(): Pair<Float, Float> {
        val d = DISTANCE.takeIf { it > 1e-4f } ?: return 0f to -1f
        return CENTER_X / d to CENTER_Z / d
    }

    /** Yaw (degrees) that turns a panel at ([x], [z]) to face the user's start position. */
    fun yawToUser(x: Float, z: Float): Float = Math.toDegrees(atan2(-x, -z).toDouble()).toFloat()

    /** World radius of the island's ground disc at [zoom]. */
    fun radiusAt(zoom: Float): Float = diameterAt(zoom) / 2f

    /**
     * The console with the timeline and controls: in front of the island's rim toward the user, a little
     * below its ground and tilted up like a lectern. When the island is so big that its front edge comes
     * close to the user (or surrounds them), the console stands on its own just ahead of the user.
     */
    fun consolePose(zoom: Float): PanelPose {
        val (dx, dz) = towardIsland()
        val r = radiusAt(zoom)
        val frontEdge = DISTANCE - r
        if (frontEdge - CONSOLE_GAP < CONSOLE_MIN_CLEARANCE) {
            val x = dx * CONSOLE_NEAR_DISTANCE
            val z = dz * CONSOLE_NEAR_DISTANCE
            return PanelPose(x, CONSOLE_NEAR_HEIGHT, z, yawToUser(x, z), CONSOLE_PITCH)
        }
        val x = CENTER_X - dx * (r + CONSOLE_GAP)
        val z = CENTER_Z - dz * (r + CONSOLE_GAP)
        return PanelPose(x, surfaceHeight(zoom) - CONSOLE_DROP, z, yawToUser(x, z), CONSOLE_PITCH)
    }

    /** Height range (meters above the floor) a moved console may be put at. */
    const val CONSOLE_MIN_HEIGHT = 0.4f
    const val CONSOLE_MAX_HEIGHT = 2.2f

    /** Closest a moved console may come to the user's start (meters on the floor), so it never sits in the face. */
    const val CONSOLE_MIN_DISTANCE = 0.3f

    /**
     * The console moved by ([dx], [dy], [dz]) meters from [pose] (a drag with the hand): kept between
     * [CONSOLE_MIN_HEIGHT] and [CONSOLE_MAX_HEIGHT], at least [CONSOLE_MIN_DISTANCE] from the user, and turned
     * to face the user from its new place. The tilt stays.
     */
    fun movedConsole(pose: PanelPose, dx: Float, dy: Float, dz: Float): PanelPose {
        var x = pose.x + dx
        var z = pose.z + dz
        val d = hypot(x, z)
        if (d < CONSOLE_MIN_DISTANCE) {
            if (d < 1e-4f) { x = 0f; z = -CONSOLE_MIN_DISTANCE } else { x *= CONSOLE_MIN_DISTANCE / d; z *= CONSOLE_MIN_DISTANCE / d }
        }
        val y = (pose.y + dy).coerceIn(CONSOLE_MIN_HEIGHT, CONSOLE_MAX_HEIGHT)
        return PanelPose(x, y, z, yawToUser(x, z), pose.pitch)
    }

    /**
     * Where the info panel's inner (right) edge goes for a tapped object whose top is at ([ax], [ay], [az]):
     * beside the island on the user's left, at the object's height. When the user stands inside the island,
     * it goes just left of the object instead. A thin line connects the object to this point.
     */
    fun infoAnchor(zoom: Float, ax: Float, ay: Float, az: Float): PanelPose {
        val (dx, dz) = towardIsland()
        // Left of the view direction toward the island.
        val lx = dz
        val lz = -dx
        val (x, z) = if (userInside(zoom)) {
            (ax + lx * 0.3f) to (az + lz * 0.3f)
        } else {
            val reach = radiusAt(zoom) + INFO_GAP
            (CENTER_X + lx * reach) to (CENTER_Z + lz * reach)
        }
        val y = (ay + 0.06f).coerceIn(INFO_MIN_HEIGHT, INFO_MAX_HEIGHT)
        return PanelPose(x, y, z, yawToUser(x, z))
    }
}
