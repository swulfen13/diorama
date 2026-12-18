package com.diorama.app.scene

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Built-in library of low-poly miniature models, built procedurally from simple parts.
 *
 * A plan object with `"model": "<kind>"` is drawn as that kind, stretched to the object's `size`.
 * [natural] is the size each kind is designed at (meters, miniature scale); plans look best when
 * they keep roughly these proportions. This file is pure Kotlin (no SDK types) so the geometry can
 * be unit tested; [SceneBuilder] turns the parts into Entities.
 */
enum class ModelKind(val id: String, val natural: V3, val description: String) {
    BRIGANTINE("brigantine", V3(0.16f, 0.15f, 0.05f), "two-masted sailing ship with sails; bow points to +X"),
    ROWBOAT("rowboat", V3(0.03f, 0.0065f, 0.012f), "small open boat with oars; bow points to +X"),
    HOUSE("house", V3(0.04f, 0.03f, 0.035f), "house with walls, door and a low tiled roof; door faces +Z"),
    TEMPLE("temple", V3(0.035f, 0.042f, 0.05f), "classical temple: podium, steps, columns, pediment; front faces +Z"),
    VOLCANO("volcano", V3(0.13f, 0.09f, 0.10f), "volcano cone with a glowing crater"),
    PERSON("person", V3(0.0075f, 0.0158f, 0.004f), "standing figure; color is the clothing"),
    CART("cart", V3(0.022f, 0.0105f, 0.0124f), "two-wheeled cart with sacks; shaft points to +X"),
    TREE("tree", V3(0.02f, 0.038f, 0.02f), "tree with a round crown; color is the foliage"),
    REGIMENT("regiment", V3(0.05f, 0.03f, 0.016f), "block of soldiers in three ranks with muskets and a flag; front faces +Z; color is the coats"),
    HORSEMAN("horseman", V3(0.02f, 0.022f, 0.007f), "rider on a horse; horse faces +X; color is the rider's coat"),
    CANNON("cannon", V3(0.022f, 0.009f, 0.012f), "field gun on a two-wheeled carriage; barrel points to +X; color is the carriage"),
    HILL("hill", V3(0.12f, 0.03f, 0.09f), "gentle hill with a broad, almost flat top (things on top need elevation ≈ 0.9 × height); color is the grass"),
    POND("pond", V3(0.08f, 0.002f, 0.05f), "flat pond or lake with an irregular shore; color is the water or ice"),
    ;

    companion object {
        fun fromId(id: String): ModelKind? = entries.firstOrNull { it.id == id }
        val ids: List<String> get() = entries.map { it.id }
    }
}

data class V3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: V3) = V3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: V3) = V3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = V3(x * s, y * s, z * s)
    fun length() = sqrt(x * x + y * y + z * z)
}

/** Color role of a part. MAIN is the plan object's color; DARK/LIGHT are shades of it; the rest are fixed. */
enum class PartColor(val fixedHex: String?) {
    MAIN(null), DARK(null), LIGHT(null),
    SAIL("#EDE6D6"), WOOD("#8B6A47"), DARK_WOOD("#5A4030"), DECK("#B89A6E"),
    SKIN("#E0B48C"), ROOF("#A9452F"), LAVA("#E8622C"), RED("#B0302A"),
    HORSE("#5B3A24"), BRONZE("#A67C3A"), BLACK("#1E1E22"), WHITE("#ECE8DF"), STEEL("#A3A9AE"),
}

sealed interface PartShape {
    /** Unit primitives, scaled per axis to the part's size (cylinder and cone stand along +Y). */
    data object Box : PartShape
    data object Sphere : PartShape
    data object Cylinder : PartShape
    data object Cone : PartShape

    /** Cylinder from [from] to [to] (object coordinates) with [radius]. */
    data class Rod(val from: V3, val to: V3, val radius: Float) : PartShape

    /** Triangle soup: x, y, z per vertex, three vertices per triangle, in object coordinates. */
    class Mesh(val triangles: FloatArray) : PartShape
}

/**
 * One part of a model. Object coordinates: meters, origin at the bottom center of the object's box,
 * +Y up. [center] and [size] describe the part's axis-aligned box (for rods: their midpoint/extent).
 */
