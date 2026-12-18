package com.diorama.app.scene

import android.util.Log
import com.pico.spatial.core.ecs.BoundingBox
import com.pico.spatial.core.ecs.CollisionComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.InteractableComponent
import com.pico.spatial.core.ecs.ModelComponent
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.Material
import com.pico.spatial.core.ecs.resource.MeshModel
import com.pico.spatial.core.ecs.resource.MaterialCullingMode
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.PhysicallyBasedMaterial
import com.pico.spatial.core.ecs.resource.PhysicsMaterialResource
import com.pico.spatial.core.ecs.resource.ShapeResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Quat
import com.pico.spatial.core.math.Vector2
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.core.math.Vector4
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private const val TAG = "DioramaScene"

/** Thickness of the base plate in meters. */
const val BASE_THICKNESS = 0.02f
private const val BASE_TOP = BASE_THICKNESS / 2f

/** Time dial: front-right corner of the base, clear of the ships. */
private const val DIAL_X = 0.115f
private const val DIAL_Z = 0.115f
private const val DIAL_RADIUS = 0.022f
private const val DIAL_HEIGHT = 0.012f
private const val DIAL_COLOR = "#B8893B"
private const val DIAL_POINTER_COLOR = "#F2E6C9"

/** Color of a tapped (selected) object. Model parts are tinted toward it so their shape stays readable. */
private const val HIGHLIGHT_COLOR = "#F2C94C"
private const val HIGHLIGHT_MIX = 0.6f

/** Island underside: earth band below the ground disc and the rock cone below it. */
private const val EARTH_COLOR = "#6E4C30"
private const val ROCK_COLOR = "#5C5248"
private const val STONE_COUNT = 5

/** Lit (physically based) materials give the models shading; false = flat unlit colors. */
private const val LIT_MATERIALS = true
private const val EMISSIVE_SHARE = 0.15f

/**
 * Turns a [ScenePlan] into Entities under a scene root. Meshes are reused per shape + size and
 * materials per color, for the lifetime of one built scene.
 */
class SceneBuilder {
    private val meshes = mutableMapOf<String, MeshResource>()

    /** Scene colors, one material per planned color; recolored in place when the ambience changes. */
    private val materials = mutableMapOf<String, Material>()

    /** Colors that ignore the ambience: the time dial and the highlight of a selected object. */
    private val fixedMaterials = mutableMapOf<String, Material>()

    /** Mood the scene materials are currently shaded with. */
    private var look: AmbienceLook = Ambience.DEFAULT.look
    private val physicsMaterial by lazy { PhysicsMaterialResource() }

    /** Part entities of every built-in model (keyed by the model's root), with their color roles. */
    private val modelParts = mutableMapOf<Entity, List<Pair<Entity, PartColor>>>()

    /**
     * A loaded model waiting for bounds-based placement once it is attached. After placement,
     * [centerCorrection] is the [x, z] shift from the object's center to its Entity origin.
     */
    class PendingModel(val entity: Entity, val obj: SceneObject) {
        var centerCorrection: Pair<Float, Float> = 0f to 0f
    }

    /** Base plate, centered at the origin; its top face is at y = BASE_THICKNESS / 2. */
    fun buildBase(ground: Ground): Entity {
        val size = Vector3(ScenePlan.BASE_SIZE, BASE_THICKNESS, ScenePlan.BASE_SIZE)
        val mesh = meshes.getOrPut("base") { MeshResource.createBox(size, 0.005f) }
        return Entity().apply { components.set(ModelComponent(mesh, material(ground.color))) }
    }

