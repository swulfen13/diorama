package com.diorama.app.scene

import com.pico.spatial.core.ecs.BoundingBox
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelComponent
import com.pico.spatial.core.ecs.ParticleComponent
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.particle.ParticleBlendingMode
import com.pico.spatial.core.ecs.particle.ParticleColorVaryingProperty
import com.pico.spatial.core.ecs.particle.ParticleEmissionLocation
import com.pico.spatial.core.ecs.particle.ParticleEmissionSpace
import com.pico.spatial.core.ecs.particle.ParticleEmitterShape
import com.pico.spatial.core.ecs.particle.ParticleEmitterShapeType
import com.pico.spatial.core.ecs.particle.ParticleFloatVaryingProperty
import com.pico.spatial.core.ecs.particle.ParticleMaterialType
import com.pico.spatial.core.ecs.particle.ParticleSpace
import com.pico.spatial.core.ecs.particle.ParticleVaryingPropertyType
import com.pico.spatial.core.ecs.resource.BlendingMode
import com.pico.spatial.core.ecs.resource.MaterialCullingMode
import com.pico.spatial.core.ecs.resource.MeshModel
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.PhysicallyBasedMaterial
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Int3
import com.pico.spatial.core.math.Vector2
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.core.math.Vector4
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/** Hologram cyan. */
private val HOLO = Color4(0.35f, 0.9f, 1f, 1f)
private const val SEGMENTS = 48

/** Rim glow around the ground disc (scene units, under the scaled island root). */
private const val RIM_RADIUS = IslandLayout.ISLAND_RADIUS + 0.0035f
private const val RIM_OPACITY = 0.55f
private const val HALO_OPACITY = 0.16f

/** Floor projector, in unit radius: the projector root is scaled to the island's world radius. */
private const val PAD_RADIUS = 0.38f
private const val PAD_HEIGHT = 0.03f
/** Light pillar from the pad up to the rock's tip: wide at the pad, narrow where it meets the rock. */
private const val BEAM_BOTTOM = 0.3f
private const val BEAM_TOP = 0.1f
private const val BEAM_OPACITY = 0.14f
private const val SCAN_OPACITY = 0.35f
private const val SCAN_PERIOD = 3.2f
private const val SPARK_SPEED = 0.22f

/** Leader line to the info panel: radius of the thread and of the lights at its ends (meters), opacity. */
private const val LEADER_RADIUS = 0.0012f
private const val LEADER_DOT = 0.006f
private const val LEADER_OPACITY = 0.85f

/**
 * Hologram look of the island in the Stage: a glowing cyan rim around the ground disc, and a projector on
 * the floor whose pillar of light reaches up to the rock's tip, with a scan ring running up it and sparks
 * rising in it. Only unlit/transparent materials, created once in [buildRim] and [buildProjector].
 */
class HologramBuilder {

    /** Rim glow (child of the scaled island root, so it scales with the scene). */
    class Rim(val root: Entity, val rimMaterial: UnlitMaterial, val haloMaterial: UnlitMaterial)

    /** Floor projector (child of the Stage content, unscaled; [applyProjector] sizes it). */
    class Projector(
        val root: Entity,
        val beam: Entity,
        val scan: Entity,
        val scanMaterial: UnlitMaterial,
        val sparks: ParticleComponent,
        val sparkEmitter: Entity,
    ) {
        var length = -1f
        var radius = -1f
    }

    fun buildRim(): Rim {
        val root = Entity()
        val rimMaterial = glow(RIM_OPACITY)
        val haloMaterial = glow(HALO_OPACITY)
        val baseTop = BASE_THICKNESS / 2f
        val rim = Entity().apply {
            components.set(ModelComponent(tube(RIM_RADIUS, RIM_RADIUS, -baseTop - 0.004f, baseTop + 0.0015f, "holo-rim"), rimMaterial))
        }
        val halo = Entity().apply {
            components.set(ModelComponent(annulus(RIM_RADIUS + 0.002f, RIM_RADIUS + 0.05f, -baseTop - 0.002f, "holo-halo"), haloMaterial))
        }
        root.addChild(rim)
        root.addChild(halo)
        return Rim(root, rimMaterial, haloMaterial)
    }

