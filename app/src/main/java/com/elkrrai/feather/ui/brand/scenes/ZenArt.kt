package com.elkrrai.feather.ui.brand.scenes

import android.content.res.Resources
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.elkrrai.feather.R
import com.elkrrai.feather.ui.brand.BeatDrawings
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/*
 * The Zen journey's pictures. There are too many to hold at once, so each is decoded a little before the journey comes to it,
 * away from the screen's thread, and let go once it has gone by. Whatever is drawn before it is ready is decoded there and
 * then, so nothing is ever missing.
 */

/** How long before its time a picture is made ready, and how long one is kept after it was last drawn. */
private const val READY_SECONDS = 10f
private const val KEPT_SECONDS = 10f

private class ArtStore(private val resources: Resources) {
    private val held = ConcurrentHashMap<Int, ImageBitmap>()
    private val drawnAt = ConcurrentHashMap<Int, Float>()

    /** The seconds the scene has been moving for, by which a picture's idleness is told. */
    @Volatile
    var clock = 0f

    fun get(@DrawableRes id: Int): ImageBitmap {
        drawnAt[id] = clock
        return held[id] ?: ready(id)
    }

    fun ready(@DrawableRes id: Int): ImageBitmap = held[id] ?: decode(id).let {
        drawnAt[id] = clock
        held.putIfAbsent(id, it) ?: it
    }

    /** Lets go of what has not been drawn for a while, unless it is [wanted]. */
    fun trim(wanted: Set<Int>) {
        held.keys.removeAll { id -> id !in wanted && clock - (drawnAt[id] ?: 0f) > KEPT_SECONDS }
    }

    private fun decode(id: Int): ImageBitmap {
        val options = BitmapFactory.Options().apply { inScaled = false }
        val bitmap = BitmapFactory.decodeResource(resources, id, options)
        // hands it to the graphics chip ahead of the first frame that shows it
        bitmap.prepareToDraw()
        return bitmap.asImageBitmap()
    }
}

/** Pictures of one thing, in their order, each decoded when it is asked for. */
private class Pictures(private val store: ArtStore, private val ids: IntArray) : AbstractList<ImageBitmap>() {
    override val size: Int get() = ids.size
    override fun get(index: Int): ImageBitmap = store.get(ids[index])
}

private val SEA = intArrayOf(
    R.drawable.zen_sea_1, R.drawable.zen_sea_2, R.drawable.zen_sea_3, R.drawable.zen_sea_4,
    R.drawable.zen_sea_5, R.drawable.zen_sea_6, R.drawable.zen_sea_7, R.drawable.zen_sea_8,
    // the gentle sea beside the coast: thin foam lying flat on the water, spread out and then settling; no ridges, no crests
    R.drawable.zen_sea_calm_1, R.drawable.zen_sea_calm_2,
)
private val WHALE = intArrayOf(
    R.drawable.zen_whale_1, R.drawable.zen_whale_2, R.drawable.zen_whale_3, R.drawable.zen_whale_4,
    R.drawable.zen_whale_5, R.drawable.zen_whale_6, R.drawable.zen_whale_7, R.drawable.zen_whale_8,
)
private val DOLPHINS = intArrayOf(
    R.drawable.zen_dolphin_1, R.drawable.zen_dolphin_2, R.drawable.zen_dolphin_3,
    R.drawable.zen_dolphin_4, R.drawable.zen_dolphin_5, R.drawable.zen_dolphin_6,
)
// an old ship with nobody aboard, adrift, rocking on four drawings; the far ship and the far lighthouse are one drawing each
private val WRECK = intArrayOf(R.drawable.zen_wreck_1, R.drawable.zen_wreck_2, R.drawable.zen_wreck_3, R.drawable.zen_wreck_4)
private val ROCKS = intArrayOf(R.drawable.zen_rock_1, R.drawable.zen_rock_2, R.drawable.zen_rock_3)
private val GULLS = intArrayOf(
    R.drawable.zen_gull_1, R.drawable.zen_gull_2, R.drawable.zen_gull_3, R.drawable.zen_gull_4,
    R.drawable.zen_gull_5, R.drawable.zen_gull_6, R.drawable.zen_gull_7, R.drawable.zen_gull_8,
)
private val SAILBOAT_PICTURES = intArrayOf(R.drawable.zen_sail_1, R.drawable.zen_sail_2, R.drawable.zen_sail_3, R.drawable.zen_sail_4)
private val FISHING_PICTURES = intArrayOf(R.drawable.zen_fish_1, R.drawable.zen_fish_2, R.drawable.zen_fish_3, R.drawable.zen_fish_4)

