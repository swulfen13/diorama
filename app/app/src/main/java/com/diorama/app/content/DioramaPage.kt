package com.diorama.app.content

import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.diorama.app.R
import com.diorama.app.scene.Ambience
import com.diorama.app.scene.BASE_THICKNESS
import com.diorama.app.scene.HologramBuilder
import com.diorama.app.scene.IslandLayout
import com.diorama.app.scene.ObjectState
import com.diorama.app.scene.SceneBuilder
import com.diorama.app.scene.ScenePlan
import com.diorama.app.scene.ScenePlanResult
import com.diorama.app.scene.Shape
import com.diorama.app.scene.SkyBuilder
import com.diorama.app.scene.SpokenLine
import com.pico.spatial.core.ecs.AttachmentPanelComponent
import com.pico.spatial.ui.foundation.content.AttachmentPanelStyle
import com.pico.spatial.ui.platform.Material
import com.diorama.app.scene.TimeDial
import com.diorama.app.scene.Timeline
import com.pico.spatial.core.container.SpatialViewContent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.ecs.ViewCoordinateSpace
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.gesture.TargetEntity
import com.pico.spatial.ui.foundation.gesture.detectSpatialDragGesture
import com.pico.spatial.ui.foundation.gesture.detectSpatialScaleGesture
import com.pico.spatial.ui.foundation.gesture.detectSpatialTapGesture
import com.pico.spatial.ui.platform.containers.LocalSpatialNavigator
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin

private const val TAG = "DioramaScene"

/** Fraction of the view kept free around the scene on every axis. */
private const val VIEW_MARGIN = 0.15f

/** Attachment id of the speech bubble. */
private const val SPEECH_PANEL = "speech"

/** Island only: attachment ids of the console (timeline + controls) and the info panel beside the island. */
private const val CONSOLE_PANEL = "console"
private const val INFO_PANEL = "info"

/** Meters between a speaking figure's top/front and its speech bubble. */
private const val BUBBLE_GAP = 0.006f

/**
 * Scene graph, retained across recompositions:
 * SpatialView -> placementOwner (identity) -> fittedRoot (one uniform fit) -> base + plan objects.
 */
private class DioramaSceneState {
    var owner: Entity? = null
    var fittedRoot: Entity? = null
    var builder: SceneBuilder? = null
    var pendingModels: List<SceneBuilder.PendingModel> = emptyList()
    var primitives: Map<String, Entity> = emptyMap()
    var fittedForSize: IntSize? = null

    /** True once the models are placed and the scene has its final transform (window fit or island pose). */
    var placed = false

    /** Hologram island only: rock under the ground disc, rim glow and the floor projector. */
    var islandRock: SceneBuilder.IslandRock? = null
    var hologram: HologramBuilder? = null
    var rim: HologramBuilder.Rim? = null
    var projector: HologramBuilder.Projector? = null
    var poseZoom = Float.NaN
    var dial: SceneBuilder.Dial? = null
    var skyBuilder: SkyBuilder? = null
    var sky: SkyBuilder.Sky? = null

    /**
     * Island only: identity root in Stage space for what does not turn or scale with the island: the console
     * (yaw holder -> tilted panel), the info panel and the leader line from the tapped object to it.
     */
    var worldRoot: Entity? = null
    var consoleHolder: Entity? = null
    var consolePanel: Entity? = null

    /** Where the console is now; it glides toward its target instead of jumping when the island is zoomed. */
    var consoleNow: IslandLayout.PanelPose? = null
    var infoPanel: Entity? = null
    var leader: HologramBuilder.Leader? = null

    /** Speech bubble panel (a SpatialView attachment), child of the unscaled owner so its text keeps its size. */
    var speechPanel: Entity? = null

    /** Front edge (max z, owner space) of the fitted scene; the bubble floats there so ships and sails never hide it. */
    var frontZ: Float = 0f

