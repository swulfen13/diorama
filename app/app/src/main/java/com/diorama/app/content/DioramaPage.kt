package com.diorama.app.content

import android.util.Log
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import com.pico.spatial.core.container.SpatialViewContent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.ModelComponent
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.ViewCoordinateSpace
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.foundation.content.SpatialView
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

private const val TAG = "DioramaScene"

/** Base plate size in meters (design units before the outer fit). */
private val BASE_SIZE = Vector3(0.30f, 0.02f, 0.30f)

/** Largest horizontal extent of a model standing on the base, in meters. */
private const val MODEL_FOOTPRINT = 0.18f

/** Fraction of the view kept free around the scene on every axis. */
private const val VIEW_MARGIN = 0.15f

/**
 * Scene graph, retained across recompositions:
 * SpatialView -> placementOwner (identity) -> fittedRoot (one uniform fit) -> base, model.
 */
private class DioramaSceneState {
    var owner: Entity? = null
    var fittedRoot: Entity? = null
    var model: Entity? = null
    var fittedForSize: IntSize? = null
}

/** Volumetric diorama: a base plate generated in code with the scene model standing on it. */
@Composable
fun DioramaPage(model: SceneSource = SceneContent.model) {
    val scene = remember { DioramaSceneState() }
    var viewSizePx by remember { mutableStateOf(IntSize.Zero) }
    // Bumped when loading finishes so that `update` runs again with the model attached.
    var loadedRevision by remember { mutableIntStateOf(0) }

    SpatialView(
        modifier = Modifier.fillMaxSize().onSizeChanged { viewSizePx = it },
        initial = { content, _ ->
            val owner = Entity()
            val fittedRoot = Entity()
            content.addEntity(owner)
            owner.addChild(fittedRoot)
            fittedRoot.addChild(createBase())
            scene.owner = owner
            scene.fittedRoot = fittedRoot

            try {
                val loaded = Entity.loadSuspend("asset://${model.assetPath}")
                fittedRoot.addChild(loaded)
                scene.model = loaded
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load ${model.assetPath}", e)
            }
            loadedRevision++
        },
        update = update@{ content, _ ->
            if (loadedRevision == 0 || viewSizePx == IntSize.Zero) return@update
            if (scene.fittedForSize == viewSizePx) return@update
            val owner = scene.owner ?: return@update
            val fittedRoot = scene.fittedRoot ?: return@update

            scene.model?.let { if (!standOnBase(it, owner)) return@update }
            if (fitIntoView(content, owner, fittedRoot)) scene.fittedForSize = viewSizePx
        },
    )

    DisposableEffect(Unit) {
        onDispose {
            scene.owner?.destroy(true)
            scene.owner = null
            scene.fittedRoot = null
            scene.model = null
            scene.fittedForSize = null
        }
    }
}

/** Flat base plate centered at the origin, top face at y = BASE_SIZE.y / 2. */
private fun createBase(): Entity {
    val mesh = MeshResource.createBox(BASE_SIZE, 0.005f)
    val material = UnlitMaterial.create().apply { setBaseColor(Color4(0.36f, 0.27f, 0.20f, 1f)) }
    return Entity().apply { components.set(ModelComponent(mesh, material)) }
}

/**
 * Scales the model uniformly to MODEL_FOOTPRINT and places its bounds bottom on the base's top face,
 * centered on the base. Runs while fittedRoot is still identity, so owner space == base space.
 */
private fun standOnBase(model: Entity, owner: Entity): Boolean {
    val transform = model.components.get(TransformComponent::class.java) ?: return false
    transform.scaleVector = Vector3(1f, 1f, 1f)
    transform.position = Vector3(0f, 0f, 0f)

    val raw = model.getVisualBounds(owner, true, true)
    if (raw.isEmpty()) return false
    val footprint = max(raw.size.x, raw.size.z)
    if (footprint <= 0f) return false
    val scale = MODEL_FOOTPRINT / footprint
    transform.scaleVector = Vector3(scale, scale, scale)

    val scaled = model.getVisualBounds(owner, true, true)
    val baseTop = BASE_SIZE.y / 2f
    transform.position = Vector3(
        -scaled.center.x,
        baseTop - scaled.min.y,
        -scaled.center.z,
    )
    Log.i(TAG, "model scale=$scale bounds=${model.getVisualBounds(owner, true, true)}")
    return true
}

/** Applies one uniform scale + translation on fittedRoot so the whole scene fits the SpatialView. */
private fun fitIntoView(content: SpatialViewContent, owner: Entity, fittedRoot: Entity): Boolean {
    val transform = fittedRoot.components.get(TransformComponent::class.java) ?: return false
    transform.scaleVector = Vector3(1f, 1f, 1f)
    transform.position = Vector3(0f, 0f, 0f)

    // SpatialView local space: meters, origin at the view center; top-left-back corner gives half extents.
    val corner = content.convertPosition(
        Vector3(0f, 0f, 0f), ViewCoordinateSpace.Local, content.localSpatialCoordinateSpace,
    )
    val half = Vector3(abs(corner.x), abs(corner.y), abs(corner.z))
    if (half.x <= 0f || half.y <= 0f || half.z <= 0f) return false

    val scene = fittedRoot.getVisualBounds(owner, true, true)
    if (scene.isEmpty()) return false
    val size = scene.size
    val available = 2f * (1f - VIEW_MARGIN)
    val scale = min(
        available * half.x / size.x,
        min(available * half.y / size.y, available * half.z / size.z),
    )
    if (!scale.isFinite() || scale <= 0f) return false

    val c = scene.center
    transform.scaleVector = Vector3(scale, scale, scale)
    transform.position = Vector3(-c.x * scale, -c.y * scale, -c.z * scale)

    Log.i(TAG, "view half=$half scene=$scene fit scale=$scale final=${fittedRoot.getVisualBounds(owner, true, true)}")
    return true
}
