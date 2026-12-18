package com.diorama.app.scene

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
import com.pico.spatial.core.ecs.resource.MeshResource
import com.pico.spatial.core.ecs.resource.UnlitMaterial
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.Int3
import com.pico.spatial.core.math.Vector3
import kotlin.math.abs
import kotlin.math.max

/** Horizontal bands of the sky backdrop, horizon at the bottom. */
private const val SKY_BANDS = 6
private const val SKY_THICKNESS = 0.003f
private const val SKY_MIN_HEIGHT = 0.12f
private const val SKY_MAX_HEIGHT = 0.26f
private const val SUN_RADIUS = 0.011f

/** Fall speeds in meters per second (scene units, before the scene is fitted into the window). */
private const val RAIN_SPEED = 0.30f
private const val ASH_SPEED = 0.035f
private const val RAIN_RATE = 160f
private const val ASH_RATE = 45f

/**
 * Sky and weather behind and above the base: a backdrop with a vertical color gradient along the back
 * edge, a sun (or moon) that moves over it, and particle emitters for rain and falling ash. Everything is
 * recolored in place by [apply]; no materials are created after [build].
 */
class SkyBuilder {

    class Sky(
        val root: Entity,
        val bands: List<UnlitMaterial>,
        val sun: Entity,
        val sunMaterial: UnlitMaterial,
        val sunTravel: Float,
        val skyHeight: Float,
        val rain: ParticleComponent,
        val ash: ParticleComponent,
    ) {
        var applied: AmbienceLook? = null
        var rainRate = -1f
        var ashRate = -1f
    }

    /**
     * Builds the sky for [plan]; its height follows the tallest object so it never dwarfs the scene.
     * Without [backdrop] (the hologram island, seen from all sides) only the sun and the weather are shown.
     */
    fun build(plan: ScenePlan, backdrop: Boolean = true): Sky {
        val baseTop = BASE_THICKNESS / 2f
        val tallest = plan.objects.maxOfOrNull { obj ->
            obj.elevation + if (obj.modelKind == null && obj.shape == Shape.SPHERE) obj.size[0] else obj.size[1]
        } ?: 0f
        val height = (tallest + 0.03f).coerceIn(SKY_MIN_HEIGHT, SKY_MAX_HEIGHT)
        val backZ = -ScenePlan.BASE_HALF - SKY_THICKNESS / 2f - 0.002f

        val root = Entity()
        val bandHeight = height / SKY_BANDS
        val bandMesh = MeshResource.createBox(Vector3(ScenePlan.BASE_SIZE, bandHeight, SKY_THICKNESS), 0f)
        val bands = List(SKY_BANDS) { i ->
            val material = UnlitMaterial.create().apply { setCullingMode(MaterialCullingMode.NONE) }
            val band = Entity().apply { components.set(ModelComponent(bandMesh, material)) }
            band.transform().position = Vector3(0f, baseTop + bandHeight * (i + 0.5f), backZ)
            band.enabled = backdrop
            root.addChild(band)
            material
        }

        val sunMaterial = UnlitMaterial.create(BlendingMode.TRANSPARENT)
        val sun = Entity().apply { components.set(ModelComponent(MeshResource.createSphere(SUN_RADIUS), sunMaterial)) }
        root.addChild(sun)

        val rain = particles(height, RAIN_SPEED, size = 0.0012f, color = Color4(0.75f, 0.82f, 0.92f, 0.7f))
        val ash = particles(height, ASH_SPEED, size = 0.0022f, color = Color4(0.42f, 0.4f, 0.38f, 0.9f))
        listOf(rain, ash).forEach { component ->
            val emitter = Entity().apply { components.set(component) }
            emitter.transform().position = Vector3(0f, baseTop + height, 0f)
            root.addChild(emitter)
        }
        return Sky(root, bands, sun, sunMaterial, sunTravel = height - 2.5f * SUN_RADIUS - 0.015f, skyHeight = height, rain, ash)
    }