data class Part(val shape: PartShape, val center: V3, val size: V3, val color: PartColor)

object ModelLibrary {
    /** How far the square sails are turned from straight across the ship. */
    private const val BRACE_DEGREES = 28.0

    /** Parts of [kind] stretched to [size] ([x, y, z] meters). */
    fun parts(kind: ModelKind, size: V3): List<Part> = Recipe(kind.natural, size).apply {
        when (kind) {
            ModelKind.BRIGANTINE -> brigantine()
            ModelKind.ROWBOAT -> rowboat()
            ModelKind.HOUSE -> house()
            ModelKind.TEMPLE -> temple()
            ModelKind.VOLCANO -> volcano()
            ModelKind.PERSON -> person()
            ModelKind.CART -> cart()
            ModelKind.TREE -> tree()
            ModelKind.REGIMENT -> regiment()
            ModelKind.HORSEMAN -> horseman()
            ModelKind.CANNON -> cannon()
            ModelKind.HILL -> hill()
            ModelKind.POND -> pond()
        }
    }.parts

    // ---- Recipes, written in the kind's natural meters ----

    private fun Recipe.brigantine() {
        // Hull: lofted from keel to deck, pointed bow at +X, flat stern.
        val outline = mirrored(
            listOf(-0.075f to 0.016f, -0.063f to 0.021f, -0.025f to 0.022f, 0.02f to 0.020f, 0.045f to 0.012f),
            tip = 0.062f,
        )
        val hull = listOf(
            ring(outline, y = 0f, sx = 0.82f, sz = 0.3f, dx = -0.004f),
            ring(outline, y = 0.01f, sx = 0.94f, sz = 0.75f),
            ring(outline, y = 0.022f, sx = 0.99f, sz = 0.96f),
            ring(outline, y = 0.03f, sx = 1f, sz = 1f),
        )
        mesh(loft(hull, capBottom = true, capTop = true), PartColor.MAIN)
        // Wale: a light band just below the deck edge.
        mesh(loft(listOf(ring(outline, 0.023f, 1.0f, 0.985f), ring(outline, 0.026f, 1.003f, 0.995f)), false, false), PartColor.LIGHT)
        mesh(cap(ring(outline, y = 0.0303f, sx = 0.97f, sz = 0.9f), up = true), PartColor.DECK)
        box(-0.005f, 0.0303f, 0f, 0.012f, 0.003f, 0.01f, PartColor.DARK_WOOD) // hatch

        // Bowsprit and masts.
        rod(V3(0.045f, 0.029f, 0f), V3(0.079f, 0.046f, 0f), 0.0012f, PartColor.WOOD)
        rod(V3(0.025f, 0.03f, 0f), V3(0.025f, 0.135f, 0f), 0.0018f, PartColor.DARK_WOOD)
        rod(V3(-0.025f, 0.03f, 0f), V3(-0.025f, 0.148f, 0f), 0.0018f, PartColor.DARK_WOOD)

        // Foremast: three square sails across the beam, each under a yard, braced round by BRACE degrees
        // so they read as sails from the side too.
        val brace = Math.toRadians(BRACE_DEGREES).toFloat()
        fun across(x: Float, y: Float, half: Float) =
            V3(x + sin(brace) * half, y, cos(brace) * half) to V3(x - sin(brace) * half, y, -cos(brace) * half)
        listOf(Triple(0.045f, 0.075f, 0.042f), Triple(0.079f, 0.103f, 0.034f), Triple(0.107f, 0.125f, 0.026f))
            .forEach { (bottom, top, width) ->
                val (topA, topB) = across(0.0275f, top, width / 2)
                val (bottomA, bottomB) = across(0.0275f, bottom, width / 2)
                mesh(quad(bottomA, topA, topB, bottomB), PartColor.SAIL)
                val (yardA, yardB) = across(0.0265f, top + 0.001f, width / 2 + 0.002f)
                rod(yardA, yardB, 0.0008f, PartColor.WOOD)
            }

        // Mainmast: fore-and-aft gaff sail with boom and gaff, plus a topsail.
        mesh(quad(V3(-0.027f, 0.042f, 0f), V3(-0.027f, 0.119f, 0f), V3(-0.069f, 0.128f, 0f), V3(-0.072f, 0.042f, 0f)), PartColor.SAIL)
        rod(V3(-0.025f, 0.040f, 0f), V3(-0.074f, 0.040f, 0f), 0.0009f, PartColor.WOOD)
        rod(V3(-0.025f, 0.121f, 0f), V3(-0.071f, 0.130f, 0f), 0.0008f, PartColor.WOOD)
        mesh(tri(V3(-0.027f, 0.124f, 0f), V3(-0.027f, 0.144f, 0f), V3(-0.058f, 0.131f, 0f)), PartColor.SAIL)

        // Staysail and jib between foremast and bowsprit.
        mesh(tri(V3(0.027f, 0.127f, 0f), V3(0.074f, 0.044f, 0f), V3(0.046f, 0.034f, 0f)), PartColor.SAIL)
        mesh(tri(V3(0.029f, 0.133f, 0f), V3(0.079f, 0.047f, 0f), V3(0.064f, 0.042f, 0f)), PartColor.SAIL)

        // Pennant at the top of the mainmast.
        box(-0.031f, 0.140f, 0f, 0.01f, 0.005f, 0.001f, PartColor.RED)
    }