// the meadow: the coast, five stretches that are shown again and again, the far coast
private val LAND_PICTURES = intArrayOf(
    R.drawable.zen_land_coast, R.drawable.zen_land_flowers, R.drawable.zen_land_stream,
    R.drawable.zen_land_boulders, R.drawable.zen_land_plain, R.drawable.zen_land_back, R.drawable.zen_land_leave,
)

/** Which of [LAND_PICTURES] each stretch of the land is, in the order they go by. */
internal val LAND_ORDER = intArrayOf(0, 1, 2, 3, 4, 5, 4, 3, 1, 4, 5, 4, 5, 4, 3, 1, 4, 5, 4, 5, 4, 5, 4, 5, 4, 5, 4, 5, 4, 5, 4, 5, 6)

// the shore, for the coast and for the far coast: the foam slid forward over the wet sand (over it), and the calm shallows (under it)
private val SHORE_PICTURES = intArrayOf(
    R.drawable.zen_land_coast_wash, R.drawable.zen_land_leave_wash,
    R.drawable.zen_land_coast_shallows, R.drawable.zen_land_leave_shallows,
)

// oak, birch, pine, blossom
private val TREE_PICTURES = intArrayOf(
    R.drawable.zen_tree_oak, R.drawable.zen_tree_birch, R.drawable.zen_tree_pine, R.drawable.zen_tree_blossom,
)
private val DOE = intArrayOf(
    R.drawable.zen_doe_1, R.drawable.zen_doe_2, R.drawable.zen_doe_3, R.drawable.zen_doe_4,
    R.drawable.zen_doe_5, R.drawable.zen_doe_6, R.drawable.zen_doe_7, R.drawable.zen_doe_8,
)
private val FAWN = intArrayOf(
    R.drawable.zen_fawn_1, R.drawable.zen_fawn_2, R.drawable.zen_fawn_3, R.drawable.zen_fawn_4,
    R.drawable.zen_fawn_5, R.drawable.zen_fawn_6, R.drawable.zen_fawn_7, R.drawable.zen_fawn_8,
)
private val BUTTERFLY = intArrayOf(
    R.drawable.zen_butterfly_1, R.drawable.zen_butterfly_2, R.drawable.zen_butterfly_3, R.drawable.zen_butterfly_4,
    R.drawable.zen_butterfly_5, R.drawable.zen_butterfly_6, R.drawable.zen_butterfly_7, R.drawable.zen_butterfly_8,
)
private val RABBIT = intArrayOf(
    R.drawable.zen_rabbit_1, R.drawable.zen_rabbit_2, R.drawable.zen_rabbit_3, R.drawable.zen_rabbit_4,
    R.drawable.zen_rabbit_5, R.drawable.zen_rabbit_6, R.drawable.zen_rabbit_7, R.drawable.zen_rabbit_8,
)
private val SPARROW = intArrayOf(
    R.drawable.zen_sparrow_1, R.drawable.zen_sparrow_2, R.drawable.zen_sparrow_3, R.drawable.zen_sparrow_4,
    R.drawable.zen_sparrow_5, R.drawable.zen_sparrow_6, R.drawable.zen_sparrow_7, R.drawable.zen_sparrow_8,
)
private val STAG = intArrayOf(
    R.drawable.zen_stag_1, R.drawable.zen_stag_2, R.drawable.zen_stag_3, R.drawable.zen_stag_4,
    R.drawable.zen_stag_5, R.drawable.zen_stag_6, R.drawable.zen_stag_7, R.drawable.zen_stag_8,
)
private val SQUIRREL = intArrayOf(
    R.drawable.zen_squirrel_1, R.drawable.zen_squirrel_2, R.drawable.zen_squirrel_3, R.drawable.zen_squirrel_4,
    R.drawable.zen_squirrel_5, R.drawable.zen_squirrel_6, R.drawable.zen_squirrel_7, R.drawable.zen_squirrel_8,
)
private val CLOTHS_PICTURES = intArrayOf(R.drawable.zen_cloth_1, R.drawable.zen_cloth_2, R.drawable.zen_cloth_3, R.drawable.zen_cloth_4)
private val GLOWS = intArrayOf(
    R.drawable.zen_glow_1, R.drawable.zen_glow_2, R.drawable.zen_glow_3, R.drawable.zen_glow_4, R.drawable.zen_glow_5,
)
private val DONKEY = intArrayOf(
    R.drawable.zen_donkey_1, R.drawable.zen_donkey_2, R.drawable.zen_donkey_3, R.drawable.zen_donkey_4,
    R.drawable.zen_donkey_5, R.drawable.zen_donkey_6, R.drawable.zen_donkey_7, R.drawable.zen_donkey_8,
)
private val HEN = intArrayOf(
    R.drawable.zen_hen_1, R.drawable.zen_hen_2, R.drawable.zen_hen_3, R.drawable.zen_hen_4,
    R.drawable.zen_hen_5, R.drawable.zen_hen_6, R.drawable.zen_hen_7, R.drawable.zen_hen_8,
)
private val DUCK = intArrayOf(
    R.drawable.zen_duck_1, R.drawable.zen_duck_2, R.drawable.zen_duck_3, R.drawable.zen_duck_4,
    R.drawable.zen_duck_5, R.drawable.zen_duck_6, R.drawable.zen_duck_7, R.drawable.zen_duck_8,
)
private val DOG = intArrayOf(
    R.drawable.zen_dog_1, R.drawable.zen_dog_2, R.drawable.zen_dog_3, R.drawable.zen_dog_4,
    R.drawable.zen_dog_5, R.drawable.zen_dog_6, R.drawable.zen_dog_7, R.drawable.zen_dog_8,
)