    /**
     * Hologram island ground: a round disc of the plan's ground color, centered at the origin with its
     * top face at y = BASE_THICKNESS / 2 like the square base, so every object stands on it unchanged.
     * It is tappable/draggable, so a drag anywhere on the island can turn it.
     */
    fun buildIslandTop(ground: Ground): Entity {
        val r = IslandLayout.ISLAND_RADIUS
        // Not a machined disc but a piece of land: a flat middle where the scene stands, an irregular shore
        // that rolls off softly, and a crumbly earth wall down to the rock.
        val segments = 64
        val random = java.util.Random(11L)
        val phase = List(3) { random.nextFloat() * 6.283f }
        fun wobble(i: Int, amount: Float): Float {
            val a = i * 6.283f / segments
            val n = 0.5f * sin(3 * a + phase[0]) + 0.3f * sin(7 * a + phase[1]) + 0.2f * sin(13 * a + phase[2])
            return 1f - amount * (0.5f + 0.5f * n) // only shrinks, so the glowing rim always stays outside
        }
        fun ring(radius: (Int) -> Float, y: (Int) -> Float) = List(segments) { i ->
            val a = i * 2.0 * Math.PI / segments
            floatArrayOf((cos(a) * radius(i)).toFloat(), y(i), (sin(a) * radius(i)).toFloat())
        }
        val top = BASE_TOP
        val flat = ring({ r * 0.86f * wobble(it, 0.05f) }, { top })
        val shoulder = ring({ r * 0.95f * wobble(it, 0.04f) }, { top - 0.0025f })
        val edge = ring({ r * wobble(it, 0.035f) }, { top - 0.007f - 0.002f * random.nextFloat() })
        val bottom = ring({ r * 0.97f * wobble(it, 0.05f) }, { -BASE_TOP - 0.004f * random.nextFloat() })
        val center = floatArrayOf(0f, top, 0f)
        fun soup(build: (MutableList<Float>) -> Unit) = ArrayList<Float>().also(build).toFloatArray()
        fun MutableList<Float>.tri(a: FloatArray, b: FloatArray, c: FloatArray) { addAll(a.toList()); addAll(b.toList()); addAll(c.toList()) }
        fun MutableList<Float>.band(upper: List<FloatArray>, lower: List<FloatArray>) {
            for (i in 0 until segments) {
                val j = (i + 1) % segments
                tri(upper[i], upper[j], lower[i]); tri(upper[j], lower[j], lower[i])
            }
        }
        val land = soup { t ->
            for (i in 0 until segments) t.tri(center, flat[(i + 1) % segments], flat[i])
            t.band(flat, shoulder)
            t.band(shoulder, edge)
        }
        val wall = soup { t -> t.band(edge, bottom) }
        val wallEntity = Entity().apply {
            components.set(ModelComponent(meshes.getOrPut("island-wall") { customMesh(wall, "island-wall") }, material(EARTH_COLOR)))
        }
        return Entity().apply {
            components.set(ModelComponent(meshes.getOrPut("island-land") { customMesh(land, "island-land") }, material(ground.color)))
            addChild(wallEntity)
            components.set(InteractableComponent())
            components.set(
                CollisionComponent(
                    collisionShape = listOf(ShapeResource.createBox(Vector3(2 * r, BASE_THICKNESS, 2 * r))),
                    physicsMaterial = physicsMaterial,
                )
            )
        }
    }

    /** Rock under the island: a jagged cone with a band of earth on top, and a few floating stones. */
    class IslandRock(val root: Entity, val stones: Entity)