    private fun Recipe.rowboat() {
        val outline = mirrored(listOf(-0.015f to 0.0042f, -0.01f to 0.0058f, 0f to 0.006f, 0.008f to 0.0045f), tip = 0.015f)
        val hull = listOf(
            ring(outline, y = 0f, sx = 0.8f, sz = 0.4f, dx = -0.001f),
            ring(outline, y = 0.0035f, sx = 0.95f, sz = 0.85f),
            ring(outline, y = 0.0055f, sx = 1f, sz = 1f),
        )
        mesh(loft(hull, capBottom = true, capTop = false), PartColor.MAIN)
        mesh(cap(ring(outline, y = 0.0042f, sx = 0.93f, sz = 0.85f), up = true), PartColor.DARK)
        listOf(-0.005f, 0.004f).forEach { x -> box(x, 0.0043f, 0f, 0.0018f, 0.0008f, 0.0098f, PartColor.LIGHT) }
        rod(V3(-0.011f, 0.0056f, 0.0028f), V3(0.009f, 0.0056f, 0.0034f), 0.00045f, PartColor.WOOD)
        rod(V3(-0.011f, 0.0056f, -0.0028f), V3(0.009f, 0.0056f, -0.0034f), 0.00045f, PartColor.WOOD)
    }

    private fun Recipe.house() {
        box(0f, 0f, 0f, 0.037f, 0.02f, 0.032f, PartColor.MAIN) // plastered walls
        // Low gable roof with eaves, ridge along X.
        val roof = prismAlongX(
            profile = listOf(-0.0175f to 0.0195f, 0.0175f to 0.0195f, 0f to 0.03f),
            x0 = -0.02f, x1 = 0.02f,
        )
        mesh(roof, PartColor.ROOF)
        box(0.006f, 0f, 0.0163f, 0.007f, 0.012f, 0.001f, PartColor.DARK_WOOD) // door
        box(-0.01f, 0.013f, 0.0163f, 0.004f, 0.003f, 0.0008f, PartColor.DARK_WOOD) // small high window
        box(0.0185f, 0.013f, -0.004f, 0.0008f, 0.003f, 0.004f, PartColor.DARK_WOOD) // side window
        box(0f, 0f, 0.0163f, 0.037f, 0.0025f, 0.0009f, PartColor.DARK) // plinth stripe along the street
    }

