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
    CITY_WALL("city_wall", V3(0.12f, 0.032f, 0.02f), "stretch of city wall: sloping stone base, battlements, a wooden gate between two towers; front faces +Z; color is the stone"),
    TOWN("town", V3(0.07f, 0.0335f, 0.06f), "ancient town: flat-roofed mudbrick houses around a palace with a red-columned porch facing +Z; color is the house walls"),
    TENT("tent", V3(0.016f, 0.012f, 0.016f), "ridge tent with poles and an open door flap at +X; color is the canvas"),
    GALLEY("galley", V3(0.09f, 0.055f, 0.024f), "ancient oared warship with a single square sail, bronze ram and painted eyes; bow points to +X; color is the hull"),
    WOODEN_HORSE("wooden_horse", V3(0.05f, 0.057f, 0.02f), "giant wooden horse of planks on a wheeled platform with a hatch in its belly; head toward +X; color is the wood"),
    WARRIOR("warrior", V3(0.013f, 0.018f, 0.007f), "ancient warrior with bronze armour, crested helmet, round shield and spear; faces +Z; color is the tunic and shield"),
    SERPENT("serpent", V3(0.05f, 0.029f, 0.014f), "sea serpent: coils arching out of the water and a raised horned head; swims toward +X; color is the scales"),
    FIRE("fire", V3(0.03f, 0.058f, 0.03f), "blazing fire with flame tongues and a smoke column drifting toward +X; color is the smoke"),
    RUINS("ruins", V3(0.08f, 0.0162f, 0.06f), "excavated ruins on a mound: low room walls, a trench and a cut-away block of stacked city layers at +Z; color is the earth"),
    LINER("liner", V3(0.2f, 0.05f, 0.025f), "ocean liner with four funnels, black hull, white decks and lit windows; bow points to +X; color is the hull"),
    SINKING_LINER("sinking_liner", V3(0.2f, 0.07f, 0.025f), "the ocean liner sinking bow first, stern rising, lights still on; bow toward +X; color is the hull"),
    LINER_STERN("liner_stern", V3(0.085f, 0.08f, 0.025f), "the broken-off stern of the ocean liner standing almost upright in the water; color is the hull"),
    WRECK("wreck", V3(0.11f, 0.026f, 0.025f), "rusty bow half of a ship wreck on the sea floor, bow toward +X; color is the rust"),
    ICEBERG("iceberg", V3(0.062f, 0.05f, 0.045f), "jagged iceberg with a tall main peak and a lower second peak; color is the ice"),
    STEAMER("steamer", V3(0.11f, 0.04f, 0.0162f), "smaller steamer with one red funnel, white deckhouse and two masts; bow points to +X; color is the hull"),
    ANCIENT_RIDER("ancient_rider", V3(0.02f, 0.022f, 0.007f), "ancient rider on a horse: tunic, bronze cuirass, crested helmet and red cloak; horse faces +X; color is the tunic"),
    ELEPHANT("elephant", V3(0.034f, 0.03f, 0.014f), "war elephant with tusks, red saddle cloth and a mahout on its neck; faces +X; color is the hide (grey)"),
    MOUNTAIN("mountain", V3(0.12f, 0.09f, 0.1f), "alpine mountain range: three jagged rock peaks with snowcaps; color is the rock"),
    SATURN_V("saturn_v", V3(0.016f, 0.12f, 0.016f), "Saturn V moon rocket standing upright: white stages with black bands, fins, silver Apollo spacecraft on top; color is the white paint"),
    LUNAR_MODULE("lunar_module", V3(0.02f, 0.0188f, 0.02f), "Apollo lunar module (Eagle): gold-foil descent stage on four legs, silver crew cabin; hatch and ladder face +X; color is the cabin"),
    LM_DESCENT("lm_descent", V3(0.02f, 0.0105f, 0.02f), "descent stage of the lunar module left on the Moon: gold foil on four legs; ladder faces +X"),
    LM_ASCENT("lm_ascent", V3(0.013f, 0.0083f, 0.0097f), "ascent stage of the lunar module (crew cabin) on its own, lifting off; front faces +X; color is the cabin"),
    ASTRONAUT("astronaut", V3(0.008f, 0.0158f, 0.0062f), "Apollo astronaut in a white spacesuit with backpack and gold visor; faces +Z; color is the suit"),
    FLAG("flag", V3(0.012f, 0.02f, 0.0016f), "flag on a pole held out by a horizontal rod (as on the Moon): red and white stripes; color is the canton"),
    SPACECRAFT("spacecraft", V3(0.027f, 0.0096f, 0.013f), "Apollo command and service module (Columbia) in space, lying along X with the cone-shaped capsule at +X; color is the capsule"),
    CRATER("crater", V3(0.054f, 0.0067f, 0.054f), "moon crater: raised grey rim around a darker floor, with boulders; color is the rim"),
    CAPSULE("capsule", V3(0.018f, 0.0095f, 0.013f), "Apollo capsule floating after splashdown, with flotation collar and an orange raft; color is the capsule"),
    SHIP_WRECK("ship_wreck", V3(0.106f, 0.047f, 0.026f), "wreck of the wooden polar ship upright on the seabed, masts broken; color is the hull"),
    CRUSHED_SHIP("crushed_ship", V3(0.104f, 0.051f, 0.026f), "the polar ship crushed by ice: down by the bow, sinking, fore and main masts broken; color is the hull"),
    POLAR_SHIP("polar_ship", V3(0.116f, 0.062f, 0.026f), "wooden three-masted polar ship with a funnel (like Endurance), sails furled; bow points to +X; color is the hull (black)"),
    WAVE("wave", V3(0.088f, 0.05f, 0.04f), "giant breaking ocean wave rolling toward +X, with a white foaming crest; color is the water"),
    SAILBOAT("sailboat", V3(0.03f, 0.024f, 0.018f), "small open lifeboat with a short mast and a lug sail, bow to +X; color is the hull"),
    ICE_FLOE("ice_floe", V3(0.104f, 0.0101f, 0.072f), "flat floe of sea ice with an irregular edge and a jagged pressure ridge; color is the ice"),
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
    FLAME("#FFC23C"), ICE("#DDF0F7"), BUFF("#C9A15C"),
}

sealed interface PartShape {
    /** Unit primitives, scaled per axis to the part's size (cylinder and cone stand along +Y). */
    data object Box : PartShape
    data object Sphere : PartShape
    data object Cylinder : PartShape
    data object Cone : PartShape

    /** Cylinder from [from] to [to] (object coordinates) with [radius]. */
    data class Rod(val from: V3, val to: V3, val radius: Float) : PartShape

    /**
     * Triangle soup: x, y, z per vertex, three vertices per triangle, in object coordinates. With [normals]
     * (one per vertex, same layout) the surface is shaded smoothly with them and the triangles are wound
     * counter-clockwise seen from outside; without, flat normals point away from the mesh's center.
     */
    class Mesh(val triangles: FloatArray, val normals: FloatArray? = null) : PartShape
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
            ModelKind.CITY_WALL -> cityWall()
            ModelKind.TOWN -> town()
            ModelKind.TENT -> tent()
            ModelKind.GALLEY -> galley()
            ModelKind.WOODEN_HORSE -> woodenHorse()
            ModelKind.WARRIOR -> warrior()
            ModelKind.SERPENT -> serpent()
            ModelKind.FIRE -> fire()
            ModelKind.RUINS -> ruins()
            ModelKind.LINER -> oceanLiner()
            ModelKind.SINKING_LINER -> sinkingLiner()
            ModelKind.LINER_STERN -> linerStern()
            ModelKind.WRECK -> wreck()
            ModelKind.ICEBERG -> iceberg()
            ModelKind.STEAMER -> steamer()
            ModelKind.ANCIENT_RIDER -> ancientRider()
            ModelKind.ELEPHANT -> elephant()
            ModelKind.MOUNTAIN -> mountain()
            ModelKind.SATURN_V -> saturnV()
            ModelKind.LUNAR_MODULE -> lunarModule()
            ModelKind.LM_DESCENT -> lmDescent()
            ModelKind.LM_ASCENT -> lmAscent()
            ModelKind.ASTRONAUT -> astronaut()
            ModelKind.FLAG -> flag()
            ModelKind.SPACECRAFT -> spacecraft()
            ModelKind.CAPSULE -> capsule()
            ModelKind.CRATER -> crater()
            ModelKind.POLAR_SHIP -> polarShip()
            ModelKind.CRUSHED_SHIP -> crushedShip()
            ModelKind.SHIP_WRECK -> shipWreck()
            ModelKind.ICE_FLOE -> iceFloe()
            ModelKind.WAVE -> wave()
            ModelKind.SAILBOAT -> sailboat()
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

    /**
     * One line infantryman standing at ([x], [z]), facing +Z: gaitered legs, coat with tails and white lapels,
     * crossed white belts, epaulettes, pack with a rolled coat, shako with plate and pompon, musket with bayonet
     * held upright in the right hand. [seed] varies stance and arms a little so a rank does not look cloned.
     */
    private fun Sculpt.soldier(x0: Float, z: Float, seed: Int) {
        val jx = ((seed * 37) % 7 - 3) * 0.0001f
        val x = x0 + jx
        val sway = ((seed * 13) % 5 - 2) * 0.0001f
        for (side in listOf(-1f, 1f)) {
            val lx = x + side * 0.0007f
            block(lx, 0f, z + 0.0002f, 0.0009f, 0.0006f, 0.0016f, PartColor.BLACK) // shoe
            tube(V3(lx, 0.0004f, z), V3(lx, 0.0032f, z), 0.00055f, 0.0005f, PartColor.BLACK) // gaiter
            tube(V3(lx, 0.003f, z), V3(x + side * 0.00075f, 0.0076f, z), 0.0005f, 0.00065f, PartColor.WHITE) // trousers
            ellipsoid(V3(x + side * 0.0017f, 0.0131f, z), V3(0.0006f, 0.00035f, 0.0007f), PartColor.RED) // epaulette
        }
        ellipsoid(V3(x, 0.0103f, z), V3(0.00185f, 0.0033f, 0.00125f), PartColor.MAIN) // coat
        block(x, 0.0058f, z - 0.0009f, 0.0026f, 0.0034f, 0.0005f, PartColor.MAIN) // coat tails
        ellipsoid(V3(x, 0.0108f, z + 0.00095f), V3(0.0009f, 0.0022f, 0.0004f), PartColor.WHITE) // lapels
        tube(V3(x - 0.0016f, 0.0128f, z + 0.0011f), V3(x + 0.0014f, 0.0078f, z + 0.0011f), 0.00022f, 0.00022f, PartColor.WHITE, seg = 4)
        tube(V3(x + 0.0016f, 0.0128f, z + 0.0011f), V3(x - 0.0014f, 0.0078f, z + 0.0011f), 0.00022f, 0.00022f, PartColor.WHITE, seg = 4)
        block(x, 0.0092f, z - 0.0017f, 0.0026f, 0.0028f, 0.0011f, PartColor.DARK_WOOD) // pack
        tube(V3(x - 0.0014f, 0.0124f, z - 0.0017f), V3(x + 0.0014f, 0.0124f, z - 0.0017f), 0.0005f, 0.0005f, PartColor.LIGHT) // rolled coat
        tube(V3(x, 0.0132f, z), V3(x, 0.0141f, z), 0.0008f, 0.0008f, PartColor.MAIN) // collar
        // Left arm hangs down, right arm holds the musket.
        tube(V3(x - 0.0019f, 0.0128f, z), V3(x - 0.0022f, 0.0098f, z + 0.0002f + sway), 0.00055f, 0.0005f, PartColor.MAIN)
        tube(V3(x - 0.0022f, 0.0098f, z + 0.0002f + sway), V3(x - 0.0021f, 0.0072f, z + 0.0005f + sway), 0.00048f, 0.0004f, PartColor.MAIN)
        ellipsoid(V3(x - 0.0021f, 0.0068f, z + 0.0005f + sway), V3(0.0004f, 0.0004f, 0.0004f), PartColor.SKIN, seg = 6, rings = 4)
        val gx = x + 0.0026f
        tube(V3(x + 0.0019f, 0.0128f, z), V3(x + 0.0023f, 0.0102f, z + 0.0004f), 0.00055f, 0.0005f, PartColor.MAIN)
        tube(V3(x + 0.0023f, 0.0102f, z + 0.0004f), V3(gx - 0.0001f, 0.0093f, z + 0.0011f), 0.00048f, 0.0004f, PartColor.MAIN)
        ellipsoid(V3(gx, 0.0092f, z + 0.0012f), V3(0.0004f, 0.0004f, 0.0004f), PartColor.SKIN, seg = 6, rings = 4)
        tube(V3(gx, 0.0045f, z + 0.0012f), V3(gx, 0.015f, z + 0.001f), 0.0004f, 0.00025f, PartColor.WOOD, seg = 5) // stock
        tube(V3(gx, 0.015f, z + 0.001f), V3(gx, 0.019f, z + 0.0009f), 0.00016f, 0.00016f, PartColor.STEEL, seg = 4) // barrel
        tube(V3(gx, 0.019f, z + 0.0009f), V3(gx, 0.0215f, z + 0.0008f), 0.00012f, 0.00002f, PartColor.STEEL, seg = 4) // bayonet
        // Head and shako.
        ellipsoid(V3(x, 0.0152f, z), V3(0.0011f, 0.0014f, 0.0012f), PartColor.SKIN)
        tube(V3(x, 0.016f, z), V3(x, 0.0189f, z), 0.00115f, 0.00135f, PartColor.BLACK)
        block(x, 0.0159f, z + 0.0012f, 0.0018f, 0.0002f, 0.0008f, PartColor.BLACK) // visor
        block(x, 0.0168f, z + 0.00125f, 0.0009f, 0.0009f, 0.0002f, PartColor.BRONZE) // plate
        ellipsoid(V3(x, 0.0193f, z + 0.0006f), V3(0.00045f, 0.00045f, 0.00045f), PartColor.RED, seg = 6, rings = 4) // pompon
    }