    /**
     * Builds the island's underside below the ground disc: an earth band, a jagged rock cone down to
     * [IslandLayout.ROCK_DEPTH], and small stones floating around it ([IslandRock.stones] can spin).
     * Shaded with the ambience like the rest of the scene. Deterministic: the same shape every time.
     */
    fun buildIslandRock(): IslandRock {
        val root = Entity()
        root.transform().position = Vector3(0f, -BASE_TOP, 0f)
        val random = java.util.Random(7L)
        val r0 = IslandLayout.ISLAND_RADIUS * 0.985f
        val depth = IslandLayout.ROCK_DEPTH
        // (depth fraction, radius fraction, jitter) per ring, top to tip.
        val rings = listOf(
            Triple(0f, 1f, 0.02f),
            Triple(0.12f, 0.93f, 0.08f),
            Triple(0.3f, 0.76f, 0.16f),
            Triple(0.5f, 0.55f, 0.2f),
            Triple(0.72f, 0.32f, 0.22f),
        )
        val segments = 16
        val points = rings.map { (d, rf, jitter) ->
            List(segments) { i ->
                val a = (i + (random.nextFloat() - 0.5f) * 0.5f * (if (d == 0f) 0f else 1f)) / segments * 2.0 * Math.PI
                val r = r0 * rf * (1f + (random.nextFloat() * 2f - 1f) * jitter)
                val y = -d * depth + if (d == 0f) 0f else (random.nextFloat() - 0.5f) * 0.012f
                floatArrayOf((cos(a) * r).toFloat(), y, (sin(a) * r).toFloat())
            }
        }
        val tip = floatArrayOf(0.012f, -depth, -0.008f)

        fun band(from: Int, to: Int): FloatArray {
            val soup = ArrayList<Float>()
            fun tri(a: FloatArray, b: FloatArray, c: FloatArray) { soup.addAll(a.toList()); soup.addAll(b.toList()); soup.addAll(c.toList()) }
            for (k in from until to) {
                val upper = points[k]
                val lower = points.getOrNull(k + 1)
                for (i in 0 until segments) {
                    val j = (i + 1) % segments
                    if (lower == null) {
                        tri(upper[i], upper[j], tip)
                    } else {
                        tri(upper[i], upper[j], lower[i])
                        tri(upper[j], lower[j], lower[i])
                    }
                }
            }
            return soup.toFloatArray()
        }

        val earth = Entity().apply {
            components.set(ModelComponent(meshes.getOrPut("island-earth") { customMesh(band(0, 1), "island-earth") }, material(EARTH_COLOR)))
        }
        val rock = Entity().apply {
            components.set(ModelComponent(meshes.getOrPut("island-rock") { customMesh(band(1, rings.size), "island-rock") }, material(ROCK_COLOR)))
            components.set(InteractableComponent())
            components.set(
                CollisionComponent(
                    collisionShape = listOf(
                        ShapeResource.createBox(Vector3(1.6f * r0, 0.5f * depth, 1.6f * r0))
                            .offsetByTranslation(Vector3(0f, -0.25f * depth, 0f)),
                    ),
                    physicsMaterial = physicsMaterial,
                )
            )
        }
        root.addChild(earth)
        root.addChild(rock)

        // Floating stones around the rock, as if they broke off and drift with the island.
        val stones = Entity()
        repeat(STONE_COUNT) { i ->
            val size = 0.012f + random.nextFloat() * 0.014f
            val mesh = meshes.getOrPut("island-stone-$i") { customMesh(stoneTriangles(size, random), "island-stone-$i") }
            val a = i * 2.0 * Math.PI / STONE_COUNT + random.nextFloat() * 0.5
            val r = IslandLayout.ISLAND_RADIUS * (1.12f + random.nextFloat() * 0.18f)
            val stone = Entity().apply { components.set(ModelComponent(mesh, material(ROCK_COLOR))) }
            stone.transform().position = Vector3((cos(a) * r).toFloat(), -0.03f - random.nextFloat() * 0.08f, (sin(a) * r).toFloat())
            stones.addChild(stone)
        }
        root.addChild(stones)
        return IslandRock(root, stones)
    }

    /** A small jagged octahedron as a triangle soup, roughly [size] across. */
    private fun stoneTriangles(size: Float, random: java.util.Random): FloatArray {
        fun j() = size / 2f * (0.7f + random.nextFloat() * 0.6f)
        val px = floatArrayOf(j(), 0f, 0f); val nx = floatArrayOf(-j(), 0f, 0f)
        val py = floatArrayOf(0f, j(), 0f); val ny = floatArrayOf(0f, -j() * 1.4f, 0f)
        val pz = floatArrayOf(0f, 0f, j()); val nz = floatArrayOf(0f, 0f, -j())
        val faces = listOf(
            listOf(px, py, pz), listOf(pz, py, nx), listOf(nx, py, nz), listOf(nz, py, px),
            listOf(pz, ny, px), listOf(nx, ny, pz), listOf(nz, ny, nx), listOf(px, ny, nz),
        )
        return faces.flatMap { f -> f.flatMap { it.toList() } }.toFloatArray()
    }

    /** Time dial on the base: [root] stays still and carries one tick per moment; [knob] turns. */
    class Dial(val root: Entity, val knob: Entity)