private val FLAG_PICTURES = intArrayOf(
    R.drawable.zen_flag_1, R.drawable.zen_flag_2, R.drawable.zen_flag_3, R.drawable.zen_flag_4,
    R.drawable.zen_flag_5, R.drawable.zen_flag_6, R.drawable.zen_flag_7,
)

// home: the tree and its nest, then the owl there, sitting, facing us and flying
private val HOME_PICTURES = intArrayOf(
    R.drawable.zen_home_tree, R.drawable.zen_home_runes, R.drawable.zen_home_lamps,
    R.drawable.zen_home_nest, R.drawable.zen_home_nest_front,
)
private val PERCHED = intArrayOf(
    R.drawable.owl_body_back, R.drawable.owl_body, R.drawable.owl_wing, R.drawable.owl_chest, R.drawable.owl_head,
)
private val PREEN_PICTURES = intArrayOf(
    R.drawable.owl_wing_preen_0, R.drawable.owl_wing_preen_1, R.drawable.owl_wing_preen_2,
    R.drawable.owl_wing_preen_3, R.drawable.owl_wing_preen_4, R.drawable.owl_wing_preen_5,
)
private val YAWN_PICTURES = intArrayOf(R.drawable.owl_yawn_1, R.drawable.owl_yawn_2, R.drawable.owl_yawn_3)
private val STRETCH_PICTURES = intArrayOf(R.drawable.owl_stretch_1, R.drawable.owl_stretch_2, R.drawable.owl_stretch_3)
private val RESTING = intArrayOf(R.drawable.owl_eyes_open, R.drawable.owl_eyes_closed, R.drawable.owl_sleep_body)

// each pair of wings, lowered, curled, fanned and raised, and what lies over them
private val FACING_WINGS = listOf(
    intArrayOf(R.drawable.owl_fly_wing_left_down, R.drawable.owl_fly_wing_right_down),
    intArrayOf(R.drawable.owl_fly_wing_left_curl, R.drawable.owl_fly_wing_right_curl),
    intArrayOf(R.drawable.owl_fly_wing_left_mid, R.drawable.owl_fly_wing_right_mid),
    intArrayOf(R.drawable.owl_fly_wing_left_up, R.drawable.owl_fly_wing_right_up),
)
private val FACING_BODY = intArrayOf(R.drawable.owl_fly_body, R.drawable.owl_fly_head, R.drawable.owl_fly_eyes)
private val SIDE_BEAT = BeatDrawings.map { it.first }.toIntArray()