    private fun Recipe.regiment() = sculpt {
        // Three ranks of five, the front rank toward +Z, slightly staggered so it reads as a crowd.
        listOf(0.0052f, 0f, -0.0052f).forEachIndexed { rank, z ->
            (0 until 5).forEach { file ->
                val x = -0.0196f + file * 0.0098f + if (rank == 1) 0.0025f else 0f
                soldier(x, z, rank * 5 + file)
            }
        }
        // Colour on a pole with a bronze eagle: a waving cloth in coat colour, white and red.
        tube(V3(-0.002f, 0f, 0f), V3(-0.002f, 0.0285f, 0f), 0.00035f, 0.0003f, PartColor.DARK_WOOD)
        ellipsoid(V3(-0.002f, 0.0291f, 0f), V3(0.0006f, 0.0007f, 0.0004f), PartColor.BRONZE)
        val colors = listOf(PartColor.MAIN, PartColor.WHITE, PartColor.RED)
        val cols = 6
        val x0 = -0.0017f
        val w = 0.013f / cols
        fun at(i: Int, j: Int) = V3(x0 + i * w, 0.0205f + j * 0.0035f - i * 0.00012f, 0.0007f * sin(i * 1.2f) * (i / cols.toFloat()))
        for (i in 0 until cols) for (j in 0 until 2) {
            cloth(at(i, j), at(i + 1, j), at(i + 1, j + 1), at(i, j + 1), colors[i * 3 / cols])
        }
    }