    fun buildProjector(): Projector {
        val root = Entity()
        val padMaterial = PhysicallyBasedMaterial.create().apply {
            setBaseColor(Color4(0.1f, 0.13f, 0.17f, 1f))
            setMetallic(0.7f)
            setRoughness(0.35f)
        }
        val pad = Entity().apply { components.set(ModelComponent(MeshResource.createCylinder(PAD_HEIGHT, PAD_RADIUS), padMaterial)) }
        pad.transform().position = Vector3(0f, PAD_HEIGHT / 2f, 0f)
        val padRing = Entity().apply {
            components.set(ModelComponent(annulus(PAD_RADIUS * 0.72f, PAD_RADIUS * 0.92f, PAD_HEIGHT + 0.001f, "holo-pad-ring"), glow(0.9f)))
        }
        // Unit-height pillar of light, scaled in y to the beam length by applyProjector.
        val beam = Entity().apply { components.set(ModelComponent(tube(BEAM_BOTTOM, BEAM_TOP, 0f, 1f, "holo-beam"), glow(BEAM_OPACITY))) }
        val scanMaterial = glow(SCAN_OPACITY)
        val scan = Entity().apply { components.set(ModelComponent(annulus(0.75f, 1f, 0f, "holo-scan"), scanMaterial)) }

        val sparks = sparkParticles()
        val sparkEmitter = Entity().apply { components.set(sparks) }
        sparkEmitter.transform().position = Vector3(0f, PAD_HEIGHT, 0f)

        listOf(pad, padRing, beam, scan).forEach(root::addChild)
        return Projector(root, beam, scan, scanMaterial, sparks, sparkEmitter)
    }

    /**
     * Places the projector on the floor under the island ([centerX], [centerZ] in Stage space) and sizes
     * its light: [radius] is the island's world radius (the projector scales with it), [length] the height
     * of the rock's tip above the floor. Hidden when [visible] is false (the island lies on the floor).
     */
    fun applyProjector(p: Projector, centerX: Float, centerZ: Float, radius: Float, length: Float, visible: Boolean) {
        p.root.enabled = visible
        p.sparkEmitter.enabled = visible
        if (!visible) return
        p.root.transform().apply {
            position = Vector3(centerX, 0f, centerZ)
            scaleVector = Vector3(radius, 1f, radius)
        }
        p.beam.transform().scaleVector = Vector3(1f, max(length, 0.01f), 1f)
        p.sparkEmitter.transform().position = Vector3(centerX, PAD_HEIGHT, centerZ)
        if (abs(length - p.length) > 0.03f || abs(radius - p.radius) > 0.03f) {
            p.length = length
            p.radius = radius
            p.sparks.emitterShape = sparkShape(radius)
            val life = max(length, 0.05f) / SPARK_SPEED
            p.sparks.mainSimulation.lifetime = ParticleFloatVaryingProperty(ParticleVaryingPropertyType.CONSTANT, life * 0.8f, life)
        }
    }

    /**
     * Per-frame hologram motion at [seconds]: the rim flickers gently and the scan ring runs up the light
     * from the pad to the rock's tip ([length] meters) and fades out at the top.
     */
    fun animate(rim: Rim?, projector: Projector?, length: Float, seconds: Float) {
        rim?.let {
            val pulse = 0.85f + 0.15f * sin(seconds * 2.3f) + 0.04f * sin(seconds * 17f)
            it.rimMaterial.setOpacity((RIM_OPACITY * pulse).coerceIn(0f, 1f))
            it.haloMaterial.setOpacity((HALO_OPACITY * pulse).coerceIn(0f, 1f))
        }
        val p = projector ?: return
        if (!p.root.enabled) return
        val u = (seconds % SCAN_PERIOD) / SCAN_PERIOD
        val r = BEAM_BOTTOM + (BEAM_TOP - BEAM_BOTTOM) * u
        p.scan.transform().apply {
            position = Vector3(0f, PAD_HEIGHT + u * (length - PAD_HEIGHT), 0f)
            scaleVector = Vector3(r, 1f, r)
        }
        p.scanMaterial.setOpacity(SCAN_OPACITY * sin(u * Math.PI.toFloat()))
    }