    /**
     * Builds the time dial at the front-right corner of the base, with one tick per moment over
     * [TimeDial.SWEEP_DEGREES]. Only the knob is interactable.
     */
    fun buildDial(momentCount: Int): Dial {
        val root = Entity()
        root.transform().position = Vector3(DIAL_X, BASE_TOP, DIAL_Z)

        val knobMesh = meshes.getOrPut("dial") { MeshResource.createCylinder(DIAL_HEIGHT, DIAL_RADIUS) }
        val knob = Entity().apply {
            components.set(ModelComponent(knobMesh, fixedMaterial(DIAL_COLOR)))
            components.set(InteractableComponent())
            components.set(
                CollisionComponent(
                    collisionShape = listOf(ShapeResource.createBox(Vector3(2 * DIAL_RADIUS, DIAL_HEIGHT, 2 * DIAL_RADIUS))),
                    physicsMaterial = physicsMaterial,
                )
            )
        }
        knob.transform().position = Vector3(0f, DIAL_HEIGHT / 2f, 0f)
        root.addChild(knob)

        // Pointer line on top of the knob, from the center toward the rim (rotates with the knob).
        val pointerMesh = meshes.getOrPut("dial-pointer") {
            MeshResource.createBox(Vector3(0.003f, 0.002f, DIAL_RADIUS * 0.8f), 0.0005f)
        }
        val pointer = Entity().apply { components.set(ModelComponent(pointerMesh, fixedMaterial(DIAL_POINTER_COLOR))) }
        pointer.transform().position = Vector3(0f, DIAL_HEIGHT / 2f + 0.001f, DIAL_RADIUS * 0.4f)
        knob.addChild(pointer)

        // Ticks around the knob, one per moment. Angle 0 points toward the viewer (+Z).
        val tickMesh = meshes.getOrPut("dial-tick") { MeshResource.createBox(Vector3(0.002f, 0.002f, 0.006f), 0.0005f) }
        repeat(momentCount) { i ->
            val angle = TimeDial.angleFor(i.toFloat(), momentCount)
            val rad = Math.toRadians(angle.toDouble())
            val r = DIAL_RADIUS + 0.007f
            val tick = Entity().apply { components.set(ModelComponent(tickMesh, fixedMaterial(DIAL_POINTER_COLOR))) }
            tick.transform().apply {
                // Clockwise seen from above = negative rotation around +Y.
                position = Vector3((-sin(rad) * r).toFloat(), 0.001f, (cos(rad) * r).toFloat())
                eulerAngles = EulerAngles(0f, -angle, 0f)
            }
            root.addChild(tick)
        }
        return Dial(root, knob)
    }

    /** Turns the knob to timeline position [t]. */
    fun applyDial(dial: Dial, t: Float, momentCount: Int) {
        dial.knob.transform().eulerAngles = EulerAngles(0f, -TimeDial.angleFor(t, momentCount), 0f)
    }

    /**
     * Built-in model, box or sphere, fully placed: one tappable Entity (tree) per plan object, its
     * origin at the object's center. Returns null for `shape: model`, which is loaded with [loadModel].
     */
    fun buildObject(obj: SceneObject): Entity? {
        obj.modelKind?.let { return buildModel(obj, it) }
        return buildPrimitive(obj)
    }

    /**
     * A built-in model from [ModelLibrary]: a root Entity carrying one collision box over the whole
     * model (tap anywhere on it), with one child Entity per part.
     */
    private fun buildModel(obj: SceneObject, kind: ModelKind): Entity {
        val (sx, sy, sz) = obj.size
        val root = Entity().apply {
            components.set(InteractableComponent())
            components.set(
                CollisionComponent(
                    collisionShape = listOf(ShapeResource.createBox(Vector3(sx, sy, sz))),
                    physicsMaterial = physicsMaterial,
                )
            )
        }
        root.transform().apply {
            position = Vector3(obj.position[0], BASE_TOP + obj.elevation + sy / 2f, obj.position[1])
            eulerAngles = EulerAngles(0f, obj.rotationY, 0f)
        }
        val parts = ModelLibrary.parts(kind, V3(sx, sy, sz))
        // Part coordinates have their origin at the bottom center of the object's box.
        val down = sy / 2f
        modelParts[root] = parts.mapIndexed { i, part ->
            val shape = part.shape
            val mesh = when (shape) {
                PartShape.Box -> meshes.getOrPut("unit-box") { MeshResource.createBox(Vector3(1f, 1f, 1f), 0f) }
                PartShape.Sphere -> meshes.getOrPut("unit-sphere") { MeshResource.createSphere(0.5f) }
                PartShape.Cylinder, is PartShape.Rod -> meshes.getOrPut("unit-cylinder") { MeshResource.createCylinder(1f, 0.5f) }
                PartShape.Cone -> meshes.getOrPut("unit-cone") { MeshResource.createCone(1f, 0.5f) }
                is PartShape.Mesh -> meshes.getOrPut("${kind.id}:$sx:$sy:$sz:$i") { customMesh(shape.triangles, "${kind.id}-$i", shape.normals) }
            }
            val entity = Entity().apply { components.set(ModelComponent(mesh, partMaterial(part.color, obj.color, false))) }
            entity.transform().apply {
                when (shape) {
                    is PartShape.Rod -> {
                        val d = shape.to - shape.from
                        val length = d.length()
                        position = Vector3(part.center.x, part.center.y - down, part.center.z)
                        quaternion = rotationFromUp(d * (1f / length))
                        scaleVector = Vector3(2 * shape.radius, length, 2 * shape.radius)
                    }
                    // Mesh vertices are already in object coordinates.
                    is PartShape.Mesh -> position = Vector3(0f, -down, 0f)
                    else -> {
                        position = Vector3(part.center.x, part.center.y - down, part.center.z)
                        scaleVector = Vector3(part.size.x, part.size.y, part.size.z)
                    }
                }
            }
            root.addChild(entity)
            entity to part.color
        }
        return root
    }