    private fun Recipe.temple() {
        box(0f, 0f, -0.004f, 0.035f, 0.01f, 0.042f, PartColor.DARK) // podium
        box(0f, 0f, 0.021f, 0.02f, 0.0035f, 0.008f, PartColor.DARK) // lower step
        box(0f, 0.0035f, 0.019f, 0.02f, 0.0035f, 0.004f, PartColor.DARK) // upper step
        box(0f, 0.01f, -0.01f, 0.018f, 0.02f, 0.026f, PartColor.MAIN) // cella
        val d = 0.0028f
        listOf(-0.012f, -0.004f, 0.004f, 0.012f).forEach { x ->
            cylinder(x, 0.01f, 0.014f, d, 0.02f, PartColor.LIGHT)
            cylinder(x, 0.01f, 0.006f, d, 0.02f, PartColor.LIGHT)
        }
        listOf(-0.004f, -0.012f, -0.020f).forEach { z ->
            cylinder(-0.012f, 0.01f, z, d, 0.02f, PartColor.LIGHT)
            cylinder(0.012f, 0.01f, z, d, 0.02f, PartColor.LIGHT)
        }
        box(0f, 0.03f, -0.004f, 0.03f, 0.004f, 0.040f, PartColor.LIGHT) // entablature
        mesh(prismAlongZ(listOf(-0.016f to 0.034f, 0.016f to 0.034f, 0f to 0.042f), z0 = -0.024f, z1 = 0.016f), PartColor.LIGHT)
    }

    private fun Recipe.volcano() {
        fun bumpy(y: Float, rx: Float, rz: Float, phase: Float) = (0 until 16).map { j ->
            val a = 2 * PI.toFloat() * j / 16
            val k = 1f + 0.07f * sin(j * 2.3f + phase) + 0.04f * cos(j * 1.7f + 2 * phase)
            V3(cos(a) * rx * k, y, sin(a) * rz * k)
        }
        // Lower slopes in the plan color (fields, vineyards), upper cone bare rock, glowing crater.
        mesh(loft(listOf(bumpy(0f, 0.058f, 0.045f, 0f), bumpy(0.02f, 0.047f, 0.036f, 0.5f), bumpy(0.032f, 0.039f, 0.03f, 1f)), false, false), PartColor.MAIN)
        mesh(loft(listOf(bumpy(0.032f, 0.039f, 0.03f, 1f), bumpy(0.06f, 0.024f, 0.02f, 1.6f), bumpy(0.09f, 0.013f, 0.011f, 2.2f), bumpy(0.082f, 0.008f, 0.0065f, 2.2f)), false, false), PartColor.DARK)
        mesh(cap(bumpy(0.0825f, 0.0082f, 0.0067f, 2.2f), up = true), PartColor.LAVA)
    }

    private fun Recipe.person() {
        box(0f, 0f, 0f, 0.0034f, 0.0058f, 0.0024f, PartColor.DARK) // legs
        box(0f, 0.0055f, 0f, 0.005f, 0.0065f, 0.003f, PartColor.MAIN) // tunic
        box(-0.00315f, 0.0062f, 0f, 0.0012f, 0.0052f, 0.0016f, PartColor.MAIN) // arms
        box(0.00315f, 0.0062f, 0f, 0.0012f, 0.0052f, 0.0016f, PartColor.MAIN)
        sphere(0f, 0.0139f, 0f, 0.0036f, 0.0038f, 0.0036f, PartColor.SKIN) // head
    }

    private fun Recipe.cart() {
        box(-0.0005f, 0.0048f, 0f, 0.013f, 0.0018f, 0.011f, PartColor.MAIN) // bed
        listOf(-0.0052f, 0.0052f).forEach { z -> box(-0.0005f, 0.0066f, z, 0.013f, 0.0028f, 0.0009f, PartColor.MAIN) }
        rod(V3(-0.002f, 0.0045f, -0.0062f), V3(-0.002f, 0.0045f, -0.0049f), 0.0045f, PartColor.DARK_WOOD) // wheels
        rod(V3(-0.002f, 0.0045f, 0.0049f), V3(-0.002f, 0.0045f, 0.0062f), 0.0045f, PartColor.DARK_WOOD)
        rod(V3(0.006f, 0.0055f, 0.0035f), V3(0.0104f, 0.0042f, 0.0022f), 0.0005f, PartColor.WOOD) // shafts
        rod(V3(0.006f, 0.0055f, -0.0035f), V3(0.0104f, 0.0042f, -0.0022f), 0.0005f, PartColor.WOOD)
        sphere(-0.0025f, 0.0082f, 0.0018f, 0.0045f, 0.0034f, 0.0042f, PartColor.SAIL) // sacks
        sphere(0.0022f, 0.0080f, -0.0018f, 0.004f, 0.003f, 0.0038f, PartColor.DECK)
    }