    /** Hand/controller roll at the previous drag event, for turning the dial by twisting the wrist. */
    var lastRoll: Float? = null

    fun isDial(entity: Entity): Boolean = dial?.let { isUnder(entity, it.root) } ?: false

    /** True for the island's console and info panel (their own buttons handle taps and drags). */
    fun isPanel(entity: Entity): Boolean =
        listOfNotNull(consoleHolder, infoPanel).any { isUnder(entity, it) }

    /** One frame of easing from [from] toward [to] (about a quarter second to settle). */
    private fun glide(from: IslandLayout.PanelPose, to: IslandLayout.PanelPose): IslandLayout.PanelPose {
        val k = 0.2f
        fun mix(a: Float, b: Float) = a + (b - a) * k
        var dy = (to.yaw - from.yaw) % 360f
        if (dy > 180f) dy -= 360f
        if (dy < -180f) dy += 360f
        return IslandLayout.PanelPose(mix(from.x, to.x), mix(from.y, to.y), mix(from.z, to.z), from.yaw + dy * k, mix(from.pitch, to.pitch))
    }

    private fun isUnder(entity: Entity, root: Entity): Boolean {
        var e: Entity? = entity
        while (e != null) {
            if (e == root) return true
            e = e.getParent()
        }
        return false
    }

    /**
     * Island: puts the console in front of the island at [zoom], and the info panel beside it with the
     * leader line from the selected object's top to the panel's edge (hidden while nothing is selected).
     */
    fun placeIslandPanels(zoom: Float) {
        val worldRoot = worldRoot ?: return
        val target = IslandState.consolePin.value ?: IslandLayout.consolePose(zoom, IslandState.spot.value)
        val c = consoleNow?.let { glide(it, target) } ?: target
        consoleNow = c
        consoleHolder?.components?.get(TransformComponent::class.java)?.apply {
            position = Vector3(c.x, c.y, c.z)
            eulerAngles = EulerAngles(0f, c.yaw, 0f)
        }
        consolePanel?.components?.get(TransformComponent::class.java)?.eulerAngles = EulerAngles(c.pitch, 0f, 0f)

        val id = SelectionState.selectedId.value
        val entity = id?.let { primitives[it] ?: pendingModels.firstOrNull { m -> m.obj.id == it }?.entity }
        val bounds = entity?.takeIf { placed }?.getVisualBounds(worldRoot, true, true)?.takeIf { !it.isEmpty() }
        val panel = infoPanel
        val leader = leader
        if (bounds == null || panel == null) {
            panel?.enabled = false
            leader?.let { hologram?.applyLeader(it, null, null) }
            return
        }
        val top = Vector3(bounds.center.x, bounds.max.y, bounds.center.z)
        val a = IslandLayout.infoAnchor(zoom, top.x, top.y, top.z, IslandState.spot.value)
        panel.components.get(TransformComponent::class.java)?.apply {
            position = Vector3(a.x, a.y, a.z)
            eulerAngles = EulerAngles(0f, a.yaw, 0f)
        }
        panel.enabled = true
        leader?.let { hologram?.applyLeader(it, top, Vector3(a.x, a.y, a.z)) }
    }

    /**
     * Plan object id of a tapped entity (or of the object it belongs to), or null if it is not part of
     * a plan object (e.g. the base).
     */
    fun idOf(entity: Entity?): String? {
        var e: Entity? = entity
        while (e != null) {
            val current = e
            primitives.entries.firstOrNull { it.value == current }?.let { return it.key }
            pendingModels.firstOrNull { it.entity == current }?.let { return it.obj.id }
            e = current.getParent()
        }
        return null
    }