/** Pictures first drawn between [from] and [until] seconds after the second stage began (before it: below zero). */
private class Needed(val from: Float, val pictures: IntArray, val until: Float = from)

private fun ids(vararg ids: Int) = ids

/** When each picture is first drawn; the stretches of meadow that come round again and again are wanted all along. */
private val NEEDED = listOf(
    Needed(
        -STAGE_SECONDS,
        WHALE + DOLPHINS + WRECK + ids(R.drawable.zen_ship_far, R.drawable.zen_lighthouse_far) + ROCKS + GULLS +
            SAILBOAT_PICTURES + FISHING_PICTURES,
        until = 5f,
    ),
    Needed(0f, ids(R.drawable.zen_mountains)),
    Needed(LAND_ENTERS, ids(LAND_PICTURES[0], SHORE_PICTURES[0], SHORE_PICTURES[2])),
    Needed(16f, RABBIT + SPARROW, until = 22f),
    Needed(LAND_ENTERS, LAND_PICTURES.copyOfRange(1, 6), until = 236f),
    Needed(22f, TREE_PICTURES, until = 40f),
    Needed(28f, DOE + FAWN + BUTTERFLY, until = 40f),
    Needed(36f, ids(R.drawable.zen_forest, R.drawable.zen_clearing, R.drawable.zen_treeline) + STAG + SQUIRREL, until = 60f),
    Needed(
        78f,
        ids(R.drawable.zen_village_entry, R.drawable.zen_village_huts, R.drawable.zen_village_well) +
            CLOTHS_PICTURES + GLOWS + DONKEY + HEN,
        until = 115f,
    ),
    Needed(86f, ids(R.drawable.zen_farm_hills)),
    Needed(
        115f,
        ids(
            R.drawable.zen_town_mill, R.drawable.zen_town_market, R.drawable.zen_mill_wheel,
            R.drawable.zen_glow_mill, R.drawable.zen_glow_market,
        ) + DUCK + DOG,
        until = 145f,
    ),
    Needed(135f, ids(R.drawable.zen_road, R.drawable.zen_glow_road), until = 142f),
    Needed(146f, ids(R.drawable.zen_ruins), until = 153f),
    Needed(153f, ids(R.drawable.zen_aqueduct), until = 158f),
    Needed(157f, ids(R.drawable.zen_castle, R.drawable.zen_glow_castle) + FLAG_PICTURES, until = 165f),
    Needed(
        180f,
        HOME_PICTURES + PERCHED + PREEN_PICTURES + YAWN_PICTURES + STRETCH_PICTURES + RESTING +
            FACING_WINGS.flatMap { it.asList() }.toIntArray() + FACING_BODY + SIDE_BEAT,
        until = 236f,
    ),
    Needed(182f, ids(LAND_PICTURES[6], SHORE_PICTURES[1], SHORE_PICTURES[3]), until = 236f),
)

/** The drawings, each to hand when asked for (see [tend]). */
internal class JourneyArt(resources: Resources) {
    private val store = ArtStore(resources)

    private fun many(pictures: IntArray): List<ImageBitmap> = Pictures(store, pictures)

