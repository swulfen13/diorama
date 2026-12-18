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

    /** A place on the floor plan (meters from the user's feet in Stage space). */
    data class Spot(val x: Float, val z: Float) {
        /** Turn (degrees around +Y) that points the scene's front (+Z) at the user's starting position. */
        val facingYaw: Float get() = Math.toDegrees(atan2(-x, -z).toDouble()).toFloat()

        /** Horizontal distance from the user's feet. */
        val distance: Float get() = hypot(x, z)
    }

    /** The island's usual place, straight ahead; [clearSpot] moves it when a wall is in the way. */
    val HOME = Spot(CENTER_X, CENTER_Z)

    /** Turn (degrees around +Y) that points the scene's front (+Z) at the user's starting position. */
    val FACING_YAW: Float = HOME.facingYaw

    /** Horizontal distance from the user's feet to the island's center. */
    val DISTANCE: Float = HOME.distance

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
    fun userInside(zoom: Float, c: Spot = HOME): Boolean = diameterAt(zoom) / 2f > c.distance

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
    private fun towardIsland(c: Spot): Pair<Float, Float> {
        val d = c.distance.takeIf { it > 1e-4f } ?: return 0f to -1f
        return c.x / d to c.z / d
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
    fun consolePose(zoom: Float, c: Spot = HOME): PanelPose {
        val (dx, dz) = towardIsland(c)
        val r = radiusAt(zoom)
        val frontEdge = c.distance - r
        if (frontEdge - CONSOLE_GAP < CONSOLE_MIN_CLEARANCE) {
            val x = dx * CONSOLE_NEAR_DISTANCE
            val z = dz * CONSOLE_NEAR_DISTANCE
            return PanelPose(x, CONSOLE_NEAR_HEIGHT, z, yawToUser(x, z), CONSOLE_PITCH)
        }
        val x = c.x - dx * (r + CONSOLE_GAP)
        val z = c.z - dz * (r + CONSOLE_GAP)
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
    fun infoAnchor(zoom: Float, ax: Float, ay: Float, az: Float, c: Spot = HOME): PanelPose {
        val (dx, dz) = towardIsland(c)
        // Left of the view direction toward the island.
        val lx = dz
        val lz = -dx
        val (x, z) = if (userInside(zoom, c)) {
            (ax + lx * 0.3f) to (az + lz * 0.3f)
        } else {
            val reach = radiusAt(zoom) + INFO_GAP
            (c.x + lx * reach) to (c.z + lz * reach)
        }
        val y = (ay + 0.06f).coerceIn(INFO_MIN_HEIGHT, INFO_MAX_HEIGHT)
        return PanelPose(x, y, z, yawToUser(x, z))
    }

    /** A wall (or door, window, cupboard...) seen from above: a line on the floor from (ax, az) to (bx, bz). */
    data class Wall(val ax: Float, val az: Float, val bx: Float, val bz: Float)

    /** Space (meters) kept free between the island's rim at zoom 1 and any wall. */
    const val WALL_MARGIN = 0.15f

    /** The closest the island's center may come to the user when it has to dodge walls. */
    const val NEAREST_SPOT = 0.75f

    /** Distance (meters) from the point ([px], [pz]) to [w]. */
    fun distanceToWall(px: Float, pz: Float, w: Wall): Float {
        val ex = w.bx - w.ax
        val ez = w.bz - w.az
        val len2 = ex * ex + ez * ez
        val t = if (len2 < 1e-8f) 0f else (((px - w.ax) * ex + (pz - w.az) * ez) / len2).coerceIn(0f, 1f)
        return hypot(px - (w.ax + t * ex), pz - (w.az + t * ez))
    }

    /** True when the straight line from the user's feet to ([px], [pz]) crosses [w] (the spot is behind it). */
    fun behindWall(px: Float, pz: Float, w: Wall): Boolean {
        fun cross(ax: Float, az: Float, bx: Float, bz: Float) = ax * bz - az * bx
        val d1 = cross(w.bx - w.ax, w.bz - w.az, -w.ax, -w.az)
        val d2 = cross(w.bx - w.ax, w.bz - w.az, px - w.ax, pz - w.az)
        val d3 = cross(px, pz, w.ax, w.az)
        val d4 = cross(px, pz, w.bx, w.bz)
        return d1 * d2 < 0f && d3 * d4 < 0f
    }

    /** True when an island at [c] (zoom 1) keeps [WALL_MARGIN] from every wall and none stands between it and the user. */
    fun isClear(c: Spot, walls: List<Wall>): Boolean {
        val need = radiusAt(1f) + WALL_MARGIN
        return walls.none { distanceToWall(c.x, c.z, it) < need || behindWall(c.x, c.z, it) }
    }

    /**
     * Where the island should float so it never stands in a wall: [HOME] (straight ahead) when that is free,
     * otherwise the free spot that turns the least away from straight ahead and comes the least closer, tried
     * every 15 degrees all around the user and from [HOME]'s distance in to [NEAREST_SPOT]. When nothing is
     * free (a tiny room), the spot with the most room to the nearest wall.
     */
    fun clearSpot(walls: List<Wall>): Spot {
        if (isClear(HOME, walls)) return HOME
        val candidates = buildList {
            for (step in 0..12) for (sign in if (step == 0) listOf(1) else listOf(1, -1)) {
                val angle = Math.toRadians((sign * step * 15).toDouble())
                var d = DISTANCE
                while (d >= NEAREST_SPOT - 1e-4f) {
                    add(Triple(Spot((-kotlin.math.sin(angle) * d).toFloat(), (-kotlin.math.cos(angle) * d).toFloat()), step, d))
                    d -= 0.1f
                }
            }
        }
        candidates
            .filter { isClear(it.first, walls) }
            .minByOrNull { it.second + (DISTANCE - it.third) * 10f }
            ?.let { return it.first }
        return candidates.maxByOrNull { (s) -> walls.minOf { distanceToWall(s.x, s.z, it) } }?.first ?: HOME
    }
}