    /**
     * Shows the speech bubble just above the speaking figure, or hides it. Needs the fitted scene: the
     * figure's visual bounds are measured in owner space, where the bubble lives.
     */
    fun placeBubble(line: SpokenLine?) {
        val panel = speechPanel ?: return
        val owner = owner ?: return
        val entity = line?.let { l -> primitives[l.objectId] ?: pendingModels.firstOrNull { it.obj.id == l.objectId }?.entity }
        if (entity == null || !placed) {
            panel.enabled = false
            return
        }
        val bounds = entity.getVisualBounds(owner, true, true)
        if (bounds.isEmpty()) {
            panel.enabled = false
            return
        }
        panel.components.get(TransformComponent::class.java)?.position =
            Vector3(bounds.center.x, bounds.max.y + BUBBLE_GAP, maxOf(bounds.max.z, frontZ) + BUBBLE_GAP)
        panel.enabled = true
    }

    /**
     * Hologram island: floats the scene at [IslandLayout] height in front of the user, turned by [yaw] and
     * scaled by [zoom], bobbing by [bob] meters while it floats. The owner carries position and turn (it
     * stays unscaled for the speech bubble); fittedRoot carries the scale.
     */
    fun applyIslandPose(zoom: Float, yaw: Float, bob: Float) {
        val owner = owner ?: return
        val fittedRoot = fittedRoot ?: return
        val s = IslandLayout.worldScale(zoom)
        val surface = IslandLayout.surfaceHeight(zoom)
        val floating = IslandLayout.undersideVisible(zoom)
        val spot = IslandState.spot.value
        owner.components.get(TransformComponent::class.java)?.apply {
            position = Vector3(spot.x, surface + if (floating) bob else 0f, spot.z)
            eulerAngles = EulerAngles(0f, spot.facingYaw + yaw, 0f)
        }
        fittedRoot.components.get(TransformComponent::class.java)?.apply {
            scaleVector = Vector3(s, s, s)
            position = Vector3(0f, -BASE_THICKNESS / 2f * s, 0f)
        }
        islandRock?.root?.enabled = floating
        val hologram = hologram
        val projector = projector
        if (hologram != null && projector != null) {
            hologram.applyProjector(
                projector, spot.x, spot.z,
                IslandLayout.ISLAND_RADIUS * s, IslandLayout.beamLength(zoom), floating,
            )
        }
        if (zoom != poseZoom) {
            poseZoom = zoom
            placeBubble(FigureVoice.line.value)
        }
    }

    /** Highlights the given primitives (the tapped object, or the narrator tour's focus) and resets all others. */
    fun applySelection(plan: ScenePlan, highlightedIds: Set<String>) {
        val builder = builder ?: return
        plan.objects.forEach { obj ->
            primitives[obj.id]?.let { builder.setHighlighted(it, obj, obj.id in highlightedIds) }
        }
    }

    /**
     * Moves every object to the timeline position [t] and blends the ambience (colors, sky, sun,
     * weather) between the neighbouring moments. Models move only after they are placed.
     */
    fun applyTimeline(plan: ScenePlan, resolved: List<Map<String, ObjectState>>, t: Float) {
        val builder = builder ?: return
        dial?.let { builder.applyDial(it, t, resolved.size) }
        val look = Ambience.lookAt(plan.moments, t)
        builder.applyAmbience(look)
        val skyBuilder = skyBuilder
        val sky = sky
        if (skyBuilder != null && sky != null) skyBuilder.apply(sky, look)
        val states = Timeline.stateAt(resolved, t)
        primitives.forEach { (id, entity) -> builder.applyState(entity, states.getValue(id)) }
        if (placed) {
            pendingModels.forEach { builder.applyState(it.entity, states.getValue(it.obj.id), it.centerCorrection) }
        }
        placeBubble(FigureVoice.line.value)
    }
}

/** How the diorama is shown: fitted into the volumetric window, or as a hologram island in the Stage. */
enum class SceneMode { WINDOW, ISLAND }