    /** Box or sphere, fully placed. Returns null for `model`, which is loaded with [loadModel]. */
    private fun buildPrimitive(obj: SceneObject): Entity? {
        val (sx, sy, sz) = obj.size
        val mesh = when (obj.shape) {
            Shape.BOX -> meshes.getOrPut("box:$sx:$sy:$sz") { MeshResource.createBox(Vector3(sx, sy, sz), 0.001f) }
            Shape.SPHERE -> meshes.getOrPut("sphere:$sx") { MeshResource.createSphere(sx / 2f) }
            Shape.MODEL -> return null
        }
        val height = if (obj.shape == Shape.SPHERE) sx else sy
        val shape = when (obj.shape) {
            Shape.SPHERE -> ShapeResource.createSphere(sx / 2f)
            else -> ShapeResource.createBox(Vector3(sx, sy, sz))
        }
        val entity = Entity().apply {
            components.set(ModelComponent(mesh, material(obj.color)))
            // Tappable: the Diorama window shows the object's info when it is tapped.
            components.set(InteractableComponent())
            components.set(CollisionComponent(collisionShape = listOf(shape), physicsMaterial = physicsMaterial))
        }
        entity.transform().apply {
            position = Vector3(obj.position[0], BASE_TOP + obj.elevation + height / 2f, obj.position[1])
            eulerAngles = EulerAngles(0f, obj.rotationY, 0f)
        }
        return entity
    }

    suspend fun loadModel(obj: SceneObject): PendingModel? = try {
        PendingModel(Entity.loadSuspend("asset://${obj.asset}"), obj)
    } catch (e: Exception) {
        Log.e(TAG, "Failed to load model ${obj.asset} for '${obj.id}'", e)
        null
    }

    /**
     * Scales a loaded model to its planned footprint and stands it on the base at its planned
     * position. [owner] must share axes with the base (scene root still unfitted).
     */
    fun placeModel(model: PendingModel, owner: Entity): Boolean {
        val transform = model.entity.transform()
        transform.scaleVector = Vector3(1f, 1f, 1f)
        transform.position = Vector3(0f, 0f, 0f)
        transform.eulerAngles = EulerAngles(0f, model.obj.rotationY, 0f)

        val raw = model.entity.getVisualBounds(owner, true, true)
        if (raw.isEmpty()) return false
        val footprint = max(raw.size.x, raw.size.z)
        if (footprint <= 0f) return false
        val scale = max(model.obj.size[0], model.obj.size[2]) / footprint
        transform.scaleVector = Vector3(scale, scale, scale)

        val scaled = model.entity.getVisualBounds(owner, true, true)
        model.centerCorrection = -scaled.center.x to -scaled.center.z
        transform.position = Vector3(
            model.obj.position[0] - scaled.center.x,
            BASE_TOP + model.obj.elevation - scaled.min.y,
            model.obj.position[1] - scaled.center.z,
        )

        // Tappable like every other object: one collision box over the model's own bounds.
        if (model.entity.components.get(CollisionComponent::class.java) == null) {
            val local = model.entity.getVisualBounds(model.entity, true, true)
            if (!local.isEmpty()) {
                val c = local.center
                model.entity.components.set(InteractableComponent())
                model.entity.components.set(
                    CollisionComponent(
                        collisionShape = listOf(ShapeResource.createBox(local.size).offsetByTranslation(Vector3(c.x, c.y, c.z))),
                        physicsMaterial = physicsMaterial,
                    )
                )
            }
        }
        return true
    }