    private fun Recipe.tree() {
        cylinder(0f, 0f, 0f, 0.003f, 0.022f, PartColor.DARK_WOOD)
        sphere(0f, 0.026f, 0f, 0.019f, 0.014f, 0.019f, PartColor.MAIN)
        sphere(0.002f, 0.032f, -0.001f, 0.012f, 0.01f, 0.012f, PartColor.LIGHT)
    }

    /** One soldier standing at ([x], [z]): legs, coat with white crossbelts, tall black hat, musket on the shoulder. */
    private fun Recipe.soldier(x: Float, z: Float) {
        box(x, 0f, z, 0.0026f, 0.0075f, 0.002f, PartColor.WHITE) // trousers
        box(x, 0.0072f, z, 0.0038f, 0.0072f, 0.0026f, PartColor.MAIN) // coat
        box(x, 0.0095f, z + 0.0013f, 0.0039f, 0.0009f, 0.0003f, PartColor.WHITE) // crossbelt
        sphere(x, 0.0158f, z, 0.0026f, 0.0028f, 0.0026f, PartColor.SKIN) // head
        box(x, 0.0168f, z, 0.0028f, 0.0026f, 0.0028f, PartColor.BLACK) // shako
        rod(V3(x + 0.0022f, 0.0075f, z), V3(x + 0.0022f, 0.0215f, z - 0.0006f), 0.00028f, PartColor.STEEL) // musket and bayonet
    }

    private fun Recipe.regiment() {
        // Three ranks of five, the front rank toward +Z, slightly staggered so it reads as a crowd.
        listOf(0.0052f, 0f, -0.0052f).forEachIndexed { rank, z ->
            (0 until 5).forEach { file ->
                val x = -0.0196f + file * 0.0098f + if (rank == 1) 0.0025f else 0f
                soldier(x, z)
            }
        }
        // Flag on a pole in the middle rank, cloth in the coat color with a light stripe.
        rod(V3(-0.002f, 0f, 0f), V3(-0.002f, 0.03f, 0f), 0.00035f, PartColor.DARK_WOOD)
        box(0.0035f, 0.0215f, 0f, 0.011f, 0.0075f, 0.0005f, PartColor.MAIN)
        box(0.0035f, 0.0238f, 0f, 0.011f, 0.0025f, 0.0006f, PartColor.WHITE)
    }

    private fun Recipe.horseman() {
        // Horse: body, neck and head toward +X, four legs, tail.
        sphere(0f, 0.0105f, 0f, 0.0125f, 0.0068f, 0.0058f, PartColor.HORSE)
        rod(V3(0.0048f, 0.0118f, 0f), V3(0.0068f, 0.0156f, 0f), 0.0016f, PartColor.HORSE)
        sphere(0.0077f, 0.0158f, 0f, 0.0042f, 0.0024f, 0.0022f, PartColor.HORSE)
        listOf(-0.004f, 0.0038f).forEach { x ->
            listOf(-0.0017f, 0.0017f).forEach { z -> rod(V3(x, 0f, z), V3(x, 0.009f, z), 0.0005f, PartColor.HORSE) }
        }
        rod(V3(-0.0062f, 0.0118f, 0f), V3(-0.0082f, 0.0055f, 0f), 0.0006f, PartColor.BLACK)
        // Rider: legs along the flanks, coat, head and bicorne hat.
        box(0f, 0.0105f, 0f, 0.0032f, 0.004f, 0.0068f, PartColor.WHITE)
        box(-0.0004f, 0.0135f, 0f, 0.0042f, 0.0058f, 0.0036f, PartColor.MAIN)
        sphere(-0.0004f, 0.0202f, 0f, 0.0026f, 0.0028f, 0.0026f, PartColor.SKIN)
        box(-0.0004f, 0.0208f, 0f, 0.0018f, 0.0012f, 0.0044f, PartColor.BLACK)
    }