    val sea = many(SEA)
    val mountains: ImageBitmap get() = store.get(R.drawable.zen_mountains)
    val whale = many(WHALE)
    val wreck = many(WRECK)
    val shipFar: ImageBitmap get() = store.get(R.drawable.zen_ship_far)
    val lighthouse: ImageBitmap get() = store.get(R.drawable.zen_lighthouse_far)
    val dolphins = many(DOLPHINS)
    val rocks = many(ROCKS)
    val gulls = many(GULLS)
    val sailboat = many(SAILBOAT_PICTURES)
    val fishingBoat = many(FISHING_PICTURES)
    val land = many(IntArray(LAND_ORDER.size) { LAND_PICTURES[LAND_ORDER[it]] })
    val shore = many(SHORE_PICTURES)
    val trees = many(TREE_PICTURES)
    val doe = many(DOE)
    val fawn = many(FAWN)
    val butterfly = many(BUTTERFLY)
    val forest: ImageBitmap get() = store.get(R.drawable.zen_forest)
    val clearing: ImageBitmap get() = store.get(R.drawable.zen_clearing)
    val treeline: ImageBitmap get() = store.get(R.drawable.zen_treeline)
    val stag = many(STAG)
    val squirrel = many(SQUIRREL)
    val entry: ImageBitmap get() = store.get(R.drawable.zen_village_entry)
    val hills: ImageBitmap get() = store.get(R.drawable.zen_farm_hills)
    val huts: ImageBitmap get() = store.get(R.drawable.zen_village_huts)
    val well: ImageBitmap get() = store.get(R.drawable.zen_village_well)
    val cloths = many(CLOTHS_PICTURES)
    val glows = many(GLOWS)
    val donkey = many(DONKEY)
    val hen = many(HEN)
    val mill: ImageBitmap get() = store.get(R.drawable.zen_town_mill)
    val market: ImageBitmap get() = store.get(R.drawable.zen_town_market)
    val millGlow: ImageBitmap get() = store.get(R.drawable.zen_glow_mill)
    val marketGlow: ImageBitmap get() = store.get(R.drawable.zen_glow_market)
    val wheel: ImageBitmap get() = store.get(R.drawable.zen_mill_wheel)
    val duck = many(DUCK)
    val dog = many(DOG)
    val road: ImageBitmap get() = store.get(R.drawable.zen_road)
    val ruins: ImageBitmap get() = store.get(R.drawable.zen_ruins)
    val castle: ImageBitmap get() = store.get(R.drawable.zen_castle)
    val roadGlow: ImageBitmap get() = store.get(R.drawable.zen_glow_road)
    val castleGlow: ImageBitmap get() = store.get(R.drawable.zen_glow_castle)
    val aqueduct: ImageBitmap get() = store.get(R.drawable.zen_aqueduct)
    val flags = many(FLAG_PICTURES)
    val homeTree: ImageBitmap get() = store.get(R.drawable.zen_home_tree)
    val homeRunes: ImageBitmap get() = store.get(R.drawable.zen_home_runes)
    val homeLamps: ImageBitmap get() = store.get(R.drawable.zen_home_lamps)
    val homeNest: ImageBitmap get() = store.get(R.drawable.zen_home_nest)
    val homeNestFront: ImageBitmap get() = store.get(R.drawable.zen_home_nest_front)
    val perched = many(PERCHED)
    val eyesOpen: ImageBitmap get() = store.get(R.drawable.owl_eyes_open)
    val eyesShut: ImageBitmap get() = store.get(R.drawable.owl_eyes_closed)
    val asleep: ImageBitmap get() = store.get(R.drawable.owl_sleep_body)
    val preen = many(PREEN_PICTURES)
    val yawn = many(YAWN_PICTURES)
    val stretch = many(STRETCH_PICTURES)
    val facingWings = FACING_WINGS.map { many(it) }
    val facingBody = many(FACING_BODY)
    val sideBeat = many(SIDE_BEAT)
    val rabbit = many(RABBIT)
    val sparrow = many(SPARROW)

    /**
     * Makes ready, off the screen's thread, what the journey comes to shortly after [journey] seconds, and lets go of what
     * has gone by. [clock] is the seconds the scene has been moving for.
     */
    suspend fun tend(journey: Float, clock: Float) {
        store.clock = clock
        val s = journey % JOURNEY_SECONDS
        val wanted = HashSet<Int>()
        NEEDED.forEach { needed ->
            // seconds from now to its time, going round with the journey; and whether it is in the middle of its stay
            val ahead = (needed.from + STAGE_SECONDS - s + JOURNEY_SECONDS) % JOURNEY_SECONDS
            val staying = s - STAGE_SECONDS in needed.from..needed.until + KEPT_SECONDS
            if (ahead <= READY_SECONDS || staying) needed.pictures.forEach { wanted.add(it) }
        }
        // the sea is under everything, the whole way round
        SEA.forEach { wanted.add(it) }
        withContext(Dispatchers.Default) {
            wanted.forEach { store.ready(it) }
        }
        store.trim(wanted)
    }
}