    /** Moves an object to a timeline state: new center [x, z] (height unchanged) and visibility. */
    fun applyState(entity: Entity, state: ObjectState, centerCorrection: Pair<Float, Float> = 0f to 0f) {
        val transform = entity.transform()
        val y = transform.position.y
        transform.position = Vector3(state.x + centerCorrection.first, y, state.z + centerCorrection.second)
        entity.enabled = state.visible
    }

    /**
     * Shows an object in its planned colors, or highlighted while it is selected: primitives turn
     * the highlight color, built-in model parts are tinted toward it.
     */
    fun setHighlighted(entity: Entity, obj: SceneObject, highlighted: Boolean) {
        val parts = modelParts[entity]
        if (parts != null) {
            parts.forEach { (part, role) ->
                part.components.get(ModelComponent::class.java)?.materials?.set(0, partMaterial(role, obj.color, highlighted))
            }
            return
        }
        val model = entity.components.get(ModelComponent::class.java) ?: return
        model.materials[0] = if (highlighted) fixedMaterial(HIGHLIGHT_COLOR) else material(obj.color)
    }

    /** Material for a model part with color [role]; MAIN/DARK/LIGHT derive from the object's [mainHex]. */
    private fun partMaterial(role: PartColor, mainHex: String, highlighted: Boolean): Material {
        val main = Rgba.parse(mainHex) ?: Rgba(1f, 1f, 1f, 1f)
        var c = when (role) {
            PartColor.MAIN -> main
            PartColor.DARK -> main.mix(Rgba(0f, 0f, 0f, 1f), 0.35f)
            PartColor.LIGHT -> main.mix(Rgba(1f, 1f, 1f, 1f), 0.4f)
            else -> Rgba.parse(role.fixedHex!!)!!
        }
        if (highlighted) return fixedMaterial(c.mix(Rgba.parse(HIGHLIGHT_COLOR)!!, HIGHLIGHT_MIX).toHex())
        return material(c.toHex())
    }

    /**
     * Shades every scene material with [newLook] (see [AmbienceLook.shade]). Materials are shared per
     * color, so this recolors the whole scene with one update per color, without creating materials.
     */
    fun applyAmbience(newLook: AmbienceLook) {
        if (newLook == look) return
        look = newLook
        materials.forEach { (hex, material) -> if (material.valid) setColor(material, look.shade(parseColor(hex))) }
    }

    /**
     * Scene material for [hex], shaded with the current ambience. The runtime releases a material once no
     * entity uses it any more (e.g. while its only object is highlighted), so a released one is recreated.
     */
    private fun material(hex: String): Material = materials[hex]?.takeIf { it.valid }
        ?: createMaterial().also { setColor(it, look.shade(parseColor(hex))); materials[hex] = it }

    /** Material for [hex] that keeps its color in every ambience (recreated after release, see [material]). */
    private fun fixedMaterial(hex: String): Material = fixedMaterials[hex]?.takeIf { it.valid }
        ?: createMaterial().also { setColor(it, parseColor(hex)); fixedMaterials[hex] = it }

    private fun parseColor(hex: String) = Rgba.parse(hex) ?: Rgba(1f, 1f, 1f, 1f)

    private fun createMaterial(): Material =
        if (LIT_MATERIALS) {
            PhysicallyBasedMaterial.create().apply {
                setRoughness(0.85f)
                setMetallic(0f)
                // Sails and other thin parts are single surfaces: draw both sides.
                setCullingMode(MaterialCullingMode.NONE)
            }
        } else {
            UnlitMaterial.create().apply { setCullingMode(MaterialCullingMode.NONE) }
        }

    private fun setColor(material: Material, c: Rgba) {
        val color = Color4(c.r, c.g, c.b, c.a)
        when (material) {
            is PhysicallyBasedMaterial -> {
                material.setBaseColor(color)
                // A little self-light keeps colors close to the plan in dim rooms; shading still shows the form.
                material.setEmissiveColor(Color4(c.r * EMISSIVE_SHARE, c.g * EMISSIVE_SHARE, c.b * EMISSIVE_SHARE, 1f))
            }
            is UnlitMaterial -> material.setBaseColor(color)
        }
    }