    private fun Recipe.cannon() {
        // Trail on the ground behind (-X), carriage over the axle, bronze barrel toward +X.
        rod(V3(-0.0103f, 0.0008f, 0f), V3(-0.001f, 0.0042f, 0f), 0.0008f, PartColor.MAIN)
        box(-0.0005f, 0.0034f, 0f, 0.006f, 0.0018f, 0.0042f, PartColor.MAIN)
        rod(V3(-0.0006f, 0.0045f, -0.006f), V3(-0.0006f, 0.0045f, -0.0045f), 0.0045f, PartColor.DARK_WOOD) // wheels
        rod(V3(-0.0006f, 0.0045f, 0.0045f), V3(-0.0006f, 0.0045f, 0.006f), 0.0045f, PartColor.DARK_WOOD)
        rod(V3(-0.004f, 0.0058f, 0f), V3(0.0105f, 0.0064f, 0f), 0.0011f, PartColor.BRONZE)
    }

    /** Ring of an irregular shape around the Y axis, [rx] x [rz] wide at height [y]. */
    private fun blob(y: Float, rx: Float, rz: Float, phase: Float, wobble: Float = 0.08f, n: Int = 20) = (0 until n).map { j ->
        val a = 2 * PI.toFloat() * j / n
        val k = 1f + wobble * sin(j * 2.1f + phase) + wobble * 0.6f * cos(j * 1.3f + 2 * phase)
        V3(cos(a) * rx * k, y, sin(a) * rz * k)
    }

    private fun Recipe.hill() {
        // Soft slopes rising to a broad plateau (flat enough to stand units on at 90 % of the height).
        val h = 0.03f
        val rings = listOf(
            blob(0f, 0.052f, 0.039f, 0f),
            blob(h * 0.35f, 0.045f, 0.034f, 0.3f),
            blob(h * 0.7f, 0.036f, 0.027f, 0.6f),
            blob(h * 0.9f, 0.028f, 0.021f, 0.9f),
            blob(h, 0.016f, 0.012f, 1.2f, wobble = 0.05f),
        )
        mesh(loft(rings.take(3), false, false), PartColor.MAIN)
        mesh(loft(rings.drop(2), false, false), PartColor.LIGHT)
        mesh(cap(rings.last(), up = true), PartColor.LIGHT)
    }

    private fun Recipe.pond() {
        // Muddy shore ring, then the water (or ice) surface just above it.
        val shore = blob(0.0012f, 0.034f, 0.021f, 0.4f, wobble = 0.1f, n = 24)
        mesh(loft(listOf(blob(0f, 0.034f, 0.021f, 0.4f, wobble = 0.1f, n = 24), shore), false, true), PartColor.DARK_WOOD)
        mesh(cap(blob(0.0018f, 0.031f, 0.019f, 0.4f, wobble = 0.1f, n = 24), up = true), PartColor.MAIN)
        mesh(cap(blob(0.002f, 0.014f, 0.008f, 1.4f, wobble = 0.12f, n = 16), up = true), PartColor.LIGHT) // glint
    }

    // ---- Geometry helpers (natural coordinates) ----

    private fun mirrored(side: List<Pair<Float, Float>>, tip: Float): List<Pair<Float, Float>> =
        side + (tip to 0f) + side.reversed().map { (x, z) -> x to -z }

    private fun ring(outline: List<Pair<Float, Float>>, y: Float, sx: Float, sz: Float, dx: Float = 0f) =
        outline.map { (x, z) -> V3(x * sx + dx, y, z * sz) }

    /** Connects consecutive rings (same point count, closed loops) into a surface. */
    private fun loft(rings: List<List<V3>>, capBottom: Boolean, capTop: Boolean): List<V3> {
        val out = mutableListOf<V3>()
        for (i in 0 until rings.size - 1) {
            val a = rings[i]
            val b = rings[i + 1]
            for (j in a.indices) {
                val k = (j + 1) % a.size
                out += quad(a[j], a[k], b[k], b[j])
            }
        }
        if (capBottom) out += cap(rings.first(), up = false)
        if (capTop) out += cap(rings.last(), up = true)
        return out
    }

    /** Fan from the ring's centroid. */
    private fun cap(ring: List<V3>, up: Boolean): List<V3> {
        val c = ring.reduce { acc, v -> acc + v } * (1f / ring.size)
        val out = mutableListOf<V3>()
        for (j in ring.indices) {
            val k = (j + 1) % ring.size
            out += if (up) listOf(c, ring[k], ring[j]) else listOf(c, ring[j], ring[k])
        }
        return out
    }