/** Diorama built from the current scene plan: in the volumetric window or as the hologram island. */
@Composable
fun DioramaPage(mode: SceneMode = SceneMode.WINDOW) {
    when (val result = rememberScenePlan()) {
        // A new plan gets a fresh SpatialView and scene; the old one is destroyed in onDispose.
        is ScenePlanResult.Valid -> key(result.plan) { DioramaScene(result.plan, mode) }
        is ScenePlanResult.Invalid -> PlanErrors(result.errors)
    }
}

@Composable
private fun DioramaScene(plan: ScenePlan, mode: SceneMode) {
    val island = mode == SceneMode.ISLAND
    val scene = remember { DioramaSceneState() }
    var viewSizePx by remember { mutableStateOf(IntSize.Zero) }
    // Bumped when building finishes so that `update` runs again with everything attached.
    var builtRevision by remember { mutableIntStateOf(0) }
    val resolved = remember(plan) { Timeline.resolve(plan) }
    val context = LocalContext.current
    val bubbleStyle = remember { AttachmentPanelStyle(backgroundMaterial = Material.Regular, cornerRadius = 20.dp) }
    val consoleStyle = remember { AttachmentPanelStyle(backgroundMaterial = Material.Regular, cornerRadius = 32.dp) }
    val infoStyle = remember { AttachmentPanelStyle(backgroundMaterial = Material.Thin, cornerRadius = 28.dp) }
    val navigator = LocalSpatialNavigator.current

    SpatialView(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { viewSizePx = it }
            .pointerInput(Unit) {
                // Tap an object to see its info (main window, or the island's side panel); tap it again to close.
                // On the island, tapping its bare ground closes the panel too.
                detectSpatialTapGesture(context, TargetEntity.any { !scene.isDial(it) && !scene.isPanel(it) }) { tap ->
                    val id = scene.idOf(tap.targetEntity)
                    if (id != null) SelectionState.toggle(id) else if (island) SelectionState.selectedId.value = null
                }
            }
            .pointerInput(Unit) {
                // Time dial: pinch the knob, then twist the wrist like a volume knob (or drag sideways).
                val count = plan.moments.size
                detectSpatialDragGesture(
                    context,
                    targetedToEntity = TargetEntity.any { scene.isDial(it) },
                    onDragStart = { _, _ -> scene.lastRoll = null },
                    onDragEnd = { _ ->
                        scene.lastRoll = null
                        TimelineState.position.value =
                            Timeline.nearestMoment(count, TimelineState.position.value).toFloat()
                    },
                    onDragCancel = { _ -> scene.lastRoll = null },
                ) { drag ->
                    val roll = drag.inputDevicePose.rawRotation.toQuaternion().toEulerAngles().roll
                    // Clockwise twist (seen by the user) has negative roll and moves time forward.
                    val twist = scene.lastRoll?.let { -TimeDial.angleDelta(it, roll) } ?: 0f
                    scene.lastRoll = roll
                    val delta = twist + drag.dragAmount.x * TimeDial.DEGREES_PER_PIXEL
                    TimelineState.position.value = TimeDial.turn(TimelineState.position.value, count, delta)
                }
            }
            .pointerInput(Unit) {
                if (!island) return@pointerInput
                // Island: drag anywhere on it (not the dial) to turn it and see it from every side.
                detectSpatialDragGesture(
                    context,
                    targetedToEntity = TargetEntity.any { !scene.isDial(it) && !scene.isPanel(it) },
                    onDragStart = { _, _ -> },
                    onDragEnd = { _ -> },
                    onDragCancel = { _ -> },
                ) { drag -> IslandState.turnBy(drag.dragAmount.x * IslandLayout.DEGREES_PER_PIXEL) }
            }
            .pointerInput(Unit) {
                if (!island) return@pointerInput
                // Island: pinch with both hands and pull apart / together to make it bigger or smaller.
                detectSpatialScaleGesture(context) { IslandState.zoomBy(it.scaleValue) }
            },
        attachments = {
            AttachmentPanel(SPEECH_PANEL, bubbleStyle, alignment = AttachmentPanelComponent.Alignment.BOTTOM_CENTER) {
                SpeechBubble()
            }
            if (island) {
                AttachmentPanel(CONSOLE_PANEL, consoleStyle, alignment = AttachmentPanelComponent.Alignment.CENTER) {
                    IslandConsole(
                        plan,
                        onToggleMenu = {
                            if (IslandState.mainHidden.value) navigator.restoreWindowContainer(WindowIds.MAIN)
                            else navigator.minimizeWindowContainer(WindowIds.MAIN)
                            IslandState.mainHidden.value = !IslandState.mainHidden.value
                        },
                        onLeave = { IslandState.wanted.value = false },
                        onMove = { dx, dy, dz ->
                            val now = scene.consoleNow ?: IslandLayout.consolePose(IslandState.zoom.value, IslandState.spot.value)
                            IslandState.moveConsole(now, dx, dy, dz)
                        },
                    )
                }
                // Anchored at its right edge, where the leader line from the tapped object ends.
                AttachmentPanel(INFO_PANEL, infoStyle, alignment = AttachmentPanelComponent.Alignment.CENTER_RIGHT) {
                    IslandInfoPanel(plan)
                }
            }
        },
        initial = { content, attachments ->
            val builder = SceneBuilder()
            val owner = Entity()
            val fittedRoot = Entity()
            content.addEntity(owner)
            owner.addChild(fittedRoot)
            if (island) {
                // Hologram island: round ground disc, rock underneath, glowing rim and a floor projector.
                fittedRoot.addChild(builder.buildIslandTop(plan.ground))
                scene.islandRock = builder.buildIslandRock().also { fittedRoot.addChild(it.root) }
                val hologram = HologramBuilder()
                scene.hologram = hologram
                scene.rim = hologram.buildRim().also { fittedRoot.addChild(it.root) }
                scene.projector = hologram.buildProjector().also {
                    content.addEntity(it.root)
                    content.addEntity(it.sparkEmitter)
                }
                val worldRoot = Entity()
                content.addEntity(worldRoot)
                scene.worldRoot = worldRoot
                scene.leader = hologram.buildLeader().also { worldRoot.addChild(it.root) }
                attachments.entity(CONSOLE_PANEL)?.let { panel ->
                    val holder = Entity()
                    worldRoot.addChild(holder)
                    holder.addChild(panel)
                    scene.consoleHolder = holder
                    scene.consolePanel = panel
                }
                attachments.entity(INFO_PANEL)?.let { panel ->
                    panel.enabled = false
                    worldRoot.addChild(panel)
                    scene.infoPanel = panel
                }
            } else {
                fittedRoot.addChild(builder.buildBase(plan.ground))
            }
            val skyBuilder = SkyBuilder()
            scene.sky = skyBuilder.build(plan, backdrop = !island).also { fittedRoot.addChild(it.root) }
            scene.skyBuilder = skyBuilder
            scene.primitives = plan.objects.mapNotNull { obj ->
                builder.buildObject(obj)?.let { entity ->
                    fittedRoot.addChild(entity)
                    obj.id to entity
                }
            }.toMap()
            // On the island the console's slider moves time; the brass dial would only sit in the scene.
            if (plan.moments.size >= 2 && !island) {
                scene.dial = builder.buildDial(plan.moments.size).also { fittedRoot.addChild(it.root) }
            }
            attachments.entity(SPEECH_PANEL)?.let { panel ->
                panel.enabled = false
                owner.addChild(panel)
                scene.speechPanel = panel
            }
            scene.owner = owner
            scene.fittedRoot = fittedRoot
            scene.builder = builder

            scene.pendingModels = plan.objects.filter { it.shape == Shape.MODEL }.mapNotNull { obj ->
                builder.loadModel(obj)?.also { fittedRoot.addChild(it.entity) }
            }
            Log.i(TAG, "Built '${plan.title}': ${plan.objects.size} objects, ${scene.pendingModels.size} models")
            builtRevision++
        },
        update = update@{ content, _ ->
            if (builtRevision == 0) return@update
            if (island) {
                if (scene.placed) return@update
                val owner = scene.owner ?: return@update
                val fittedRoot = scene.fittedRoot ?: return@update
                val builder = scene.builder ?: return@update
                resetTransform(fittedRoot)
                if (!scene.pendingModels.all { builder.placeModel(it, owner) }) return@update
                scene.placed = true
                // Seen from every side: the bubble only has to clear the speaking figure itself.
                scene.frontZ = -Float.MAX_VALUE
                scene.applyIslandPose(IslandState.zoom.value, IslandState.yaw.value, 0f)
                scene.applyTimeline(plan, resolved, TimelineState.position.value)
                Log.i(TAG, "Island placed: zoom=${IslandState.zoom.value} diameter=${IslandLayout.diameterAt(IslandState.zoom.value)} m")
                return@update
            }
            if (viewSizePx == IntSize.Zero) return@update
            if (scene.fittedForSize == viewSizePx) return@update
            val owner = scene.owner ?: return@update
            val fittedRoot = scene.fittedRoot ?: return@update
            val builder = scene.builder ?: return@update

            resetTransform(fittedRoot)
            if (!scene.pendingModels.all { builder.placeModel(it, owner) }) return@update
            if (fitIntoView(content, owner, fittedRoot)) {
                scene.fittedForSize = viewSizePx
                scene.placed = true
                scene.frontZ = fittedRoot.getVisualBounds(owner, true, true).max.z
            }
            scene.applyTimeline(plan, resolved, TimelineState.position.value)
        },
    )

    // Follow the timeline slider in the main window.
    LaunchedEffect(builtRevision) {
        if (builtRevision == 0) return@LaunchedEffect
        TimelineState.position.collect { t -> scene.applyTimeline(plan, resolved, t) }
    }
    LaunchedEffect(builtRevision) {
        if (builtRevision == 0) return@LaunchedEffect
        // A tapped object wins; otherwise the narrator tour's focus objects light up.
        combine(SelectionState.selectedId, NarratorTour.status) { id, tour -> id?.let(::setOf) ?: tour.highlightIds }
            .distinctUntilChanged()
            .collect { ids -> scene.applySelection(plan, ids) }
    }
    LaunchedEffect(builtRevision) {
        if (builtRevision == 0) return@LaunchedEffect
        FigureVoice.line.collect { line -> scene.placeBubble(line) }
    }

    // Island: float, turn and zoom every frame; the rim flickers, the scan ring runs up the light cone
    // and the loose stones drift around the rock.
    LaunchedEffect(builtRevision) {
        if (!island || builtRevision == 0) return@LaunchedEffect
        val start = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                if (!scene.placed) return@withFrameNanos
                val seconds = (now - start) / 1_000_000_000f
                val zoom = IslandState.zoom.value
                val bob = IslandLayout.BOB_AMPLITUDE * sin(seconds * 2f * Math.PI.toFloat() / IslandLayout.BOB_PERIOD)
                scene.applyIslandPose(zoom, IslandState.yaw.value, bob)
                scene.placeIslandPanels(zoom)
                scene.islandRock?.stones?.components?.get(TransformComponent::class.java)?.eulerAngles =
                    EulerAngles(0f, seconds * 4f, 0f)
                scene.hologram?.animate(scene.rim, scene.projector, IslandLayout.beamLength(zoom), seconds)
            }
        }
    }

    if (island) {
        // The console replaces the main window while the island is open, so it is minimized; the main
        // window brings it back before it closes the Stage (restoring only works while a Stage is open).
        val context = LocalContext.current
        // Keep the island out of the room's walls while it is open.
        LaunchedEffect(Unit) { RoomWalls.watch(context) }
        DisposableEffect(Unit) {
            IslandState.shown.value = true
            IslandState.spot.value = IslandLayout.HOME
            // Stage space starts at the user's feet each time, so a console placed last time starts fresh.
            IslandState.consolePin.value = null
            navigator.minimizeWindowContainer(WindowIds.MAIN)
            IslandState.mainHidden.value = true
            onDispose { IslandState.shown.value = false }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            scene.projector?.let {
                it.root.destroy(true)
                it.sparkEmitter.destroy(true)
            }
            scene.projector = null
            scene.worldRoot?.destroy(true)
            scene.worldRoot = null
            scene.consoleHolder = null
            scene.consolePanel = null
            scene.consoleNow = null
            scene.infoPanel = null
            scene.leader = null
            scene.rim = null
            scene.islandRock = null
            scene.hologram = null
            scene.placed = false
            scene.owner?.destroy(true)
            scene.owner = null
            scene.fittedRoot = null
            scene.builder = null
            scene.pendingModels = emptyList()
            scene.primitives = emptyMap()
            scene.fittedForSize = null
            scene.dial = null
            scene.sky = null
            scene.skyBuilder = null
            scene.speechPanel = null
        }
    }
}