    /** Recolors the sky, moves the sun and sets the weather for [look]. */
    fun apply(sky: Sky, look: AmbienceLook) {
        if (sky.applied == look) return
        sky.applied = look
        sky.bands.forEachIndexed { i, material ->
            val c = look.skyHorizon.mix(look.skyTop, i / (SKY_BANDS - 1f))
            material.setBaseColor(Color4(c.r, c.g, c.b, 1f))
        }

        val baseTop = BASE_THICKNESS / 2f
        sky.sun.enabled = look.sunVisibility > 0.03f
        sky.sunMaterial.setBaseColor(Color4(look.sunColor.r, look.sunColor.g, look.sunColor.b, 1f))
        sky.sunMaterial.setOpacity(look.sunVisibility.coerceIn(0f, 1f))
        sky.sun.transform().position = Vector3(
            look.sunX * (ScenePlan.BASE_HALF - 2f * SUN_RADIUS),
            baseTop + 0.015f + SUN_RADIUS + look.sunHeight * sky.sunTravel,
            -ScenePlan.BASE_HALF + SUN_RADIUS,
        )

        sky.rainRate = setRate(sky.rain, look.rain * RAIN_RATE, sky.rainRate)
        sky.ashRate = setRate(sky.ash, look.ash * ASH_RATE, sky.ashRate)
    }

    /** Updates an emitter only when its rate changes noticeably; returns the rate now in effect. */
    private fun setRate(component: ParticleComponent, rate: Float, current: Float): Float {
        val r = if (rate < 1f) 0f else rate
        if (current >= 0f && abs(r - current) < max(2f, current * 0.1f) && (r == 0f) == (current == 0f)) return current
        component.isEmitting = r > 0f
        if (r > 0f) component.birthRateFull = ParticleFloatVaryingProperty(ParticleVaryingPropertyType.CONSTANT, r, r)
        return r
    }

    /**
     * Particles falling straight down from a plane at sky height over the base; they live just long
     * enough to reach the base top. Simulated in the emitter's local space so they scale with the scene.
     */
    private fun particles(height: Float, speed: Float, size: Float, color: Color4) = ParticleComponent().apply {
        isEmitting = false
        isLoop = true
        isMainSimulationEnabled = true
        emitterShape = ParticleEmitterShape(
            type = ParticleEmitterShapeType.BOX,
            size = Vector3(ScenePlan.BASE_SIZE * 0.9f, 0.002f, ScenePlan.BASE_SIZE * 0.9f),
            emissionLocation = ParticleEmissionLocation.VOLUME,
            vertexCount = Int3(1, 1, 1),
            emissionSpace = ParticleEmissionSpace.LOCAL,
            emissionDirection = Vector3(0f, -1f, 0f),
            radialSpan = 360f,
            torusInnerRadius = 0f,
        )
        birthRateFull = ParticleFloatVaryingProperty(ParticleVaryingPropertyType.CONSTANT, 0f, 0f)
        mainSimulation.apply {
            simulationSpace = ParticleSpace.LOCAL
            descriptionSpace = ParticleSpace.LOCAL
            maxParticleCount = 600
            startColor = ParticleColorVaryingProperty(ParticleVaryingPropertyType.CONSTANT, color, color)
            startSize = ParticleFloatVaryingProperty(ParticleVaryingPropertyType.CONSTANT, size, size)
            startSpeed = ParticleFloatVaryingProperty(ParticleVaryingPropertyType.CONSTANT, speed, speed)
            val life = height / speed
            lifetime = ParticleFloatVaryingProperty(ParticleVaryingPropertyType.CONSTANT, life, life)
            emitSpreadingAngle = 0f
            isMotionEnabled = true
            acceleration = Vector3(0f, 0f, 0f)
            material.materialType = ParticleMaterialType.DEFAULT_UNLIT
            material.blendingMode = ParticleBlendingMode.ALPHA
        }
    }

    private fun Entity.transform(): TransformComponent =
        components.get(TransformComponent::class.java) ?: TransformComponent().also { components.set(it) }
}