    /** Thin glowing line from a tapped object to its info panel, with a small light at each end (Stage space). */
    class Leader(val root: Entity, val yawHolder: Entity, val pitchHolder: Entity, val line: Entity, val start: Entity, val end: Entity)

    fun buildLeader(): Leader {
        val root = Entity()
        val yawHolder = Entity()
        val pitchHolder = Entity()
        // Unit-length thread along +Y from 0 to 1, stretched to the distance by applyLeader.
        val line = Entity().apply { components.set(ModelComponent(tube(LEADER_RADIUS, LEADER_RADIUS, 0f, 1f, "holo-leader"), glow(LEADER_OPACITY))) }
        val dotMesh = MeshResource.createSphere(LEADER_DOT)
        val dotMaterial = glow(0.95f)
        val start = Entity().apply { components.set(ModelComponent(dotMesh, dotMaterial)) }
        val end = Entity().apply { components.set(ModelComponent(dotMesh, dotMaterial)) }
        root.addChild(yawHolder)
        yawHolder.addChild(pitchHolder)
        pitchHolder.addChild(line)
        root.addChild(start)
        root.addChild(end)
        root.enabled = false
        return Leader(root, yawHolder, pitchHolder, line, start, end)
    }

    /** Stretches the leader from [from] to [to] (Stage space), or hides it when either is null. */
    fun applyLeader(leader: Leader, from: Vector3?, to: Vector3?) {
        if (from == null || to == null) {
            leader.root.enabled = false
            return
        }
        val dx = to.x - from.x
        val dy = to.y - from.y
        val dz = to.z - from.z
        val length = sqrt(dx * dx + dy * dy + dz * dz)
        if (length < 1e-3f) {
            leader.root.enabled = false
            return
        }
        // +Y tilted by pitch around X, then turned by yaw around Y, points along (dx, dy, dz).
        val pitch = Math.toDegrees(acos((dy / length).coerceIn(-1f, 1f)).toDouble()).toFloat()
        val yaw = Math.toDegrees(atan2(dx, dz).toDouble()).toFloat()
        leader.yawHolder.transform().apply {
            position = from
            eulerAngles = EulerAngles(0f, yaw, 0f)
        }
        leader.pitchHolder.transform().eulerAngles = EulerAngles(pitch, 0f, 0f)
        leader.line.transform().scaleVector = Vector3(1f, length, 1f)
        leader.start.transform().position = from
        leader.end.transform().position = to
        leader.root.enabled = true
    }

    private fun glow(opacity: Float) = UnlitMaterial.create(BlendingMode.TRANSPARENT).apply {
        setBaseColor(HOLO)
        setOpacity(opacity)
        setCullingMode(MaterialCullingMode.NONE)
    }

    private fun sparkShape(radius: Float) = ParticleEmitterShape(
        type = ParticleEmitterShapeType.BOX,
        size = Vector3(radius * 0.35f, 0.002f, radius * 0.35f),
        emissionLocation = ParticleEmissionLocation.VOLUME,
        vertexCount = Int3(1, 1, 1),
        emissionSpace = ParticleEmissionSpace.LOCAL,
        emissionDirection = Vector3(0f, 1f, 0f),
        radialSpan = 360f,
        torusInnerRadius = 0f,
    )