/** Content of the speech bubble: the selected figure's line and who says it. Empty while nobody speaks. */
@Composable
private fun SpeechBubble() {
    val line by FigureVoice.line.collectAsState()
    val current = line ?: return
    Column(
        modifier = Modifier.widthIn(max = 200.dp).padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = stringResource(R.string.quoted_line, current.text),
            style = PicoTheme.typography.bodySmall,
            color = PicoTheme.colorScheme.labelPrimary,
        )
        Text(
            text = "– ${current.speaker}",
            style = PicoTheme.typography.bodyTiny,
            color = PicoTheme.colorScheme.labelSecondary,
        )
    }
}

@Composable
private fun PlanErrors(errors: List<String>) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.plan_invalid),
            style = PicoTheme.typography.titleMedium,
            color = PicoTheme.colorScheme.error,
        )
        errors.forEach {
            Text(text = it, style = PicoTheme.typography.bodySmall, color = PicoTheme.colorScheme.labelSecondary)
        }
    }
}

private fun resetTransform(entity: Entity) {
    val transform = entity.components.get(TransformComponent::class.java) ?: return
    transform.scaleVector = Vector3(1f, 1f, 1f)
    transform.position = Vector3(0f, 0f, 0f)
}

/** Applies one uniform scale + translation on fittedRoot so the whole scene fits the SpatialView. */
private fun fitIntoView(content: SpatialViewContent, owner: Entity, fittedRoot: Entity): Boolean {
    val transform = fittedRoot.components.get(TransformComponent::class.java) ?: return false
    resetTransform(fittedRoot)

    // SpatialView local space: meters, origin at the view center; top-left-back corner gives half extents.
    val corner = content.convertPosition(
        Vector3(0f, 0f, 0f), ViewCoordinateSpace.Local, content.localSpatialCoordinateSpace,
    )
    val half = Vector3(abs(corner.x), abs(corner.y), abs(corner.z))
    if (half.x <= 0f || half.y <= 0f || half.z <= 0f) return false

    val bounds = fittedRoot.getVisualBounds(owner, true, true)
    if (bounds.isEmpty()) return false
    val size = bounds.size
    val available = 2f * (1f - VIEW_MARGIN)
    val scale = min(
        available * half.x / size.x,
        min(available * half.y / size.y, available * half.z / size.z),
    )
    if (!scale.isFinite() || scale <= 0f) return false

    val c = bounds.center
    transform.scaleVector = Vector3(scale, scale, scale)
    transform.position = Vector3(-c.x * scale, -c.y * scale, -c.z * scale)

    Log.i(TAG, "view half=$half scene=$bounds fit scale=$scale final=${fittedRoot.getVisualBounds(owner, true, true)}")
    return true
}