    /**
     * Mesh from a triangle soup (see [PartShape.Mesh]): with [smoothNormals] (one per vertex) as given,
     * otherwise flat normals pointing away from the part's center. Tangents, UVs and white vertex colors
     * are filled in too, so lit and unlit materials never read undefined vertex data.
     */
    private fun customMesh(triangles: FloatArray, name: String, smoothNormals: FloatArray? = null): MeshResource {
        val vertexCount = triangles.size / 3
        var cx = 0f; var cy = 0f; var cz = 0f
        var minX = Float.MAX_VALUE; var minY = Float.MAX_VALUE; var minZ = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE; var maxY = -Float.MAX_VALUE; var maxZ = -Float.MAX_VALUE
        for (v in 0 until vertexCount) {
            val x = triangles[3 * v]; val y = triangles[3 * v + 1]; val z = triangles[3 * v + 2]
            cx += x; cy += y; cz += z
            minX = min(minX, x); minY = min(minY, y); minZ = min(minZ, z)
            maxX = max(maxX, x); maxY = max(maxY, y); maxZ = max(maxZ, z)
        }
        cx /= vertexCount; cy /= vertexCount; cz /= vertexCount

        val positions = ArrayList<Vector3>(vertexCount)
        val normals = ArrayList<Vector3>(vertexCount)
        val tangents = ArrayList<Vector4>(vertexCount)
        for (t in 0 until vertexCount / 3) {
            val o = 9 * t
            val ax = triangles[o]; val ay = triangles[o + 1]; val az = triangles[o + 2]
            val ux = triangles[o + 3] - ax; val uy = triangles[o + 4] - ay; val uz = triangles[o + 5] - az
            val vx = triangles[o + 6] - ax; val vy = triangles[o + 7] - ay; val vz = triangles[o + 8] - az
            var nx = uy * vz - uz * vy; var ny = uz * vx - ux * vz; var nz = ux * vy - uy * vx
            val len = sqrt(nx * nx + ny * ny + nz * nz).takeIf { it > 0f } ?: 1f
            nx /= len; ny /= len; nz /= len
            val mx = (ax + triangles[o + 3] + triangles[o + 6]) / 3f - cx
            val my = (ay + triangles[o + 4] + triangles[o + 7]) / 3f - cy
            val mz = (az + triangles[o + 5] + triangles[o + 8]) / 3f - cz
            if (nx * mx + ny * my + nz * mz < 0f) { nx = -nx; ny = -ny; nz = -nz }
            val ul = sqrt(ux * ux + uy * uy + uz * uz).takeIf { it > 0f } ?: 1f
            repeat(3) { k ->
                positions += Vector3(triangles[o + 3 * k], triangles[o + 3 * k + 1], triangles[o + 3 * k + 2])
                normals += smoothNormals?.let { Vector3(it[o + 3 * k], it[o + 3 * k + 1], it[o + 3 * k + 2]) } ?: Vector3(nx, ny, nz)
                tangents += Vector4(ux / ul, uy / ul, uz / ul, 1f)
            }
        }
        val model = MeshModel(
            positions = positions,
            triangleIndices = List(vertexCount) { it },
            normals = normals,
            tangents = tangents,
            uv0 = List(vertexCount) { Vector2(0f, 0f) },
            colors = List(vertexCount) { Color4(1f, 1f, 1f, 1f) },
        )
        val bounds = BoundingBox(
            Vector3((minX + maxX) / 2f, (minY + maxY) / 2f, (minZ + maxZ) / 2f),
            Vector3(max((maxX - minX) / 2f, 1e-4f), max((maxY - minY) / 2f, 1e-4f), max((maxZ - minZ) / 2f, 1e-4f)),
        )
        return MeshResource.createWithMeshModel(model = model, bounds = bounds, name = name)
    }

    /** Rotation that turns +Y into the unit vector [d]. */
    private fun rotationFromUp(d: V3): Quat {
        val axis = Vector3(d.z, 0f, -d.x)
        val sinAngle = sqrt(axis.x * axis.x + axis.z * axis.z)
        if (sinAngle < 1e-5f) return if (d.y >= 0f) Quat() else Quat(Vector3(1f, 0f, 0f), Math.PI.toFloat())
        return Quat(axis, acos(d.y.coerceIn(-1f, 1f)))
    }

    private fun Entity.transform(): TransformComponent =
        components.get(TransformComponent::class.java) ?: TransformComponent().also { components.set(it) }
}