    /** Rider on a horse; [ancient] dresses the rider in a tunic, bronze cuirass, crested helmet and red cloak. */
    private fun Recipe.horseman(ancient: Boolean = false) = sculpt {
        // Horse, facing +X: barrel-shaped body lofted from elliptical sections (rump, back, chest).
        val sections = listOf( // x, half height, half width, center height
            floatArrayOf(-0.0072f, 0.0012f, 0.001f, 0.0108f),
            floatArrayOf(-0.0062f, 0.003f, 0.0024f, 0.011f),
            floatArrayOf(-0.004f, 0.0034f, 0.0027f, 0.0108f),
            floatArrayOf(-0.001f, 0.0031f, 0.0025f, 0.0104f),
            floatArrayOf(0.0025f, 0.0033f, 0.0026f, 0.0107f),
            floatArrayOf(0.005f, 0.0028f, 0.0022f, 0.0112f),
            floatArrayOf(0.0062f, 0.0014f, 0.0012f, 0.0118f),
        )
        loftX(sections, PartColor.HORSE)
        // Neck, head with forehead and muzzle, ears, mane and forelock.
        val n0 = V3(0.0045f, 0.0125f, 0f)
        val n1 = V3(0.0072f, 0.0168f, 0f)
        tube(n0, n1, 0.0019f, 0.0011f, PartColor.HORSE, seg = 8)
        ellipsoid(V3(0.0071f, 0.017f, 0f), V3(0.0012f, 0.0012f, 0.001f), PartColor.HORSE)
        tube(V3(0.0068f, 0.0172f, 0f), V3(0.0092f, 0.0151f, 0f), 0.0011f, 0.0007f, PartColor.HORSE, seg = 8)
        ellipsoid(V3(0.0092f, 0.0151f, 0f), V3(0.0007f, 0.0007f, 0.0007f), PartColor.HORSE, seg = 6, rings = 4)
        for (side in listOf(-1f, 1f)) {
            tube(V3(0.0068f, 0.018f, side * 0.0005f), V3(0.0066f, 0.019f, side * 0.0006f), 0.00028f, 0.00002f, PartColor.HORSE, seg = 4)
        }
        for (k in 0..5) {
            val t = k / 5f
            val r = 0.0019f + (0.0011f - 0.0019f) * t
            val c = n0 + (n1 - n0) * t + V3(-0.85f, 0.53f, 0f) * (r * 0.85f)
            ellipsoid(c, V3(0.0007f, 0.0007f, 0.00035f), PartColor.BLACK, seg = 6, rings = 4)
        }
        // Legs: thigh or forearm, cannon bone, black hoof. The near foreleg is lifted mid-stride.
        for (side in listOf(-1f, 1f)) {
            val z = side * 0.0013f
            if (side > 0) {
                tube(V3(0.0038f, 0.0095f, z), V3(0.0047f, 0.0055f, z), 0.00075f, 0.0005f, PartColor.HORSE)
                tube(V3(0.0047f, 0.0055f, z), V3(0.004f, 0.0025f, z), 0.00038f, 0.00036f, PartColor.HORSE)
                tube(V3(0.004f, 0.0025f, z), V3(0.0038f, 0.0017f, z), 0.0005f, 0.00055f, PartColor.BLACK)
            } else {
                tube(V3(0.0038f, 0.0095f, z), V3(0.004f, 0.005f, z), 0.00075f, 0.0005f, PartColor.HORSE)
                tube(V3(0.004f, 0.005f, z), V3(0.004f, 0.0007f, z), 0.00038f, 0.00036f, PartColor.HORSE)
                tube(V3(0.004f, 0.0007f, z), V3(0.004f, 0f, z), 0.0005f, 0.00055f, PartColor.BLACK)
            }
            tube(V3(-0.0048f, 0.0098f, z), V3(-0.004f, 0.0055f, z), 0.001f, 0.0006f, PartColor.HORSE)
            tube(V3(-0.004f, 0.0055f, z), V3(-0.0047f, 0.003f, z), 0.00045f, 0.0004f, PartColor.HORSE)
            tube(V3(-0.0047f, 0.003f, z), V3(-0.0045f, 0.0007f, z), 0.00038f, 0.00036f, PartColor.HORSE)
            tube(V3(-0.0045f, 0.0007f, z), V3(-0.0045f, 0f, z), 0.0005f, 0.00055f, PartColor.BLACK)
            // Reins from the bit to the rider's hands.
            tube(V3(0.0088f, 0.0152f, side * 0.0006f), V3(0.0018f, 0.0139f, side * 0.0005f), 0.00012f, 0.00012f, PartColor.BLACK, seg = 3)
        }
        tube(V3(-0.007f, 0.0118f, 0f), V3(-0.0082f, 0.0085f, 0f), 0.0006f, 0.0005f, PartColor.BLACK) // tail
        tube(V3(-0.0082f, 0.0085f, 0f), V3(-0.0085f, 0.0045f, 0f), 0.0005f, 0.0002f, PartColor.BLACK)
        // Saddle cloth in a dark shade of the coat, saddle.
        ellipsoid(V3(-0.0008f, 0.0106f, 0f), V3(0.0026f, 0.0026f, 0.0033f), PartColor.DARK)
        ellipsoid(V3(-0.0008f, 0.0131f, 0f), V3(0.0017f, 0.0005f, 0.0012f), PartColor.DARK_WOOD)
        // Rider: white breeches, tall boots, coat with skirts and a white waistcoat, hands on the reins,
        // bicorne worn sideways, sabre at the left hip.
        for (side in listOf(-1f, 1f)) {
            tube(V3(-0.001f, 0.014f, side * 0.001f), V3(0.0006f, 0.0128f, side * 0.0026f), 0.0006f, 0.00055f, if (ancient) PartColor.SKIN else PartColor.WHITE)
            tube(V3(0.0006f, 0.0128f, side * 0.0026f), V3(-0.0002f, 0.0088f, side * 0.0027f), 0.0005f, 0.00045f, if (ancient) PartColor.DARK_WOOD else PartColor.BLACK)
            tube(V3(-0.0012f, 0.0175f, side * 0.0016f), V3(-0.0002f, 0.0153f, side * 0.0017f), 0.00048f, 0.00045f, PartColor.MAIN)
            tube(V3(-0.0002f, 0.0153f, side * 0.0017f), V3(0.0016f, 0.0142f, side * 0.0006f), 0.0004f, 0.00036f, PartColor.MAIN)
            ellipsoid(V3(0.0018f, 0.0141f, side * 0.0005f), V3(0.00035f, 0.00035f, 0.00035f), PartColor.SKIN, seg = 6, rings = 4)
        }
        ellipsoid(V3(-0.0014f, 0.0141f, 0f), V3(0.0019f, 0.001f, 0.0021f), PartColor.MAIN) // coat skirts
        ellipsoid(V3(-0.0012f, 0.0158f, 0f), V3(0.0014f, 0.0025f, 0.0019f), PartColor.MAIN)
        ellipsoid(V3(-0.0001f, 0.0156f, 0f), V3(0.0004f, 0.0016f, 0.0009f), if (ancient) PartColor.BRONZE else PartColor.WHITE)
        ellipsoid(V3(-0.001f, 0.0193f, 0f), V3(0.0011f, 0.0013f, 0.0011f), PartColor.SKIN)
        if (ancient) {
            ellipsoid(V3(-0.001f, 0.0201f, 0f), V3(0.0012f, 0.0011f, 0.0012f), PartColor.BRONZE)
            block(-0.001f, 0.0204f, 0f, 0.0028f, 0.0012f, 0.0005f, PartColor.RED) // crest
            ellipsoid(V3(-0.0027f, 0.0157f, 0f), V3(0.0011f, 0.0033f, 0.0023f), PartColor.RED) // cloak
        } else {
            ellipsoid(V3(-0.0011f, 0.0206f, 0f), V3(0.0011f, 0.001f, 0.0028f), PartColor.BLACK)
        }
        ellipsoid(V3(-0.0016f, 0.013f, -0.0022f), V3(0.0003f, 0.0003f, 0.0003f), PartColor.BRONZE, seg = 6, rings = 4)
        tube(V3(-0.0016f, 0.013f, -0.0022f), V3(-0.0052f, 0.009f, -0.0024f), 0.00015f, 0.0001f, PartColor.STEEL, seg = 4)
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

    private fun Recipe.cityWall() {
        // Sloping stone base and a mudbrick wall with battlements, broken by a gate between two towers.
        val base = listOf(-0.0075f to 0f, 0.009f to 0f, 0.0055f to 0.011f, -0.0065f to 0.011f)
        listOf(-0.06f to -0.006f, 0.006f to 0.06f).forEach { (x0, x1) ->
            mesh(prismAlongX(base, x0, x1), PartColor.MAIN)
            box((x0 + x1) / 2, 0.011f, -0.0005f, x1 - x0, 0.011f, 0.011f, PartColor.LIGHT)
            var x = x0 + 0.002f
            while (x < x1 - 0.002f) {
                box(x, 0.022f, 0.004f, 0.0025f, 0.0025f, 0.002f, PartColor.LIGHT)
                x += 0.005f
            }
        }
        // Towers: flanking the gate and at both ends, a little taller, with their own battlements.
        listOf(-0.0125f, 0.0125f, -0.052f, 0.052f).forEach { x ->
            box(x, 0f, 0.001f, 0.014f, 0.0285f, 0.017f, PartColor.MAIN)
            box(x, 0.0285f, 0.001f, 0.015f, 0.001f, 0.018f, PartColor.DARK)
            listOf(-0.005f, 0f, 0.005f).forEach { dx -> box(x + dx, 0.0295f, 0.0085f, 0.0028f, 0.0025f, 0.0015f, PartColor.LIGHT) }
            box(x, 0.016f, 0.0097f, 0.002f, 0.004f, 0.0006f, PartColor.BLACK) // arrow slit
        }
        // Gate: wooden doors under a stone lintel.
        box(0f, 0f, 0.003f, 0.011f, 0.015f, 0.0015f, PartColor.DARK_WOOD)
        box(0f, 0.0075f, 0.0039f, 0.0006f, 0.0075f, 0.0003f, PartColor.BLACK)
        box(0f, 0.015f, 0.001f, 0.012f, 0.008f, 0.012f, PartColor.LIGHT)
        listOf(-0.004f, 0f, 0.004f).forEach { dx -> box(dx, 0.023f, 0.004f, 0.0025f, 0.0025f, 0.002f, PartColor.LIGHT) }
    }

    private fun Recipe.town() {
        // Flat-roofed mudbrick houses packed around a palace: each house a block with a darker roof slab
        // and a doorway, heights and sizes varied so the cluster looks grown, not gridded.
        val houses = listOf(
            floatArrayOf(-0.027f, -0.02f, 0.012f, 0.012f, 0.010f), floatArrayOf(-0.014f, -0.023f, 0.011f, 0.01f, 0.013f),
            floatArrayOf(0.016f, -0.022f, 0.013f, 0.011f, 0.011f), floatArrayOf(0.028f, -0.012f, 0.01f, 0.012f, 0.009f),
            floatArrayOf(-0.029f, -0.004f, 0.01f, 0.011f, 0.012f), floatArrayOf(-0.027f, 0.012f, 0.012f, 0.011f, 0.009f),
            floatArrayOf(-0.014f, 0.022f, 0.012f, 0.011f, 0.011f), floatArrayOf(0.001f, 0.024f, 0.011f, 0.01f, 0.008f),
            floatArrayOf(0.015f, 0.021f, 0.012f, 0.012f, 0.012f), floatArrayOf(0.028f, 0.009f, 0.01f, 0.011f, 0.010f),
            floatArrayOf(0.029f, -0.026f, 0.008f, 0.006f, 0.007f), floatArrayOf(-0.002f, -0.025f, 0.009f, 0.009f, 0.009f),
        )
        houses.forEach { (x, z, w, d, h) ->
            box(x, 0f, z, w, h, d, PartColor.MAIN)
            box(x, h, z, w + 0.0008f, 0.0012f, d + 0.0008f, PartColor.DARK)
            box(x + w * 0.2f, 0f, z + d / 2, w * 0.25f, h * 0.5f, 0.0006f, PartColor.DARK_WOOD)
        }
        // Palace: a broad hall on a terrace, with a columned porch facing +Z and a light upper storey.
        box(0f, 0f, -0.001f, 0.03f, 0.006f, 0.03f, PartColor.DARK)
        box(0f, 0.006f, -0.003f, 0.024f, 0.016f, 0.02f, PartColor.LIGHT)
        box(0f, 0.022f, -0.003f, 0.025f, 0.0015f, 0.021f, PartColor.DARK)
        box(-0.003f, 0.0235f, -0.005f, 0.014f, 0.0085f, 0.012f, PartColor.LIGHT)
        box(-0.003f, 0.032f, -0.005f, 0.015f, 0.0015f, 0.013f, PartColor.DARK)
        listOf(-0.009f, -0.003f, 0.003f, 0.009f).forEach { x -> cylinder(x, 0.006f, 0.0095f, 0.0022f, 0.016f, PartColor.RED) }
        box(0f, 0.006f, 0.007f, 0.004f, 0.009f, 0.0006f, PartColor.BLACK)
    }

    private fun Recipe.tent() {
        // Ridge tent: canvas over a pole at each end, door flap open on the +X end, guy lines to the ground.
        mesh(prismAlongX(listOf(-0.0072f to 0f, 0.0072f to 0f, 0f to 0.0108f), -0.0072f, 0.0072f), PartColor.MAIN)
        mesh(tri(V3(0.00725f, 0f, -0.0035f), V3(0.00725f, 0f, 0.0035f), V3(0.00725f, 0.0054f, 0f)), PartColor.DARK)
        listOf(-0.0074f, 0.0074f).forEach { x -> rod(V3(x, 0f, 0f), V3(x, 0.0118f, 0f), 0.0003f, PartColor.DARK_WOOD) }
        rod(V3(-0.0074f, 0.0118f, 0f), V3(-0.0078f, 0f, -0.0076f), 0.00012f, PartColor.WHITE)
        rod(V3(0.0074f, 0.0118f, 0f), V3(0.0078f, 0f, 0.0076f), 0.00012f, PartColor.WHITE)
    }

    private fun Recipe.galley() {
        // Long, low hull with a bronze ram at the bow (+X) and a curled stern post; oars along both sides.
        val outline = mirrored(
            listOf(-0.04f to 0.003f, -0.034f to 0.0055f, -0.02f to 0.0065f, 0.012f to 0.0065f, 0.03f to 0.0045f),
            tip = 0.041f,
        )
        val hull = listOf(
            ring(outline, y = 0f, sx = 0.9f, sz = 0.4f),
            ring(outline, y = 0.004f, sx = 0.97f, sz = 0.85f),
            ring(outline, y = 0.0072f, sx = 1f, sz = 1f),
        )
        mesh(loft(hull, capBottom = true, capTop = false), PartColor.MAIN)
        mesh(cap(ring(outline, y = 0.0065f, sx = 0.97f, sz = 0.9f), up = true), PartColor.DECK)
        rod(V3(0.036f, 0.0016f, 0f), V3(0.045f, 0.0012f, 0f), 0.0009f, PartColor.BRONZE) // ram
        rod(V3(-0.039f, 0.006f, 0f), V3(-0.043f, 0.012f, 0f), 0.0011f, PartColor.MAIN) // stern post, curling forward
        rod(V3(-0.043f, 0.012f, 0f), V3(-0.04f, 0.018f, 0f), 0.0009f, PartColor.MAIN)
        listOf(-1f, 1f).forEach { side ->
            sphere(0.031f, 0.0052f, side * 0.0046f, 0.0024f, 0.0018f, 0.0008f, PartColor.WHITE) // painted eye
            sphere(0.0312f, 0.0052f, side * 0.0049f, 0.001f, 0.001f, 0.0005f, PartColor.BLACK)
            var x = -0.025f
            while (x <= 0.023f) {
                rod(V3(x, 0.0068f, side * 0.0062f), V3(x - 0.004f, 0.0004f, side * 0.0112f), 0.0003f, PartColor.WOOD)
                x += 0.006f
            }
            rod(V3(-0.035f, 0.0085f, side * 0.0052f), V3(-0.041f, 0.0006f, side * 0.0092f), 0.0005f, PartColor.DARK_WOOD) // steering oar
        }
        // Single mast with a square sail across the hull under its yard.
        rod(V3(0f, 0.0065f, 0f), V3(0f, 0.0545f, 0f), 0.0007f, PartColor.DARK_WOOD)
        rod(V3(0.0006f, 0.0505f, -0.0112f), V3(0.0006f, 0.0505f, 0.0112f), 0.0005f, PartColor.WOOD)
        mesh(quad(V3(0.0012f, 0.024f, -0.0105f), V3(0.0012f, 0.0498f, -0.0105f), V3(0.0012f, 0.0498f, 0.0105f), V3(0.0012f, 0.024f, 0.0105f)), PartColor.SAIL)
        mesh(quad(V3(0.0014f, 0.033f, -0.0105f), V3(0.0014f, 0.038f, -0.0105f), V3(0.0014f, 0.038f, 0.0105f), V3(0.0014f, 0.033f, 0.0105f)), PartColor.RED)
    }

    private fun Recipe.woodenHorse() = sculpt {
        // A giant horse of rough planks on a wheeled platform, head toward +X, a hatch under its belly.
        block(0f, 0.0045f, 0f, 0.043f, 0.003f, 0.016f, PartColor.DARK_WOOD)
        listOf(-0.016f, 0.016f).forEach { x ->
            listOf(-1f, 1f).forEach { side ->
                tube(V3(x, 0.0036f, side * 0.0082f), V3(x, 0.0036f, side * 0.0095f), 0.0036f, 0.0036f, PartColor.DARK_WOOD, seg = 12)
            }
        }
        listOf(-0.011f, 0.01f).forEach { x ->
            listOf(-1f, 1f).forEach { side ->
                tube(V3(x, 0.0075f, side * 0.0042f), V3(x + 0.001f, 0.025f, side * 0.0035f), 0.0021f, 0.0027f, PartColor.MAIN)
                block(x, 0.0075f, side * 0.0042f, 0.0048f, 0.0018f, 0.0046f, PartColor.DARK)
            }
        }
        fun section(x: Float, h: Float, w: Float, cy: Float) = floatArrayOf(x, h, w, cy)
        loftX(
            listOf(
                section(-0.0175f, 0.004f, 0.0035f, 0.03f), section(-0.014f, 0.0075f, 0.006f, 0.03f),
                section(-0.005f, 0.0088f, 0.007f, 0.0305f), section(0.006f, 0.0088f, 0.007f, 0.031f),
                section(0.013f, 0.0076f, 0.0062f, 0.032f), section(0.0165f, 0.004f, 0.0038f, 0.033f),
            ),
            PartColor.MAIN,
        )
        // Plank seams: darker hoops around the body.
        listOf(-0.01f, -0.002f, 0.006f).forEach { x ->
            loftX(listOf(section(x - 0.0005f, 0.0091f, 0.0073f, 0.0305f), section(x + 0.0005f, 0.0091f, 0.0073f, 0.0305f)), PartColor.DARK)
        }
        block(-0.002f, 0.0212f, 0f, 0.008f, 0.0006f, 0.006f, PartColor.BLACK) // hidden hatch
        tube(V3(0.012f, 0.034f, 0f), V3(0.018f, 0.047f, 0f), 0.0046f, 0.0033f, PartColor.MAIN, seg = 10) // neck
        ellipsoid(V3(0.0168f, 0.049f, 0f), V3(0.0036f, 0.0036f, 0.0031f), PartColor.MAIN)
        tube(V3(0.017f, 0.049f, 0f), V3(0.0225f, 0.0443f, 0f), 0.0031f, 0.002f, PartColor.MAIN, seg = 10) // muzzle
        listOf(-1f, 1f).forEach { side ->
            tube(V3(0.0158f, 0.0515f, side * 0.0015f), V3(0.0152f, 0.0566f, side * 0.0019f), 0.0009f, 0.0002f, PartColor.MAIN, seg = 5)
            ellipsoid(V3(0.0192f, 0.0487f, side * 0.0024f), V3(0.0007f, 0.0007f, 0.0005f), PartColor.BLACK)
        }
        // Mane of rough wooden slats along the back of the neck, and a short tail.
        (0..5).forEach { i ->
            val t = i / 5f
            ellipsoid(V3(0.0098f + 0.0055f * t, 0.039f + 0.0135f * t, 0f), V3(0.0016f, 0.0024f, 0.001f), PartColor.DARK)
        }
        tube(V3(-0.0165f, 0.033f, 0f), V3(-0.0215f, 0.019f, 0f), 0.0013f, 0.0005f, PartColor.DARK)
    }

    private fun Recipe.warrior() = sculpt {
        // Bronze Age warrior facing +Z: bronze greaves and cuirass, crested helmet, round shield on the left
        // arm and an upright spear in the right hand. The color is the tunic and the shield's face.
        listOf(-1f, 1f).forEach { side ->
            block(side * 0.0011f, 0f, 0.0004f, 0.0012f, 0.0005f, 0.0022f, PartColor.DARK_WOOD)
            tube(V3(side * 0.0011f, 0.0004f, 0f), V3(side * 0.0009f, 0.0068f, 0f), 0.00068f, 0.0009f, PartColor.SKIN)
            tube(V3(side * 0.0011f, 0.0012f, 0f), V3(side * 0.001f, 0.0043f, 0f), 0.00088f, 0.00098f, PartColor.BRONZE)
        }
        tube(V3(0f, 0.0058f, 0f), V3(0f, 0.0086f, 0f), 0.0024f, 0.0019f, PartColor.MAIN, seg = 8)
        ellipsoid(V3(0f, 0.0104f, 0f), V3(0.0022f, 0.0026f, 0.0016f), PartColor.BRONZE)
        tube(V3(0.0023f, 0.0119f, 0f), V3(0.0033f, 0.0089f, 0.001f), 0.0006f, 0.0005f, PartColor.SKIN)
        tube(V3(-0.0023f, 0.0119f, 0f), V3(-0.0028f, 0.0092f, 0.0014f), 0.0006f, 0.0005f, PartColor.SKIN)
        ellipsoid(V3(0f, 0.0139f, 0f), V3(0.0013f, 0.0015f, 0.0013f), PartColor.SKIN)
        ellipsoid(V3(0f, 0.0147f, -0.0001f), V3(0.0015f, 0.0012f, 0.0015f), PartColor.BRONZE)
        block(0f, 0.0154f, -0.0002f, 0.0006f, 0.0023f, 0.0034f, PartColor.RED)
        tube(V3(-0.0031f, 0.0092f, 0.0016f), V3(-0.0031f, 0.0092f, 0.0025f), 0.0034f, 0.0034f, PartColor.MAIN, seg = 14)
        ellipsoid(V3(-0.0031f, 0.0092f, 0.0026f), V3(0.0008f, 0.0008f, 0.0007f), PartColor.BRONZE)
        tube(V3(0.0034f, 0.0004f, 0.001f), V3(0.0034f, 0.0171f, 0.001f), 0.00025f, 0.00025f, PartColor.WOOD, seg = 5)
        tube(V3(0.0034f, 0.0171f, 0.001f), V3(0.0034f, 0.018f, 0.001f), 0.0005f, 0f, PartColor.STEEL, seg = 5)
    }

    private fun Recipe.serpent() = sculpt {
        // A sea serpent swimming toward +X: two coils arch out of the water, then the neck rises to a
        // horned head with an open jaw and glowing eyes. Foam rings where the body meets the water.
        val r = 0.0021f
        fun body(points: List<V3>, r0: Float, r1: Float) {
            for (i in 0 until points.size - 1) {
                val t0 = i / (points.size - 1f); val t1 = (i + 1) / (points.size - 1f)
                tube(points[i], points[i + 1], r0 + (r1 - r0) * t0, r0 + (r1 - r0) * t1, PartColor.MAIN, seg = 8)
                ellipsoid(points[i + 1], V3(1f, 1f, 1f) * (r0 + (r1 - r0) * t1), PartColor.MAIN, seg = 8, rings = 4)
            }
        }
        fun hump(x0: Float, x1: Float, h: Float, phase: Float) = (0..6).map { i ->
            val t = i / 6f
            V3(x0 + (x1 - x0) * t, 0.0023f + h * sin(PI.toFloat() * t), 0.0022f * sin(phase + 3f * t))
        }
        body(hump(-0.0205f, -0.011f, 0.0075f, 0f), r * 0.6f, r)
        body(hump(-0.008f, 0.0025f, 0.0088f, 1.5f), r, r)
        val neck = (0..6).map { i ->
            val t = i / 6f
            V3(0.0065f + 0.0095f * t, 0.0023f + 0.0235f * t * t * (3f - 2f * t), 0.0015f * sin(2.5f + 2f * t))
        }
        body(neck, r, r * 0.9f)
        ellipsoid(V3(0.0195f, 0.0262f, 0.0008f), V3(0.0042f, 0.0021f, 0.0023f), PartColor.MAIN)
        tube(V3(0.018f, 0.0245f, 0.0008f), V3(0.0236f, 0.0222f, 0.0008f), 0.0012f, 0.0005f, PartColor.DARK, seg = 6) // lower jaw
        listOf(-1f, 1f).forEach { side ->
            ellipsoid(V3(0.0205f, 0.0275f, 0.0008f + side * 0.0016f), V3(0.0006f, 0.0006f, 0.0005f), PartColor.LAVA, seg = 6, rings = 4)
            tube(V3(0.0175f, 0.0275f, 0.0008f + side * 0.001f), V3(0.0148f, 0.0288f, 0.0008f + side * 0.0016f), 0.0006f, 0f, PartColor.LIGHT, seg = 5)
        }
        listOf(-0.0205f, -0.011f, -0.008f, 0.0025f, 0.0065f).forEach { x ->
            ellipsoid(V3(x, 0.0006f, 0f), V3(0.0036f, 0.0006f, 0.0032f), PartColor.WHITE, seg = 10, rings = 4)
        }
    }

    private fun Recipe.fire() = sculpt {
        // A blaze: glowing embers, a ring of flame tongues around a taller yellow core, and a smoke column
        // drifting a little toward +X. The color is the smoke.
        ellipsoid(V3(0f, 0.002f, 0f), V3(0.012f, 0.002f, 0.011f), PartColor.RED, seg = 12, rings = 4)
        (0 until 9).forEach { i ->
            val a = 2f * PI.toFloat() * i / 9f
            val base = V3(cos(a) * 0.0068f, 0.0025f, sin(a) * 0.006f)
            val tip = V3(cos(a + 0.4f) * 0.0035f, 0.012f + 0.006f * ((i * 5) % 3) / 2f, sin(a + 0.4f) * 0.003f)
            tube(base, tip, 0.0034f, 0f, PartColor.LAVA, seg = 6)
        }
        (0 until 4).forEach { i ->
            val a = 2f * PI.toFloat() * i / 4f + 0.6f
            tube(V3(cos(a) * 0.0025f, 0.003f, sin(a) * 0.0022f), V3(cos(a) * 0.001f, 0.021f + 0.002f * i, sin(a) * 0.001f), 0.003f, 0f, PartColor.FLAME, seg = 6)
        }
        (0 until 6).forEach { i ->
            val t = i / 5f
            val rr = 0.0045f + 0.005f * t
            ellipsoid(V3(0.001f + 0.004f * t, 0.022f + 0.029f * t, 0.0006f * sin(i * 1.7f)), V3(rr, rr * 0.75f, rr * 0.9f), PartColor.MAIN, seg = 10, rings = 5)
        }
    }

    private fun Recipe.ruins() {
        // An excavated mound: low stone walls of rooms, a trench cut across it, scattered stones, and at the
        // front (+Z) a cut-away block that shows the city layers stacked on top of each other.
        val rings = listOf(blob(0f, 0.034f, 0.025f, 0.2f), blob(0.004f, 0.031f, 0.022f, 0.5f), blob(0.007f, 0.026f, 0.018f, 0.8f, wobble = 0.05f))
        mesh(loft(rings, false, true), PartColor.MAIN)
        box(0.004f, 0.007f, -0.004f, 0.044f, 0.0005f, 0.009f, PartColor.DARK) // trench floor
        listOf(-0.0085f, 0.0005f).forEach { z -> box(0.004f, 0.007f, z, 0.044f, 0.0022f, 0.0008f, PartColor.DARK) } // trench edges
        val walls = listOf(
            floatArrayOf(-0.016f, 0.006f, 0.014f, 0.001f), floatArrayOf(-0.016f, -0.012f, 0.014f, 0.001f),
            floatArrayOf(-0.0225f, -0.003f, 0.001f, 0.019f), floatArrayOf(-0.0095f, -0.003f, 0.001f, 0.019f),
            floatArrayOf(0.012f, 0.008f, 0.016f, 0.001f), floatArrayOf(0.0195f, 0.0015f, 0.001f, 0.013f),
            floatArrayOf(0.006f, -0.013f, 0.012f, 0.001f), floatArrayOf(0.022f, -0.009f, 0.001f, 0.008f),
        )
        walls.forEach { (x, z, w, d) -> box(x, 0.007f, z, w, 0.0032f, d, PartColor.LIGHT) }
        listOf(0.024f to 0.012f, -0.026f to 0.011f, 0.017f to -0.016f).forEach { (x, z) ->
            sphere(x, 0.0068f, z, 0.002f, 0.0014f, 0.0018f, PartColor.LIGHT)
        }
        // Layer section: nine bands, the burnt one dark, labelled by color only (info text explains it).
        val bands = listOf(PartColor.MAIN, PartColor.LIGHT, PartColor.DARK, PartColor.MAIN, PartColor.LIGHT, PartColor.BLACK, PartColor.DARK, PartColor.MAIN, PartColor.LIGHT)
        bands.forEachIndexed { i, c -> box(-0.004f, i * 0.0018f, 0.021f, 0.03f, 0.0018f, 0.009f, c) }
    }

    /**
     * Ocean liner, bow toward +X, built only from meshes and rods so it can be tilted: turned by [angle] degrees
     * around the waterline point [pivotX] (positive lifts the stern), cut to [keepFrom]..[keepTo] along the hull
     * (a broken-off piece), lowered by [sink]. Whatever ends up below the water (y < 0) is cut off. With [wreck]
     * the ship is a rusty hulk without lights, funnels or masts. The result is centered on X.
     */
    private fun Recipe.liner(angle: Float = 0f, pivotX: Float = 0f, keepFrom: Float = -1f, keepTo: Float = 1f, sink: Float = 0f, wreck: Boolean = false) {
        val solids = mutableListOf<Triple<PartColor, List<V3>, Boolean>>() // color, triangles, own normals
        val rods = mutableListOf<Pair<Pair<V3, V3>, Pair<Float, PartColor>>>()
        val outline = mirrored(
            listOf(-0.099f to 0.004f, -0.095f to 0.0085f, -0.086f to 0.0113f, -0.05f to 0.012f, 0.055f to 0.012f, 0.08f to 0.0095f, 0.093f to 0.005f),
            tip = 0.1f,
        )
        val hullColor = if (wreck) PartColor.MAIN else PartColor.RED
        solids += Triple(hullColor, loft(listOf(ring(outline, 0f, 0.97f, 0.72f), ring(outline, 0.004f, 0.985f, 0.9f)), true, false), false)
        solids += Triple(PartColor.MAIN, loft(listOf(ring(outline, 0.004f, 0.985f, 0.9f), ring(outline, 0.009f, 0.997f, 0.98f), ring(outline, 0.016f, 1f, 1f)), false, false), false)
        solids += Triple(if (wreck) PartColor.DARK else PartColor.DECK, cap(ring(outline, 0.016f, 1f, 1f), up = true), false)
        val white = if (wreck) PartColor.DARK else PartColor.WHITE
        solids += Triple(white, cuboid(-0.008f, 0.016f, 0f, 0.118f, 0.0075f, 0.021f) + cuboid(-0.012f, 0.0235f, 0f, 0.092f, 0.005f, 0.018f) +
            cuboid(0.041f, 0.0235f, 0f, 0.008f, 0.006f, 0.02f), true)
        if (!wreck) {
            val lit = mutableListOf<V3>()
            listOf(0.0105f, 0.0135f).forEach { y ->
                var x = -0.078f
                while (x < 0.07f) {
                    listOf(-1f, 1f).forEach { side -> lit += cuboid(x, y, side * 0.0121f, 0.0035f, 0.0011f, 0.0004f) }
                    x += 0.0065f
                }
            }
            var x = -0.06f
            while (x < 0.045f) {
                listOf(-1f, 1f).forEach { side -> lit += cuboid(x, 0.019f, side * 0.0106f, 0.004f, 0.0014f, 0.0003f) }
                x += 0.007f
            }
            solids += Triple(PartColor.FLAME, lit, true)
            // Lifeboats along the boat deck.
            val boats = mutableListOf<V3>()
            listOf(-0.05f, -0.042f, -0.034f, 0.002f, 0.01f, 0.018f, 0.026f).forEach { bx ->
                listOf(-1f, 1f).forEach { side -> boats += cuboid(bx, 0.0285f, side * 0.0082f, 0.0055f, 0.0018f, 0.0022f) }
            }
            solids += Triple(PartColor.WHITE, boats, true)
            listOf(0.03f, 0.007f, -0.016f, -0.039f).forEach { fx ->
                rods += (V3(fx, 0.0285f, 0f) to V3(fx - 0.0025f, 0.044f, 0f)) to (0.0036f to PartColor.BUFF)
                rods += (V3(fx - 0.0025f, 0.044f, 0f) to V3(fx - 0.0031f, 0.048f, 0f)) to (0.0037f to PartColor.BLACK)
            }
            rods += (V3(0.07f, 0.016f, 0f) to V3(0.068f, 0.05f, 0f)) to (0.0006f to PartColor.DARK_WOOD)
            rods += (V3(0.0684f, 0.036f, 0f) to V3(0.0684f, 0.0385f, 0f)) to (0.0017f to PartColor.DARK_WOOD) // crow's nest
            rods += (V3(-0.076f, 0.016f, 0f) to V3(-0.078f, 0.047f, 0f)) to (0.0006f to PartColor.DARK_WOOD)
        }
        tiltAndPlace(solids, rods, angle, pivotX, keepFrom, keepTo, sink)
    }

    /**
     * Tilts a ship built from [solids] (color, triangles, own normals) and [rods] by [angle] degrees about
     * [pivotX] (positive: bow down), keeps only [keepFrom]..[keepTo] along X, sinks it by [sink], drops what
     * is under water and centers it on X.
     */
    private fun Recipe.tiltAndPlace(
        solids: List<Triple<PartColor, List<V3>, Boolean>>,
        rods: List<Pair<Pair<V3, V3>, Pair<Float, PartColor>>>,
        angle: Float, pivotX: Float, keepFrom: Float, keepTo: Float, sink: Float,
    ) {
        // Tilt, cut and sink, then drop what is under water and center on X.
        val a = Math.toRadians(-angle.toDouble())
        val c = cos(a).toFloat(); val s = sin(a).toFloat()
        fun move(v: V3): V3 {
            val x = v.x.coerceIn(keepFrom, keepTo) - pivotX
            return V3(pivotX + x * c - v.y * s, x * s + v.y * c - sink, v.z)
        }
        val moved = solids.map { (color, tris, own) ->
            val out = mutableListOf<V3>()
            for (i in tris.indices step 3) {
                val t = listOf(move(tris[i]), move(tris[i + 1]), move(tris[i + 2]))
                if (t.all { it.y < 0f }) continue
                out += t.map { V3(it.x, maxOf(it.y, 0f), it.z) }
            }
            Triple(color, out, own)
        }.filter { it.second.isNotEmpty() }
        val movedRods = rods.filter { it.first.first.x in keepFrom..keepTo }
            .map { (ends, style) -> (move(ends.first) to move(ends.second)) to style }.filter { it.first.second.y > 0.002f }
        val xs = moved.flatMap { it.second.map { v -> v.x } } + movedRods.flatMap { listOf(it.first.first.x, it.first.second.x) }
        val shift = (xs.minOrNull()!! + xs.maxOrNull()!!) / 2f
        fun center(v: V3) = V3(v.x - shift, v.y, v.z)
        moved.forEach { (color, tris, own) ->
            val vs = tris.map(::center)
            if (!own) { mesh(vs, color); return@forEach }
            val keepV = mutableListOf<V3>(); val norms = mutableListOf<V3>()
            for (i in vs.indices step 3) {
                val n = (vs[i + 1] - vs[i]).let { e1 -> (vs[i + 2] - vs[i]).let { e2 -> V3(e1.y * e2.z - e1.z * e2.y, e1.z * e2.x - e1.x * e2.z, e1.x * e2.y - e1.y * e2.x) } }
                val l = n.length().takeIf { it > 1e-12f } ?: continue
                repeat(3) { k -> keepV += vs[i + k]; norms += n * (1f / l) }
            }
            if (keepV.isNotEmpty()) mesh(keepV, color, norms)
        }
        movedRods.forEach { (ends, style) -> rod(center(ends.first), center(V3(ends.second.x, ends.second.y, ends.second.z)), style.first, style.second) }
    }

    private fun Recipe.oceanLiner() = liner()

    private fun Recipe.sinkingLiner() = liner(angle = 14f, pivotX = 0.035f, sink = 0.004f)

    private fun Recipe.linerStern() = liner(angle = 62f, pivotX = -0.012f, keepFrom = -0.1f, keepTo = -0.012f, sink = 0.006f)

    private fun Recipe.wreck() = liner(angle = 0f, keepFrom = -0.01f, keepTo = 0.1f, sink = 0.004f, wreck = true)

    private fun Recipe.iceberg() {
        // Jagged ice: a broad base, a main peak and a lower second peak, pale blue in the cracks (DARK)
        // and bright on top (LIGHT). The color is the ice.
        val base = listOf(blob(0f, 0.027f, 0.019f, 0.3f, wobble = 0.14f, n = 14), blob(0.008f, 0.025f, 0.018f, 0.9f, wobble = 0.16f, n = 14))
        mesh(loft(base, false, false), PartColor.DARK)
        fun peak(dx: Float, dz: Float, h: Float, r: Float, phase: Float) = listOf(
            blob(0.008f, r, r * 0.75f, phase, wobble = 0.18f, n = 12),
            blob(h * 0.45f, r * 0.72f, r * 0.55f, phase + 0.7f, wobble = 0.2f, n = 12),
            blob(h * 0.8f, r * 0.36f, r * 0.3f, phase + 1.3f, wobble = 0.22f, n = 12),
            blob(h, r * 0.08f, r * 0.07f, phase + 1.9f, wobble = 0.1f, n = 12),
        ).map { ring -> ring.map { V3(it.x + dx, it.y, it.z + dz) } }
        val main = peak(-0.005f, 0f, 0.05f, 0.019f, 0.2f)
        mesh(loft(main.take(3), false, false), PartColor.MAIN)
        mesh(loft(main.drop(2), false, true), PartColor.LIGHT)
        val second = peak(0.012f, 0.004f, 0.03f, 0.012f, 1.1f)
        mesh(loft(second, false, true), PartColor.MAIN)
        mesh(cap(base.last(), up = true), PartColor.LIGHT)
    }

    private fun Recipe.steamer() {
        // A smaller passenger or cargo steamer: black hull, white deckhouse amidships, one red funnel with a
        // black top, two masts and a few lit portholes. Bow toward +X.
        val outline = mirrored(
            listOf(-0.054f to 0.003f, -0.05f to 0.0065f, -0.04f to 0.0078f, 0.025f to 0.0078f, 0.042f to 0.0055f, 0.05f to 0.0025f),
            tip = 0.055f,
        )
        mesh(loft(listOf(ring(outline, 0f, 0.97f, 0.7f), ring(outline, 0.004f, 0.99f, 0.92f), ring(outline, 0.011f, 1f, 1f)), true, false), PartColor.MAIN)
        mesh(cap(ring(outline, 0.011f, 1f, 1f), up = true), PartColor.DECK)
        box(-0.006f, 0.011f, 0f, 0.036f, 0.007f, 0.0125f, PartColor.WHITE)
        box(0.006f, 0.018f, 0f, 0.01f, 0.004f, 0.012f, PartColor.WHITE) // bridge
        rod(V3(-0.008f, 0.018f, 0f), V3(-0.0095f, 0.033f, 0f), 0.0032f, PartColor.RED)
        rod(V3(-0.0095f, 0.033f, 0f), V3(-0.01f, 0.0365f, 0f), 0.0033f, PartColor.BLACK)
        rod(V3(0.033f, 0.011f, 0f), V3(0.032f, 0.04f, 0f), 0.0005f, PartColor.DARK_WOOD)
        rod(V3(-0.038f, 0.011f, 0f), V3(-0.039f, 0.037f, 0f), 0.0005f, PartColor.DARK_WOOD)
        sculpt {
            listOf(-1f, 1f).forEach { side ->
                var x = -0.035f
                while (x < 0.03f) {
                    block(x, 0.0068f, side * 0.0078f, 0.0018f, 0.0012f, 0.0004f, PartColor.FLAME)
                    x += 0.0055f
                }
            }
        }
    }

    private fun Recipe.ancientRider() = horseman(ancient = true)

    private fun Recipe.elephant() = sculpt {
        // War elephant facing +X: lofted barrel body, big head with fanned ears, trunk curling down,
        // ivory tusks, pillar legs, red saddle cloth and a mahout astride the neck.
        val sections = listOf( // x, half height, half width, center height
            floatArrayOf(-0.0125f, 0.003f, 0.003f, 0.0165f),
            floatArrayOf(-0.011f, 0.0058f, 0.0055f, 0.0165f),
            floatArrayOf(-0.007f, 0.007f, 0.0065f, 0.0165f),
            floatArrayOf(-0.002f, 0.0072f, 0.0066f, 0.016f),
            floatArrayOf(0.003f, 0.007f, 0.0064f, 0.0165f),
            floatArrayOf(0.007f, 0.0058f, 0.0055f, 0.0175f),
            floatArrayOf(0.009f, 0.003f, 0.003f, 0.0185f),
        )
        loftX(sections, PartColor.MAIN)
        ellipsoid(V3(0.0105f, 0.019f, 0f), V3(0.0042f, 0.0045f, 0.004f), PartColor.MAIN)
        for (side in listOf(-1f, 1f)) {
            ellipsoid(V3(0.0088f, 0.0188f, side * 0.0044f), V3(0.0028f, 0.0042f, 0.0007f), PartColor.DARK)
            ellipsoid(V3(0.0129f, 0.0205f, side * 0.0027f), V3(0.0004f, 0.0004f, 0.0004f), PartColor.BLACK, seg = 6, rings = 4)
            tube(V3(0.0125f, 0.0138f, side * 0.0016f), V3(0.0157f, 0.0116f, side * 0.0022f), 0.0005f, 0.0002f, PartColor.WHITE)
        }
        tube(V3(0.0132f, 0.017f, 0f), V3(0.0148f, 0.011f, 0f), 0.0017f, 0.0011f, PartColor.MAIN, seg = 8)
        tube(V3(0.0148f, 0.011f, 0f), V3(0.0154f, 0.006f, 0f), 0.0011f, 0.0008f, PartColor.MAIN, seg = 8)
        tube(V3(0.0154f, 0.006f, 0f), V3(0.016f, 0.0035f, 0f), 0.0008f, 0.0006f, PartColor.MAIN, seg = 8)
        // Legs: thick pillars with flat feet on the ground; the near foreleg steps forward.
        for ((x, z) in listOf(0.0065f to 0.0035f, 0.006f to -0.0035f, -0.0085f to 0.0035f, -0.009f to -0.0035f)) {
            val foot = if (x > 0f && z > 0f) x + 0.0012f else x
            tube(V3(x, 0.0125f, z), V3(foot, 0.0012f, z), 0.0023f, 0.002f, PartColor.MAIN, seg = 8)
            tube(V3(foot, 0.0012f, z), V3(foot, 0f, z), 0.0021f, 0.0022f, PartColor.DARK, seg = 8)
        }
        tube(V3(-0.0122f, 0.0185f, 0f), V3(-0.0142f, 0.0115f, 0f), 0.0004f, 0.0002f, PartColor.MAIN, seg = 4) // tail
        // Saddle cloth and a light pad for the mahout.
        ellipsoid(V3(-0.0025f, 0.0203f, 0f), V3(0.0055f, 0.0031f, 0.0069f), PartColor.RED)
        // Mahout: tunic, bare arms and legs, dark hair.
        for (side in listOf(-1f, 1f)) {
            tube(V3(0.0072f, 0.0236f, side * 0.0008f), V3(0.0084f, 0.0212f, side * 0.0046f), 0.00055f, 0.0005f, PartColor.BUFF)
            tube(V3(0.0084f, 0.0212f, side * 0.0046f), V3(0.008f, 0.0178f, side * 0.0049f), 0.00045f, 0.0004f, PartColor.SKIN)
            tube(V3(0.0068f, 0.0268f, side * 0.0012f), V3(0.0088f, 0.025f, side * 0.0014f), 0.0004f, 0.00035f, PartColor.SKIN)
        }
        ellipsoid(V3(0.0067f, 0.0254f, 0f), V3(0.0012f, 0.0022f, 0.0014f), PartColor.BUFF)
        ellipsoid(V3(0.0068f, 0.0288f, 0f), V3(0.001f, 0.0011f, 0.001f), PartColor.SKIN)
        ellipsoid(V3(0.0064f, 0.0293f, 0f), V3(0.0009f, 0.0006f, 0.0009f), PartColor.BLACK, seg = 6, rings = 4)
        tube(V3(0.0089f, 0.025f, 0.0014f), V3(0.0105f, 0.0275f, 0.0016f), 0.00012f, 0.0001f, PartColor.DARK_WOOD, seg = 3) // goad
    }

    private fun Recipe.mountain() {
        // Alpine range: three jagged peaks, bare rock below and snow above the snow line.
        val rock = mutableListOf<V3>()
        fun peak(cx: Float, cz: Float, r: Float, h: Float, seed: Float) {
            val n = 11
            fun ring(t: Float, grow: Float): List<V3> = (0..n).map { j ->
                val k = j % n
                val ph = 2 * PI.toFloat() * k / n
                val wobble = 1f + 0.1f * sin(k * 2.3f + seed) + 0.05f * cos(k * 5.1f + seed * 1.7f)
                val rr = r * (1f - t) * wobble * grow
                V3(cx + cos(ph) * rr, t * h, cz + sin(ph) * rr)
            }
            fun band(out: MutableList<V3>, lo: List<V3>, hi: List<V3>) {
                for (j in 0 until n) {
                    out += lo[j]; out += hi[j + 1]; out += lo[j + 1]
                    out += lo[j]; out += hi[j]; out += hi[j + 1]
                }
            }
            val apex = V3(cx + r * 0.04f, h, cz)
            val rockRings = listOf(ring(0f, 1f), ring(0.32f, 1f), ring(0.62f, 1f))
            for (i in 0 until rockRings.size - 1) band(rock, rockRings[i], rockRings[i + 1])
            val snow = mutableListOf<V3>()
            val snowRings = listOf(ring(0.56f, 1.06f), ring(0.8f, 1.04f))
            band(snow, snowRings[0], snowRings[1])
            for (j in 0 until n) { snow += snowRings[1][j]; snow += apex; snow += snowRings[1][j + 1] }
            mesh(snow, PartColor.ICE)
        }
        peak(0.004f, 0.004f, 0.042f, 0.09f, 0.3f)
        peak(-0.03f, -0.012f, 0.028f, 0.06f, 1.9f)
        peak(0.03f, 0.012f, 0.026f, 0.052f, 3.1f)
        mesh(rock, PartColor.MAIN)
    }

    private fun Recipe.saturnV() = sculpt {
        // Saturn V standing on its five F-1 engines: white stages with black bands, fins, silver Apollo
        // spacecraft and the red escape tower on top.
        fun stage(y0: Float, y1: Float, r0: Float, r1: Float, color: PartColor) =
            tube(V3(0f, y0, 0f), V3(0f, y1, 0f), r0, r1, color, seg = 16)
        for ((x, z) in listOf(0f to 0f, 0.003f to 0f, -0.003f to 0f, 0f to 0.003f, 0f to -0.003f)) {
            tube(V3(x, 0f, z), V3(x, 0.003f, z), 0.0013f, 0.0007f, PartColor.BLACK, seg = 8)
        }
        stage(0.003f, 0.045f, 0.0052f, 0.0052f, PartColor.MAIN)
        stage(0.003f, 0.009f, 0.00525f, 0.00525f, PartColor.BLACK)
        stage(0.036f, 0.04f, 0.00525f, 0.00525f, PartColor.BLACK)
        for ((dx, dz) in listOf(1f to 0f, -1f to 0f, 0f to 1f, 0f to -1f)) {
            val w = if (dx != 0f) 0.003f else 0.0006f
            val d = if (dz != 0f) 0.003f else 0.0006f
            block(dx * 0.0062f, 0.003f, dz * 0.0062f, w, 0.006f, d, PartColor.MAIN)
        }
        stage(0.045f, 0.0475f, 0.0052f, 0.0052f, PartColor.BLACK)
        stage(0.0475f, 0.075f, 0.0052f, 0.0052f, PartColor.MAIN)
        stage(0.075f, 0.081f, 0.0052f, 0.0034f, PartColor.MAIN)
        stage(0.081f, 0.083f, 0.0034f, 0.0034f, PartColor.BLACK)
        stage(0.083f, 0.097f, 0.0034f, 0.0034f, PartColor.MAIN)
        stage(0.097f, 0.106f, 0.0034f, 0.0032f, PartColor.MAIN)
        stage(0.106f, 0.111f, 0.0032f, 0.0032f, PartColor.STEEL)
        stage(0.111f, 0.1155f, 0.0032f, 0.0008f, PartColor.STEEL)
        tube(V3(0f, 0.1155f, 0f), V3(0f, 0.12f, 0f), 0.0005f, 0.0002f, PartColor.RED, seg = 6)
    }

    /** Apollo lunar module, front (hatch, ladder) toward +X. [descent]/[ascent] choose the stages built. */
    private fun Recipe.lunarModule(descent: Boolean = true, ascent: Boolean = true) = sculpt {
        if (descent) {
            // Octagonal descent stage in gold foil, engine bell, four legs with footpads, ladder on the front leg.
            tube(V3(0f, 0.0045f, 0f), V3(0f, 0.0105f, 0f), 0.0065f, 0.0065f, PartColor.BUFF, seg = 8)
            tube(V3(0f, 0.0045f, 0f), V3(0f, 0.0025f, 0f), 0.0012f, 0.002f, PartColor.BLACK, seg = 8)
            for ((dx, dz) in listOf(1f to 0f, -1f to 0f, 0f to 1f, 0f to -1f)) {
                tube(V3(dx * 0.0058f, 0.009f, dz * 0.0058f), V3(dx * 0.0088f, 0.0006f, dz * 0.0088f), 0.0004f, 0.0004f, PartColor.STEEL)
                tube(V3(dx * 0.0055f, 0.005f, dz * 0.0055f), V3(dx * 0.008f, 0.0025f, dz * 0.008f), 0.00025f, 0.00025f, PartColor.STEEL, seg = 4)
                tube(V3(dx * 0.0088f, 0f, dz * 0.0088f), V3(dx * 0.0088f, 0.0006f, dz * 0.0088f), 0.0012f, 0.0012f, PartColor.STEEL, seg = 8)
            }
            for (k in 0..4) {
                val y = 0.0022f + k * 0.0015f
                tube(V3(0.0066f + (0.0094f - y) * 0.36f, y, -0.0008f), V3(0.0066f + (0.0094f - y) * 0.36f, y, 0.0008f), 0.00012f, 0.00012f, PartColor.STEEL, seg = 4)
            }
        }
        if (ascent) {
            // Ascent stage: angular crew cabin with two triangular windows, docking tunnel, antenna dish.
            val dy = if (descent) 0f else -0.0105f
            block(0.0005f, 0.0105f + dy, 0f, 0.009f, 0.006f, 0.008f, PartColor.STEEL)
            ellipsoid(V3(0.0035f, 0.0135f + dy, 0f), V3(0.0028f, 0.003f, 0.0035f), PartColor.MAIN)
            for (side in listOf(-1f, 1f)) {
                block(0.006f, 0.0142f + dy, side * 0.0013f, 0.0006f, 0.001f, 0.0011f, PartColor.BLACK)
                block(-0.0045f + 0.0009f, 0.0128f + dy, side * 0.0045f, 0.0012f, 0.0012f, 0.0006f, PartColor.BLACK)
            }
            block(0.0062f, 0.0113f + dy, 0f, 0.0006f, 0.0018f, 0.0016f, PartColor.DARK) // hatch
            tube(V3(0f, 0.0165f + dy, 0f), V3(0f, 0.0182f + dy, 0f), 0.0012f, 0.0012f, PartColor.STEEL, seg = 8)
            tube(V3(-0.002f, 0.0165f + dy, 0.0025f), V3(-0.003f, 0.0182f + dy, 0.003f), 0.0001f, 0.0001f, PartColor.STEEL, seg = 3)
            ellipsoid(V3(-0.003f, 0.0185f + dy, 0.003f), V3(0.0012f, 0.0003f, 0.0012f), PartColor.WHITE, seg = 8, rings = 4)
        }
    }

    private fun Recipe.lmDescent() = lunarModule(ascent = false)
    private fun Recipe.lmAscent() = lunarModule(descent = false)

    private fun Recipe.astronaut() = sculpt {
        // Apollo spacesuit facing +Z: boots, legs, torso with chest control box, backpack (life support),
        // arms with gloves, helmet with a gold visor.
        for (side in listOf(-1f, 1f)) {
            block(side * 0.0012f, 0f, 0.0002f, 0.0016f, 0.0012f, 0.0024f, PartColor.STEEL)
            tube(V3(side * 0.0011f, 0.0074f, 0f), V3(side * 0.0012f, 0.0011f, 0f), 0.001f, 0.00085f, PartColor.MAIN)
            tube(V3(side * 0.0023f, 0.0118f, 0f), V3(side * 0.003f, 0.0086f, 0.0008f), 0.00085f, 0.00075f, PartColor.MAIN)
            ellipsoid(V3(side * 0.0031f, 0.0079f, 0.001f), V3(0.0006f, 0.0007f, 0.0006f), PartColor.STEEL, seg = 6, rings = 4)
        }
        ellipsoid(V3(0f, 0.0097f, 0f), V3(0.0024f, 0.0033f, 0.0017f), PartColor.MAIN)
        block(0f, 0.0074f, -0.0022f, 0.0036f, 0.0054f, 0.0018f, PartColor.WHITE)
        block(0f, 0.0086f, 0.0014f, 0.0022f, 0.0012f, 0.0008f, PartColor.STEEL)
        ellipsoid(V3(0f, 0.0141f, 0.0002f), V3(0.0017f, 0.0017f, 0.0017f), PartColor.WHITE)
        ellipsoid(V3(0f, 0.0141f, 0.0008f), V3(0.0014f, 0.0012f, 0.0013f), PartColor.BUFF)
    }

    private fun Recipe.flag() = sculpt {
        // Flag on a pole, held out by a horizontal rod along its top edge (there is no wind on the Moon):
        // seven red stripes on white, canton in the model color.
        tube(V3(-0.005f, 0f, 0f), V3(-0.005f, 0.02f, 0f), 0.0003f, 0.0003f, PartColor.STEEL)
        tube(V3(-0.005f, 0.0195f, 0f), V3(0.006f, 0.0195f, 0f), 0.00018f, 0.00018f, PartColor.STEEL, seg = 4)
        val top = 0.0193f
        val h = 0.0065f
        block(0.00065f, top - h, 0f, 0.0107f, h, 0.0003f, PartColor.WHITE)
        for (k in 0 until 7) {
            val y = top - h + 2 * k * (h / 13f)
            block(0.00065f, y, 0f, 0.0107f, h / 13f, 0.00045f, PartColor.RED)
        }
        block(-0.0022f, top - h * 7f / 13f, 0f, 0.005f, h * 7f / 13f, 0.0006f, PartColor.MAIN)
    }

    private fun Recipe.spacecraft() = sculpt {
        // Apollo command and service module lying along X: engine bell at -X, silver service module,
        // cone-shaped command module and docking probe at +X.
        tube(V3(-0.008f, 0.0045f, 0f), V3(0.008f, 0.0045f, 0f), 0.0045f, 0.0045f, PartColor.STEEL, seg = 16)
        tube(V3(-0.008f, 0.0045f, 0f), V3(-0.012f, 0.0045f, 0f), 0.0012f, 0.0028f, PartColor.BLACK, seg = 16)
        tube(V3(0.008f, 0.0045f, 0f), V3(0.0125f, 0.0045f, 0f), 0.0045f, 0.0012f, PartColor.MAIN, seg = 16)
        tube(V3(0.0125f, 0.0045f, 0f), V3(0.0135f, 0.0045f, 0f), 0.0004f, 0.0002f, PartColor.STEEL, seg = 6)
        for ((dy, dz) in listOf(1f to 0f, -0.85f to 0f, 0f to 1f, 0f to -1f)) {
            block(0.004f, 0.0045f + dy * 0.0045f - 0.0006f, dz * 0.0045f, 0.0012f, 0.0012f, 0.0012f, PartColor.DARK)
        }
        // High-gain antenna on a boom at the back.
        tube(V3(-0.007f, 0.0015f, -0.003f), V3(-0.009f, 0.0005f, -0.0055f), 0.00015f, 0.00015f, PartColor.STEEL, seg = 3)
        ellipsoid(V3(-0.009f, 0.0009f, -0.0058f), V3(0.0008f, 0.0008f, 0.0004f), PartColor.WHITE, seg = 8, rings = 4)
    }

    private fun Recipe.capsule() = sculpt {
        // Apollo capsule after splashdown: cone in its flotation collar, three white uprighting bags on top,
        // an orange life raft alongside.
        tube(V3(0f, 0f, 0f), V3(0f, 0.0015f, 0f), 0.006f, 0.006f, PartColor.FLAME, seg = 16)
        tube(V3(0f, 0.0008f, 0f), V3(0f, 0.0068f, 0f), 0.0048f, 0.0012f, PartColor.MAIN, seg = 16)
        tube(V3(0f, 0.0068f, 0f), V3(0f, 0.0076f, 0f), 0.0012f, 0.0009f, PartColor.MAIN, seg = 8)
        for (k in 0 until 3) {
            val a = 2 * PI.toFloat() * k / 3
            ellipsoid(V3(cos(a) * 0.001f, 0.0082f, sin(a) * 0.001f), V3(0.0009f, 0.0009f, 0.0009f), PartColor.WHITE, seg = 6, rings = 4)
        }
        ellipsoid(V3(-0.0065f, 0.0004f, 0.0f), V3(0.0018f, 0.0004f, 0.0012f), PartColor.FLAME, seg = 8, rings = 4)
    }

    private fun Recipe.crater() {
        // Moon crater: a raised rim around a darker floor, revolved from a profile (radius, height).
        val profile = listOf(0.025f to 0f, 0.021f to 0.0035f, 0.019f to 0.006f, 0.0175f to 0.0046f, 0.0155f to 0.0008f, 0.0f to 0.0003f)
        val n = 24
        val rim = mutableListOf<V3>()
        val floor = mutableListOf<V3>()
        fun p(r: Float, y: Float, j: Int): V3 {
            val a = 2 * PI.toFloat() * j / n
            val wobble = 1f + 0.05f * sin(j * 1.7f) + 0.03f * cos(j * 3.3f)
            return V3(cos(a) * r * wobble, y, sin(a) * r * wobble)
        }
        for (i in 0 until profile.size - 1) {
            val (r0, y0) = profile[i]; val (r1, y1) = profile[i + 1]
            val out = if (i == profile.size - 2) floor else rim
            for (j in 0 until n) {
                out += p(r0, y0, j); out += p(r1, y1, j + 1); out += p(r0, y0, j + 1)
                if (r1 > 0f) { out += p(r0, y0, j); out += p(r1, y1, j); out += p(r1, y1, j + 1) }
            }
        }
        mesh(rim, PartColor.MAIN)
        mesh(floor, PartColor.DARK)
        // Two boulders thrown out onto the rim.
        sculpt {
            ellipsoid(V3(0.02f, 0.0055f, 0.006f), V3(0.0016f, 0.0012f, 0.0014f), PartColor.MAIN, seg = 6, rings = 4)
            ellipsoid(V3(-0.012f, 0.0055f, -0.0155f), V3(0.0012f, 0.001f, 0.0011f), PartColor.DARK, seg = 6, rings = 4)
        }
    }

    /**
     * Wooden polar ship (like Endurance), bow toward +X: black hull, deckhouse with three lifeboats, funnel,
     * square-rigged foremast with furled sails, main and mizzen with gaffs. [crushed]: down by the bow,
     * sunk deeper, the fore and main masts broken. [wreck]: broken the same way but upright on the seabed.
     */
    private fun Recipe.polarShip(crushed: Boolean = false, wreck: Boolean = false) {
        val solids = mutableListOf<Triple<PartColor, List<V3>, Boolean>>()
        val rods = mutableListOf<Pair<Pair<V3, V3>, Pair<Float, PartColor>>>()
        val outline = mirrored(
            listOf(-0.05f to 0.004f, -0.047f to 0.0068f, -0.038f to 0.0083f, 0.015f to 0.0085f, 0.035f to 0.0068f, 0.048f to 0.0028f),
            tip = 0.054f,
        )
        solids += Triple(PartColor.MAIN, loft(listOf(ring(outline, 0f, 0.95f, 0.75f), ring(outline, 0.004f, 0.99f, 0.95f), ring(outline, 0.009f, 1f, 1f)), true, false), false)
        solids += Triple(PartColor.DECK, cap(ring(outline, 0.009f, 1f, 1f), up = true), false)
        solids += Triple(PartColor.WOOD, cuboid(-0.03f, 0.009f, 0f, 0.018f, 0.005f, 0.011f) + cuboid(0.037f, 0.009f, 0f, 0.012f, 0.0025f, 0.0095f), true)
        solids += Triple(PartColor.WHITE, listOf(-1f, 1f).flatMap { side -> cuboid(-0.03f, 0.014f, side * 0.0035f, 0.008f, 0.0015f, 0.0025f) } +
            cuboid(-0.012f, 0.009f, 0.0058f, 0.007f, 0.0015f, 0.0022f), true)
        rods += (V3(-0.012f, 0.009f, 0f) to V3(-0.0125f, 0.022f, 0f)) to (0.0018f to PartColor.BUFF)
        rods += (V3(-0.0125f, 0.022f, 0f) to V3(-0.0126f, 0.024f, 0f)) to (0.0019f to PartColor.BLACK)
        val wood = PartColor.DARK_WOOD
        val foreTop = if (crushed) 0.03f else 0.062f
        val mainTop = if (crushed) 0.035f else 0.058f
        rods += (V3(0.026f, 0.009f, 0f) to V3(0.026f, foreTop, 0f)) to (0.0005f to wood)
        rods += (V3(0f, 0.009f, 0f) to V3(0f, mainTop, 0f)) to (0.0005f to wood)
        rods += (V3(-0.024f, 0.009f, 0f) to V3(-0.024f, 0.05f, 0f)) to (0.00045f to wood)
        if (!crushed) rods += (V3(0.049f, 0.0105f, 0f) to V3(0.064f, 0.016f, 0f)) to (0.0005f to wood) // bowsprit
        // Yards with furled sails on the foremast (below the break when crushed).
        val sails = mutableListOf<V3>()
        listOf(0.025f to 0.026f, 0.035f to 0.022f, 0.044f to 0.017f, 0.052f to 0.012f).filter { it.first < foreTop - 0.002f }.forEach { (y, len) ->
            rods += (V3(0.026f, y, -len / 2) to V3(0.026f, y, len / 2)) to (0.0003f to wood)
            sails += cuboid(0.026f, y - 0.0013f, 0f, 0.0014f, 0.0012f, len * 0.9f)
        }
        solids += Triple(PartColor.SAIL, sails, true)
        rods += (V3(0f, 0.03f, 0f) to V3(-0.014f, 0.034f, 0f)) to (0.0003f to wood) // gaffs
        rods += (V3(-0.024f, 0.028f, 0f) to V3(-0.038f, 0.032f, 0f)) to (0.0003f to wood)
        rods += (V3(-0.024f, 0.016f, 0f) to V3(-0.044f, 0.015f, 0f)) to (0.0003f to wood) // boom
        if (crushed) {
            // Broken topmasts hanging down the side, a yard across the deck.
            rods += (V3(0.026f, foreTop, 0f) to V3(0.04f, 0.012f, 0.009f)) to (0.0004f to wood)
            rods += (V3(0f, mainTop, 0f) to V3(-0.012f, 0.014f, -0.009f)) to (0.0004f to wood)
        } else {
            rods += (V3(0.064f, 0.016f, 0f) to V3(0.026f, foreTop, 0f)) to (0.00015f to PartColor.BLACK) // stays
            rods += (V3(0.026f, foreTop, 0f) to V3(0f, mainTop, 0f)) to (0.00015f to PartColor.BLACK)
            rods += (V3(0f, mainTop, 0f) to V3(-0.024f, 0.05f, 0f)) to (0.00015f to PartColor.BLACK)
        }
        if (wreck) tiltAndPlace(solids, rods, 0f, 0f, -1f, 1f, 0.003f)
        else if (crushed) tiltAndPlace(solids, rods, 9f, 0.01f, -1f, 1f, 0.004f)
        else tiltAndPlace(solids, rods, 0f, 0f, -1f, 1f, 0f)
    }

    private fun Recipe.crushedShip() = polarShip(crushed = true)

    private fun Recipe.shipWreck() = polarShip(crushed = true, wreck = true)

    private fun Recipe.iceFloe() {
        // Flat slab of sea ice with an irregular edge, a pale top and a jagged pressure ridge across it.
        val edge = listOf(blob(0f, 0.046f, 0.032f, 0.4f, wobble = 0.12f, n = 18), blob(0.004f, 0.045f, 0.031f, 0.4f, wobble = 0.12f, n = 18))
        mesh(loft(edge, false, false), PartColor.MAIN)
        mesh(cap(edge.last(), up = true), PartColor.LIGHT)
        sculpt {
            for (k in 0 until 7) {
                val x = -0.03f + k * 0.009f
                val z = -0.012f + 0.004f * sin(k * 1.9f)
                val h = 0.0045f + 0.002f * cos(k * 2.7f)
                tube(V3(x, 0.0035f, z), V3(x + 0.002f, 0.0035f + h, z + 0.001f), 0.0026f, 0.0004f, PartColor.ICE, seg = 3)
            }
        }
    }

    private fun Recipe.wave() {
        // Giant breaking wave travelling toward +X: a steep face rising to a curling lip with white foam,
        // extruded along Z and highest in the middle.
        val profile = listOf(-0.04f to 0f, -0.024f to 0.006f, -0.008f to 0.018f, 0.004f to 0.034f, 0.012f to 0.046f,
            0.02f to 0.05f, 0.028f to 0.047f, 0.033f to 0.04f, 0.03f to 0.036f, 0.036f to 0.02f, 0.04f to 0f)
        val n = 8
        fun at(i: Int, j: Int): V3 {
            val t = j / n.toFloat()
            val z = -0.02f + 0.04f * t
            val k = 0.55f + 0.45f * sin(PI.toFloat() * t)
            val (x, y) = profile[i]
            return V3(x + 0.004f * sin(t * 5f), y * k, z)
        }
        val water = mutableListOf<V3>()
        val foam = mutableListOf<V3>()
        for (i in 0 until profile.size - 1) for (j in 0 until n) {
            val out = if (i in 4..7) foam else water
            out += at(i, j); out += at(i + 1, j); out += at(i + 1, j + 1)
            out += at(i, j); out += at(i + 1, j + 1); out += at(i, j + 1)
        }
        for (j in listOf(0, n)) for (i in 1 until profile.size - 1) {
            water += at(0, j); water += at(i, j); water += at(i + 1, j)
        }
        mesh(water, PartColor.MAIN)
        mesh(foam, PartColor.WHITE)
        sculpt { ellipsoid(V3(0.026f, 0.0055f, 0f), V3(0.012f, 0.0055f, 0.016f), PartColor.LIGHT, seg = 10, rings = 6) }
    }

    private fun Recipe.sailboat() {
        // The open lifeboat with a short mast, a small lug sail and a canvas cover over the bow.
        rowboat()
        rod(V3(0.003f, 0.0045f, 0f), V3(0.003f, 0.024f, 0f), 0.0004f, PartColor.WOOD)
        sculpt {
            block(0.007f, 0.0055f, 0f, 0.012f, 0.0008f, 0.009f, PartColor.SAIL)
            for (side in listOf(-1f, 1f)) {
                tube(V3(0.0032f, 0.0225f, side * 0.0002f), V3(0.0032f, 0.008f, side * 0.0002f), 0.0065f, 0.0085f, PartColor.SAIL, seg = 3)
            }
        }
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

    /** Box with its bottom at [y0] as triangles, wound counter-clockwise seen from outside. */
    private fun cuboid(cx: Float, y0: Float, cz: Float, w: Float, h: Float, d: Float): List<V3> {
        val x0 = cx - w / 2; val x1 = cx + w / 2; val y1 = y0 + h; val z0 = cz - d / 2; val z1 = cz + d / 2
        val p = listOf(V3(x0, y0, z0), V3(x1, y0, z0), V3(x1, y1, z0), V3(x0, y1, z0), V3(x0, y0, z1), V3(x1, y0, z1), V3(x1, y1, z1), V3(x0, y1, z1))
        fun q(a: Int, b: Int, c: Int, d: Int) = listOf(p[a], p[b], p[c], p[a], p[c], p[d])
        return q(4, 5, 6, 7) + q(1, 0, 3, 2) + q(5, 1, 2, 6) + q(0, 4, 7, 3) + q(7, 6, 2, 3) + q(0, 1, 5, 4)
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

    /** Builds the model from smooth shapes, merged into one mesh per color (few Entities, many details). */
    fun sculpt(build: Sculpt.() -> Unit) {
        Sculpt().apply(build).buckets.forEach { (color, data) -> mesh(data.first, color, data.second) }
    }

    fun mesh(vertices: List<V3>, color: PartColor, normals: List<V3>? = null) {
        val scaled = vertices.map(::s)
        val tris = FloatArray(scaled.size * 3)
        scaled.forEachIndexed { i, v -> tris[3 * i] = v.x; tris[3 * i + 1] = v.y; tris[3 * i + 2] = v.z }
        // Normals follow the inverse of the stretch so shading stays correct on a stretched model.
        val norms = normals?.let { list ->
            FloatArray(list.size * 3).also { out ->
                list.forEachIndexed { i, n ->
                    val m = V3(n.x / f.x, n.y / f.y, n.z / f.z)
                    val l = m.length().takeIf { it > 0f } ?: 1f
                    out[3 * i] = m.x / l; out[3 * i + 1] = m.y / l; out[3 * i + 2] = m.z / l
                }
            }
        }
        var min = V3(Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE)
        var max = V3(-Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE)
        scaled.forEach { v ->
            min = V3(min(min.x, v.x), min(min.y, v.y), min(min.z, v.z))
            max = V3(maxOf(max.x, v.x), maxOf(max.y, v.y), maxOf(max.z, v.z))
        }
        parts += Part(PartShape.Mesh(tris, norms), (min + max) * 0.5f, max - min, color)
    }
}

/**
 * Smooth shapes in a model's natural coordinates, collected per color: ellipsoids, tapered tubes, boxes,
 * lofts and two-sided cloth. Triangles are wound counter-clockwise seen from outside and carry smooth
 * per-vertex normals, so many shapes can share one mesh.
 */
private class Sculpt {
    val buckets = linkedMapOf<PartColor, Pair<MutableList<V3>, MutableList<V3>>>()

    private fun add(color: PartColor, a: V3, b: V3, c: V3, na: V3, nb: V3, nc: V3) {
        val (v, n) = buckets.getOrPut(color) { mutableListOf<V3>() to mutableListOf() }
        v += a; v += b; v += c
        n += na; n += nb; n += nc
    }

    private fun unit(v: V3): V3 = v * (1f / (v.length().takeIf { it > 0f } ?: 1f))
    private fun cross(a: V3, b: V3) = V3(a.y * b.z - a.z * b.y, a.z * b.x - a.x * b.z, a.x * b.y - a.y * b.x)

    fun ellipsoid(c: V3, r: V3, color: PartColor, seg: Int = 8, rings: Int = 6) {
        fun p(i: Int, j: Int): Pair<V3, V3> {
            val th = PI.toFloat() * i / rings
            val ph = 2 * PI.toFloat() * j / seg
            val u = V3(sin(th) * cos(ph), cos(th), sin(th) * sin(ph))
            return (c + V3(u.x * r.x, u.y * r.y, u.z * r.z)) to unit(V3(u.x / r.x, u.y / r.y, u.z / r.z))
        }
        for (i in 0 until rings) for (j in 0 until seg) {
            val a = p(i, j); val b = p(i + 1, j); val cc = p(i + 1, j + 1); val d = p(i, j + 1)
            if (i < rings - 1) add(color, a.first, cc.first, b.first, a.second, cc.second, b.second)
            if (i > 0) add(color, a.first, d.first, cc.first, a.second, d.second, cc.second)
        }
    }

    /** Tapered tube from [a] (radius [ra]) to [b] (radius [rb]) with flat end caps. */
    fun tube(a: V3, b: V3, ra: Float, rb: Float, color: PartColor, seg: Int = 6) {
        val axis = b - a
        val len = axis.length()
        val d = unit(axis)
        val helper = if (kotlin.math.abs(d.y) < 0.9f) V3(0f, 1f, 0f) else V3(1f, 0f, 0f)
        val e1 = unit(cross(helper, d))
        val e2 = cross(d, e1)
        val slope = (ra - rb) / len
        fun dir(j: Int): V3 {
            val ph = 2 * PI.toFloat() * j / seg
            return e1 * cos(ph) + e2 * sin(ph)
        }
        for (j in 0 until seg) {
            val r0 = dir(j); val r1 = dir(j + 1)
            val a0 = a + r0 * ra; val a1 = a + r1 * ra
            val b0 = b + r0 * rb; val b1 = b + r1 * rb
            val n0 = unit(r0 + d * slope); val n1 = unit(r1 + d * slope)
            add(color, a0, a1, b1, n0, n1, n1)
            add(color, a0, b1, b0, n0, n1, n0)
            add(color, b, b0, b1, d, d, d)
            val back = d * -1f
            if (ra > 0f) add(color, a, a1, a0, back, back, back)
        }
    }

    /** Axis-aligned box with its bottom at [y0]. */
    fun block(cx: Float, y0: Float, cz: Float, w: Float, h: Float, dz: Float, color: PartColor) {
        val c = V3(cx, y0 + h / 2, cz)
        val hx = V3(w / 2, 0f, 0f); val hy = V3(0f, h / 2, 0f); val hz = V3(0f, 0f, dz / 2)
        fun face(n: V3, t1: V3, t2: V3) {
            val o = c + n - t1 - t2
            val nn = unit(n)
            add(color, o, o + t1 * 2f, o + t1 * 2f + t2 * 2f, nn, nn, nn)
            add(color, o, o + t1 * 2f + t2 * 2f, o + t2 * 2f, nn, nn, nn)
        }
        face(hx, hy, hz); face(hx * -1f, hz, hy)
        face(hy, hz, hx); face(hy * -1f, hx, hz)
        face(hz, hx, hy); face(hz * -1f, hy, hx)
    }

    /** Body lofted along +X from elliptical sections [x, half height, half width, center height], capped. */
    fun loftX(sections: List<FloatArray>, color: PartColor, seg: Int = 12) {
        fun p(s: FloatArray, j: Int): Pair<V3, V3> {
            val ph = 2 * PI.toFloat() * j / seg
            val cy = cos(ph); val sz = sin(ph)
            return V3(s[0], s[3] + s[1] * cy, s[2] * sz) to unit(V3(0f, cy / s[1], sz / s[2]))
        }
        for (i in 0 until sections.size - 1) for (j in 0 until seg) {
            val a0 = p(sections[i], j); val a1 = p(sections[i], j + 1)
            val b0 = p(sections[i + 1], j); val b1 = p(sections[i + 1], j + 1)
            add(color, a0.first, a1.first, b1.first, a0.second, a1.second, b1.second)
            add(color, a0.first, b1.first, b0.first, a0.second, b1.second, b0.second)
        }
        val first = sections.first(); val last = sections.last()
        val back = V3(-1f, 0f, 0f); val front = V3(1f, 0f, 0f)
        val c0 = V3(first[0], first[3], 0f); val c1 = V3(last[0], last[3], 0f)
        for (j in 0 until seg) {
            add(color, c0, p(first, j + 1).first, p(first, j).first, back, back, back)
            add(color, c1, p(last, j).first, p(last, j + 1).first, front, front, front)
        }
    }

    /** Thin quad visible from both sides (flag cloth). */
    fun cloth(a: V3, b: V3, c: V3, d: V3, color: PartColor) {
        val n = unit(cross(b - a, c - a))
        val m = n * -1f
        add(color, a, b, c, n, n, n); add(color, a, c, d, n, n, n)
        add(color, a, c, b, m, m, m); add(color, a, d, c, m, m, m)
    }
}