    private fun tri(a: V3, b: V3, c: V3) = listOf(a, b, c)
    private fun quad(a: V3, b: V3, c: V3, d: V3) = listOf(a, b, c, a, c, d)

    /** Extrudes a closed (z, y) profile along X. */
    private fun prismAlongX(profile: List<Pair<Float, Float>>, x0: Float, x1: Float): List<V3> =
        loft(listOf(profile.map { (z, y) -> V3(x0, y, z) }, profile.map { (z, y) -> V3(x1, y, z) }), true, true)

    /** Extrudes a closed (x, y) profile along Z. */
    private fun prismAlongZ(profile: List<Pair<Float, Float>>, z0: Float, z1: Float): List<V3> =
        loft(listOf(profile.map { (x, y) -> V3(x, y, z0) }, profile.map { (x, y) -> V3(x, y, z1) }), true, true)
}

/** Collects parts, scaling from the kind's natural size to the planned size per axis. */
private class Recipe(natural: V3, size: V3) {
    val parts = mutableListOf<Part>()
    private val f = V3(size.x / natural.x, size.y / natural.y, size.z / natural.z)

    private fun s(v: V3) = V3(v.x * f.x, v.y * f.y, v.z * f.z)

    /** Box with its bottom at [y0]. */
    fun box(cx: Float, y0: Float, cz: Float, w: Float, h: Float, d: Float, color: PartColor) {
        parts += Part(PartShape.Box, s(V3(cx, y0 + h / 2, cz)), s(V3(w, h, d)), color)
    }

    /** Ellipsoid around [cx], [cy], [cz] with diameters [dx], [dy], [dz]. */
    fun sphere(cx: Float, cy: Float, cz: Float, dx: Float, dy: Float, dz: Float, color: PartColor) {
        parts += Part(PartShape.Sphere, s(V3(cx, cy, cz)), s(V3(dx, dy, dz)), color)
    }

    /** Upright cylinder with its bottom at [y0]. */
    fun cylinder(cx: Float, y0: Float, cz: Float, diameter: Float, h: Float, color: PartColor) {
        parts += Part(PartShape.Cylinder, s(V3(cx, y0 + h / 2, cz)), s(V3(diameter, h, diameter)), color)
    }

    fun rod(from: V3, to: V3, radius: Float, color: PartColor) {
        val a = s(from)
        val b = s(to)
        // Radius scales with the axes perpendicular to the rod.
        val d = (to - from).let { it * (1f / it.length()) }
        val wx = 1f - d.x * d.x
        val wy = 1f - d.y * d.y
        val wz = 1f - d.z * d.z
        val k = sqrt((wx * f.x * f.x + wy * f.y * f.y + wz * f.z * f.z) / (wx + wy + wz))
        val r = radius * k
        val center = (a + b) * 0.5f
        // Exact box of a capped cylinder: length along each axis plus the end discs' reach.
        val extent = V3(
            kotlin.math.abs(b.x - a.x) + 2 * r * sqrt(wx),
            kotlin.math.abs(b.y - a.y) + 2 * r * sqrt(wy),
            kotlin.math.abs(b.z - a.z) + 2 * r * sqrt(wz),
        )
        parts += Part(PartShape.Rod(a, b, r), center, extent, color)
    }

    fun mesh(vertices: List<V3>, color: PartColor) {
        val scaled = vertices.map(::s)
        val tris = FloatArray(scaled.size * 3)
        scaled.forEachIndexed { i, v -> tris[3 * i] = v.x; tris[3 * i + 1] = v.y; tris[3 * i + 2] = v.z }
        var min = V3(Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE)
        var max = V3(-Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE)
        scaled.forEach { v ->
            min = V3(min(min.x, v.x), min(min.y, v.y), min(min.z, v.z))
            max = V3(maxOf(max.x, v.x), maxOf(max.y, v.y), maxOf(max.z, v.z))
        }
        parts += Part(PartShape.Mesh(tris), (min + max) * 0.5f, max - min, color)
    }
}
