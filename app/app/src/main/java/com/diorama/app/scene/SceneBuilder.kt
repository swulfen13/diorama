package com.diorama.app.scene

import android.util.Log
import com.pico.spatial.core.ecs.CollisionComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.InteractableComponent
import com.pico.spatial.core.ecs.ModelComponent
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.resource.Material
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.PhysicsMaterialResource
import com.pico.spatial.core.ecs.resource.ShapeResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import kotlin.math.max

private const val TAG = "DioramaScene"

/** Thickness of the base plate in meters. */
const val BASE_THICKNESS = 0.02f
private const val BASE_TOP = BASE_THICKNESS / 2f

/** Color of a tapped (selected) object. */
private const val HIGHLIGHT_COLOR = "#F2C94C"

/**
 * Turns a [ScenePlan] into Entities under a scene root. Meshes are reused per shape + size and
 * materials per color, for the lifetime of one built scene.
 */
class SceneBuilder {
    private val meshes = mutableMapOf<String, MeshResource>()
    private val materials = mutableMapOf<String, Material>()
    private val physicsMaterial by lazy { PhysicsMaterialResource() }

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

    /** Box or sphere, fully placed. Returns null for `model`, which is loaded with [loadModel]. */
    fun buildPrimitive(obj: SceneObject): Entity? {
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
        return true
    }

    /** Moves an object to a timeline state: new center [x, z] (height unchanged) and visibility. */
    fun applyState(entity: Entity, state: ObjectState, centerCorrection: Pair<Float, Float> = 0f to 0f) {
        val transform = entity.transform()
        val y = transform.position.y
        transform.position = Vector3(state.x + centerCorrection.first, y, state.z + centerCorrection.second)
        entity.enabled = state.visible
    }

    /** Shows a primitive in its planned color, or in the highlight color while it is selected. */
    fun setHighlighted(entity: Entity, obj: SceneObject, highlighted: Boolean) {
        val model = entity.components.get(ModelComponent::class.java) ?: return
        model.materials[0] = material(if (highlighted) HIGHLIGHT_COLOR else obj.color)
    }

    private fun material(hex: String): Material = materials.getOrPut(hex) {
        val c = Rgba.parse(hex) ?: Rgba(1f, 1f, 1f, 1f)
        UnlitMaterial.create().apply { setBaseColor(Color4(c.r, c.g, c.b, c.a)) }
    }

    private fun Entity.transform(): TransformComponent =
        components.get(TransformComponent::class.java) ?: TransformComponent().also { components.set(it) }
}