    /** Small cyan sparks rising from the pad up the cone of light. */
    private fun sparkParticles() = ParticleComponent().apply {
        isEmitting = true
        isLoop = true
        isMainSimulationEnabled = true
        emitterShape = sparkShape(0.4f)
        birthRateFull = ParticleFloatVaryingProperty(ParticleVaryingPropertyType.CONSTANT, 18f, 18f)
        mainSimulation.apply {
            simulationSpace = ParticleSpace.LOCAL
            descriptionSpace = ParticleSpace.LOCAL
            maxParticleCount = 200
            val c = Color4(0.35f, 0.9f, 1f, 0.8f)
            startColor = ParticleColorVaryingProperty(ParticleVaryingPropertyType.CONSTANT, c, c)
            startSize = ParticleFloatVaryingProperty(ParticleVaryingPropertyType.CONSTANT, 0.004f, 0.004f)
            startSpeed = ParticleFloatVaryingProperty(ParticleVaryingPropertyType.CONSTANT, SPARK_SPEED, SPARK_SPEED)
            lifetime = ParticleFloatVaryingProperty(ParticleVaryingPropertyType.CONSTANT, 3f, 4f)
            emitSpreadingAngle = 0f
            isMotionEnabled = true
            acceleration = Vector3(0f, 0f, 0f)
            material.materialType = ParticleMaterialType.DEFAULT_UNLIT
            material.blendingMode = ParticleBlendingMode.ALPHA
        }
    }

    /** Open tube (no caps) from radius [r0] at [y0] to radius [r1] at [y1], around the Y axis. */
    private fun tube(r0: Float, r1: Float, y0: Float, y1: Float, name: String): MeshResource {
        val positions = ArrayList<Vector3>()
        val normals = ArrayList<Vector3>()
        for (i in 0..SEGMENTS) {
            val a = i * 2.0 * Math.PI / SEGMENTS
            val c = cos(a).toFloat(); val s = sin(a).toFloat()
            positions += Vector3(c * r0, y0, s * r0); normals += Vector3(c, 0f, s)
            positions += Vector3(c * r1, y1, s * r1); normals += Vector3(c, 0f, s)
        }
        val indices = ArrayList<Int>()
        for (i in 0 until SEGMENTS) {
            val b = 2 * i
            indices += listOf(b, b + 1, b + 2, b + 1, b + 3, b + 2)
        }
        val r = max(r0, r1)
        return mesh(positions, normals, indices, Vector3(0f, (y0 + y1) / 2f, 0f), Vector3(r, abs(y1 - y0) / 2f + 1e-4f, r), name)
    }

    /** Flat ring between [inner] and [outer] radius at height [y], facing up (drawn from both sides). */
    private fun annulus(inner: Float, outer: Float, y: Float, name: String): MeshResource {
        val positions = ArrayList<Vector3>()
        val normals = ArrayList<Vector3>()
        for (i in 0..SEGMENTS) {
            val a = i * 2.0 * Math.PI / SEGMENTS
            val c = cos(a).toFloat(); val s = sin(a).toFloat()
            positions += Vector3(c * inner, y, s * inner); normals += Vector3(0f, 1f, 0f)
            positions += Vector3(c * outer, y, s * outer); normals += Vector3(0f, 1f, 0f)
        }
        val indices = ArrayList<Int>()
        for (i in 0 until SEGMENTS) {
            val b = 2 * i
            indices += listOf(b, b + 2, b + 1, b + 1, b + 2, b + 3)
        }
        return mesh(positions, normals, indices, Vector3(0f, y, 0f), Vector3(outer, 1e-4f, outer), name)
    }

    private fun mesh(
        positions: List<Vector3>,
        normals: List<Vector3>,
        indices: List<Int>,
        center: Vector3,
        halfExtents: Vector3,
        name: String,
    ): MeshResource {
        val model = MeshModel(
            positions = positions,
            triangleIndices = indices,
            normals = normals,
            tangents = List(positions.size) { Vector4(1f, 0f, 0f, 1f) },
            uv0 = List(positions.size) { Vector2(0f, 0f) },
            colors = List(positions.size) { Color4(1f, 1f, 1f, 1f) },
        )
        return MeshResource.createWithMeshModel(model = model, bounds = BoundingBox(center, halfExtents), name = name)
    }

    private fun Entity.transform(): TransformComponent =
        components.get(TransformComponent::class.java) ?: TransformComponent().also { components.set(it) }
}
